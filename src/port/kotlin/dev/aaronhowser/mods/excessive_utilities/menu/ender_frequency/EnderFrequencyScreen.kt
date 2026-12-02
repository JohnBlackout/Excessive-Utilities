package dev.aaronhowser.mods.excessive_utilities.menu.ender_frequency

import dev.aaronhowser.mods.aaron.menu.textures.ScreenBackground
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.handler.ender_frequency.EnderFrequency
import dev.aaronhowser.mods.excessive_utilities.menu.ExcessiveUtilitiesScreen
import dev.aaronhowser.mods.excessive_utilities.packet.ModPacketHandler
import dev.aaronhowser.mods.excessive_utilities.packet.client_to_server.ConfigureEnderFrequencyPacket
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.EditBox
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory

class EnderFrequencyScreen(
	menu: EnderFrequencyMenu,
	inventory: Inventory,
	title: Component
) : ExcessiveUtilitiesScreen<EnderFrequencyMenu>(menu, inventory, title) {

	override val background: ScreenBackground = BACKGROUND
	override val showInventoryLabel: Boolean = false

	private lateinit var nameBox: EditBox
	private var isPrivate: Boolean = menu.initiallyPrivate

	override fun baseInit() {
		super.baseInit()

		nameBox = EditBox(font, leftPos + 10, topPos + 28, imageWidth - 20, 20, Component.translatable(ModMenuLang.ENDER_FREQUENCY_NAME))
		nameBox.setMaxLength(EnderFrequency.MAX_NAME_LENGTH)
		nameBox.value = menu.initialName
		nameBox.setResponder { saveFrequency() }
		addRenderableWidget(nameBox)

		addRenderableWidget(
			Button.builder(privacyMessage()) {
				isPrivate = !isPrivate
				it.message = privacyMessage()
				saveFrequency()
			}.bounds(leftPos + 10, topPos + 55, imageWidth - 20, 20).build()
		)

		setInitialFocus(nameBox)
	}

	private fun saveFrequency() {
		ModPacketHandler.CHANNEL.sendToServer(ConfigureEnderFrequencyPacket(menu.hand, nameBox.value, isPrivate))
	}

	private fun privacyMessage(): Component =
		Component.translatable(if (isPrivate) ModMenuLang.ENDER_FREQUENCY_PRIVATE else ModMenuLang.ENDER_FREQUENCY_PUBLIC)

	// Typing "e" in the box must not close the screen.
	override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
		if (nameBox.isFocused && keyCode != 256) {
			return nameBox.keyPressed(keyCode, scanCode, modifiers) || nameBox.canConsumeInput()
		}
		return super.keyPressed(keyCode, scanCode, modifiers)
	}

	companion object {
		val BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/ender_frequency.png"), 220, 110)
	}

}
