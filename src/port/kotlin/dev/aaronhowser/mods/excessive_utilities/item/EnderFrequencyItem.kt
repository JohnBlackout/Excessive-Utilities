package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.handler.ender_frequency.EnderFrequency
import dev.aaronhowser.mods.excessive_utilities.menu.ender_frequency.EnderFrequencyMenu
import net.minecraft.ChatFormatting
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

/**
 * Ender Transmitter (in a Transfer Node) / Ender Receiver (in a Retrieval Node): nodes with the same frequency
 * send to each other without pipes, across any distance and dimension. Right-click to name the frequency.
 */
class EnderFrequencyItem(
	val role: Role,
	properties: Properties
) : Item(properties) {

	override fun use(level: Level, player: Player, usedHand: InteractionHand): InteractionResultHolder<ItemStack> {
		val stack = player.getItemInHand(usedHand)

		if (player is ServerPlayer) {
			val provider = SimpleMenuProvider(
				{ containerId, inventory, _ -> EnderFrequencyMenu(containerId, inventory, usedHand) },
				stack.hoverName
			)
			NetworkHooks.openScreen(player, provider) { it.writeEnum(usedHand) }
		}

		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide)
	}

	override fun appendHoverText(stack: ItemStack, level: Level?, tooltip: MutableList<Component>, flag: TooltipFlag) {
		val frequency = EnderFrequency.get(stack) ?: return
		tooltip.add(Component.literal(frequency.name).withStyle(ChatFormatting.LIGHT_PURPLE))
		val key = if (frequency.isPrivate) ModMenuLang.ENDER_FREQUENCY_PRIVATE_TOOLTIP else ModMenuLang.ENDER_FREQUENCY_PUBLIC_TOOLTIP
		tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY))
	}

	enum class Role { TRANSMITTER, RECEIVER }

}
