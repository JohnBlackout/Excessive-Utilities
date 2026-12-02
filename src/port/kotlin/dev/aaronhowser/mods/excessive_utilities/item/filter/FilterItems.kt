package dev.aaronhowser.mods.excessive_utilities.item.filter

import dev.aaronhowser.mods.excessive_utilities.menu.filter.FilterMenu
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.SimpleMenuProvider
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import net.minecraftforge.network.NetworkHooks

/** Item Filter / Fluid Filter: right-click to set it up; goes in a node's filter slot. */
class FilterItem(
	val isFluidFilter: Boolean,
	properties: Properties
) : Item(properties) {

	override fun use(level: Level, player: Player, usedHand: InteractionHand): InteractionResultHolder<ItemStack> {
		val usedStack = player.getItemInHand(usedHand)

		if (player is ServerPlayer) {
			val provider = SimpleMenuProvider(
				{ containerId, playerInventory, _ -> FilterMenu(containerId, playerInventory, usedHand, isFluidFilter) },
				usedStack.hoverName
			)
			NetworkHooks.openScreen(player, provider) { buf ->
				buf.writeEnum(usedHand)
				buf.writeBoolean(isFluidFilter)
			}
		}

		return InteractionResultHolder.sidedSuccess(usedStack, level.isClientSide)
	}

	override fun appendHoverText(stack: ItemStack, level: Level?, tooltip: MutableList<Component>, flag: TooltipFlag) {
		FilterData.appendTooltip(stack, tooltip) { if (isFluidFilter) FilterData.fluidName(it) else it.hoverName }
	}

}
