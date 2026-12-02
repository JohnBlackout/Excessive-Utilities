package dev.aaronhowser.mods.excessive_utilities.block.ender

import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.util.Caps
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.level.block.state.properties.DirectionProperty
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraftforge.items.ItemHandlerHelper

/**
 * Sits on an inventory and puts the dropped items around it into it. Right-click changes the radius
 * (sneak to go down). A redstone signal turns it off.
 */
class EnderCollectorBlock : Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).noOcclusion()), EntityBlock {

	init {
		registerDefaultState(stateDefinition.any().setValue(POWERED, false).setValue(FACING, Direction.DOWN))
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(POWERED, FACING)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState =
		defaultBlockState()
			.setValue(POWERED, context.level.hasNeighborSignal(context.clickedPos))
			.setValue(FACING, context.clickedFace)

	@Deprecated("Deprecated in Java")
	override fun neighborChanged(state: BlockState, level: Level, pos: BlockPos, block: Block, fromPos: BlockPos, isMoving: Boolean) {
		val powered = level.hasNeighborSignal(pos)
		if (state.getValue(POWERED) != powered) level.setBlockAndUpdate(pos, state.setValue(POWERED, powered))
	}

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape =
		when (state.getValue(FACING).axis) {
			Direction.Axis.Y -> SHAPE_Y
			Direction.Axis.X -> SHAPE_X
			Direction.Axis.Z -> SHAPE_Z
		}

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = EnderCollectorBlockEntity(pos, state)

	@Suppress("UNCHECKED_CAST")
	override fun <T : BlockEntity> getTicker(level: Level, state: BlockState, type: BlockEntityType<T>): BlockEntityTicker<T>? {
		if (level.isClientSide || type != ModBlockEntityTypes.ENDER_COLLECTOR.get()) return null
		return BlockEntityTicker { tickLevel, _, _, blockEntity -> (blockEntity as EnderCollectorBlockEntity).serverTick(tickLevel as ServerLevel) }
	}

	@Deprecated("Deprecated in Java")
	override fun use(state: BlockState, level: Level, pos: BlockPos, player: Player, hand: InteractionHand, hitResult: BlockHitResult): InteractionResult {
		if (!level.isClientSide && hand == InteractionHand.MAIN_HAND) {
			val collector = level.getBlockEntity(pos) as? EnderCollectorBlockEntity ?: return InteractionResult.PASS
			collector.cycleRadius(reverse = player.isSecondaryUseActive)
			player.displayClientMessage(Component.literal(collector.radius.toString()), true)
		}
		return InteractionResult.sidedSuccess(level.isClientSide)
	}

	companion object {
		val POWERED: BooleanProperty = BlockStateProperties.POWERED
		val FACING: DirectionProperty = BlockStateProperties.FACING

		val SHAPE_Y: VoxelShape = box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0)
		val SHAPE_X: VoxelShape = box(0.0, 1.0, 1.0, 16.0, 15.0, 15.0)
		val SHAPE_Z: VoxelShape = box(1.0, 1.0, 0.0, 15.0, 15.0, 16.0)
	}

}

class EnderCollectorBlockEntity(
	pos: BlockPos,
	state: BlockState
) : BlockEntity(ModBlockEntityTypes.ENDER_COLLECTOR.get(), pos, state) {

	var radius: Double = 0.5
		private set

	fun cycleRadius(reverse: Boolean) {
		radius = if (reverse) {
			(radius - 0.5).let { if (it < MIN_RADIUS) MAX_RADIUS else it }
		} else {
			(radius + 0.5).let { if (it > MAX_RADIUS) MIN_RADIUS else it }
		}
		setChanged()
	}

	fun serverTick(level: ServerLevel) {
		if (blockState.getValue(EnderCollectorBlock.POWERED)) return

		val facing = blockState.getValue(EnderCollectorBlock.FACING)
		val handler = Caps.items(level, blockPos.relative(facing.opposite), facing) ?: return

		for (itemEntity in level.getEntitiesOfClass(ItemEntity::class.java, AABB(blockPos).inflate(radius))) {
			if (!itemEntity.isAlive) continue
			val stack = itemEntity.item
			val remaining = ItemHandlerHelper.insertItemStacked(handler, stack.copy(), false)
			if (remaining.count == stack.count) continue

			level.playSound(null, blockPos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.2f, 0.6f + level.random.nextFloat() * 2.8f)
			if (remaining.isEmpty) itemEntity.discard() else itemEntity.item = remaining
		}
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.putDouble(RADIUS_NBT, radius)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		radius = tag.getDouble(RADIUS_NBT).coerceIn(MIN_RADIUS, MAX_RADIUS)
	}

	companion object {
		const val MIN_RADIUS = 0.5
		const val MAX_RADIUS = 4.0
		const val RADIUS_NBT = "Radius"
	}

}
