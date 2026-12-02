package dev.aaronhowser.mods.excessive_utilities.block

import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import it.unimi.dsi.fastutil.longs.LongOpenHashSet
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.entity.MobCategory
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraftforge.event.entity.living.MobSpawnEvent
import net.minecraftforge.eventbus.api.Event
import java.util.*
import java.util.function.IntSupplier

/**
 * Magnum Torch and Chandelier stop monsters from spawning naturally around them.
 *
 * 1.21 keeps the positions in a field mixed into Level. Here each kind keeps a set of positions per level,
 * filled as their block entities load and unload.
 */
class SpawnBlockerRegistry(private val radius: IntSupplier) {

	private val positions: MutableMap<LevelAccessor, LongOpenHashSet> = WeakHashMap()

	fun add(level: Level, pos: BlockPos) {
		if (level.isClientSide) return
		positions.getOrPut(level) { LongOpenHashSet() }.add(pos.asLong())
	}

	fun remove(level: Level, pos: BlockPos) {
		positions[level]?.remove(pos.asLong())
	}

	fun blocks(level: LevelAccessor, x: Double, y: Double, z: Double): Boolean {
		val set = positions[level] ?: return false
		if (set.isEmpty()) return false
		val r = radius.asInt.toDouble()
		val rSquared = r * r
		val iterator = set.iterator()
		while (iterator.hasNext()) {
			val pos = BlockPos.of(iterator.nextLong())
			if (pos.distToCenterSqr(x, y, z) < rSquared) return true
		}
		return false
	}

	companion object {
		val MAGNUM_TORCH = SpawnBlockerRegistry { ServerConfig.CONFIG.magnumTorchRadius.get() }
		val CHANDELIER = SpawnBlockerRegistry { ServerConfig.CONFIG.chandelierRadius.get() }

		fun handleSpawnEvent(event: MobSpawnEvent.SpawnPlacementCheck) {
			if (event.result != Event.Result.DEFAULT) return
			if (event.entityType.category != MobCategory.MONSTER) return

			val pos = event.pos
			val x = pos.x + 0.5
			val y = pos.y.toDouble()
			val z = pos.z + 0.5
			val level = event.level.level

			if (MAGNUM_TORCH.blocks(level, x, y, z) || CHANDELIER.blocks(level, x, y, z)) {
				event.result = Event.Result.DENY
			}
		}
	}
}

/** Block entity that only registers its position with a [SpawnBlockerRegistry]. */
class SpawnBlockerBlockEntity(
	type: BlockEntityType<*>,
	pos: BlockPos,
	blockState: BlockState,
	private val registry: SpawnBlockerRegistry
) : BlockEntity(type, pos, blockState) {

	override fun onLoad() {
		super.onLoad()
		level?.let { registry.add(it, worldPosition) }
	}

	override fun setRemoved() {
		super.setRemoved()
		level?.let { registry.remove(it, worldPosition) }
	}

	override fun onChunkUnloaded() {
		super.onChunkUnloaded()
		level?.let { registry.remove(it, worldPosition) }
	}

	override fun clearRemoved() {
		super.clearRemoved()
		level?.let { registry.add(it, worldPosition) }
	}

	companion object {
		fun magnumTorch(pos: BlockPos, state: BlockState): SpawnBlockerBlockEntity =
			SpawnBlockerBlockEntity(ModBlockEntityTypes.MAGNUM_TORCH.get(), pos, state, SpawnBlockerRegistry.MAGNUM_TORCH)

		fun chandelier(pos: BlockPos, state: BlockState): SpawnBlockerBlockEntity =
			SpawnBlockerBlockEntity(ModBlockEntityTypes.CHANDELIER.get(), pos, state, SpawnBlockerRegistry.CHANDELIER)
	}
}

class MagnumTorchBlock : Block(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).lightLevel { 14 }), EntityBlock {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = SpawnBlockerBlockEntity.magnumTorch(pos, state)

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

	companion object {
		val SHAPE: VoxelShape = box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0)
	}
}

/** Hangs from the ceiling; breaks if the block above goes. */
class ChandelierBlock : Block(BlockBehaviour.Properties.copy(Blocks.TORCH)), EntityBlock {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = SpawnBlockerBlockEntity.chandelier(pos, state)

	@Deprecated("Deprecated in Java")
	override fun canSurvive(state: BlockState, level: LevelReader, pos: BlockPos): Boolean {
		return canSupportCenter(level, pos.above(), Direction.DOWN)
	}

	@Deprecated("Deprecated in Java")
	override fun updateShape(
		state: BlockState,
		direction: Direction,
		neighborState: BlockState,
		level: LevelAccessor,
		pos: BlockPos,
		neighborPos: BlockPos
	): BlockState {
		return if (canSurvive(state, level, pos)) state else Blocks.AIR.defaultBlockState()
	}
}
