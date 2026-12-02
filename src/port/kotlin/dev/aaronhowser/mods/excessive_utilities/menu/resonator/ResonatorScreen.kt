package dev.aaronhowser.mods.excessive_utilities.menu.resonator

import dev.aaronhowser.mods.aaron.menu.textures.ScreenBackground
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.menu.ExcessiveUtilitiesScreen
import dev.aaronhowser.mods.excessive_utilities.menu.base.components.ProgressArrow
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.ClientGridPower
import dev.aaronhowser.mods.excessive_utilities.util.AaronShim.toComponent
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory

class ResonatorScreen(
	menu: ResonatorMenu,
	playerInventory: Inventory,
	title: Component
) : ExcessiveUtilitiesScreen<ResonatorMenu>(menu, playerInventory, title) {

	override val background: ScreenBackground = BACKGROUND

	override fun baseInit() {
		super.baseInit()

		addRenderableWidget(
			ProgressArrow(
				x = leftPos + 73,
				y = topPos + 37,
				font = font,
				texture = ProgressArrow.RESONATOR_TEXTURE,
				percentDoneFunction = { menu.getProgress().toFloat() / menu.getMaxProgress() },
				shouldRenderProgress = { menu.getProgress() > 0 }
			)
		)
	}

	// The GP cost of the current recipe, under the title.
	override fun renderLabels(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {
		super.renderLabels(guiGraphics, mouseX, mouseY)
		val gpUsage = ClientGridPower.format(menu.getGpUsage())
		guiGraphics.drawString(font, ModMenuLang.GP.toComponent(gpUsage), 71, 20, LABEL_TEXT_COLOR, false)
	}

	companion object {
		val BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/resonator.png"), 176, 172)
	}

}
