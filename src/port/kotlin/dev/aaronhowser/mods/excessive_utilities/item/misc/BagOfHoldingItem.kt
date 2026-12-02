package dev.aaronhowser.mods.excessive_utilities.item.misc

import dev.aaronhowser.mods.excessive_utilities.handler.bag_of_holding.BagOfHolding
import dev.aaronhowser.mods.excessive_utilities.handler.bag_of_holding.BagOfHoldingHandler
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Containers
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.SimpleMenuProvider
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ChestMenu
import net.minecraft.world.inventory.ClickType
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import java.util.UUID

/** A double chest in your pocket. The items are stored in the world, keyed by the bag's id (NBT: BagId). */
class BagOfHoldingItem(properties: Item.Properties = Item.Properties().stacksTo(1)) : Item(properties) {

	override fun use(level: Level, player: Player, usedHand: InteractionHand): InteractionResultHolder<ItemStack> {
		val stack = player.getItemInHand(usedHand)
		if (level is ServerLevel) {
			val tag = stack.orCreateTag
			if (!tag.hasUUID(ID_NBT)) tag.putUUID(ID_NBT, UUID.randomUUID())
			val bagId = tag.getUUID(ID_NBT)
			val bag = BagOfHoldingHandler.get(level).getOrCreateBag(bagId)

			player.openMenu(SimpleMenuProvider({ containerId, inventory, _ ->
				BagOfHoldingMenu(containerId, inventory, bag, bagId, usedHand)
			}, stack.hoverName))
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide)
	}

	override fun onDestroyed(itemEntity: ItemEntity) {
		val level = itemEntity.level() as? ServerLevel ?: return
		val tag = itemEntity.item.tag ?: return
		if (!tag.hasUUID(ID_NBT)) return
		for (stack in BagOfHoldingHandler.get(level).removeBag(tag.getUUID(ID_NBT))) {
			if (!stack.isEmpty) Containers.dropItemStack(level, itemEntity.x, itemEntity.y, itemEntity.z, stack)
		}
	}

	override fun appendHoverText(stack: ItemStack, level: Level?, tooltip: MutableList<Component>, flag: TooltipFlag) {
		if (!flag.isAdvanced) return
		val tag = stack.tag ?: return
		if (tag.hasUUID(ID_NBT)) tooltip += Component.literal(tag.getUUID(ID_NBT).toString())
	}

	companion object {
		const val ID_NBT = "BagId"
	}

	/** The vanilla 6-row chest menu (the client uses the vanilla screen), closed when the bag leaves the hand. */
	class BagOfHoldingMenu(
		containerId: Int,
		private val playerInventory: Inventory,
		private val bag: BagOfHolding,
		private val bagId: UUID,
		private val hand: InteractionHand
	) : ChestMenu(MenuType.GENERIC_9x6, containerId, playerInventory, bag.container, 6) {

		override fun stillValid(player: Player): Boolean {
			val held = player.getItemInHand(hand)
			val tag = held.tag
			return bag.isActive && held.item is BagOfHoldingItem && tag != null && tag.hasUUID(ID_NBT) && tag.getUUID(ID_NBT) == bagId
		}

		override fun clicked(slotId: Int, button: Int, clickType: ClickType, player: Player) {
			// The bag itself can't be moved while it is open
			val slot = slots.getOrNull(slotId)
			if (hand == InteractionHand.MAIN_HAND && slot != null && slot.container === playerInventory && slot.containerSlot == playerInventory.selected) return
			if (clickType == ClickType.SWAP && hand == InteractionHand.MAIN_HAND && button == playerInventory.selected) return
			super.clicked(slotId, button, clickType, player)
		}
	}

}
