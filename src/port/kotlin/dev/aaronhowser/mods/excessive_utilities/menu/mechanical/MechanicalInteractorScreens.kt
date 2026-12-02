package dev.aaronhowser.mods.excessive_utilities.menu.mechanical

import dev.aaronhowser.mods.aaron.menu.textures.ScreenBackground
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.mechanical.MechanicalInteractorBlockEntity.RedstoneMode
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.menu.ExcessiveUtilitiesScreen
import dev.aaronhowser.mods.excessive_utilities.util.AaronShim.toComponent
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.player.Inventory

/** A button whose text is read every frame. */
class ChangingTextButton(
	x: Int,
	y: Int,
	width: Int,
	height: Int,
	private val messageGetter: () -> Component,
	onPress: () -> Unit
) : Button(x, y, width, height, Component.empty(), { onPress() }, { it.get() }) {
	override fun getMessage(): Component = messageGetter()
}

/** 20x20 button showing the redstone mode's icon; its tooltip names the mode. */
class RedstoneModeButton(
	x: Int,
	y: Int,
	private val modeGetter: () -> RedstoneMode,
	onPress: () -> Unit
) : Button(x, y, 20, 20, Component.empty(), { onPress() }, { it.get() }) {

	private var shownMode: RedstoneMode? = null

	override fun renderWidget(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
		val mode = modeGetter()
		if (mode != shownMode) {
			shownMode = mode
			setTooltip(Tooltip.create(mode.langKey.toComponent()))
		}

		super.renderWidget(guiGraphics, mouseX, mouseY, partialTick)
		guiGraphics.blit(SPRITES.getValue(mode), x + 2, y + 2, 0f, 0f, 16, 16, 16, 16)
	}

	companion object {
		private fun sprite(name: String): ResourceLocation =
			ExcessiveUtilities.modResource("textures/gui/sprites/redstone_mode/$name.png")

		val SPRITES: Map<RedstoneMode, ResourceLocation> = mapOf(
			RedstoneMode.ALWAYS_ON to sprite("always_on"),
			RedstoneMode.WHILE_POWERED to sprite("redstone_on"),
			RedstoneMode.WHILE_UNPOWERED to sprite("redstone_off"),
			RedstoneMode.ON_PULSE to sprite("redstone_pulse")
		)
	}

}

private fun pressButton(containerId: Int, button: Int) {
	Minecraft.getInstance().gameMode?.handleInventoryButtonClick(containerId, BaseMechanicalInteractorMenu.buttonId(button, Screen.hasShiftDown()))
}

class MechanicalMinerScreen(
	menu: MechanicalMinerMenu,
	playerInventory: Inventory,
	title: Component
) : ExcessiveUtilitiesScreen<MechanicalMinerMenu>(menu, playerInventory, title) {

	override val background: ScreenBackground = BACKGROUND

	override fun baseInit() {
		super.baseInit()
		addRenderableWidget(
			RedstoneModeButton(leftPos + 151, topPos + 24, { menu.redstoneMode }) {
				pressButton(menu.containerId, BaseMechanicalInteractorMenu.CYCLE_REDSTONE_MODE_BUTTON)
			}
		)
	}

	companion object {
		val BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/mechanical_miner.png"), 176, 199)
	}

}

class MechanicalUserScreen(
	menu: MechanicalUserMenu,
	playerInventory: Inventory,
	title: Component
) : ExcessiveUtilitiesScreen<MechanicalUserMenu>(menu, playerInventory, title) {

	override val background: ScreenBackground = BACKGROUND

	override fun baseInit() {
		super.baseInit()

		fun press(button: Int) = pressButton(menu.containerId, button)

		addRenderableWidget(
			ChangingTextButton(leftPos + 5, topPos + 104, 80, 16, {
				(if (menu.isLeftClick) ModMenuLang.MECHANICAL_USER_CLICK_LEFT else ModMenuLang.MECHANICAL_USER_CLICK_RIGHT).toComponent()
			}) { press(MechanicalUserMenu.TOGGLE_LEFT_CLICK_BUTTON) }
		)
		addRenderableWidget(
			ChangingTextButton(leftPos + 90, topPos + 104, 80, 16, { menu.interactionMode.langKey.toComponent() }) {
				press(MechanicalUserMenu.CYCLE_INTERACTION_MODE_BUTTON)
			}
		)
		addRenderableWidget(
			ChangingTextButton(leftPos + 5, topPos + 122, 80, 16, {
				(if (menu.useUpperLeftSlotOnly) ModMenuLang.MECHANICAL_USER_SLOT_UPPER_LEFT else ModMenuLang.MECHANICAL_USER_SLOT_RANDOM).toComponent()
			}) { press(MechanicalUserMenu.TOGGLE_UPPER_LEFT_SLOT_ONLY_BUTTON) }
		)
		addRenderableWidget(
			ChangingTextButton(leftPos + 90, topPos + 122, 80, 16, {
				(if (menu.isSneaking) ModMenuLang.MECHANICAL_USER_SNEAKING_ON else ModMenuLang.MECHANICAL_USER_SNEAKING_OFF).toComponent()
			}) { press(MechanicalUserMenu.TOGGLE_SNEAKING_BUTTON) }
		)
		addRenderableWidget(
			RedstoneModeButton(leftPos + 151, topPos + 24, { menu.redstoneMode }) {
				press(BaseMechanicalInteractorMenu.CYCLE_REDSTONE_MODE_BUTTON)
			}
		)
	}

	companion object {
		val BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/mechanical_user.png"), 176, 240)
	}

}
