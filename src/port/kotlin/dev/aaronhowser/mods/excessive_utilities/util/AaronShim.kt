package dev.aaronhowser.mods.excessive_utilities.util

import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent

/**
 * Stand-ins for Aaron 1.21 helpers that the 1.20.1 Aaron build does not have.
 * Import from here instead of `dev.aaronhowser.mods.aaron.misc.AaronExtensions`.
 */
object AaronShim {

	/** Translation key -> translatable component (1.21 Aaron: `String.toComponent(vararg args)`). */
	fun String.toComponent(vararg args: Any): MutableComponent = Component.translatable(this, *args)

}
