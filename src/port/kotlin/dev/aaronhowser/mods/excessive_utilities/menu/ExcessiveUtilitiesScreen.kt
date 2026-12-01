package dev.aaronhowser.mods.excessive_utilities.menu

import dev.aaronhowser.mods.aaron.menu.BaseScreen
import dev.aaronhowser.mods.excessive_utilities.menu.base.components.DeferredTooltip
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.AbstractContainerMenu

/**
 * 1.21 draws the title and inventory labels as 9-sliced sprite widgets (TexturedLabel), which 1.20.1 Aaron
 * does not have. Here the plain text labels of [BaseScreen] are used with the same offsets.
 */
abstract class ExcessiveUtilitiesScreen<M : AbstractContainerMenu>(
	menu: M,
	playerInventory: Inventory,
	title: Component
) : BaseScreen<M>(menu, playerInventory, title) {

	// The 1.21 offsets position the sprite labels, which sit over the panel border. Plain text uses the
	// vanilla positions from BaseScreen (title at 8,6; inventory at 8, imageHeight - 94), with the inventory
	// label raised 3px because these textures end the top panel higher than vanilla ones.
	override val titleLabelOffsetX: Int = 0
	override val titleLabelOffsetY: Int = 0

	override val inventoryLabelOffsetY: Int = -3
	override val inventoryLabelOffsetX: Int = 0

	override fun render(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
		super.render(guiGraphics, mouseX, mouseY, partialTick)

		// Widget tooltips are drawn last, after the slots (see DeferredTooltip).
		if (!menu.carried.isEmpty) return
		for (child in children()) {
			if (child is DeferredTooltip && child is AbstractWidget && child.isHovered()) {
				child.renderDeferredTooltip(guiGraphics, mouseX, mouseY)
			}
		}
	}

	companion object {
		const val LABEL_TEXT_COLOR: Int = 4210752
	}

}
