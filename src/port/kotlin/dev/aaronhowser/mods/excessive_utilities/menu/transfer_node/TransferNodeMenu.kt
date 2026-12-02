package dev.aaronhowser.mods.excessive_utilities.menu.transfer_node

import dev.aaronhowser.mods.aaron.menu.MenuWithInventory
import dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.EnergyTransferNodeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.FluidTransferNodeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.ItemTransferNodeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.TransferNodeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.menu.ContainerSlot
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import dev.aaronhowser.mods.excessive_utilities.util.IntSyncedData
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.item.ItemStack
import net.minecraftforge.fluids.FluidStack

/** Upgrade slots, plus the filter (item/fluid), the buffer slot (item) and the synced ping/energy/fluid data. */
class TransferNodeMenu(
	menuType: MenuType<*>,
	containerId: Int,
	playerInventory: Inventory,
	val kind: Kind,
	private val upgradeContainer: Container,
	private val filterContainer: Container?,
	private val bufferContainer: Container?,
	private val data: ContainerData
) : MenuWithInventory(menuType, containerId, playerInventory) {

	enum class Kind(val playerInventoryY: Int, val upgradesY: Int, val dataSize: Int) {
		ITEM(91, 51, TransferNodeBlockEntity.PING_CONTAINER_DATA_SIZE),
		FLUID(108, 68, FluidTransferNodeBlockEntity.CONTAINER_DATA_SIZE),
		ENERGY(108, 68, EnergyTransferNodeBlockEntity.CONTAINER_DATA_SIZE)
	}

	init {
		checkContainerSize(upgradeContainer, TransferNodeBlockEntity.UPGRADE_CONTAINER_SIZE)
		checkContainerDataCount(data, IntSyncedData.slotCount(kind.dataSize))
		addSlots(kind.playerInventoryY)
		addDataSlots(data)
	}

	override fun addContainerSlots() {
		if (filterContainer != null) addSlot(ContainerSlot(filterContainer, 0, 153, 5))

		for (i in 0 until TransferNodeBlockEntity.UPGRADE_CONTAINER_SIZE) {
			addSlot(object : ContainerSlot(upgradeContainer, i, 35 + i * 18, kind.upgradesY) {
				override fun getMaxStackSize(stack: ItemStack): Int =
					if (TransferNodeBlockEntity.isSearchUpgrade(stack)) 1 else super.getMaxStackSize(stack)
			})
		}

		if (bufferContainer != null) addSlot(ContainerSlot(bufferContainer, 0, 80, 25))
	}

	private fun read(index: Int): Int = IntSyncedData.read(data, index)

	fun getPingPos(): BlockPos = BlockPos(
		read(TransferNodeBlockEntity.X_DATA_INDEX),
		read(TransferNodeBlockEntity.Y_DATA_INDEX),
		read(TransferNodeBlockEntity.Z_DATA_INDEX)
	)

	fun getStoredEnergy(): Int = read(EnergyTransferNodeBlockEntity.STORED_ENERGY_DATA_INDEX)
	fun getMaxEnergy(): Int = read(EnergyTransferNodeBlockEntity.MAX_ENERGY_DATA_INDEX)

	fun getFluid(): FluidStack {
		val id = read(FluidTransferNodeBlockEntity.FLUID_ID_DATA_INDEX)
		val amount = read(FluidTransferNodeBlockEntity.FLUID_AMOUNT_DATA_INDEX)
		if (id < 0 || amount <= 0) return FluidStack.EMPTY
		val fluid = BuiltInRegistries.FLUID.byId(id)
		return FluidStack(fluid, amount)
	}

	override fun stillValid(player: Player): Boolean = upgradeContainer.stillValid(player)

	companion object {
		fun item(id: Int, inventory: Inventory, node: ItemTransferNodeBlockEntity, data: ContainerData) =
			TransferNodeMenu(ModMenuTypes.ITEM_TRANSFER_NODE.get(), id, inventory, Kind.ITEM, node.upgradeContainer, node.filterContainer, node.bufferContainer, data)

		fun fluid(id: Int, inventory: Inventory, node: FluidTransferNodeBlockEntity, data: ContainerData) =
			TransferNodeMenu(ModMenuTypes.FLUID_TRANSFER_NODE.get(), id, inventory, Kind.FLUID, node.upgradeContainer, node.filterContainer, null, data)

		fun energy(id: Int, inventory: Inventory, node: EnergyTransferNodeBlockEntity, data: ContainerData) =
			TransferNodeMenu(ModMenuTypes.ENERGY_TRANSFER_NODE.get(), id, inventory, Kind.ENERGY, node.upgradeContainer, null, null, data)

		/** Client side: empty containers the server fills. */
		fun client(kind: Kind, id: Int, inventory: Inventory): TransferNodeMenu =
			TransferNodeMenu(
				when (kind) {
					Kind.ITEM -> ModMenuTypes.ITEM_TRANSFER_NODE.get()
					Kind.FLUID -> ModMenuTypes.FLUID_TRANSFER_NODE.get()
					Kind.ENERGY -> ModMenuTypes.ENERGY_TRANSFER_NODE.get()
				},
				id, inventory, kind,
				SimpleContainer(TransferNodeBlockEntity.UPGRADE_CONTAINER_SIZE),
				if (kind == Kind.ENERGY) null else SimpleContainer(1),
				if (kind == Kind.ITEM) SimpleContainer(1) else null,
				IntSyncedData.client(kind.dataSize)
			)
	}

}
