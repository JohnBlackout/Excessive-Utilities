package dev.aaronhowser.mods.excessive_utilities.menu.filter

import dev.aaronhowser.mods.excessive_utilities.item.filter.FilterData
import dev.aaronhowser.mods.excessive_utilities.item.filter.FilterFlag
import dev.aaronhowser.mods.excessive_utilities.item.filter.FilterItem
import dev.aaronhowser.mods.excessive_utilities.menu.base.HeldItemMenu
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraftforge.fluids.FluidUtil
import net.minecraftforge.items.ItemStackHandler
import net.minecraftforge.items.SlotItemHandler

/** The 4x4 grid of an Item or Fluid Filter and its flag buttons (vanilla menu button ids = index in [flags]). */
class FilterMenu(
	containerId: Int,
	playerInventory: Inventory,
	hand: InteractionHand,
	val isFluidFilter: Boolean
) : HeldItemMenu(
	if (isFluidFilter) ModMenuTypes.FLUID_FILTER.get() else ModMenuTypes.ITEM_FILTER.get(),
	containerId,
	playerInventory,
	hand
) {

	val flags: List<FilterFlag> =
		if (isFluidFilter) listOf(FilterFlag.INVERTED, FilterFlag.USE_TAGS, FilterFlag.IGNORE_ALL_COMPONENTS)
		else listOf(FilterFlag.INVERTED, FilterFlag.USE_TAGS, FilterFlag.IGNORE_DAMAGE, FilterFlag.IGNORE_ALL_COMPONENTS)

	private val filterItems =
		object : ItemStackHandler(FilterData.CONTAINER_SIZE) {
			override fun onContentsChanged(slot: Int) {
				val filterStack = getHeldStack()
				if (isValidHeldItem(filterStack)) FilterData.setItem(filterStack, slot, getStackInSlot(slot))
			}
		}

	init {
		val stored = FilterData.getItems(getHeldStack())
		for ((i, stack) in stored.withIndex()) filterItems.setStackInSlot(i, stack)

		addSlots(if (isFluidFilter) 141 else 159)
	}

	fun isFlagOn(flag: FilterFlag): Boolean = flag in FilterData.getFlags(getHeldStack())

	override fun addContainerSlots() {
		for (i in 0 until FilterData.CONTAINER_SIZE) {
			val x = 53 + (i % 4) * 18
			val y = 29 + (i / 4) * 18

			addSlot(object : SlotItemHandler(filterItems, i, x, y) {
				override fun mayPlace(stack: ItemStack): Boolean =
					!isFluidFilter || FluidUtil.getFluidContained(stack).isPresent

				override fun getMaxStackSize(): Int = 1
				override fun getMaxStackSize(stack: ItemStack): Int = 1
			})
		}
	}

	override fun clickMenuButton(player: Player, id: Int): Boolean {
		val flag = flags.getOrNull(id) ?: return false
		val filterStack = getHeldStack()
		if (!isValidHeldItem(filterStack)) return false
		FilterData.toggleFlag(filterStack, flag)
		return true
	}

	override fun isValidHeldItem(heldItem: ItemStack): Boolean {
		val item = heldItem.item
		return item is FilterItem && item.isFluidFilter == isFluidFilter
	}

	companion object {
		fun fromNetwork(containerId: Int, playerInventory: Inventory, buf: FriendlyByteBuf): FilterMenu {
			val hand = buf.readEnum(InteractionHand::class.java)
			val isFluid = buf.readBoolean()
			return FilterMenu(containerId, playerInventory, hand, isFluid)
		}
	}

}
