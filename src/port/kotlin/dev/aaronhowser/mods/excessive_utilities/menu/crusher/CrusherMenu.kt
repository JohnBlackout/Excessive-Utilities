package dev.aaronhowser.mods.excessive_utilities.menu.crusher

import dev.aaronhowser.mods.aaron.menu.MenuWithInventory
import dev.aaronhowser.mods.excessive_utilities.block_entity.machine.CrusherBlockEntity
import dev.aaronhowser.mods.excessive_utilities.menu.ContainerSlot
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import dev.aaronhowser.mods.excessive_utilities.util.IntSyncedData
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ContainerData

/** [machineContainerData] is already split for syncing (see IntSyncedData). */
class CrusherMenu(
	containerId: Int,
	playerInventory: Inventory,
	val machineContainer: Container,
	val machineContainerData: ContainerData
) : MenuWithInventory(ModMenuTypes.CRUSHER.get(), containerId, playerInventory) {

	constructor(containerId: Int, playerInventory: Inventory) :
			this(
				containerId,
				playerInventory,
				SimpleContainer(CrusherBlockEntity.CONTAINER_SIZE),
				IntSyncedData.client(CrusherBlockEntity.CONTAINER_DATA_SIZE)
			)

	init {
		checkContainerSize(machineContainer, CrusherBlockEntity.CONTAINER_SIZE)
		checkContainerDataCount(machineContainerData, IntSyncedData.slotCount(CrusherBlockEntity.CONTAINER_DATA_SIZE))

		addSlots(98)
		addDataSlots(machineContainerData)
	}

	override fun addContainerSlots() {
		addSlot(ContainerSlot(machineContainer, CrusherBlockEntity.INPUT_SLOT, 47, 41))
		addSlot(ContainerSlot(machineContainer, CrusherBlockEntity.PRIMARY_OUTPUT_SLOT, 101, 41))
		addSlot(ContainerSlot(machineContainer, CrusherBlockEntity.SECONDARY_OUTPUT_SLOT, 133, 41))
		addSlot(ContainerSlot(machineContainer, CrusherBlockEntity.UPGRADE_SLOT, 153, 5))
	}

	fun getCurrentEnergy(): Int = IntSyncedData.read(machineContainerData, CrusherBlockEntity.CURRENT_ENERGY_DATA_INDEX)
	fun getMaxEnergy(): Int = IntSyncedData.read(machineContainerData, CrusherBlockEntity.MAX_ENERGY_DATA_INDEX)
	fun getProgress(): Int = IntSyncedData.read(machineContainerData, CrusherBlockEntity.PROGRESS_DATA_INDEX)
	fun getMaxProgress(): Int = IntSyncedData.read(machineContainerData, CrusherBlockEntity.MAX_PROGRESS_DATA_INDEX)

	override fun stillValid(player: Player): Boolean = machineContainer.stillValid(player)

}
