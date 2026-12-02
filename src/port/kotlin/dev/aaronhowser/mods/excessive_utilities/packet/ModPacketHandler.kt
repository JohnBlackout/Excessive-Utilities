package dev.aaronhowser.mods.excessive_utilities.packet

import dev.aaronhowser.mods.excessive_utilities.packet.client_to_server.UpdateControlsPacket
import dev.aaronhowser.mods.aaron.packet.AaronPacketRegistrar
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.packet.server_to_client.UpdateGridPowerPacket
import dev.aaronhowser.mods.excessive_utilities.packet.client_to_server.ConfigureEnderFrequencyPacket
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent
import net.minecraftforge.network.NetworkRegistry
import net.minecraftforge.network.simple.SimpleChannel

object ModPacketHandler : AaronPacketRegistrar() {

	private const val PROTOCOL_VERSION = "1"

	val CHANNEL: SimpleChannel =
		NetworkRegistry.newSimpleChannel(
			ExcessiveUtilities.modResource("main"),
			{ PROTOCOL_VERSION },
			PROTOCOL_VERSION::equals,
			PROTOCOL_VERSION::equals
		)

	override fun getChannel(): SimpleChannel = CHANNEL

	@Suppress("INFERRED_INVISIBLE_RETURN_TYPE_WARNING")
	override fun registerPackets(event: FMLCommonSetupEvent) {
		var i = 0

		CHANNEL.registerMessage(
			++i,
			UpdateGridPowerPacket::class.java,
			{ packet, buffer -> packet.encode(buffer) },
			{ buffer -> UpdateGridPowerPacket.decode(buffer) },
			{ packet, context -> packet.receiveOnClient(context) }
		)

		CHANNEL.registerMessage(
			++i,
			ConfigureEnderFrequencyPacket::class.java,
			{ packet, buffer -> packet.encode(buffer) },
			{ buffer -> ConfigureEnderFrequencyPacket.decode(buffer) },
			{ packet, context -> packet.receiveOnServer(context) }
		)

		CHANNEL.registerMessage(
			++i,
			UpdateControlsPacket::class.java,
			{ packet, buffer -> packet.encode(buffer) },
			{ buffer -> UpdateControlsPacket.decode(buffer) },
			{ packet, context -> packet.receiveOnServer(context) }
		)
	}

}
