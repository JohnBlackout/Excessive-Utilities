package dev.aaronhowser.mods.excessive_utilities.packet.client_to_server

import dev.aaronhowser.mods.aaron.packet.AaronPacket
import dev.aaronhowser.mods.excessive_utilities.handler.ender_frequency.EnderFrequency
import dev.aaronhowser.mods.excessive_utilities.item.EnderFrequencyItem
import dev.aaronhowser.mods.excessive_utilities.menu.ender_frequency.EnderFrequencyMenu
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.world.InteractionHand
import net.minecraftforge.network.NetworkEvent

/** The name and privacy typed in the Ender Transmitter/Receiver screen. */
class ConfigureEnderFrequencyPacket(
	val hand: InteractionHand,
	val name: String,
	val isPrivate: Boolean
) : AaronPacket() {

	override fun encode(buffer: FriendlyByteBuf) {
		buffer.writeEnum(hand)
		buffer.writeUtf(name, EnderFrequency.MAX_NAME_LENGTH)
		buffer.writeBoolean(isPrivate)
	}

	override fun handleOnServer(context: NetworkEvent.Context) {
		val player = context.sender ?: return
		val menu = player.containerMenu
		if (menu !is EnderFrequencyMenu || menu.hand != hand) return

		val stack = player.getItemInHand(hand)
		if (stack.item !is EnderFrequencyItem) return

		val frequency = EnderFrequency.create(name, isPrivate, player.uuid) ?: return
		EnderFrequency.set(stack, frequency)
	}

	companion object {
		fun decode(buffer: FriendlyByteBuf): ConfigureEnderFrequencyPacket =
			ConfigureEnderFrequencyPacket(
				buffer.readEnum(InteractionHand::class.java),
				buffer.readUtf(EnderFrequency.MAX_NAME_LENGTH),
				buffer.readBoolean()
			)
	}

}
