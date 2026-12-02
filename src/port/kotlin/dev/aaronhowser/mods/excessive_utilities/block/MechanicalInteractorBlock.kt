package dev.aaronhowser.mods.excessive_utilities.block

import dev.aaronhowser.mods.excessive_utilities.block.machine.GpDrainBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.mechanical.MechanicalInteractorBlockEntity
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.DirectionProperty

/** Mechanical Miner and User: face the way the player looks, react to redstone, open their menu. */
class MechanicalInteractorBlock(
	private val blockEntityType: () -> BlockEntityType<out MechanicalInteractorBlockEntity>
) : GpDrainBlock(BlockBehaviour.Properties.copy(Blocks.DISPENSER)) {

	init {
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH))
	}

	override fun getBlockEntityType(): BlockEntityType<out GpDrainBlockEntity> = blockEntityType()

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(FACING)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState {
		return defaultBlockState().setValue(FACING, context.nearestLookingDirection.opposite)
	}

	override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, placer: LivingEntity?, stack: ItemStack) {
		super.setPlacedBy(level, pos, state, placer, stack)
		(level.getBlockEntity(pos) as? MechanicalInteractorBlockEntity)?.updateRedstoneState(level.hasNeighborSignal(pos))
	}

	@Deprecated("Deprecated in Java")
	override fun neighborChanged(
		state: BlockState,
		level: Level,
		pos: BlockPos,
		neighborBlock: Block,
		neighborPos: BlockPos,
		movedByPiston: Boolean
	) {
		super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston)
		if (level.isClientSide) return
		(level.getBlockEntity(pos) as? MechanicalInteractorBlockEntity)?.updateRedstoneState(level.hasNeighborSignal(pos))
	}

	companion object {
		val FACING: DirectionProperty = BlockStateProperties.FACING
	}

}
