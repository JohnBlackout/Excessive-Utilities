package dev.aaronhowser.mods.excessive_utilities.util

import net.minecraft.world.entity.item.ItemEntity
import net.minecraftforge.event.entity.EntityJoinLevelEvent

/**
 * Stand-in for Aaron 1.21's ItemCatcher: collects the item entities spawned while [catchDuring] runs (like the
 * drops of a block broken by a fake player) instead of letting them into the world.
 */
object ItemCatcher {

	private val catching = ArrayDeque<MutableList<ItemEntity>>()

	fun catchDuring(action: () -> Unit): List<ItemEntity> {
		val caught = mutableListOf<ItemEntity>()
		catching.addLast(caught)
		try {
			action()
		} finally {
			catching.removeLast()
		}
		return caught
	}

	/** Registered on the Forge bus with the highest priority (see CommonEvents). */
	fun onEntityJoin(event: EntityJoinLevelEvent) {
		if (event.level.isClientSide) return
		val list = catching.lastOrNull() ?: return
		val itemEntity = event.entity as? ItemEntity ?: return

		list.add(itemEntity)
		event.isCanceled = true
	}

}
