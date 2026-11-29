package dev.aaronhowser.mods.excessive_utilities.util

import net.minecraft.core.BlockPos
import net.minecraft.core.Vec3i
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState

/** Small breadth-first search standing in for the 1.21 Aaron `BlockWalker.Builder`. */
object BlockSearch {

	/**
	 * Returns the start position and every connected position (through [offsets]) accepted by [filter],
	 * in breadth-first order, stopping after [maxTotalBlocks] results. The start position is not filtered.
	 */
	fun locate(
		level: Level,
		start: BlockPos,
		offsets: List<Vec3i>,
		maxTotalBlocks: Int,
		filter: (Level, BlockPos, BlockState) -> Boolean
	): List<BlockPos> {
		val visited = HashSet<Long>()
		val queue = ArrayDeque<BlockPos>()
		val found = ArrayList<BlockPos>()

		visited += start.asLong()
		queue.add(start)

		while (queue.isNotEmpty() && found.size < maxTotalBlocks) {
			val current = queue.removeFirst()
			found += current

			for (offset in offsets) {
				val next = current.offset(offset)
				if (!visited.add(next.asLong())) continue
				if (filter(level, next, level.getBlockState(next))) {
					queue.add(next)
				}
			}
		}

		return found
	}

}
