package dev.aaronhowser.mods.excessive_utilities.util

import net.minecraft.core.Direction

object Directions {
	/** The direction with exactly this unit offset, or null (1.21's Direction.fromDelta). */
	fun fromDelta(x: Int, y: Int, z: Int): Direction? =
		Direction.values().firstOrNull { it.stepX == x && it.stepY == y && it.stepZ == z }
}
