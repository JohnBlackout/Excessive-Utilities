package dev.aaronhowser.mods.excessive_utilities.menu.ender_frequency

import dev.aaronhowser.mods.excessive_utilities.handler.ender_frequency.EnderFrequency
import dev.aaronhowser.mods.excessive_utilities.item.EnderFrequencyItem
import dev.aaronhowser.mods.excessive_utilities.menu.base.HeldItemMenu
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.item.ItemStack

/** Only a name box and a public/private button; no slots. */
class EnderFrequencyMenu(
	containerId: Int,
	playerInventory: Inventory,
	hand: InteractionHand
) : HeldItemMenu(ModMenuTypes.ENDER_FREQUENCY.get(), containerId, playerInventory, hand) {

	private val initialFrequency = EnderFrequency.get(playerInventory.player.getItemInHand(hand))

	val initialName: String = initialFrequency?.name ?: ""
	val initiallyPrivate: Boolean = initialFrequency?.isPrivate ?: false

	override fun isValidHeldItem(heldItem: ItemStack): Boolean = heldItem.item is EnderFrequencyItem

	companion object {
		fun fromNetwork(containerId: Int, playerInventory: Inventory, buf: FriendlyByteBuf): EnderFrequencyMenu =
			EnderFrequencyMenu(containerId, playerInventory, buf.readEnum(InteractionHand::class.java))
	}

}
