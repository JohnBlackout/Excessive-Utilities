package dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node

import dev.aaronhowser.mods.excessive_utilities.util.Directions
import dev.aaronhowser.mods.excessive_utilities.block.transfer.TransferNodeBlock
import dev.aaronhowser.mods.excessive_utilities.block.transfer.TransferPipeBlock
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.Level

/** The point that walks along the pipes looking for somewhere to put (or take) things. */
sealed class TransferNodePing(
	protected val homePos: BlockPos,
	protected val homePlacedOnDirection: Direction
) {

	abstract val searchMode: SearchMode

	var currentPingPos: BlockPos = homePos
		protected set

	protected var cameFromDirection: Direction = homePlacedOnDirection

	open fun reset() {
		currentPingPos = homePos
		cameFromDirection = homePlacedOnDirection
	}

	abstract fun march(level: Level)

	protected fun getMarchableDirections(level: Level): List<Direction> =
		getNextDirections(level).filter { canMarchTo(level, currentPingPos.relative(it)) }

	protected fun move(direction: Direction) {
		currentPingPos = currentPingPos.relative(direction)
		cameFromDirection = direction.opposite
	}

	protected fun move(pos: BlockPos, cameFrom: Direction) {
		currentPingPos = pos
		cameFromDirection = cameFrom
	}

	private fun canMarchTo(level: Level, pos: BlockPos): Boolean {
		if (!level.isLoaded(pos)) return false
		val block = level.getBlockState(pos).block
		return block is TransferPipeBlock || block is TransferNodeBlock
	}

	/** The directions the pipe at the ping lets it search (and march) in. */
	fun getNextDirections(level: Level): List<Direction> {
		if (!level.isLoaded(currentPingPos)) {
			reset()
			return emptyList()
		}

		val state = level.getBlockState(currentPingPos)
		val directions = Direction.values().toMutableList()
		directions.remove(cameFromDirection)

		when (state.block) {
			is TransferPipeBlock -> directions.removeIf { !state.getValue(TransferPipeBlock.CONNECTIONS[it.ordinal]).allowsTravel }
			is TransferNodeBlock -> directions.remove(state.getValue(TransferNodeBlock.PLACED_ON))
			else -> {
				reset()
				return emptyList()
			}
		}

		return directions
	}

	enum class SearchMode {
		RANDOM, DEPTH_FIRST, BREADTH_FIRST;

		fun create(homePos: BlockPos, homePlacedOnDirection: Direction): TransferNodePing = when (this) {
			RANDOM -> Random(homePos, homePlacedOnDirection)
			DEPTH_FIRST -> DepthFirst(homePos, homePlacedOnDirection)
			BREADTH_FIRST -> BreadthFirst(homePos, homePlacedOnDirection)
		}
	}

	class Random(homePos: BlockPos, homePlacedOnDirection: Direction) : TransferNodePing(homePos, homePlacedOnDirection) {
		override val searchMode = SearchMode.RANDOM

		override fun march(level: Level) {
			val nextDirections = getMarchableDirections(level)
			if (nextDirections.isEmpty()) {
				reset()
				return
			}
			move(nextDirections[level.random.nextInt(nextDirections.size)])
		}
	}

	class DepthFirst(homePos: BlockPos, homePlacedOnDirection: Direction) : TransferNodePing(homePos, homePlacedOnDirection) {
		override val searchMode = SearchMode.DEPTH_FIRST

		private val path = mutableListOf(homePos)
		private val visitedPositions = mutableSetOf(homePos)

		override fun reset() {
			super.reset()
			path.clear()
			path.add(homePos)
			visitedPositions.clear()
			visitedPositions.add(homePos)
		}

		override fun march(level: Level) {
			val nextDirections = getMarchableDirections(level).filter { currentPingPos.relative(it) !in visitedPositions }
			if (nextDirections.isNotEmpty()) {
				move(nextDirections[level.random.nextInt(nextDirections.size)])
				path.add(currentPingPos)
				visitedPositions.add(currentPingPos)
				return
			}

			while (path.size > 1) {
				val previousPos = path.removeAt(path.lastIndex)
				val nextPos = path.last()
				val cameFrom = Directions.fromDelta(
					previousPos.x - nextPos.x,
					previousPos.y - nextPos.y,
					previousPos.z - nextPos.z
				) ?: homePlacedOnDirection

				move(nextPos, cameFrom)

				val hasUnvisited = getMarchableDirections(level).any { currentPingPos.relative(it) !in visitedPositions }
				if (hasUnvisited) return
			}

			reset()
		}
	}

	class BreadthFirst(homePos: BlockPos, homePlacedOnDirection: Direction) : TransferNodePing(homePos, homePlacedOnDirection) {
		override val searchMode = SearchMode.BREADTH_FIRST

		private val positionsToVisit = ArrayDeque<Pair<BlockPos, Direction>>()
		private val visitedPositions = mutableSetOf(homePos)

		override fun reset() {
			super.reset()
			positionsToVisit.clear()
			visitedPositions.clear()
			visitedPositions.add(homePos)
		}

		override fun march(level: Level) {
			val directions = getMarchableDirections(level).shuffled()
			for (direction in directions) {
				val nextPos = currentPingPos.relative(direction)
				if (!visitedPositions.add(nextPos)) continue
				positionsToVisit.addLast(nextPos to direction.opposite)
			}

			val next = positionsToVisit.removeFirstOrNull()
			if (next == null) {
				reset()
				return
			}
			move(next.first, next.second)
		}
	}

}
