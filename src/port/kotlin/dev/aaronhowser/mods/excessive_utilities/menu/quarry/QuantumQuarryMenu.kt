package dev.aaronhowser.mods.excessive_utilities.menu.quarry

import dev.aaronhowser.mods.aaron.menu.MenuWithInventory
import dev.aaronhowser.mods.aaron.menu.textures.ScreenBackground
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.quarry.QuantumQuarryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.menu.ContainerSlot
import dev.aaronhowser.mods.excessive_utilities.menu.ExcessiveUtilitiesScreen
import dev.aaronhowser.mods.excessive_utilities.menu.base.components.EnergyBar
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import dev.aaronhowser.mods.excessive_utilities.util.IntSyncedData
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ContainerData
import java.text.DecimalFormat

class QuantumQuarryMenu(
	containerId: Int,
	playerInventory: Inventory,
	private val upgradesContainer: Container,
	private val data: ContainerData
) : MenuWithInventory(ModMenuTypes.QUANTUM_QUARRY.get(), containerId, playerInventory) {

	constructor(containerId: Int, playerInventory: Inventory) :
			this(
				containerId,
				playerInventory,
				SimpleContainer(QuantumQuarryBlockEntity.UPGRADE_CONTAINER_SIZE),
				IntSyncedData.client(QuantumQuarryBlockEntity.CONTAINER_DATA_SIZE)
			)

	init {
		checkContainerSize(upgradesContainer, QuantumQuarryBlockEntity.UPGRADE_CONTAINER_SIZE)
		checkContainerDataCount(data, IntSyncedData.slotCount(QuantumQuarryBlockEntity.CONTAINER_DATA_SIZE))
		addSlots(116)
		addDataSlots(data)
	}

	override fun addContainerSlots() {
		addSlot(ContainerSlot(upgradesContainer, QuantumQuarryBlockEntity.ITEM_FILTER_SLOT_INDEX, 10, 24))
		addSlot(ContainerSlot(upgradesContainer, QuantumQuarryBlockEntity.ENCHANTED_BOOK_SLOT_INDEX, 10, 42))
		addSlot(ContainerSlot(upgradesContainer, QuantumQuarryBlockEntity.BIOME_FILTER_SLOT_INDEX, 10, 60))
	}

	private fun read(index: Int) = IntSyncedData.read(data, index)

	fun getCurrentEnergy(): Int = read(QuantumQuarryBlockEntity.CURRENT_ENERGY_DATA_INDEX)
	fun getTargetX(): Int = read(QuantumQuarryBlockEntity.TARGET_X_DATA_INDEX)
	fun getTargetY(): Int = read(QuantumQuarryBlockEntity.TARGET_Y_DATA_INDEX)
	fun getTargetZ(): Int = read(QuantumQuarryBlockEntity.TARGET_Z_DATA_INDEX)
	fun getProgress(): Float = read(QuantumQuarryBlockEntity.PROGRESS_PERCENT_DATA_INDEX) / 100f
	fun getAmountBlocksBroken(): Int = read(QuantumQuarryBlockEntity.AMOUNT_BLOCKS_BROKEN_DATA_INDEX)
	fun getBiomeId(): Int = read(QuantumQuarryBlockEntity.BIOME_ID_DATA_INDEX)

	override fun stillValid(player: Player): Boolean = upgradesContainer.stillValid(player)

}

class QuantumQuarryScreen(
	menu: QuantumQuarryMenu,
	playerInventory: Inventory,
	title: Component
) : ExcessiveUtilitiesScreen<QuantumQuarryMenu>(menu, playerInventory, title) {

	override val background: ScreenBackground = BACKGROUND

	override fun baseInit() {
		super.baseInit()
		addRenderableWidget(
			EnergyBar(
				x = leftPos + 149,
				y = topPos + 21,
				maxGetter = { 1_000_000 },
				currentGetter = { menu.getCurrentEnergy() },
				font = font
			)
		)
	}

	override fun renderLabels(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {
		super.renderLabels(guiGraphics, mouseX, mouseY)

		fun line(text: Component, y: Int) = guiGraphics.drawString(font, text, 35, y, LABEL_TEXT_COLOR, false)

		line(Component.literal("X: %,d".format(menu.getTargetX())), 20)
		line(Component.literal("Y: %,d".format(menu.getTargetY())), 30)
		line(Component.literal("Z: %,d".format(menu.getTargetZ())), 40)

		val biomeRegistry = Minecraft.getInstance().level?.registryAccess()?.registryOrThrow(Registries.BIOME)
		val biome = biomeRegistry?.byId(menu.getBiomeId())
		val biomeKey = biome?.let { biomeRegistry.getKey(it) }
		if (biomeKey != null) line(Component.translatable("biome.${biomeKey.namespace}.${biomeKey.path}"), 50)

		val mined = DecimalFormat("#,##0.##").format(menu.getAmountBlocksBroken() + menu.getProgress())
		line(Component.literal("$mined mined"), 60)
	}

	companion object {
		val BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/quantum_quarry.png"), 176, 198)
	}

}
