package dev.aaronhowser.mods.excessive_utilities.block_entity.quarry

import dev.aaronhowser.mods.excessive_utilities.util.Directions
import com.mojang.authlib.GameProfile
import dev.aaronhowser.mods.aaron.container.ContainerContainer
import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.loadEnergy
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.loadItems
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.saveEnergy
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.saveItems
import dev.aaronhowser.mods.excessive_utilities.util.Caps
import dev.aaronhowser.mods.excessive_utilities.util.ItemCatcher
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.LongArrayTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.BlockTags
import net.minecraft.util.Mth
import net.minecraft.world.Container
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.FenceBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.Vec3
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.capabilities.ForgeCapabilities
import net.minecraftforge.common.util.FakePlayer
import net.minecraftforge.common.util.FakePlayerFactory
import net.minecraftforge.common.util.LazyOptional
import net.minecraftforge.energy.EnergyStorage
import net.minecraftforge.energy.IEnergyStorage
import net.minecraftforge.items.IItemHandler
import java.util.UUID

/**
 * Mines out the area enclosed by fences (a closed loop next to it) or by Ender Markers (3 or 4 corners, one next
 * to it), layer by layer down to the bottom of the world, replacing the blocks with dirt (or nothing with the World
 * Hole upgrade). Uses FE per block; upgrades placed next to it (directly or chained through Upgrade Bases) add
 * silk touch, fortune, speed or world hole at a higher FE cost. A redstone signal pauses it.
 */
class EnderQuarryBlockEntity(
	pos: BlockPos,
	state: BlockState
) : BlockEntity(ModBlockEntityTypes.ENDER_QUARRY.get(), pos, state), ContainerContainer {

	private val energyStorage: EnergyStorage =
		object : EnergyStorage(1_000_000) {
			override fun receiveEnergy(maxReceive: Int, simulate: Boolean): Int =
				super.receiveEnergy(maxReceive, simulate).also { if (it > 0 && !simulate) setChanged() }
		}

	private val bufferContainer = ImprovedSimpleContainer(this, 27)
	private val bufferItemHandler = QuarryUtil.ExtractOnlyInvWrapper(bufferContainer)

	override fun getContainers(): List<Container> = listOf(bufferContainer)

	private val energyLazy: LazyOptional<IEnergyStorage> = LazyOptional.of { energyStorage }
	private val itemLazy: LazyOptional<IItemHandler> = LazyOptional.of { bufferItemHandler }

	override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
		if (!isRemoved) {
			if (cap == ForgeCapabilities.ENERGY) return energyLazy.cast()
			if (cap == ForgeCapabilities.ITEM_HANDLER) return itemLazy.cast()
		}
		return super.getCapability(cap, side)
	}

	override fun invalidateCaps() {
		super.invalidateCaps()
		energyLazy.invalidate()
		itemLazy.invalidate()
	}

	private var fakePlayerUuid: UUID = UUID.randomUUID()

	private fun getFakePlayer(level: ServerLevel): FakePlayer {
		val fakePlayer = FakePlayerFactory.get(level, GameProfile(fakePlayerUuid, "EU_EnderQuarry"))
		fakePlayer.isSilent = true
		fakePlayer.setPos(Vec3.atBottomCenterOf(blockPos))
		fakePlayer.setOnGround(true)
		return fakePlayer
	}

	private val upgradePositions: MutableSet<BlockPos> = mutableSetOf()

	fun addUpgrade(upgrade: EnderQuarryUpgradeBlockEntity): Boolean {
		if (upgrade.blockPos in upgradePositions) return true

		val newType = upgrade.upgradeType
		if (newType != EnderQuarryUpgradeType.NONE) {
			for (existing in getUpgrades()) {
				if (existing in newType.getIncompatibleUpgrades()) return false
			}
		}

		upgradePositions.add(upgrade.blockPos.immutable())
		setChanged()
		return true
	}

	fun getUpgrades(): Set<EnderQuarryUpgradeType> {
		val level = level ?: return emptySet()
		val upgrades = mutableSetOf<EnderQuarryUpgradeType>()

		val iterator = upgradePositions.iterator()
		while (iterator.hasNext()) {
			val pos = iterator.next()
			if (!level.isLoaded(pos)) continue

			val upgrade = level.getBlockEntity(pos)
			if (upgrade is EnderQuarryUpgradeBlockEntity && upgrade.getQuarryPos() == blockPos) {
				upgrades.add(upgrade.upgradeType)
			} else {
				iterator.remove()
				setChanged()
			}
		}

		return upgrades
	}

	var boundaryType: BoundaryType? = null
		private set

	/** Exclusive corners of the mining area (the fences/markers themselves). */
	var minBoundary: BlockPos? = null
		private set
	var maxBoundary: BlockPos? = null
		private set

	/** The next block to mine, always inside the boundaries. */
	var targetPos: BlockPos? = null
		private set

	private var progressThroughBlock = 0.0
	private var feProgress = 0.0

	private fun serverTick(level: ServerLevel) {
		val targets = Direction.values().mapNotNull { Caps.items(level, blockPos.relative(it), it.opposite) }
		QuarryUtil.pushOutItems(bufferContainer, bufferItemHandler, targets)
		if (!bufferContainer.isEmpty) return

		progressMine(level)
	}

	private fun progressMine(level: ServerLevel) {
		if (level.hasNeighborSignal(blockPos)) return
		if (confirmTarget(level) == null) return

		val upgrades = getUpgrades()

		var fePerBlock = ServerConfig.CONFIG.enderQuarryFePerBlock.get()
		for (upgrade in upgrades) fePerBlock *= upgrade.costMultiplier()
		if (energyStorage.energyStored < fePerBlock) return

		var blocksPerTick = ServerConfig.CONFIG.enderQuarryBlocksPerTick.get()
		when {
			EnderQuarryUpgradeType.SPEED_ONE in upgrades -> blocksPerTick *= ServerConfig.CONFIG.eqSpeedOneSpeedMultiplier.get()
			EnderQuarryUpgradeType.SPEED_TWO in upgrades -> blocksPerTick *= ServerConfig.CONFIG.eqSpeedTwoSpeedMultiplier.get()
			EnderQuarryUpgradeType.SPEED_THREE in upgrades -> blocksPerTick *= ServerConfig.CONFIG.eqSpeedThreeSpeedMultiplier.get()
		}

		progressThroughBlock = (progressThroughBlock + blocksPerTick).coerceAtMost(blocksPerTick + 1.0)

		while (progressThroughBlock >= 1.0) {
			if (energyStorage.energyStored < fePerBlock) break
			val target = targetPos ?: break

			// A position left by a capped scan: keep scanning next tick, without spending anything
			if (!canMineBlock(level, target, upgrades)) {
				advanceTargetPos(level, upgrades)
				break
			}

			progressThroughBlock -= 1.0
			mineBlock(level, target, upgrades)
			advanceTargetPos(level, upgrades)

			feProgress += fePerBlock
			val feToExtract = Mth.floor(feProgress)
			if (feToExtract > 0) {
				energyStorage.extractEnergy(feToExtract, false)
				feProgress -= feToExtract
			}
			setChanged()
		}
	}

	private fun confirmTarget(level: ServerLevel): BlockPos? {
		if (targetPos == null) {
			if (!checkBoundaries(level)) trySetBoundaries(level)
			advanceTargetPos(level, getUpgrades())
		}
		return targetPos
	}

	private fun mineBlock(level: ServerLevel, target: BlockPos, upgrades: Set<EnderQuarryUpgradeType>) {
		if (!canMineBlock(level, target, upgrades)) return

		val worldHole = EnderQuarryUpgradeType.WORLD_HOLE in upgrades
		val targetState = level.getBlockState(target)
		val discardDrops = worldHole
				&& ServerConfig.CONFIG.eqWorldHoleIgnoresBlacklist.get()
				&& targetState.`is`(ModBlockTags.ENDER_QUARRY_BLACKLIST)

		val naturalDrops = if (discardDrops) emptyList() else gatherDrops(level, target, upgrades)

		// Anything else the block drops when removed (a container's contents, say)
		val otherDrops = ItemCatcher.catchDuring {
			val replacement = if (worldHole) Blocks.AIR.defaultBlockState() else ServerConfig.CONFIG.enderQuarryReplacementBlock.defaultBlockState()
			level.setBlock(target, replacement, Block.UPDATE_CLIENTS or Block.UPDATE_KNOWN_SHAPE)
		}.map { it.item }

		if (discardDrops) return
		for (drop in naturalDrops + otherDrops) bufferContainer.addItem(drop)
	}

	private fun gatherDrops(level: ServerLevel, target: BlockPos, upgrades: Set<EnderQuarryUpgradeType>): List<ItemStack> {
		val tool = QuarryUtil.createTool(level, target)

		if (EnderQuarryUpgradeType.SILK_TOUCH in upgrades) {
			tool.enchant(Enchantments.SILK_TOUCH, 1)
		} else {
			val fortune = when {
				EnderQuarryUpgradeType.FORTUNE_THREE in upgrades -> 3
				EnderQuarryUpgradeType.FORTUNE_TWO in upgrades -> 2
				EnderQuarryUpgradeType.FORTUNE_ONE in upgrades -> 1
				else -> 0
			}
			if (fortune > 0) tool.enchant(Enchantments.BLOCK_FORTUNE, fortune)
		}

		return QuarryUtil.getDrops(level, target, tool, getFakePlayer(level))
	}

	/** False for blocks the quarry skips. */
	private fun canMineBlock(level: ServerLevel, target: BlockPos, upgrades: Set<EnderQuarryUpgradeType>): Boolean {
		val ignoresBlacklist = EnderQuarryUpgradeType.WORLD_HOLE in upgrades && ServerConfig.CONFIG.eqWorldHoleIgnoresBlacklist.get()
		val state = level.getBlockState(target)

		if (state.isAir
			|| state.`is`(ModBlockTags.ENDER_QUARRY_WORLD_HOLE_BLACKLIST)
			|| (!ignoresBlacklist && state.`is`(ModBlockTags.ENDER_QUARRY_BLACKLIST))
		) return false

		if (state.getDestroySpeed(level, target) < 0) return false
		return level.mayInteract(getFakePlayer(level), target)
	}

	// Row by row (+X, then +Z) inside the boundaries, then one layer down, to the bottom of the world.
	private fun advanceTargetPos(level: ServerLevel, upgrades: Set<EnderQuarryUpgradeType>) {
		val currentTarget = targetPos ?: return
		val min = minBoundary ?: return
		val max = maxBoundary ?: return

		fun getNextPos(pos: BlockPos): BlockPos? = when {
			pos.x < max.x - 1 -> pos.offset(1, 0, 0)
			pos.z < max.z - 1 -> BlockPos(min.x + 1, pos.y, pos.z + 1)
			pos.y > level.minBuildHeight + 1 -> BlockPos(min.x + 1, pos.y - 1, min.z + 1)
			else -> null
		}

		var nextPos = getNextPos(currentTarget)
		var scanned = 0

		while (nextPos != null) {
			// Do not load a huge empty area in one tick: continue from here next time.
			if (scanned++ >= MAX_SCANS_PER_ADVANCE || !level.isLoaded(nextPos)) {
				targetPos = nextPos
				return
			}

			if (canMineBlock(level, nextPos, upgrades)) {
				targetPos = nextPos
				return
			}
			nextPos = getNextPos(nextPos)
		}

		targetPos = null
	}

	private fun checkBoundaries(level: ServerLevel): Boolean = when (boundaryType) {
		BoundaryType.FENCE -> checkFenceBoundary(level)
		BoundaryType.MARKER -> checkMarkerBoundary(level)
		null -> false
	}

	private fun checkMarkerBoundary(level: ServerLevel): Boolean {
		val min = minBoundary ?: return false
		val max = maxBoundary ?: return false
		val y = blockPos.y

		val corners = listOf(BlockPos(min.x, y, min.z), BlockPos(min.x, y, max.z), BlockPos(max.x, y, min.z), BlockPos(max.x, y, max.z))
		return corners.count { level.getBlockState(it).`is`(ModBlocks.ENDER_MARKER.get()) } >= 3
	}

	private fun checkFenceBoundary(level: ServerLevel): Boolean {
		val min = minBoundary ?: return false
		val max = maxBoundary ?: return false
		val y = blockPos.y
		val pos = BlockPos.MutableBlockPos()

		for (x in min.x..max.x) {
			if (!level.getBlockState(pos.set(x, y, min.z)).`is`(BlockTags.FENCES)) return false
			if (!level.getBlockState(pos.set(x, y, max.z)).`is`(BlockTags.FENCES)) return false
		}
		for (z in min.z..max.z) {
			if (!level.getBlockState(pos.set(min.x, y, z)).`is`(BlockTags.FENCES)) return false
			if (!level.getBlockState(pos.set(max.x, y, z)).`is`(BlockTags.FENCES)) return false
		}
		return true
	}

	fun trySetBoundaries(level: ServerLevel) {
		for (dir in Direction.Plane.HORIZONTAL) {
			val posThere = blockPos.relative(dir)
			val stateThere = level.getBlockState(posThere)

			if (stateThere.`is`(BlockTags.FENCES) && trySetBoundariesFromFences(level, posThere)) return
			if (stateThere.`is`(ModBlocks.ENDER_MARKER.get()) && trySetBoundariesFromMarkers(level, posThere)) return
		}

		minBoundary = null
		maxBoundary = null
		targetPos = null
		boundaryType = null
		setChanged()
	}

	private fun setArea(level: ServerLevel, corners: Collection<BlockPos>, type: BoundaryType): Boolean {
		val minX = corners.minOf { it.x }
		val minZ = corners.minOf { it.z }
		val maxX = corners.maxOf { it.x }
		val maxZ = corners.maxOf { it.z }

		if (maxX - minX < 2 || maxZ - minZ < 2) return false

		val y = blockPos.y
		val min = BlockPos(minX, y, minZ)
		minBoundary = min
		maxBoundary = BlockPos(maxX, y, maxZ)
		boundaryType = type

		// Start just inside the first corner (checked when mined) and find the first real block.
		targetPos = min.offset(1, 0, 1)
		if (!canMineBlock(level, targetPos!!, getUpgrades())) advanceTargetPos(level, getUpgrades())
		setChanged()
		return true
	}

	private fun trySetBoundariesFromFences(level: ServerLevel, fencePos: BlockPos): Boolean {
		val firstState = level.getBlockState(fencePos)
		if (!firstState.`is`(BlockTags.FENCES)) return false

		val dirToProperty = mapOf(
			Direction.NORTH to FenceBlock.NORTH,
			Direction.EAST to FenceBlock.EAST,
			Direction.SOUTH to FenceBlock.SOUTH,
			Direction.WEST to FenceBlock.WEST
		)

		fun isValidFence(pos: BlockPos): Boolean {
			val state = level.getBlockState(pos)
			if (!state.`is`(BlockTags.FENCES)) return false
			if (dirToProperty.values.any { !state.hasProperty(it) }) return false
			return Direction.Plane.HORIZONTAL.count { level.getBlockState(pos.relative(it)).`is`(BlockTags.FENCES) } == 2
		}

		var currentDirection = dirToProperty.entries.firstOrNull { (_, property) ->
			firstState.hasProperty(property) && firstState.getValue(property)
		}?.key ?: return false

		var turns = 0
		val corners = mutableListOf(fencePos)
		val currentPos = fencePos.mutable()
		val maxFences = ServerConfig.CONFIG.enderQuarryFencePerimeterLimit.get()

		for (i in 0 until maxFences) {
			currentPos.move(currentDirection)
			if (!isValidFence(currentPos)) return false

			val currentState = level.getBlockState(currentPos)
			if (!currentState.getValue(dirToProperty.getValue(currentDirection))) {
				currentDirection = dirToProperty.entries.firstOrNull { (dir, property) ->
					dir != currentDirection.opposite && currentState.getValue(property)
				}?.key ?: return false

				if (++turns > 4) return false
				corners.add(currentPos.immutable())
			}

			if (currentPos == fencePos) break
		}

		if (corners.size < 4) return false
		return setArea(level, corners, BoundaryType.FENCE)
	}

	private fun trySetBoundariesFromMarkers(level: ServerLevel, markerPos: BlockPos): Boolean {
		val markers = mutableSetOf(markerPos)
		val searchDistance = ServerConfig.CONFIG.enderQuarryMarkerSearchDistance.get()

		// The quarry is on one side of this marker; look along the other three
		val directionToQuarry = Directions.fromDelta(blockPos.x - markerPos.x, 0, blockPos.z - markerPos.z) ?: return false
		val directions = Direction.Plane.HORIZONTAL.toMutableSet()
		directions.remove(directionToQuarry)

		val checkPos = markerPos.mutable()
		for (i in 1..searchDistance) {
			val iterator = directions.iterator()
			while (iterator.hasNext()) {
				val dir = iterator.next()
				checkPos.set(markerPos).move(dir, i)
				if (level.getBlockState(checkPos).`is`(ModBlocks.ENDER_MARKER.get())) {
					markers.add(checkPos.immutable())
					iterator.remove()
				}
			}
			if (directions.isEmpty()) break
		}

		if (markers.size < 3) return false
		return setArea(level, markers, BoundaryType.MARKER)
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.saveItems(bufferContainer)
		tag.saveEnergy(STORED_ENERGY_NBT, energyStorage)

		val min = minBoundary
		val max = maxBoundary
		if (min != null && max != null) {
			tag.putLong(MIN_BOUNDARY_NBT, min.asLong())
			tag.putLong(MAX_BOUNDARY_NBT, max.asLong())
		}
		targetPos?.let { tag.putLong(TARGET_POS_NBT, it.asLong()) }
		boundaryType?.let { tag.putString(BOUNDARY_TYPE_NBT, it.name) }

		tag.put(UPGRADE_POSITIONS_NBT, LongArrayTag(upgradePositions.map { it.asLong() }.toLongArray()))
		tag.putUUID(FAKE_PLAYER_UUID_NBT, fakePlayerUuid)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		tag.loadItems(bufferContainer)
		tag.loadEnergy(STORED_ENERGY_NBT, energyStorage)

		if (tag.contains(MIN_BOUNDARY_NBT) && tag.contains(MAX_BOUNDARY_NBT)) {
			minBoundary = BlockPos.of(tag.getLong(MIN_BOUNDARY_NBT))
			maxBoundary = BlockPos.of(tag.getLong(MAX_BOUNDARY_NBT))
		}
		targetPos = if (tag.contains(TARGET_POS_NBT)) BlockPos.of(tag.getLong(TARGET_POS_NBT)) else null
		boundaryType = BoundaryType.values().firstOrNull { it.name == tag.getString(BOUNDARY_TYPE_NBT) }

		upgradePositions.clear()
		for (posLong in tag.getLongArray(UPGRADE_POSITIONS_NBT)) upgradePositions.add(BlockPos.of(posLong))

		if (tag.hasUUID(FAKE_PLAYER_UUID_NBT)) fakePlayerUuid = tag.getUUID(FAKE_PLAYER_UUID_NBT)
	}

	companion object {
		const val MIN_BOUNDARY_NBT = "MinBoundary"
		const val MAX_BOUNDARY_NBT = "MaxBoundary"
		const val TARGET_POS_NBT = "TargetPos"
		const val STORED_ENERGY_NBT = "StoredEnergy"
		const val BOUNDARY_TYPE_NBT = "BoundaryType"
		const val UPGRADE_POSITIONS_NBT = "UpgradePositions"
		const val FAKE_PLAYER_UUID_NBT = "FakePlayerUuid"

		private const val MAX_SCANS_PER_ADVANCE = 4096

		fun tick(level: Level, blockPos: BlockPos, blockState: BlockState, blockEntity: EnderQuarryBlockEntity) {
			if (level is ServerLevel) blockEntity.serverTick(level)
		}
	}

	enum class BoundaryType { FENCE, MARKER }

}
