package dev.aaronhowser.mods.excessive_utilities.menu

import dev.aaronhowser.mods.aaron.menu.BaseScreen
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

	override val titleLabelOffsetX: Int = 4
	override val titleLabelOffsetY: Int = 4

	override val inventoryLabelOffsetY: Int = -5
	override val inventoryLabelOffsetX: Int = -4

	companion object {
		const val LABEL_TEXT_COLOR: Int = 4210752
	}

}
