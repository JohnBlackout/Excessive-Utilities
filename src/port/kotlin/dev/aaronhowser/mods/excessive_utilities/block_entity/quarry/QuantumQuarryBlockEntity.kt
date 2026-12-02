package dev.aaronhowser.mods.excessive_utilities.block_entity.quarry

import com.mojang.authlib.GameProfile
import dev.aaronhowser.mods.aaron.container.ContainerContainer
import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.item.BiomeMarkerItem
import dev.aaronhowser.mods.excessive_utilities.item.filter.FilterData
import dev.aaronhowser.mods.excessive_utilities.menu.quarry.QuantumQuarryMenu
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.loadEnergy
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.loadItems
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.saveEnergy
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.saveItems
import dev.aaronhowser.mods.excessive_utilities.util.Caps
import dev.aaronhowser.mods.excessive_utilities.util.IntSyncedData
import dev.aaronhowser.mods.excessive_utilities.worldgen.QuantumQuarryBiomeSource
import dev.aaronhowser.mods.excessive_utilities.worldgen.QuantumQuarryDimension
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.Holder
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.TicketType
import net.minecraft.tags.TagKey
import net.minecraft.util.Mth
import net.minecraft.world.Container
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.Level
import net.minecraft.world.level.biome.Biome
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
 * Needs an Actuator on all six sides. Mines random far-away chunks of a hidden copy of the Overworld (or Nether/End,
 * after the dimension it is in), top to bottom, for FE. A Biome Marker makes those chunks generate as that biome;
 * an Item Filter keeps only some drops; an enchanted book enchants its tool (Efficiency speeds it up).
 * Drops go into inventories next to the actuators. A redstone signal on an actuator pauses it.
 */
class QuantumQuarryBlockEntity(
	pos: BlockPos,
	state: BlockState
) : BlockEntity(ModBlockEntityTypes.QUANTUM_QUARRY.get(), pos, state), ContainerContainer, MenuProvider {

	val energyStorage: EnergyStorage =
		object : EnergyStorage(1_000_000) {
			override fun receiveEnergy(maxReceive: Int, simulate: Boolean): Int =
				super.receiveEnergy(maxReceive, simulate).also { if (it > 0 && !simulate) setChanged() }
		}

	private val bufferContainer = ImprovedSimpleContainer(this, 27)
	private val bufferItemHandler = QuarryUtil.ExtractOnlyInvWrapper(bufferContainer)

	private var loadingData = false
	private var biomeFilterChanged = false

	private val upgradesContainer: ImprovedSimpleContainer =
		object : ImprovedSimpleContainer(this, UPGRADE_CONTAINER_SIZE) {
			override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean = when (slot) {
				ITEM_FILTER_SLOT_INDEX -> stack.`is`(ModItems.ITEM_FILTER.get())
				ENCHANTED_BOOK_SLOT_INDEX -> stack.`is`(Items.ENCHANTED_BOOK)
				BIOME_FILTER_SLOT_INDEX -> stack.`is`(ModItems.BIOME_MARKER.get())
				else -> false
			}

			override fun setItem(index: Int, stack: ItemStack) {
				val previousBiome = if (index == BIOME_FILTER_SLOT_INDEX) BiomeMarkerItem.getBiomeId(getItem(index)) else null
				super.setItem(index, stack)
				if (index == BIOME_FILTER_SLOT_INDEX && !loadingData && previousBiome != BiomeMarkerItem.getBiomeId(stack)) {
					biomeFilterChanged = true
				}
			}
		}

	override fun getContainers(): List<Container> = listOf(bufferContainer, upgradesContainer)

	private val energyLazy: LazyOptional<IEnergyStorage> = LazyOptional.of { energyStorage }

	override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
		if (!isRemoved && cap == ForgeCapabilities.ENERGY) return energyLazy.cast()
		return super.getCapability(cap, side)
	}

	override fun invalidateCaps() {
		super.invalidateCaps()
		energyLazy.invalidate()
	}

	private var fakePlayerUuid: UUID = UUID.randomUUID()

	private fun getFakePlayer(level: ServerLevel): FakePlayer {
		val fakePlayer = FakePlayerFactory.get(level, GameProfile(fakePlayerUuid, "EU_QuantumQuarry"))
		fakePlayer.isSilent = true
		fakePlayer.setPos(Vec3.atBottomCenterOf(blockPos))
		return fakePlayer
	}

	private var targetChunk: ChunkPos? = null
	private var targetBlockPos: BlockPos? = null
	private var targetDimension: QuantumQuarryDimension? = null
	private var targetBiomeKey: ResourceKey<Biome>? = null

	private var activeTicketChunk: ChunkPos? = null
	private var activeTicketDimension: QuantumQuarryDimension? = null

	private var amountBlocksBroken = 0
	private var progressThroughBlock = 0.0
	private var feProgress = 0.0
	private var scansRemainingThisTick = 0

	private val actuatorPositions: List<BlockPos> by lazy { Direction.values().map { blockPos.relative(it) } }

	private fun hasActuators(level: Level): Boolean =
		actuatorPositions.all { level.getBlockState(it).`is`(ModBlocks.QUANTUM_QUARRY_ACTUATOR.get()) }

	private fun serverTick(level: ServerLevel) {
		if (!hasActuators(level)) return

		val targets = mutableSetOf<IItemHandler>()
		for (actuatorPos in actuatorPositions) {
			for (direction in Direction.values()) {
				val adjacent = actuatorPos.relative(direction)
				if (adjacent == blockPos) continue
				Caps.items(level, adjacent, direction.opposite)?.let { targets.add(it) }
			}
		}
		QuarryUtil.pushOutItems(bufferContainer, bufferItemHandler, targets)
		if (!bufferContainer.isEmpty) return

		if (actuatorPositions.any { level.hasNeighborSignal(it) }) return

		if (biomeFilterChanged) {
			biomeFilterChanged = false
			discardTarget(level)
		}

		if (targetChunk == null || targetBlockPos == null || targetDimension == null || targetBiomeKey == null) {
			targetNewChunk(level)
		}

		val miningLevel = activateTarget(level) ?: return
		progressMine(miningLevel)
	}

	private fun progressMine(miningLevel: ServerLevel) {
		val fePerBlock = ServerConfig.CONFIG.quantumQuarryFePerBlock.get()
		if (energyStorage.energyStored < fePerBlock) return

		var blocksPerTick = ServerConfig.CONFIG.quantumQuarryBlocksPerTick.get()
		val efficiency = EnchantmentHelper.getEnchantments(upgradesContainer.getItem(ENCHANTED_BOOK_SLOT_INDEX))[Enchantments.BLOCK_EFFICIENCY] ?: 0
		if (efficiency > 0) blocksPerTick *= 1.0 + efficiency * 0.25

		progressThroughBlock = (progressThroughBlock + blocksPerTick).coerceAtMost(blocksPerTick + 1.0)
		scansRemainingThisTick = 4096

		while (progressThroughBlock >= 1.0) {
			if (energyStorage.energyStored < fePerBlock) return
			val target = getMineableTarget(miningLevel) ?: return

			for (drop in gatherDrops(miningLevel, target)) bufferContainer.addItem(drop)

			progressThroughBlock -= 1.0
			amountBlocksBroken++

			feProgress += fePerBlock
			val feToExtract = Mth.floor(feProgress)
			if (feToExtract > 0) {
				energyStorage.extractEnergy(feToExtract, false)
				feProgress -= feToExtract
			}

			advanceTarget(miningLevel)
			setChanged()
		}
	}

	private fun gatherDrops(miningLevel: ServerLevel, target: BlockPos): List<ItemStack> {
		val tool = QuarryUtil.createTool(miningLevel, target)
		val book = upgradesContainer.getItem(ENCHANTED_BOOK_SLOT_INDEX)
		if (!book.isEmpty) EnchantmentHelper.setEnchantments(EnchantmentHelper.getEnchantments(book), tool)

		val drops = QuarryUtil.getDrops(miningLevel, target, tool, getFakePlayer(miningLevel))
		val filter = upgradesContainer.getItem(ITEM_FILTER_SLOT_INDEX)
		if (filter.isEmpty) return drops
		return drops.filter { FilterData.passesItemFilter(filter, it) }
	}

	private fun canMine(miningLevel: ServerLevel, pos: BlockPos): Boolean {
		val state = miningLevel.getBlockState(pos)
		if (state.isAir) return false
		return state.getDestroySpeed(miningLevel, pos) >= 0
	}

	private fun getMineableTarget(miningLevel: ServerLevel): BlockPos? {
		val target = targetBlockPos ?: return null
		if (canMine(miningLevel, target)) return target
		if (!advanceTarget(miningLevel, includeCurrent = true)) return null
		return targetBlockPos
	}

	// Column by column, from the top of the world to the bottom, then a new chunk.
	private fun advanceTarget(miningLevel: ServerLevel, includeCurrent: Boolean = false): Boolean {
		val chunk = targetChunk ?: return false
		val current = targetBlockPos ?: return false
		val topY = miningLevel.maxBuildHeight - 1

		fun moveNext(pos: BlockPos.MutableBlockPos): Boolean {
			when {
				pos.y > miningLevel.minBuildHeight -> pos.move(Direction.DOWN)
				pos.x < chunk.maxBlockX -> pos.set(pos.x + 1, topY, pos.z)
				pos.z < chunk.maxBlockZ -> pos.set(chunk.minBlockX, topY, pos.z + 1)
				else -> return false
			}
			return true
		}

		val next = current.mutable()
		if (!includeCurrent && !moveNext(next)) {
			targetBlockPos = null
			return false
		}

		while (scansRemainingThisTick > 0) {
			scansRemainingThisTick--
			if (canMine(miningLevel, next)) {
				targetBlockPos = next.immutable()
				return true
			}
			if (!moveNext(next)) {
				targetBlockPos = null
				return false
			}
		}

		targetBlockPos = next.immutable()
		return false
	}

	private fun dimensionFor(level: ServerLevel): QuantumQuarryDimension = when (level.dimension()) {
		Level.NETHER -> QuantumQuarryDimension.NETHER
		Level.END -> QuantumQuarryDimension.END
		else -> QuantumQuarryDimension.OVERWORLD
	}

	private fun dimensionFor(biome: Holder<Biome>): QuantumQuarryDimension = when {
		biome.`is`(QuantumQuarryDimension.NETHER.biomeTag) -> QuantumQuarryDimension.NETHER
		biome.`is`(QuantumQuarryDimension.END.biomeTag) -> QuantumQuarryDimension.END
		else -> QuantumQuarryDimension.OVERWORLD
	}

	private fun targetNewChunk(level: ServerLevel) {
		discardTarget(level)

		val biomeRegistry = level.registryAccess().registryOrThrow(Registries.BIOME)
		val filteredBiome = BiomeMarkerItem.getBiomeId(upgradesContainer.getItem(BIOME_FILTER_SLOT_INDEX))
			?.let { biomeRegistry.getHolder(ResourceKey.create(Registries.BIOME, it)).orElse(null) }

		val dimension = if (filteredBiome == null) dimensionFor(level) else dimensionFor(filteredBiome)
		val biome = filteredBiome ?: chooseRandomBiome(level, dimension) ?: return
		val biomeKey = biome.unwrapKey().orElse(null) ?: return
		val miningLevel = level.server.getLevel(dimension.levelKey) ?: return

		for (attempt in 0 until 100) {
			val chunkPos = ChunkPos(
				miningLevel.random.nextIntBetweenInclusive(-MAX_TARGET_CHUNK, MAX_TARGET_CHUNK),
				miningLevel.random.nextIntBetweenInclusive(-MAX_TARGET_CHUNK, MAX_TARGET_CHUNK)
			)

			if (QuantumQuarryBiomeSource.claim(dimension, chunkPos, fakePlayerUuid, biome)) {
				targetChunk = chunkPos
				targetBlockPos = BlockPos(chunkPos.minBlockX, miningLevel.maxBuildHeight - 1, chunkPos.minBlockZ)
				targetDimension = dimension
				targetBiomeKey = biomeKey
				addTicket(miningLevel, dimension, chunkPos)
				setChanged()
				return
			}
		}
	}

	private fun chooseRandomBiome(level: ServerLevel, dimension: QuantumQuarryDimension): Holder<Biome>? {
		val registry = level.registryAccess().registryOrThrow(Registries.BIOME)
		val tag = registry.getTag(dimension.biomeTag).orElse(null) ?: return null
		val choices = tag.filter { !it.`is`(BIOME_MARKER_BLACKLIST) && !it.`is`(RANDOM_BLACKLIST) }
		if (choices.isEmpty()) return null
		return choices[level.random.nextInt(choices.size)]
	}

	private fun activateTarget(level: ServerLevel): ServerLevel? {
		val chunkPos = targetChunk ?: return null
		val dimension = targetDimension ?: return null
		val biomeKey = targetBiomeKey ?: return null
		val miningLevel = level.server.getLevel(dimension.levelKey) ?: return null

		if (activeTicketChunk == chunkPos && activeTicketDimension == dimension) return miningLevel

		releaseTicket(level)

		// After a restart: claim the biome again before the chunk generates
		val biome = level.registryAccess().registryOrThrow(Registries.BIOME).getHolder(biomeKey).orElse(null) ?: return null
		if (!QuantumQuarryBiomeSource.claim(dimension, chunkPos, fakePlayerUuid, biome)) {
			discardTarget(level)
			return null
		}

		addTicket(miningLevel, dimension, chunkPos)
		return miningLevel
	}

	private fun addTicket(miningLevel: ServerLevel, dimension: QuantumQuarryDimension, chunkPos: ChunkPos) {
		miningLevel.chunkSource.addRegionTicket(TICKET_TYPE, chunkPos, TICKET_RADIUS, fakePlayerUuid)
		activeTicketChunk = chunkPos
		activeTicketDimension = dimension
	}

	private fun releaseTicket(level: ServerLevel) {
		val chunkPos = activeTicketChunk ?: return
		val dimension = activeTicketDimension ?: return
		level.server.getLevel(dimension.levelKey)?.chunkSource?.removeRegionTicket(TICKET_TYPE, chunkPos, TICKET_RADIUS, fakePlayerUuid)
		QuantumQuarryBiomeSource.release(dimension, chunkPos, fakePlayerUuid)
		activeTicketChunk = null
		activeTicketDimension = null
	}

	private fun discardTarget(level: ServerLevel) {
		releaseTicket(level)
		targetChunk = null
		targetBlockPos = null
		targetDimension = null
		targetBiomeKey = null
		setChanged()
	}

	override fun setRemoved() {
		(level as? ServerLevel)?.let { releaseTicket(it) }
		super.setRemoved()
	}

	override fun onChunkUnloaded() {
		(level as? ServerLevel)?.let { releaseTicket(it) }
		super.onChunkUnloaded()
	}

	private val containerData: ContainerData =
		object : ContainerData {
			override fun get(index: Int): Int = when (index) {
				CURRENT_ENERGY_DATA_INDEX -> energyStorage.energyStored
				TARGET_X_DATA_INDEX -> targetBlockPos?.x ?: 0
				TARGET_Y_DATA_INDEX -> targetBlockPos?.y ?: 0
				TARGET_Z_DATA_INDEX -> targetBlockPos?.z ?: 0
				PROGRESS_PERCENT_DATA_INDEX -> Mth.floor(progressThroughBlock * 100)
				AMOUNT_BLOCKS_BROKEN_DATA_INDEX -> amountBlocksBroken
				BIOME_ID_DATA_INDEX -> biomeNumericId()
				else -> 0
			}

			override fun set(index: Int, value: Int) {}
			override fun getCount(): Int = CONTAINER_DATA_SIZE
		}

	private fun biomeNumericId(): Int {
		val level = level as? ServerLevel ?: return -1
		val key = targetBiomeKey ?: return -1
		val registry = level.registryAccess().registryOrThrow(Registries.BIOME)
		val biome = registry.get(key) ?: return -1
		return registry.getId(biome)
	}

	override fun getDisplayName(): Component = blockState.block.name

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu =
		QuantumQuarryMenu(containerId, playerInventory, upgradesContainer, IntSyncedData.wrap(containerData))

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.saveEnergy(STORED_ENERGY_NBT, energyStorage)

		val bufferTag = CompoundTag()
		bufferTag.saveItems(bufferContainer)
		tag.put(BUFFER_NBT, bufferTag)

		val upgradesTag = CompoundTag()
		upgradesTag.saveItems(upgradesContainer)
		tag.put(UPGRADES_NBT, upgradesTag)

		targetChunk?.let { tag.putLong(TARGET_CHUNK_NBT, it.toLong()) }
		targetBlockPos?.let { tag.putLong(TARGET_BLOCK_NBT, it.asLong()) }
		targetDimension?.let { tag.putString(TARGET_DIMENSION_NBT, it.serializedName) }
		targetBiomeKey?.let { tag.putString(TARGET_BIOME_NBT, it.location().toString()) }
		tag.putInt(BLOCKS_BROKEN_NBT, amountBlocksBroken)
		tag.putUUID(FAKE_PLAYER_UUID_NBT, fakePlayerUuid)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		loadingData = true

		tag.loadEnergy(STORED_ENERGY_NBT, energyStorage)
		tag.getCompound(BUFFER_NBT).loadItems(bufferContainer)
		tag.getCompound(UPGRADES_NBT).loadItems(upgradesContainer)

		targetChunk = if (tag.contains(TARGET_CHUNK_NBT)) ChunkPos(tag.getLong(TARGET_CHUNK_NBT)) else null
		targetBlockPos = if (tag.contains(TARGET_BLOCK_NBT)) BlockPos.of(tag.getLong(TARGET_BLOCK_NBT)) else null
		targetDimension = QuantumQuarryDimension.fromSerializedName(tag.getString(TARGET_DIMENSION_NBT))
		targetBiomeKey = ResourceLocation.tryParse(tag.getString(TARGET_BIOME_NBT))
			?.takeIf { tag.contains(TARGET_BIOME_NBT) }
			?.let { ResourceKey.create(Registries.BIOME, it) }
		amountBlocksBroken = tag.getInt(BLOCKS_BROKEN_NBT)
		if (tag.hasUUID(FAKE_PLAYER_UUID_NBT)) fakePlayerUuid = tag.getUUID(FAKE_PLAYER_UUID_NBT)

		activeTicketChunk = null
		activeTicketDimension = null
		biomeFilterChanged = false
		loadingData = false
	}

	companion object {
		const val STORED_ENERGY_NBT = "StoredEnergy"
		const val BUFFER_NBT = "Buffer"
		const val UPGRADES_NBT = "Upgrades"
		const val TARGET_CHUNK_NBT = "TargetChunkPos"
		const val TARGET_BLOCK_NBT = "TargetBlockPos"
		const val TARGET_DIMENSION_NBT = "TargetDimension"
		const val TARGET_BIOME_NBT = "TargetBiome"
		const val BLOCKS_BROKEN_NBT = "AmountBlocksBroken"
		const val FAKE_PLAYER_UUID_NBT = "FakePlayerUuid"

		const val UPGRADE_CONTAINER_SIZE = 3
		const val ITEM_FILTER_SLOT_INDEX = 0
		const val ENCHANTED_BOOK_SLOT_INDEX = 1
		const val BIOME_FILTER_SLOT_INDEX = 2

		const val CONTAINER_DATA_SIZE = 7
		const val CURRENT_ENERGY_DATA_INDEX = 0
		const val TARGET_X_DATA_INDEX = 1
		const val TARGET_Y_DATA_INDEX = 2
		const val TARGET_Z_DATA_INDEX = 3
		const val PROGRESS_PERCENT_DATA_INDEX = 4
		const val AMOUNT_BLOCKS_BROKEN_DATA_INDEX = 5
		const val BIOME_ID_DATA_INDEX = 6

		/** In chunk coordinates, like the original. */
		const val MAX_TARGET_CHUNK = 100_000
		const val TICKET_RADIUS = 2

		val TICKET_TYPE: TicketType<UUID> = TicketType.create("excessive_utilities:quantum_quarry", Comparator.naturalOrder())

		val BIOME_MARKER_BLACKLIST: TagKey<Biome> = TagKey.create(Registries.BIOME, ExcessiveUtilities.modResource("biome_marker_blacklist"))
		val RANDOM_BLACKLIST: TagKey<Biome> = TagKey.create(Registries.BIOME, ExcessiveUtilities.modResource("quantum_quarry_random_blacklist"))

		fun tick(level: Level, blockPos: BlockPos, blockState: BlockState, blockEntity: QuantumQuarryBlockEntity) {
			if (level is ServerLevel) blockEntity.serverTick(level)
		}
	}

}
