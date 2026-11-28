package dev.aaronhowser.mods.excessive_utilities.client

import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.world.item.DyeColor
import net.minecraftforge.client.event.RegisterColorHandlersEvent
import net.minecraftforge.eventbus.api.IEventBus

// Client-only. Registered from the entry point through runWhenOn(Dist.CLIENT).
object ClientEvents {

	fun register(modBus: IEventBus) {
		modBus.addListener { event: RegisterColorHandlersEvent.Block -> registerBlockColors(event) }
		modBus.addListener { event: RegisterColorHandlersEvent.Item -> registerItemColors(event) }
	}

	// 1.21 DyeColor.textureDiffuseColor was an ARGB int; in 1.20.1 it is a float[3] of the same values.
	private fun diffuseRgb(color: DyeColor): Int {
		val rgb = color.textureDiffuseColors
		val r = (rgb[0] * 255f).toInt()
		val g = (rgb[1] * 255f).toInt()
		val b = (rgb[2] * 255f).toInt()
		return (r shl 16) or (g shl 8) or b
	}

	private fun registerBlockColors(event: RegisterColorHandlersEvent.Block) {
		for (color in DyeColor.entries) {
			val rgb = diffuseRgb(color)
			event.register({ _, _, _, _ -> rgb }, ModBlocks.LAPIS_CAELESTI.getValue(color).get())
		}
	}

	private fun registerItemColors(event: RegisterColorHandlersEvent.Item) {
		for (color in DyeColor.entries) {
			val rgb = diffuseRgb(color)
			event.register({ _, _ -> rgb }, ModBlocks.LAPIS_CAELESTI.getValue(color).get())
		}
	}

}
