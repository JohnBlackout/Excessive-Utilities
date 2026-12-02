package dev.aaronhowser.mods.excessive_utilities.menu

import dev.aaronhowser.mods.aaron.menu.MenuWithInventory
import dev.aaronhowser.mods.aaron.menu.textures.ScreenBackground
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.entity.FlatTransferNodeEntity
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player

/** The filter slot of a Flat Transfer Node. */
class FlatTransferNodeMenu(
	containerId: Int,
	playerInventory: Inventory,
	private val filterContainer: Container,
	val node: FlatTransferNodeEntity?,
	val isItemNode: Boolean = node?.isItemNode ?: true
) : MenuWithInventory(ModMenuTypes.FLAT_TRANSFER_NODE.get(), containerId, playerInventory) {

	init {
		checkContainerSize(filterContainer, 1)
		addSlots(84)
	}

	override fun addContainerSlots() {
		addSlot(ContainerSlot(filterContainer, 0, 80, 34))
	}

	override fun stillValid(player: Player): Boolean {
		val node = node ?: return false
		return node.isAlive && player.distanceToSqr(node) < 64.0
	}

	companion object {
		fun fromNetwork(containerId: Int, playerInventory: Inventory, buf: FriendlyByteBuf): FlatTransferNodeMenu {
			val node = playerInventory.player.level().getEntity(buf.readInt()) as? FlatTransferNodeEntity
			// The client never transfers anything; an empty container mirrors the slot.
			return FlatTransferNodeMenu(containerId, playerInventory, SimpleContainer(1), node)
		}
	}

}

class FlatTransferNodeScreen(
	menu: FlatTransferNodeMenu,
	playerInventory: Inventory,
	title: Component
) : ExcessiveUtilitiesScreen<FlatTransferNodeMenu>(menu, playerInventory, title) {

	override val background: ScreenBackground = if (menu.isItemNode) ITEM_BACKGROUND else FLUID_BACKGROUND

	companion object {
		val FLUID_BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/fluid_flat_transfer_node.png"), 176, 166)
		val ITEM_BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/item_flat_transfer_node.png"), 176, 166)
	}

}
