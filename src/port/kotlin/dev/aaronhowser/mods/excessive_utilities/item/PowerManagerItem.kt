package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.GridPowerHandler
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level

/** Right-click: lists the player's Grid Power producers and consumers in chat. */
class PowerManagerItem(properties: Properties) : Item(properties) {

	override fun use(level: Level, player: Player, usedHand: InteractionHand): InteractionResultHolder<ItemStack> {
		val stack = player.getItemInHand(usedHand)

		if (level is ServerLevel) {
			val handler = GridPowerHandler.get(level)

			val producers = handler.getProducers(player.uuid)
			if (producers.isNotEmpty()) {
				player.sendSystemMessage(Component.literal("Producers:"))
				for (producer in producers) {
					player.sendSystemMessage(
						Component.literal("- ").append(producer.getDisplayName()).append(": ").append(producer.getDisplayText())
					)
				}
			}

			val consumers = handler.getConsumers(player.uuid)
			if (consumers.isNotEmpty()) {
				player.sendSystemMessage(Component.literal("Consumers:"))
				for (consumer in consumers) {
					player.sendSystemMessage(
						Component.literal("- ").append(consumer.getDisplayName()).append(": ").append(consumer.getDisplayText())
					)
				}
			}

			if (producers.isEmpty() && consumers.isEmpty()) {
				player.sendSystemMessage(Component.literal("No producers or consumers found."))
			}
		}

		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide)
	}

}
