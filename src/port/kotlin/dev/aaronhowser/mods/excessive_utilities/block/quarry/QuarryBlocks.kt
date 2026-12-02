package dev.aaronhowser.mods.excessive_utilities.block.quarry

import dev.aaronhowser.mods.aaron.block.SimpleContainerBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.quarry.EnderQuarryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.quarry.EnderQuarryUpgradeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.quarry.EnderQuarryUpgradeType
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.particles.DustParticleOptions
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import org.joml.Vector3f

class EnderQuarryBlock : SimpleContainerBlock(BlockBehaviour.Properties.copy(Blocks.OBSIDIAN)), EntityBlock {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = EnderQuarryBlockEntity(pos, state)

	@Suppress("UNCHECKED_CAST")
	override fun <T : BlockEntity> getTicker(level: Level, state: BlockState, type: BlockEntityType<T>): BlockEntityTicker<T>? {
		if (level.isClientSide || type != ModBlockEntityTypes.ENDER_QUARRY.get()) return null
		return BlockEntityTicker { tickLevel, pos, tickState, blockEntity ->
			EnderQuarryBlockEntity.tick(tickLevel, pos, tickState, blockEntity as EnderQuarryBlockEntity)
		}
	}

	// Right-click shows the mining area (and searches for one if it has none yet)
	@Deprecated("Deprecated in Java")
	override fun use(state: BlockState, level: Level, pos: BlockPos, player: Player, hand: InteractionHand, hitResult: BlockHitResult): InteractionResult {
		val quarry = level.getBlockEntity(pos) as? EnderQuarryBlockEntity ?: return InteractionResult.PASS
		if (level is ServerLevel && hand == InteractionHand.MAIN_HAND) {
			if (quarry.minBoundary == null) quarry.trySetBoundaries(level)
			player.sendSystemMessage(Component.literal("Min: ${quarry.minBoundary?.toShortString() ?: "-"}  Max: ${quarry.maxBoundary?.toShortString() ?: "-"}"))
			player.sendSystemMessage(Component.literal("Target: ${quarry.targetPos?.toShortString() ?: "-"}  Upgrades: ${quarry.getUpgrades().filter { it != EnderQuarryUpgradeType.NONE }.joinToString()}"))
		}
		return InteractionResult.sidedSuccess(level.isClientSide)
	}

}

/** Attaches to the quarry or to another upgrade next to it. Breaks if the chain is broken. */
class EnderQuarryUpgradeBlock(val type: EnderQuarryUpgradeType) : Block(BlockBehaviour.Properties.copy(Blocks.OBSIDIAN).noOcclusion()), EntityBlock {

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = EnderQuarryUpgradeBlockEntity(pos, state)

	@Deprecated("Deprecated in Java")
	override fun canSurvive(state: BlockState, level: LevelReader, pos: BlockPos): Boolean {
		val myBlockEntity = level.getBlockEntity(pos) as? EnderQuarryUpgradeBlockEntity
		if (myBlockEntity != null) {
			val parent = myBlockEntity.parentBlock ?: return false
			return level.getBlockState(parent).`is`(ModBlockTags.ENDER_QUARRY_PART)
		}

		// Before it exists: next to the quarry or to an attached upgrade
		return Direction.values().any { dir ->
			val there = pos.relative(dir)
			if (level.getBlockState(there).`is`(ModBlocks.ENDER_QUARRY.get())) return@any true
			val upgrade = level.getBlockEntity(there) as? EnderQuarryUpgradeBlockEntity ?: return@any false
			val parent = upgrade.parentBlock ?: return@any false
			level.getBlockState(parent).`is`(ModBlockTags.ENDER_QUARRY_PART)
		}
	}

	@Deprecated("Deprecated in Java")
	override fun updateShape(state: BlockState, direction: Direction, neighborState: BlockState, level: LevelAccessor, pos: BlockPos, neighborPos: BlockPos): BlockState {
		return if (canSurvive(state, level, pos)) state else Blocks.AIR.defaultBlockState()
	}

	override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, placer: LivingEntity?, stack: ItemStack) {
		super.setPlacedBy(level, pos, state, placer, stack)
		val upgrade = level.getBlockEntity(pos) as? EnderQuarryUpgradeBlockEntity ?: return

		for (dir in Direction.values()) {
			val there = pos.relative(dir)
			val stateThere = level.getBlockState(there)
			if (!stateThere.`is`(ModBlockTags.ENDER_QUARRY_PART)) continue
			// Only an upgrade that is itself attached can be a parent
			val parentUpgrade = level.getBlockEntity(there) as? EnderQuarryUpgradeBlockEntity
			if (parentUpgrade != null && parentUpgrade.getQuarryPos() == null) continue
			upgrade.parentBlock = there.immutable()
			break
		}

		if (level.isClientSide) return
		val quarryPos = upgrade.getQuarryPos()
		val quarry = quarryPos?.let { level.getBlockEntity(it) as? EnderQuarryBlockEntity }
		if (quarry == null || !quarry.addUpgrade(upgrade)) {
			level.destroyBlock(pos, true)
		}
	}

	companion object {
		val SHAPE: VoxelShape = box(1.0, 1.0, 1.0, 15.0, 15.0, 15.0)
	}

}

/** Marks a corner of an Ender Quarry's area. Right-click shows lines to the markers it lines up with. */
class EnderMarkerBlock : Block(BlockBehaviour.Properties.copy(Blocks.OBSIDIAN).noOcclusion()) {

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

	@Deprecated("Deprecated in Java")
	override fun use(state: BlockState, level: Level, pos: BlockPos, player: Player, hand: InteractionHand, hitResult: BlockHitResult): InteractionResult {
		if (!level.isClientSide) return InteractionResult.PASS

		val distance = ServerConfig.CONFIG.enderQuarryMarkerSearchDistance.get().coerceAtMost(256)
		val others = mutableListOf<BlockPos>()
		for (dir in Direction.Plane.HORIZONTAL) {
			val there = pos.relative(dir).mutable()
			for (i in 0 until distance) {
				if (level.getBlockState(there).`is`(this)) {
					others.add(there.immutable())
					break
				}
				there.move(dir)
			}
		}
		if (others.isEmpty()) return InteractionResult.PASS

		val particle = DustParticleOptions(Vector3f(1f, 0f, 0f), 1f)
		val y = pos.y + 0.8
		for (other in others) {
			val steps = (pos.distManhattan(other) * 10)
			for (i in 0..steps) {
				val t = i.toDouble() / steps
				val x = pos.x + 0.5 + (other.x - pos.x) * t
				val z = pos.z + 0.5 + (other.z - pos.z) * t
				level.addParticle(particle, x, y, z, 0.0, 0.0, 0.0)
			}
		}
		return InteractionResult.SUCCESS
	}

	companion object {
		val SHAPE: VoxelShape = box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0)
	}

}
