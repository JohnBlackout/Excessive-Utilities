package dev.aaronhowser.mods.excessive_utilities.handler.key_handler

import dev.aaronhowser.mods.excessive_utilities.packet.ModPacketHandler
import dev.aaronhowser.mods.excessive_utilities.packet.client_to_server.UpdateControlsPacket
import net.minecraft.client.Minecraft
import net.minecraft.world.entity.player.Player
import java.util.WeakHashMap

/**
 * Whether each player holds the jump key (the rings need it on the server).
 * https://github.com/BlakeBr0/IronJetpacks/blob/1.21/src/main/java/com/blakebr0/ironjetpacks/client/handler/InputHandler.java
 */
object KeyHandler {

	private val HOLDING_SPACE: WeakHashMap<Player, Boolean> = WeakHashMap()

	fun isHoldingSpace(player: Player): Boolean = HOLDING_SPACE.getOrDefault(player, false)

	fun setIsHoldingSpace(player: Player, isHolding: Boolean) {
		HOLDING_SPACE[player] = isHolding
	}

}

/** Client side: tell the server when the jump key changes. */
object ClientKeyHandler {

	private var wasSpaceHeld = false

	fun updateControls() {
		val player = Minecraft.getInstance().player ?: return
		val isSpaceHeld = player.input?.jumping ?: return
		if (isSpaceHeld == wasSpaceHeld) return

		wasSpaceHeld = isSpaceHeld
		KeyHandler.setIsHoldingSpace(player, isSpaceHeld)
		ModPacketHandler.CHANNEL.sendToServer(UpdateControlsPacket(isSpaceHeld))
	}

}
