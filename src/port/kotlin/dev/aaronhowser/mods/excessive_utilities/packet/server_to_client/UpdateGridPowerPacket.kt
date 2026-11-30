package dev.aaronhowser.mods.excessive_utilities.packet.server_to_client

import dev.aaronhowser.mods.aaron.packet.AaronPacket
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.ClientGridPower
import net.minecraft.network.FriendlyByteBuf
import net.minecraftforge.network.NetworkEvent

class UpdateGridPowerPacket(
	val capacity: Double,
	val usage: Double
) : AaronPacket() {

	override fun encode(buffer: FriendlyByteBuf) {
		buffer.writeDouble(capacity)
		buffer.writeDouble(usage)
	}

	override fun handleOnClient(context: NetworkEvent.Context) {
		ClientGridPower.capacity = capacity
		ClientGridPower.usage = usage
	}

	companion object {
		fun decode(buffer: FriendlyByteBuf): UpdateGridPowerPacket =
			UpdateGridPowerPacket(buffer.readDouble(), buffer.readDouble())
	}

}
