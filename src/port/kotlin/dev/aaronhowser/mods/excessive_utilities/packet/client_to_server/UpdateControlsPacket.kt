package dev.aaronhowser.mods.excessive_utilities.packet.client_to_server

import dev.aaronhowser.mods.aaron.packet.AaronPacket
import dev.aaronhowser.mods.excessive_utilities.handler.key_handler.KeyHandler
import net.minecraft.network.FriendlyByteBuf
import net.minecraftforge.network.NetworkEvent

/** The jump key went down or up. */
class UpdateControlsPacket(val isHoldingSpace: Boolean) : AaronPacket() {

	override fun encode(buffer: FriendlyByteBuf) {
		buffer.writeBoolean(isHoldingSpace)
	}

	override fun handleOnServer(context: NetworkEvent.Context) {
		val player = context.sender ?: return
		KeyHandler.setIsHoldingSpace(player, isHoldingSpace)
	}

	companion object {
		fun decode(buffer: FriendlyByteBuf): UpdateControlsPacket = UpdateControlsPacket(buffer.readBoolean())
	}

}
