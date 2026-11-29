package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.excessive_utilities.item.tier.OpiniumTier
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.AxeItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState

class FireAxeItem(properties: Properties) : AxeItem(OpiniumTier, 6f, -3.5f, properties) {

	override fun canBeDepleted(): Boolean = false

	override fun mineBlock(
		stack: ItemStack,
		level: Level,
		state: BlockState,
		pos: BlockPos,
		miningEntity: LivingEntity
	): Boolean {
		if (level is ServerLevel && state.`is`(ModBlockTags.FIRE_AXE_MINEABLE)) {
			// Own flood fill (same limits as the original BlockWalker: 10000 blocks, distance 100, 6 neighbours)
			val visited = HashSet<Long>()
			val queue = ArrayDeque<Pair<BlockPos, Int>>()
			val found = ArrayList<BlockPos>()

			visited += pos.asLong()
			queue.add(pos to 0)

			while (queue.isNotEmpty() && found.size < MAX_BLOCKS) {
				val (current, distance) = queue.removeFirst()
				if (current != pos) found += current
				if (distance >= MAX_DISTANCE) continue

				for (direction in Direction.entries) {
					val next = current.relative(direction)
					if (!visited.add(next.asLong())) continue
					if (level.getBlockState(next).`is`(ModBlockTags.FIRE_AXE_MINEABLE)) {
						queue.add(next to distance + 1)
					}
				}
			}

			for (log in found) {
				level.destroyBlock(log, true, miningEntity)
			}
		}

		return true
	}

	companion object {
		private const val MAX_BLOCKS = 10000
		private const val MAX_DISTANCE = 100

		fun properties(): Properties = Properties().stacksTo(1)
	}

}
