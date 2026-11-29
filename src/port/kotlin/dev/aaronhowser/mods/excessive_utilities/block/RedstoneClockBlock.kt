package dev.aaronhowser.mods.excessive_utilities.block

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.RandomSource
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.BooleanProperty

class RedstoneClockBlock : Block(Properties.copy(Blocks.STONE)) {

	init {
		registerDefaultState(
			stateDefinition.any()
				.setValue(POWERED, false)
				.setValue(ENABLED, false)
		)
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(POWERED, ENABLED)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState? {
		return defaultBlockState()
			.setValue(POWERED, context.level.hasNeighborSignal(context.clickedPos))
	}

	override fun isSignalSource(state: BlockState): Boolean = true

	// 1.20.1 Forge takes a LevelReader here; the 1.21 SignalGetter does not exist yet.
	override fun shouldCheckWeakPower(state: BlockState, level: LevelReader, pos: BlockPos, side: Direction): Boolean = false

	override fun getSignal(state: BlockState, level: BlockGetter, pos: BlockPos, direction: Direction): Int {
		val isPowered = state.getValue(POWERED)
		if (!isPowered) return 0

		val enabled = state.getValue(ENABLED)
		return if (enabled) 15 else 0
	}

	override fun neighborChanged(state: BlockState, level: Level, pos: BlockPos, neighborBlock: Block, neighborPos: BlockPos, movedByPiston: Boolean) {
		val wasPowered = state.getValue(POWERED)
		val shouldBePowered = level.hasNeighborSignal(pos)

		if (wasPowered != shouldBePowered) {
			level.setBlockAndUpdate(pos, state.setValue(POWERED, shouldBePowered))
			level.scheduleTick(pos, this, 1)
		}
	}

	override fun onPlace(state: BlockState, level: Level, pos: BlockPos, oldState: BlockState, movedByPiston: Boolean) {
		if (level is ServerLevel && !state.isBlock(oldState.block)) {
			level.scheduleTick(pos, this, 1)
		}
	}

	override fun tick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
		val powered = state.getValue(POWERED)
		if (!powered) return

		val enabled = state.getValue(ENABLED)
		if (enabled) {
			level.setBlockAndUpdate(pos, state.setValue(ENABLED, false))
			level.scheduleTick(pos, this, 19)
		} else {
			level.setBlockAndUpdate(pos, state.setValue(ENABLED, true))
			level.scheduleTick(pos, this, 1)
		}
	}

	companion object {
		val POWERED: BooleanProperty = BlockStateProperties.POWERED
		val ENABLED: BooleanProperty = BlockStateProperties.ENABLED
	}

}
