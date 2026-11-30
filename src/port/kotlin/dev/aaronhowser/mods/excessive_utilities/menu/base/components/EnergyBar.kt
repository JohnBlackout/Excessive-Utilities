package dev.aaronhowser.mods.excessive_utilities.menu.base.components

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.util.AaronShim.toComponent
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.network.chat.Component
import net.minecraft.util.Mth
import java.util.function.IntSupplier

class EnergyBar(
	x: Int,
	y: Int,
	val maxGetter: IntSupplier,
	val currentGetter: IntSupplier,
	val font: Font,
	val isSmall: Boolean = false
) : AbstractWidget(
	x, y,
	if (isSmall) WIDTH_SMALL else WIDTH_BIG,
	if (isSmall) HEIGHT_SMALL else HEIGHT_BIG,
	Component.empty()
) {

	override fun renderWidget(
		guiGraphics: GuiGraphics,
		mouseX: Int,
		mouseY: Int,
		partialTick: Float
	) {
		val max = maxGetter.asInt
		val percentFull = if (max <= 0) 0f else (currentGetter.asInt.toFloat() / max).coerceIn(0f, 1f)

		val totalHeight = this.height
		val currentHeight = Mth.ceil(totalHeight.toDouble() * percentFull)

		if (currentHeight > 0) {
			// 1.20.1 has no blitSprite: the sprite is a plain texture, drawn bottom-up.
			guiGraphics.blit(
				if (isSmall) TEXTURE_SMALL else TEXTURE,
				x,
				y + totalHeight - currentHeight,
				0f,
				(totalHeight - currentHeight).toFloat(),
				width,
				currentHeight,
				width,
				totalHeight
			)
		}

		if (isHovered) renderTooltip(guiGraphics, mouseX, mouseY)
	}

	private fun renderTooltip(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {
		val currentAmountString = String.format("%,d", currentGetter.asInt)
		val maxAmountString = String.format("%,d", maxGetter.asInt)

		val component = ModMenuLang.FE_WITH_CAPACITY.toComponent(currentAmountString, maxAmountString)

		guiGraphics.renderComponentTooltip(
			font,
			listOf(component),
			mouseX,
			mouseY
		)
	}

	override fun updateWidgetNarration(narrationElementOutput: NarrationElementOutput) {
		this.defaultButtonNarrationText(narrationElementOutput)
	}

	companion object {
		val TEXTURE = ExcessiveUtilities.modResource("textures/gui/sprites/energy.png")
		val TEXTURE_SMALL = ExcessiveUtilities.modResource("textures/gui/sprites/energy_small.png")

		const val WIDTH_BIG = 18
		const val HEIGHT_BIG = 57
		const val WIDTH_SMALL = 18
		const val HEIGHT_SMALL = 33
	}

}
