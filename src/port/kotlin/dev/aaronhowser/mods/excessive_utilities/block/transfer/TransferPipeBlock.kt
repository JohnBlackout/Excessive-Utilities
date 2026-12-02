package dev.aaronhowser.mods.excessive_utilities.block.transfer

import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import dev.aaronhowser.mods.excessive_utilities.util.Caps
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.ItemTags
import net.minecraft.tags.TagKey
import net.minecraft.util.StringRepresentable
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.EnumProperty
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape

/** Connects Transfer Nodes to the inventories they reach. A wrench blocks or unblocks one side. */
class TransferPipeBlock : Block(BlockBehaviour.Properties.of().strength(0.5f).noOcclusion()) {

	init {
		var state = stateDefinition.any()
		for (property in CONNECTIONS) state = state.setValue(property, ConnectionType.NONE)
		registerDefaultState(state)
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(DOWN, UP, NORTH, SOUTH, WEST, EAST)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState {
		return updateConnections(context.level, context.clickedPos, defaultBlockState())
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

	// Block entities (and their capabilities) can appear without a shape update.
	@Deprecated("Deprecated in Java")
	override fun neighborChanged(state: BlockState, level: Level, pos: BlockPos, block: Block, fromPos: BlockPos, isMoving: Boolean) {
		super.neighborChanged(state, level, pos, block, fromPos, isMoving)
		if (level.isClientSide) return
		val newState = updateConnections(level, pos, state)
		if (newState != state) level.setBlockAndUpdate(pos, newState)
	}

	@Deprecated("Deprecated in Java")
	override fun use(
		state: BlockState,
		level: Level,
		pos: BlockPos,
		player: Player,
		hand: InteractionHand,
		hitResult: BlockHitResult
	): InteractionResult {
		if (!isWrench(player.getItemInHand(hand))) return InteractionResult.PASS

		if (!level.isClientSide) {
			val delta = hitResult.location.subtract(pos.center)
			val direction = Direction.getNearest(delta.x, delta.y, delta.z)
			toggleBlocked(level, pos, direction)
		}

		return InteractionResult.sidedSuccess(level.isClientSide)
	}

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape {
		var mask = 0
		for ((index, property) in CONNECTIONS.withIndex()) {
			if (state.getValue(property).hasArm) mask = mask or (1 shl index)
		}
		return SHAPE_CACHE[mask]
	}

	companion object {
		val CENTER_SHAPE: VoxelShape = box(6.0, 6.0, 6.0, 10.0, 10.0, 10.0)

		// Same order as the Direction enum
		val ARM_SHAPES: Array<VoxelShape> =
			arrayOf(
				box(6.0, 0.0, 6.0, 10.0, 6.0, 10.0), // DOWN
				box(6.0, 10.0, 6.0, 10.0, 16.0, 10.0), // UP
				box(6.0, 6.0, 0.0, 10.0, 10.0, 6.0), // NORTH
				box(6.0, 6.0, 10.0, 10.0, 10.0, 16.0), // SOUTH
				box(0.0, 6.0, 6.0, 6.0, 10.0, 10.0), // WEST
				box(10.0, 6.0, 6.0, 16.0, 10.0, 10.0) // EAST
			)

		val SHAPE_CACHE: Array<VoxelShape> = Array(64) { mask ->
			var shape = CENTER_SHAPE
			for (dir in Direction.values()) {
				if (mask and (1 shl dir.ordinal) != 0) shape = Shapes.or(shape, ARM_SHAPES[dir.ordinal])
			}
			shape
		}

		val DOWN: EnumProperty<ConnectionType> = connectionProperty("down")
		val UP: EnumProperty<ConnectionType> = connectionProperty("up")
		val NORTH: EnumProperty<ConnectionType> = connectionProperty("north")
		val SOUTH: EnumProperty<ConnectionType> = connectionProperty("south")
		val WEST: EnumProperty<ConnectionType> = connectionProperty("west")
		val EAST: EnumProperty<ConnectionType> = connectionProperty("east")

		// Same order as the Direction enum, so the ordinal is the index
		val CONNECTIONS: Array<EnumProperty<ConnectionType>> = arrayOf(DOWN, UP, NORTH, SOUTH, WEST, EAST)

		private val FORGE_WRENCHES: TagKey<Item> = ItemTags.create(ResourceLocation("forge", "tools/wrench"))
		private val FORGE_WRENCHES_ALT: TagKey<Item> = ItemTags.create(ResourceLocation("forge", "wrenches"))

		/** The Pipe Wrench, or any modded wrench. */
		fun isWrench(stack: ItemStack): Boolean =
			!stack.isEmpty && (stack.`is`(ModItems.PIPE_WRENCH.get()) || stack.`is`(FORGE_WRENCHES) || stack.`is`(FORGE_WRENCHES_ALT))

		private fun connectionProperty(name: String): EnumProperty<ConnectionType> =
			EnumProperty.create(name, ConnectionType::class.java)

		private fun updateConnections(level: Level, pos: BlockPos, oldState: BlockState): BlockState {
			var state = oldState
			for (dir in Direction.values()) {
				val property = CONNECTIONS[dir.ordinal]
				if (state.getValue(property) == ConnectionType.BLOCKED) continue

				state = state.setValue(
					property,
					if (canConnectTo(level, pos, dir)) ConnectionType.CONNECTED else ConnectionType.NONE
				)
			}
			return state
		}

		private fun canConnectTo(level: Level, pipePos: BlockPos, direction: Direction): Boolean {
			val neighborPos = pipePos.relative(direction)
			val neighborBlock = level.getBlockState(neighborPos).block
			if (neighborBlock is TransferPipeBlock || neighborBlock is TransferNodeBlock) return true

			val side = direction.opposite
			return Caps.items(level, neighborPos, side) != null
					|| Caps.fluids(level, neighborPos, side) != null
					|| Caps.energy(level, neighborPos, side) != null
		}

		fun toggleBlocked(level: Level, pipePos: BlockPos, direction: Direction) {
			var state = level.getBlockState(pipePos)
			if (state.block !is TransferPipeBlock) return

			val property = CONNECTIONS[direction.ordinal]
			state = when (state.getValue(property)) {
				ConnectionType.NONE -> return
				ConnectionType.BLOCKED -> state.setValue(property, ConnectionType.NONE)
				ConnectionType.CONNECTED -> state.setValue(property, ConnectionType.BLOCKED)
			}

			level.setBlockAndUpdate(pipePos, updateConnections(level, pipePos, state))
		}
	}

	enum class ConnectionType(
		private val id: String,
		val allowsTravel: Boolean,
		val hasArm: Boolean
	) : StringRepresentable {
		NONE("none", allowsTravel = false, hasArm = false),
		BLOCKED("blocked", allowsTravel = false, hasArm = true),
		CONNECTED("connected", allowsTravel = true, hasArm = true);

		override fun getSerializedName(): String = id
	}

}
