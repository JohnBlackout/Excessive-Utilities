package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.excessive_utilities.util.BlockSearch
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult

/** [volume] replaces the 1.21 AMOUNT_BLOCKS data component. */
class BuildersWandItem(private val volume: Int, properties: Properties) : Item(properties) {

	override fun useOn(context: UseOnContext): InteractionResult {
		val level = context.level
		if (level !is ServerLevel) return InteractionResult.SUCCESS

		val player = context.player ?: return InteractionResult.SUCCESS
		val clickedPos = context.clickedPos
		val clickedState = level.getBlockState(clickedPos)
		val clickedFace = context.clickedFace

		val positions = getPositions(level, clickedPos, clickedState, clickedFace, volume)
		if (positions.isEmpty()) return InteractionResult.FAIL

		val block = clickedState.block
		var success = false

		for (pos in positions) {
			if (!level.mayInteract(player, pos)) continue

			var stack = ItemStack.EMPTY

			if (player.abilities.instabuild) {
				stack = ItemStack(block)
			} else {
				for (slot in 0 until player.inventory.containerSize) {
					val stackThere = player.inventory.getItem(slot)
					val itemThere = stackThere.item

					if (itemThere is BlockItem && itemThere.block == block) {
						stack = stackThere
						break
					}
				}
			}

			if (stack.isEmpty) continue

			val placeContext = BlockPlaceContext(
				level,
				player,
				context.hand,
				stack,
				BlockHitResult(pos.center, clickedFace.opposite, pos, false)
			)

			val stateToPlace = block.getStateForPlacement(placeContext) ?: continue
			level.setBlockAndUpdate(pos, stateToPlace)
			stateToPlace.block.setPlacedBy(level, pos, stateToPlace, player, stack)

			val soundType = stateToPlace.getSoundType(level, pos, player)
			level.playSound(
				null,
				pos,
				soundType.placeSound,
				SoundSource.BLOCKS,
				(soundType.volume + 1f) / 2f,
				soundType.pitch * 0.8f
			)

			if (!player.abilities.instabuild) stack.shrink(1)
			success = true
		}

		return if (success) InteractionResult.SUCCESS else InteractionResult.FAIL
	}

	companion object {
		fun properties(): Properties = Properties().stacksTo(1)

		fun getPositions(
			level: Level,
			clickedBlockPos: BlockPos,
			clickedBlockState: BlockState,
			clickedFace: Direction,
			maxCount: Int
		): List<BlockPos> {
			val searchDirections =
				when (clickedFace.axis) {
					Direction.Axis.Y -> listOf(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)
					Direction.Axis.X -> listOf(Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH)
					else -> listOf(Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST)
				}

			return BlockSearch
				.locate(level, clickedBlockPos, searchDirections.map(Direction::getNormal), maxCount * 2) { l, pos, state ->
					state.block == clickedBlockState.block && l.getBlockState(pos.relative(clickedFace)).canBeReplaced()
				}
				.sortedBy { it.distSqr(clickedBlockPos) }
				.take(maxCount)
				.map { it.relative(clickedFace) }
		}
	}

}
