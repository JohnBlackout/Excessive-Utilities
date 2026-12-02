package dev.aaronhowser.mods.excessive_utilities.menu.enchanter

import dev.aaronhowser.mods.aaron.menu.MenuWithInventory
import dev.aaronhowser.mods.excessive_utilities.block_entity.machine.EnchanterBlockEntity
import dev.aaronhowser.mods.excessive_utilities.menu.ContainerSlot
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import dev.aaronhowser.mods.excessive_utilities.util.IntSyncedData
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ContainerData

/** [machineContainerData] is already split for syncing (see IntSyncedData). */
class EnchanterMenu(
	containerId: Int,
	playerInventory: Inventory,
	val machineContainer: Container,
	val machineContainerData: ContainerData
) : MenuWithInventory(ModMenuTypes.ENCHANTER.get(), containerId, playerInventory) {

	constructor(containerId: Int, playerInventory: Inventory) :
			this(
				containerId,
				playerInventory,
				SimpleContainer(EnchanterBlockEntity.CONTAINER_SIZE),
				IntSyncedData.client(EnchanterBlockEntity.CONTAINER_DATA_SIZE)
			)

	init {
		checkContainerSize(machineContainer, EnchanterBlockEntity.CONTAINER_SIZE)
		checkContainerDataCount(machineContainerData, IntSyncedData.slotCount(EnchanterBlockEntity.CONTAINER_DATA_SIZE))

		addSlots(98)
		addDataSlots(machineContainerData)
	}

	override fun addContainerSlots() {
		addSlot(ContainerSlot(machineContainer, EnchanterBlockEntity.LEFT_INPUT_SLOT, 49, 41))
		addSlot(ContainerSlot(machineContainer, EnchanterBlockEntity.RIGHT_INPUT_SLOT, 73, 41))
		addSlot(ContainerSlot(machineContainer, EnchanterBlockEntity.OUTPUT_SLOT, 127, 41))
		addSlot(ContainerSlot(machineContainer, EnchanterBlockEntity.UPGRADE_SLOT, 153, 5))
	}

	fun getCurrentEnergy(): Int = IntSyncedData.read(machineContainerData, EnchanterBlockEntity.CURRENT_ENERGY_DATA_INDEX)
	fun getMaxEnergy(): Int = IntSyncedData.read(machineContainerData, EnchanterBlockEntity.MAX_ENERGY_DATA_INDEX)
	fun getProgress(): Int = IntSyncedData.read(machineContainerData, EnchanterBlockEntity.PROGRESS_DATA_INDEX)
	fun getMaxProgress(): Int = IntSyncedData.read(machineContainerData, EnchanterBlockEntity.MAX_PROGRESS_DATA_INDEX)

	override fun stillValid(player: Player): Boolean = machineContainer.stillValid(player)

}
