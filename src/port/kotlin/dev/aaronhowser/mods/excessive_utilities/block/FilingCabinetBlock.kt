package dev.aaronhowser.mods.excessive_utilities.block

import dev.aaronhowser.mods.excessive_utilities.block_entity.FilingCabinetBlockEntity
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.DirectionProperty
import net.minecraft.world.phys.BlockHitResult

class FilingCabinetBlock : Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK)), EntityBlock {

	init {
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH))
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(FACING)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState? {
		return defaultBlockState().setValue(FACING, context.horizontalDirection.opposite)
	}

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = FilingCabinetBlockEntity(pos, state)

	@Deprecated("Deprecated in Java")
	override fun onRemove(state: BlockState, level: Level, pos: BlockPos, newState: BlockState, movedByPiston: Boolean) {
		if (!state.`is`(newState.block)) {
			(level.getBlockEntity(pos) as? FilingCabinetBlockEntity)?.dropAllItems()
		}
		super.onRemove(state, level, pos, newState, movedByPiston)
	}

	// Right-click shows how many items are stored.
	@Deprecated("Deprecated in Java")
	override fun use(
		state: BlockState,
		level: Level,
		pos: BlockPos,
		player: Player,
		hand: InteractionHand,
		hitResult: BlockHitResult
	): InteractionResult {
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS
		if (!level.isClientSide) {
			val blockEntity = level.getBlockEntity(pos) as? FilingCabinetBlockEntity
			if (blockEntity != null) {
				player.displayClientMessage(Component.literal("${blockEntity.getItemCount()} / ${blockEntity.getMaxAmount()}"), true)
			}
		}
		return InteractionResult.sidedSuccess(level.isClientSide)
	}

	companion object {
		val FACING: DirectionProperty = BlockStateProperties.HORIZONTAL_FACING
	}

}
