package dev.aaronhowser.mods.excessive_utilities.menu.base.components

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth

/** The arrow between input and output, filled left to right with the crafting progress. */
class ProgressArrow(
	x: Int,
	y: Int,
	val font: Font,
	val texture: ResourceLocation = TEXTURE,
	val percentDoneFunction: () -> Float,
	val shouldRenderProgress: () -> Boolean
) : AbstractWidget(x, y, WIDTH, HEIGHT, Component.empty()), DeferredTooltip {

	override fun renderWidget(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
		if (!shouldRenderProgress()) return

		val percent = percentDoneFunction().let { if (it.isNaN()) 0f else it.coerceIn(0f, 1f) }
		val filledWidth = Mth.ceil(width * percent)
		if (filledWidth <= 0) return

		// 1.20.1 has no blitSprite: the sprite is drawn as a plain 22x16 texture, cut at the progress.
		guiGraphics.blit(texture, x, y, 0f, 0f, filledWidth, height, WIDTH, HEIGHT)
	}

	override fun renderDeferredTooltip(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {
		val percent = percentDoneFunction()
		if (percent.isNaN() || percent <= 0f) return

		val percentString = (percent * 100).toInt().toString() + "%"
		guiGraphics.renderComponentTooltip(font, listOf(Component.literal(percentString)), mouseX, mouseY)
	}

	override fun updateWidgetNarration(narrationElementOutput: NarrationElementOutput) {
		this.defaultButtonNarrationText(narrationElementOutput)
	}

	companion object {
		val TEXTURE: ResourceLocation = ExcessiveUtilities.modResource("textures/gui/sprites/arrow_right.png")
		val ENCHANTER_TEXTURE: ResourceLocation = ExcessiveUtilities.modResource("textures/gui/sprites/enchanter_arrow_right.png")
		val RESONATOR_TEXTURE: ResourceLocation = ExcessiveUtilities.modResource("textures/gui/sprites/resonator_arrow_right.png")
		const val WIDTH = 22
		const val HEIGHT = 16
	}

}
