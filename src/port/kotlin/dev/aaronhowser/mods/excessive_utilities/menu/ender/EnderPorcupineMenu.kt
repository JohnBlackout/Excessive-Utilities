package dev.aaronhowser.mods.excessive_utilities.menu.ender

import dev.aaronhowser.mods.aaron.menu.textures.ScreenBackground
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.ender.EnderPorcupineBlockEntity
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.menu.ExcessiveUtilitiesScreen
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.inventory.SimpleContainerData
import net.minecraft.world.item.ItemStack

/** No slots: buttons move the six edges of the area (button id = data index * 2, +1 to decrease). */
class EnderPorcupineMenu(
	containerId: Int,
	private val data: ContainerData,
	private val porcupine: EnderPorcupineBlockEntity?
) : AbstractContainerMenu(ModMenuTypes.ENDER_PORCUPINE.get(), containerId) {

	constructor(containerId: Int, @Suppress("UNUSED_PARAMETER") playerInventory: Inventory) :
			this(containerId, SimpleContainerData(EnderPorcupineBlockEntity.CONTAINER_DATA_SIZE), null)

	init {
		checkContainerDataCount(data, EnderPorcupineBlockEntity.CONTAINER_DATA_SIZE)
		addDataSlots(data)
	}

	override fun clickMenuButton(player: Player, id: Int): Boolean {
		val index = id / 2
		if (index !in EnderPorcupineBlockEntity.MIN_X_DATA_INDEX..EnderPorcupineBlockEntity.MAX_Z_DATA_INDEX) return false
		val delta = if (id % 2 == 0) 1 else -1
		data.set(index, data.get(index) + delta)
		return true
	}

	fun get(index: Int): Int = data.get(index)

	override fun quickMoveStack(player: Player, index: Int): ItemStack = ItemStack.EMPTY

	override fun stillValid(player: Player): Boolean {
		val porcupine = porcupine ?: return true
		return !porcupine.isRemoved && player.distanceToSqr(porcupine.blockPos.center) < 64.0
	}

}

class EnderPorcupineScreen(
	menu: EnderPorcupineMenu,
	playerInventory: Inventory,
	title: Component
) : ExcessiveUtilitiesScreen<EnderPorcupineMenu>(menu, playerInventory, title) {

	override val background: ScreenBackground = BACKGROUND
	override val showInventoryLabel: Boolean = false

	override fun baseInit() {
		super.baseInit()

		fun arrow(x: Int, y: Int, dataIndex: Int, up: Boolean) {
			addRenderableWidget(object : Button(leftPos + x, topPos + y, 16, 16, Component.empty(), {
				Minecraft.getInstance().gameMode?.handleInventoryButtonClick(menu.containerId, dataIndex * 2 + if (up) 0 else 1)
			}, { it.get() }) {
				override fun renderWidget(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
					val sprite = if (up) UP else DOWN
					if (isHoveredOrFocused) guiGraphics.fill(x, y, x + 16, y + 16, 0x40FFFFFF)
					guiGraphics.blit(sprite, x, y, 0f, 0f, 16, 16, 16, 16)
				}
			})
		}

		val columns = listOf(8, 24, 40)
		for ((axis, x) in columns.withIndex()) {
			arrow(x, 52, EnderPorcupineBlockEntity.MIN_X_DATA_INDEX + axis, true)
			arrow(x, 84, EnderPorcupineBlockEntity.MIN_X_DATA_INDEX + axis, false)
			arrow(x, 124, EnderPorcupineBlockEntity.MAX_X_DATA_INDEX + axis, true)
			arrow(x, 156, EnderPorcupineBlockEntity.MAX_X_DATA_INDEX + axis, false)
		}
	}

	override fun renderLabels(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {
		super.renderLabels(guiGraphics, mouseX, mouseY)

		fun text(component: Component, x: Int, y: Int) = guiGraphics.drawString(font, component, x, y, LABEL_TEXT_COLOR, false)
		fun centered(value: Int, x: Int, y: Int) {
			val s = value.toString()
			guiGraphics.drawString(font, s, x - font.width(s) / 2, y, LABEL_TEXT_COLOR, false)
		}

		val e = EnderPorcupineBlockEntity
		text(Component.translatable(ModMenuLang.CURRENT_OFFSET, menu.get(e.CURRENT_OFFSET_X_DATA_INDEX), menu.get(e.CURRENT_OFFSET_Y_DATA_INDEX), menu.get(e.CURRENT_OFFSET_Z_DATA_INDEX)), 8, 24)
		text(Component.translatable(ModMenuLang.MIN_OFFSET, menu.get(e.MIN_X_DATA_INDEX), menu.get(e.MIN_Y_DATA_INDEX), menu.get(e.MIN_Z_DATA_INDEX)), 8, 40)
		text(Component.translatable(ModMenuLang.MAX_OFFSET, menu.get(e.MAX_X_DATA_INDEX), menu.get(e.MAX_Y_DATA_INDEX), menu.get(e.MAX_Z_DATA_INDEX)), 8, 108)

		for ((axis, x) in listOf(16, 32, 48).withIndex()) {
			centered(menu.get(e.MIN_X_DATA_INDEX + axis), x, 72)
			centered(menu.get(e.MAX_X_DATA_INDEX + axis), x, 144)
		}
	}

	companion object {
		val BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/ender_porcupine.png"), 156, 178)
		val UP = ExcessiveUtilities.modResource("textures/gui/sprites/button_up.png")
		val DOWN = ExcessiveUtilities.modResource("textures/gui/sprites/button_down.png")
	}

}
