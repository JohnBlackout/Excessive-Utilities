package dev.aaronhowser.mods.excessive_utilities.block.transfer

import dev.aaronhowser.mods.excessive_utilities.block.machine.GpDrainBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.TransferNodeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.util.Caps
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.level.block.state.properties.DirectionProperty
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape
import java.util.concurrent.ConcurrentHashMap

/**
 * Transfer Node (pushes what it takes from the block it sits on into the pipe network) or Retrieval Node
 * (pulls from the network into that block), for items, fluids or energy.
 */
class TransferNodeBlock(
	val type: Type,
	val isRetrieval: Boolean
) : GpDrainBlock(
	BlockBehaviour.Properties.of()
		.strength(1.5f, 6f)
		.requiresCorrectToolForDrops()
		.noOcclusion()
) {

	init {
		var state = stateDefinition.any().setValue(PLACED_ON, Direction.DOWN)
		for (property in CONNECTIONS) state = state.setValue(property, false)
		registerDefaultState(state)
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(PLACED_ON, NORTH, EAST, SOUTH, WEST, UP, DOWN)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState {
		val state = defaultBlockState().setValue(PLACED_ON, context.clickedFace.opposite)
		return updateConnections(context.level, context.clickedPos, state)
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
		if (level is Level) return updateConnections(level, pos, state)
		return state
	}

	@Deprecated("Deprecated in Java")
	override fun neighborChanged(state: BlockState, level: Level, pos: BlockPos, block: Block, fromPos: BlockPos, isMoving: Boolean) {
		super.neighborChanged(state, level, pos, block, fromPos, isMoving)
		if (level.isClientSide) return
		val newState = updateConnections(level, pos, state)
		if (newState != state) level.setBlockAndUpdate(pos, newState)
	}

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape {
		return SHAPE_CACHE.computeIfAbsent(getShapeKey(state)) { buildShape(state) }
	}

	override fun getBlockEntityType(): BlockEntityType<out GpDrainBlockEntity> = when (type) {
		Type.ITEM -> ModBlockEntityTypes.ITEM_TRANSFER_NODE.get()
		Type.FLUID -> ModBlockEntityTypes.FLUID_TRANSFER_NODE.get()
		Type.ENERGY -> ModBlockEntityTypes.ENERGY_TRANSFER_NODE.get()
	}

	override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, placer: LivingEntity?, stack: ItemStack) {
		super.setPlacedBy(level, pos, state, placer, stack)
		(level.getBlockEntity(pos) as? TransferNodeBlockEntity)?.isRetrieval = isRetrieval
	}

	private fun canConnectTo(level: Level, nodePos: BlockPos, direction: Direction): Boolean {
		val neighborPos = nodePos.relative(direction)
		val neighborBlock = level.getBlockState(neighborPos).block
		if (neighborBlock is TransferPipeBlock || neighborBlock is TransferNodeBlock) return true

		val side = direction.opposite
		return when (type) {
			Type.ITEM -> Caps.items(level, neighborPos, side) != null
			Type.FLUID -> Caps.fluids(level, neighborPos, side) != null
			Type.ENERGY -> Caps.energy(level, neighborPos, side) != null
		}
	}

	private fun updateConnections(level: Level, nodePos: BlockPos, oldState: BlockState): BlockState {
		var state = oldState
		val placedOn = state.getValue(PLACED_ON)
		for (dir in Direction.values()) {
			state = state.setValue(CONNECTIONS[dir.ordinal], dir != placedOn && canConnectTo(level, nodePos, dir))
		}
		return state
	}

	companion object {
		val PLACED_ON: DirectionProperty = DirectionProperty.create("placed_on", *Direction.values())
		val NORTH: BooleanProperty = BlockStateProperties.NORTH
		val SOUTH: BooleanProperty = BlockStateProperties.SOUTH
		val EAST: BooleanProperty = BlockStateProperties.EAST
		val WEST: BooleanProperty = BlockStateProperties.WEST
		val UP: BooleanProperty = BlockStateProperties.UP
		val DOWN: BooleanProperty = BlockStateProperties.DOWN

		// Same order as the Direction enum
		val CONNECTIONS: Array<BooleanProperty> = arrayOf(DOWN, UP, NORTH, SOUTH, WEST, EAST)

		val NODE_SHAPES: Array<VoxelShape> =
			arrayOf(
				box(1.0, 0.0, 1.0, 15.0, 3.0, 15.0), // DOWN
				box(1.0, 13.0, 1.0, 15.0, 16.0, 15.0), // UP
				box(1.0, 1.0, 0.0, 15.0, 15.0, 3.0), // NORTH
				box(1.0, 1.0, 13.0, 15.0, 15.0, 16.0), // SOUTH
				box(0.0, 1.0, 1.0, 3.0, 15.0, 15.0), // WEST
				box(13.0, 1.0, 1.0, 16.0, 15.0, 15.0) // EAST
			)

		private val SHAPE_CACHE: MutableMap<Long, VoxelShape> = ConcurrentHashMap()

		private fun buildShape(state: BlockState): VoxelShape {
			val placedOn = state.getValue(PLACED_ON)
			var shape = Shapes.or(
				NODE_SHAPES[placedOn.ordinal],
				TransferPipeBlock.ARM_SHAPES[placedOn.ordinal],
				TransferPipeBlock.CENTER_SHAPE
			)
			for (dir in Direction.values()) {
				if (state.getValue(CONNECTIONS[dir.ordinal])) {
					shape = Shapes.or(shape, TransferPipeBlock.ARM_SHAPES[dir.ordinal])
				}
			}
			return shape
		}

		private fun getShapeKey(state: BlockState): Long {
			var result = state.getValue(PLACED_ON).ordinal.toLong()
			for (dir in Direction.values()) {
				if (state.getValue(CONNECTIONS[dir.ordinal])) result = result or (1L shl (dir.ordinal + 8))
			}
			return result
		}
	}

	enum class Type { ITEM, FLUID, ENERGY }

}
