package dev.aaronhowser.mods.excessive_utilities.menu.resonator

import dev.aaronhowser.mods.aaron.menu.MenuWithInventory
import dev.aaronhowser.mods.excessive_utilities.block_entity.machine.ResonatorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.menu.ContainerSlot
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import dev.aaronhowser.mods.excessive_utilities.util.IntSyncedData
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ContainerData

/** [machineContainerData] is already split for syncing (see IntSyncedData). */
class ResonatorMenu(
	containerId: Int,
	playerInventory: Inventory,
	val machineContainer: Container,
	val machineContainerData: ContainerData
) : MenuWithInventory(ModMenuTypes.RESONATOR.get(), containerId, playerInventory) {

	constructor(containerId: Int, playerInventory: Inventory) :
			this(
				containerId,
				playerInventory,
				SimpleContainer(ResonatorBlockEntity.CONTAINER_SIZE),
				IntSyncedData.client(ResonatorBlockEntity.CONTAINER_DATA_SIZE)
			)

	init {
		checkContainerSize(machineContainer, ResonatorBlockEntity.CONTAINER_SIZE)
		checkContainerDataCount(machineContainerData, IntSyncedData.slotCount(ResonatorBlockEntity.CONTAINER_DATA_SIZE))

		addSlots(90)
		addDataSlots(machineContainerData)
	}

	override fun addContainerSlots() {
		addSlot(ContainerSlot(machineContainer, ResonatorBlockEntity.INPUT_SLOT, 51, 38))
		addSlot(ContainerSlot(machineContainer, ResonatorBlockEntity.OUTPUT_SLOT, 105, 37))
		addSlot(ContainerSlot(machineContainer, ResonatorBlockEntity.UPGRADE_SLOT, 153, 5))
	}

	fun getProgress(): Int = IntSyncedData.read(machineContainerData, ResonatorBlockEntity.PROGRESS_DATA_INDEX)
	fun getMaxProgress(): Int = IntSyncedData.read(machineContainerData, ResonatorBlockEntity.MAX_PROGRESS_DATA_INDEX)
	fun getGpUsage(): Double = IntSyncedData.read(machineContainerData, ResonatorBlockEntity.GP_HUNDREDTHS_COST_DATA_INDEX) / 100.0

	override fun stillValid(player: Player): Boolean = machineContainer.stillValid(player)

}
