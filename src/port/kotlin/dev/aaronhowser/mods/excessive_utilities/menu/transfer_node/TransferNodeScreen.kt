package dev.aaronhowser.mods.excessive_utilities.menu.transfer_node

import dev.aaronhowser.mods.aaron.menu.textures.ScreenBackground
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.FluidTransferNodeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.menu.ExcessiveUtilitiesScreen
import dev.aaronhowser.mods.excessive_utilities.menu.base.components.EnergyBar
import dev.aaronhowser.mods.excessive_utilities.menu.base.components.FluidBar
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory

class TransferNodeScreen(
	menu: TransferNodeMenu,
	playerInventory: Inventory,
	title: Component
) : ExcessiveUtilitiesScreen<TransferNodeMenu>(menu, playerInventory, title) {

	override val background: ScreenBackground = when (menu.kind) {
		TransferNodeMenu.Kind.ITEM -> ITEM_BACKGROUND
		TransferNodeMenu.Kind.FLUID -> FLUID_BACKGROUND
		TransferNodeMenu.Kind.ENERGY -> ENERGY_BACKGROUND
	}

	override fun baseInit() {
		super.baseInit()

		when (menu.kind) {
			TransferNodeMenu.Kind.ENERGY -> addRenderableWidget(
				EnergyBar(
					x = leftPos + 79,
					y = topPos + 24,
					maxGetter = { menu.getMaxEnergy() },
					currentGetter = { menu.getStoredEnergy() },
					font = font,
					isSmall = true
				)
			)

			TransferNodeMenu.Kind.FLUID -> addRenderableWidget(
				FluidBar(
					x = leftPos + 81,
					y = topPos + 26,
					capacityGetter = { FluidTransferNodeBlockEntity.TANK_SIZE },
					fluidGetter = { menu.getFluid() },
					font = font
				)
			)

			TransferNodeMenu.Kind.ITEM -> {}
		}
	}

	// Where the ping is (the original leaves this as a TODO), under the title.
	override fun renderLabels(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {
		super.renderLabels(guiGraphics, mouseX, mouseY)
		val ping = menu.getPingPos()
		guiGraphics.drawString(font, Component.literal("${ping.x}, ${ping.y}, ${ping.z}"), 8, 16, LABEL_TEXT_COLOR, false)
	}

	companion object {
		val ITEM_BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/item_transfer_node.png"), 176, 173)
		val FLUID_BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/fluid_transfer_node.png"), 176, 190)
		val ENERGY_BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/energy_transfer_node.png"), 176, 190)
	}

}
