package dev.aaronhowser.mods.excessive_utilities.client

import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.client.renderer.ItemBlockRenderTypes
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.item.ItemProperties
import net.minecraft.resources.ResourceLocation
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent
import net.minecraft.world.item.DyeColor
import net.minecraftforge.client.event.RegisterColorHandlersEvent
import net.minecraftforge.eventbus.api.IEventBus

// Client-only. Registered from the entry point through runWhenOn(Dist.CLIENT).
object ClientEvents {

	fun register(modBus: IEventBus) {
		modBus.addListener { event: RegisterColorHandlersEvent.Block -> registerBlockColors(event) }
		modBus.addListener { event: RegisterColorHandlersEvent.Item -> registerItemColors(event) }
		modBus.addListener { event: FMLClientSetupEvent -> event.enqueueWork { clientSetup() } }
	}

	private fun clientSetup() {
		// Glass: transparent texture pixels need the translucent layer (set explicitly, not only via the model's render_type)
		for (glass in listOf(
			ModBlocks.ETHEREAL_GLASS,
			ModBlocks.INVERTED_ETHEREAL_GLASS,
			ModBlocks.INEFFABLE_GLASS,
			ModBlocks.INVERTED_INEFFABLE_GLASS,
			ModBlocks.DARK_INEFFABLE_GLASS
		)) {
			ItemBlockRenderTypes.setRenderLayer(glass.get(), RenderType.translucent())
		}

		// In 1.20.1 only the vanilla bow comes with the "pull"/"pulling" model predicates
		val bow = ModItems.COMPOUND_BOW.get()
		ItemProperties.register(bow, ResourceLocation("pull")) { stack, _, entity, _ ->
			if (entity == null || entity.useItem != stack) 0f
			else (stack.useDuration - entity.useItemRemainingTicks) / 20f
		}
		ItemProperties.register(bow, ResourceLocation("pulling")) { stack, _, entity, _ ->
			if (entity != null && entity.isUsingItem && entity.useItem == stack) 1f else 0f
		}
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
