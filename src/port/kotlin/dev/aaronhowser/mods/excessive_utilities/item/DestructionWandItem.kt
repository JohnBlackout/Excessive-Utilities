package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.excessive_utilities.util.BlockSearch
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.phys.BlockHitResult
import net.minecraftforge.common.ForgeMod
import net.minecraftforge.event.ForgeEventFactory
import net.minecraftforge.event.level.BlockEvent

/** [volume] replaces the 1.21 AMOUNT_BLOCKS data component. */
class DestructionWandItem(val volume: Int, properties: Properties) : Item(properties) {

	companion object {
		fun properties(): Properties = Properties().stacksTo(1)

		private var isWandActive = false

		fun handleBreakBlockEvent(event: BlockEvent.BreakEvent) {
			if (isWandActive) return

			val player = event.player
			if (player.level().isClientSide) return

			val brokenState = event.state
			val usedStack = player.mainHandItem

			if (!player.abilities.instabuild &&
				brokenState.requiresCorrectToolForDrops()
				&& !usedStack.isCorrectToolForDrops(brokenState)
			) return

			var wandStack = ItemStack.EMPTY
			if (usedStack.item is DestructionWandItem) {
				wandStack = usedStack
			} else if (player.offhandItem.item is DestructionWandItem) {
				wandStack = player.offhandItem
			}

			if (wandStack.isEmpty) return

			val amount = (wandStack.item as DestructionWandItem).volume

			val hitResult = player.pick(player.getAttributeValue(ForgeMod.BLOCK_REACH.get()), 1f, false)
			if (hitResult !is BlockHitResult) return

			val level = player.level()
			val blockPos = event.pos
			val face = if (player.isSecondaryUseActive) null else hitResult.direction

			val positions = getPositions(level, blockPos, brokenState.block, face, amount)
			if (positions.isEmpty()) return

			breakBlocks(usedStack, positions, level, player)
		}

		/**
		 * @see net.minecraft.server.level.ServerPlayerGameMode.destroyBlock
		 */
		private fun breakBlocks(usedStack: ItemStack, positions: List<BlockPos>, level: Level, player: Player) {
			isWandActive = true
			try {
				val stackBeforeBreaking = usedStack.copy()

				for (pos in positions) {
					if (!level.mayInteract(player, pos)) continue

					val blockEntityThere = level.getBlockEntity(pos)
					if (blockEntityThere != null) continue

					val stateThere = level.getBlockState(pos)

					val soundType = stateThere.getSoundType(level, pos, player)
					fun playSound() {
						level.playSound(
							null,
							pos,
							soundType.breakSound,
							SoundSource.BLOCKS,
							(soundType.volume + 1f) / 2f,
							soundType.pitch * 0.8f
						)
					}

					if (player.isCreative) {
						val shouldRemove = stateThere.onDestroyedByPlayer(level, pos, player, false, level.getFluidState(pos))
						if (shouldRemove) {
							stateThere.block.destroy(level, pos, stateThere)
							playSound()
						}

						continue
					}

					usedStack.mineBlock(level, stateThere, pos, player)

					val canHarvest = stateThere.canHarvestBlock(level, pos, player)
					val shouldRemove = stateThere.onDestroyedByPlayer(level, pos, player, canHarvest, level.getFluidState(pos))
					if (shouldRemove) {
						stateThere.block.destroy(level, pos, stateThere)
						playSound()
					}

					if (canHarvest && shouldRemove) {
						stateThere.block.playerDestroy(level, player, pos, stateThere, null, usedStack)
					}

					if (usedStack.isEmpty && !stackBeforeBreaking.isEmpty) {
						ForgeEventFactory.onPlayerDestroyItem(player, stackBeforeBreaking, InteractionHand.MAIN_HAND)
					}
				}
			} finally {
				isWandActive = false
			}
		}

		fun getPositions(
			level: Level,
			startPos: BlockPos,
			originalBlock: Block,
			face: Direction?,
			maxCount: Int
		): List<BlockPos> {
			val searchOffsets =
				if (face == null) {
					// 3x3x3 minus the centre (the original WalkType.ALL_SURROUNDING)
					buildList {
						for (x in -1..1) for (y in -1..1) for (z in -1..1) {
							if (x != 0 || y != 0 || z != 0) add(BlockPos(x, y, z))
						}
					}
				} else {
					when (face.axis) {
						Direction.Axis.Y -> listOf(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)
						Direction.Axis.X -> listOf(Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH)
						else -> listOf(Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST)
					}.map(Direction::getNormal)
				}

			return BlockSearch
				.locate(level, startPos, searchOffsets, maxCount * 2) { _, _, state -> state.block == originalBlock }
				.sortedBy { it.distSqr(startPos) }
				.take(maxCount)
		}
	}

}
