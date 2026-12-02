package dev.aaronhowser.mods.excessive_utilities.menu.base

import dev.aaronhowser.mods.aaron.menu.MenuWithInventory
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ClickType
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack

/**
 * A menu opened by right-clicking a held item (filters, ender frequency): the held item's slot cannot be touched
 * and the menu closes if the item leaves the hand. (Same as Aaron's HeldItemMenu, kept here so the port does not
 * depend on the library version.)
 */
abstract class HeldItemMenu(
	menuType: MenuType<*>,
	containerId: Int,
	playerInventory: Inventory,
	val hand: InteractionHand
) : MenuWithInventory(menuType, containerId, playerInventory) {

	private val lockedInventorySlot = when (hand) {
		InteractionHand.MAIN_HAND -> playerInventory.selected
		InteractionHand.OFF_HAND -> Inventory.SLOT_OFFHAND
	}

	private var lockedMenuSlot = -1

	override fun addPlayerSlot(inventorySlot: Int, x: Int, y: Int) {
		val slot = if (inventorySlot == lockedInventorySlot) {
			object : Slot(playerInventory, inventorySlot, x, y) {
				override fun mayPickup(player: Player): Boolean = false
				override fun mayPlace(stack: ItemStack): Boolean = false
			}
		} else {
			Slot(playerInventory, inventorySlot, x, y)
		}

		addSlot(slot)
		if (inventorySlot == lockedInventorySlot) lockedMenuSlot = slots.lastIndex
	}

	override fun clicked(slotId: Int, button: Int, clickType: ClickType, player: Player) {
		if (slotId == lockedMenuSlot) return
		if (clickType == ClickType.SWAP && button == lockedInventorySlot) return
		super.clicked(slotId, button, clickType, player)
	}

	override fun quickMoveStack(player: Player, clickedSlotIndex: Int): ItemStack {
		if (clickedSlotIndex == lockedMenuSlot) return ItemStack.EMPTY
		return super.quickMoveStack(player, clickedSlotIndex)
	}

	override fun stillValid(player: Player): Boolean = isValidHeldItem(player.getItemInHand(hand))

	protected fun getHeldStack(): ItemStack = playerInventory.player.getItemInHand(hand)

	protected abstract fun isValidHeldItem(heldItem: ItemStack): Boolean

}
