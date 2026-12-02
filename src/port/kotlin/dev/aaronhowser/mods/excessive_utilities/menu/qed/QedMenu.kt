package dev.aaronhowser.mods.excessive_utilities.menu.qed

import dev.aaronhowser.mods.aaron.menu.MenuWithInventory
import dev.aaronhowser.mods.excessive_utilities.block_entity.QedBlockEntity
import dev.aaronhowser.mods.excessive_utilities.menu.ContainerSlot
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import dev.aaronhowser.mods.excessive_utilities.util.IntSyncedData
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ContainerData

class QedMenu(
	containerId: Int,
	playerInventory: Inventory,
	val qedContainer: Container,
	val qedContainerData: ContainerData
) : MenuWithInventory(ModMenuTypes.QED.get(), containerId, playerInventory) {

	constructor(containerId: Int, playerInventory: Inventory) :
			this(
				containerId,
				playerInventory,
				SimpleContainer(QedBlockEntity.CONTAINER_SIZE),
				IntSyncedData.client(QedBlockEntity.CONTAINER_DATA_SIZE)
			)

	init {
		checkContainerSize(qedContainer, QedBlockEntity.CONTAINER_SIZE)
		checkContainerDataCount(qedContainerData, IntSyncedData.slotCount(QedBlockEntity.CONTAINER_DATA_SIZE))

		addSlots(98)
		addDataSlots(qedContainerData)
	}

	fun getProgress(): Int = IntSyncedData.read(qedContainerData, QedBlockEntity.CURRENT_PROGRESS_DATA_INDEX)
	fun getMaxProgress(): Int = IntSyncedData.read(qedContainerData, QedBlockEntity.MAX_PROGRESS_DATA_INDEX)
	fun getAmountNearbyCrystals(): Int = IntSyncedData.read(qedContainerData, QedBlockEntity.AMOUNT_NEARBY_CRYSTALS_DATA_INDEX)

	override fun addContainerSlots() {
		addSlot(ContainerSlot(qedContainer, QedBlockEntity.OUTPUT_SLOT, OUTPUT_X, 41))

		for (i in 0 until 3) for (j in 0 until 3) {
			addSlot(ContainerSlot(qedContainer, j * 3 + i, 30 + i * 18, 23 + j * 18))
		}
	}

	override fun stillValid(player: Player): Boolean = qedContainer.stillValid(player)

	companion object {
		const val OUTPUT_X = 124
	}

}
