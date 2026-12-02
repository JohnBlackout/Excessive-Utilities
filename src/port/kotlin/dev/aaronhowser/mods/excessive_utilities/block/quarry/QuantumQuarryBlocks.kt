package dev.aaronhowser.mods.excessive_utilities.block.quarry

import dev.aaronhowser.mods.aaron.block.SimpleContainerBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.quarry.QuantumQuarryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.context.BlockPlaceContext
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
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.DirectionProperty
import net.minecraft.world.phys.BlockHitResult
import net.minecraftforge.network.NetworkHooks

class QuantumQuarryBlock : SimpleContainerBlock(BlockBehaviour.Properties.copy(Blocks.OBSIDIAN)), EntityBlock {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = QuantumQuarryBlockEntity(pos, state)

	@Suppress("UNCHECKED_CAST")
	override fun <T : BlockEntity> getTicker(level: Level, state: BlockState, type: BlockEntityType<T>): BlockEntityTicker<T>? {
		if (level.isClientSide || type != ModBlockEntityTypes.QUANTUM_QUARRY.get()) return null
		return BlockEntityTicker { tickLevel, pos, tickState, blockEntity ->
			QuantumQuarryBlockEntity.tick(tickLevel, pos, tickState, blockEntity as QuantumQuarryBlockEntity)
		}
	}

	@Deprecated("Deprecated in Java")
	override fun use(state: BlockState, level: Level, pos: BlockPos, player: Player, hand: InteractionHand, hitResult: BlockHitResult): InteractionResult {
		val quarry = level.getBlockEntity(pos) as? QuantumQuarryBlockEntity ?: return InteractionResult.PASS
		if (player is ServerPlayer) NetworkHooks.openScreen(player, quarry, pos)
		return InteractionResult.sidedSuccess(level.isClientSide)
	}

}

/** Goes on each side of a Quantum Quarry (only next to one). Passes energy to it and opens its screen. */
class QuantumQuarryActuatorBlock : Block(BlockBehaviour.Properties.copy(Blocks.OBSIDIAN)), EntityBlock {

	init {
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP))
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(FACING)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState? {
		val quarryDirection = Direction.values().find {
			context.level.getBlockState(context.clickedPos.relative(it)).`is`(ModBlocks.QUANTUM_QUARRY.get())
		} ?: return null
		return defaultBlockState().setValue(FACING, quarryDirection.opposite)
	}

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = QuantumQuarryActuatorBlockEntity(pos, state)

	@Deprecated("Deprecated in Java")
	override fun canSurvive(state: BlockState, level: LevelReader, pos: BlockPos): Boolean =
		Direction.values().count { level.getBlockState(pos.relative(it)).`is`(ModBlocks.QUANTUM_QUARRY.get()) } == 1

	@Deprecated("Deprecated in Java")
	override fun updateShape(state: BlockState, direction: Direction, neighborState: BlockState, level: LevelAccessor, pos: BlockPos, neighborPos: BlockPos): BlockState =
		if (canSurvive(state, level, pos)) state else Blocks.AIR.defaultBlockState()

	@Deprecated("Deprecated in Java")
	override fun use(state: BlockState, level: Level, pos: BlockPos, player: Player, hand: InteractionHand, hitResult: BlockHitResult): InteractionResult {
		val quarryPos = pos.relative(state.getValue(FACING).opposite)
		val quarry = level.getBlockEntity(quarryPos) as? QuantumQuarryBlockEntity ?: return InteractionResult.PASS
		if (player is ServerPlayer) NetworkHooks.openScreen(player, quarry, quarryPos)
		return InteractionResult.sidedSuccess(level.isClientSide)
	}

	companion object {
		val FACING: DirectionProperty = BlockStateProperties.FACING
	}

}

/** Hands energy given to the actuator to its quarry. */
class QuantumQuarryActuatorBlockEntity(
	pos: BlockPos,
	state: BlockState
) : BlockEntity(ModBlockEntityTypes.QUANTUM_QUARRY_ACTUATOR.get(), pos, state) {

	override fun <T> getCapability(cap: net.minecraftforge.common.capabilities.Capability<T>, side: Direction?): net.minecraftforge.common.util.LazyOptional<T> {
		if (!isRemoved && cap == net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY) {
			val quarryPos = blockPos.relative(blockState.getValue(QuantumQuarryActuatorBlock.FACING).opposite)
			val quarry = level?.getBlockEntity(quarryPos) as? QuantumQuarryBlockEntity
			if (quarry != null) return quarry.getCapability(cap, side)
		}
		return super.getCapability(cap, side)
	}

}
