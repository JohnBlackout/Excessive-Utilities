package dev.aaronhowser.mods.excessive_utilities.menu

import net.minecraft.world.Container
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack

/** Slot that asks its container whether an item may be placed (1.20.1's Slot#mayPlace always says yes). */
open class ContainerSlot(
	private val slotContainer: Container,
	private val slotIndex: Int,
	x: Int,
	y: Int
) : Slot(slotContainer, slotIndex, x, y) {

	override fun mayPlace(stack: ItemStack): Boolean = slotContainer.canPlaceItem(slotIndex, stack)

}
