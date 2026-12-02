package dev.aaronhowser.mods.excessive_utilities.block.qed

import dev.aaronhowser.mods.aaron.block.SimpleContainerBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.QedBlockEntity
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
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
import net.minecraft.world.level.block.state.properties.DirectionProperty
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraftforge.network.NetworkHooks

class QedBlock : SimpleContainerBlock(BlockBehaviour.Properties.copy(Blocks.OBSIDIAN)), EntityBlock {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = QedBlockEntity(pos, state)

	@Suppress("UNCHECKED_CAST")
	override fun <T : BlockEntity> getTicker(level: Level, state: BlockState, type: BlockEntityType<T>): BlockEntityTicker<T>? {
		if (type != ModBlockEntityTypes.QED.get()) return null
		return BlockEntityTicker { tickLevel, pos, tickState, blockEntity ->
			QedBlockEntity.tick(tickLevel, pos, tickState, blockEntity as QedBlockEntity)
		}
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
		val blockEntity = level.getBlockEntity(pos) as? QedBlockEntity ?: return InteractionResult.PASS
		if (level is ServerLevel && player is ServerPlayer) {
			blockEntity.updateNearbyCrystals(level)
			NetworkHooks.openScreen(player, blockEntity, pos)
		}
		return InteractionResult.sidedSuccess(level.isClientSide)
	}

}

/** Speeds up a QED nearby. Points towards the face it was placed on. */
class EnderFluxCrystalBlock : Block(BlockBehaviour.Properties.copy(Blocks.OBSIDIAN).noOcclusion()) {

	init {
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP))
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(FACING)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState? {
		return defaultBlockState().setValue(FACING, context.clickedFace)
	}

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape {
		return SHAPES.getValue(state.getValue(FACING))
	}

	companion object {
		val FACING: DirectionProperty = BlockStateProperties.FACING

		private val SHAPES: Map<Direction, VoxelShape> = Direction.values().associateWith { createShape(it) }

		private fun createShape(direction: Direction): VoxelShape {
			fun directionalBox(min: Double, max: Double, from: Double, to: Double): VoxelShape = when (direction) {
				Direction.UP -> box(min, from, min, max, to, max)
				Direction.DOWN -> box(min, 16.0 - to, min, max, 16.0 - from, max)
				Direction.NORTH -> box(min, min, 16.0 - to, max, max, 16.0 - from)
				Direction.SOUTH -> box(min, min, from, max, max, to)
				Direction.WEST -> box(16.0 - to, min, min, 16.0 - from, max, max)
				Direction.EAST -> box(from, min, min, to, max, max)
			}

			return Shapes.or(
				directionalBox(1.0, 15.0, 0.0, 7.0),
				directionalBox(4.0, 12.0, 7.0, 15.0)
			)
		}
	}

}
