package dev.aaronhowser.mods.excessive_utilities.menu.filter

import dev.aaronhowser.mods.aaron.menu.textures.ScreenBackground
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.item.filter.FilterFlag
import dev.aaronhowser.mods.excessive_utilities.menu.ExcessiveUtilitiesScreen
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.player.Inventory

class FilterScreen(
	menu: FilterMenu,
	playerInventory: Inventory,
	title: Component
) : ExcessiveUtilitiesScreen<FilterMenu>(menu, playerInventory, title) {

	override val background: ScreenBackground = if (menu.isFluidFilter) FLUID_BACKGROUND else ITEM_BACKGROUND

	override fun baseInit() {
		super.baseInit()

		val buttonWidth = 20
		val buttonSpacing = 10
		val count = menu.flags.size
		val totalWidth = count * buttonWidth + (count - 1) * buttonSpacing
		var buttonX = leftPos + (background.width - totalWidth) / 2
		val buttonY = topPos + 110

		for ((index, flag) in menu.flags.withIndex()) {
			addRenderableWidget(FlagButton(buttonX, buttonY, flag, { menu.isFlagOn(flag) }) {
				Minecraft.getInstance().gameMode?.handleInventoryButtonClick(menu.containerId, index)
			})
			buttonX += buttonWidth + buttonSpacing
		}
	}

	/** Shows the flag's on/off icon; the tooltip says what it does. */
	class FlagButton(
		x: Int,
		y: Int,
		private val flag: FilterFlag,
		private val isOn: () -> Boolean,
		onPress: () -> Unit
	) : Button(x, y, 20, 20, Component.empty(), { onPress() }, { it.get() }) {

		private var shownState: Boolean? = null

		override fun renderWidget(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
			val on = isOn()
			if (on != shownState) {
				shownState = on
				setTooltip(Tooltip.create(flag.getMessage(on)))
			}

			super.renderWidget(guiGraphics, mouseX, mouseY, partialTick)
			guiGraphics.blit(sprite(flag, on), x + 2, y + 2, 0f, 0f, 16, 16, 16, 16)
		}

		companion object {
			private fun sprite(flag: FilterFlag, on: Boolean): ResourceLocation {
				val name = when (flag) {
					FilterFlag.INVERTED -> "invert"
					FilterFlag.USE_TAGS -> "use_tags"
					FilterFlag.IGNORE_DAMAGE -> "ignore_damage"
					FilterFlag.IGNORE_ALL_COMPONENTS -> "ignore_all_components"
				}
				return ExcessiveUtilities.modResource("textures/gui/sprites/filter/${name}_${if (on) "on" else "off"}.png")
			}
		}
	}

	companion object {
		val ITEM_BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/item_filter.png"), 176, 241)
		val FLUID_BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/fluid_filter.png"), 176, 223)
	}

}
