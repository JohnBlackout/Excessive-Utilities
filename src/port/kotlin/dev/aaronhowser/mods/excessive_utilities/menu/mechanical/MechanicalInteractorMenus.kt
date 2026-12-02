package dev.aaronhowser.mods.excessive_utilities.menu.mechanical

import dev.aaronhowser.mods.aaron.menu.MenuWithInventory
import dev.aaronhowser.mods.excessive_utilities.block_entity.mechanical.MechanicalInteractorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.mechanical.MechanicalMinerBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.mechanical.MechanicalUserBlockEntity
import dev.aaronhowser.mods.excessive_utilities.menu.ContainerSlot
import dev.aaronhowser.mods.excessive_utilities.registry.ModItemTags
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.inventory.SimpleContainerData
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

/**
 * The buttons go through vanilla's menu button packet: id = button * 2, plus 1 when Shift was held
 * (Shift cycles backwards). On the server the data is the block entity's, so setting it changes the machine.
 */
abstract class BaseMechanicalInteractorMenu(
	menuType: MenuType<*>,
	containerId: Int,
	playerInventory: Inventory,
	protected val machineContainer: Container,
	val machineData: ContainerData
) : MenuWithInventory(menuType, containerId, playerInventory) {

	val redstoneMode: MechanicalInteractorBlockEntity.RedstoneMode
		get() = MechanicalInteractorBlockEntity.RedstoneMode.fromOrdinal(
			machineData.get(MechanicalInteractorBlockEntity.REDSTONE_MODE_DATA_INDEX)
		)

	override fun addContainerSlots() {
		for (row in 0 until 3) for (column in 0 until 3) {
			addSlot(ContainerSlot(machineContainer, column + row * 3, 62 + column * 18, 43 + row * 18))
		}
		addSlot(ContainerSlot(machineContainer, MechanicalInteractorBlockEntity.UPGRADE_SLOT, 153, 5))
	}

	final override fun clickMenuButton(player: Player, id: Int): Boolean {
		return handleButtonPressed(id / 2, id % 2 == 1)
	}

	protected open fun handleButtonPressed(buttonId: Int, isShiftDown: Boolean): Boolean {
		if (buttonId != CYCLE_REDSTONE_MODE_BUTTON) return false
		val step = if (isShiftDown) -1 else 1
		machineData.set(MechanicalInteractorBlockEntity.REDSTONE_MODE_DATA_INDEX, redstoneMode.ordinal + step)
		return true
	}

	override fun quickMoveStack(player: Player, clickedSlotIndex: Int): ItemStack {
		val clickedSlot = slots.getOrNull(clickedSlotIndex)
		if (clickedSlot == null || !clickedSlot.hasItem()) return ItemStack.EMPTY

		val clickedStack = clickedSlot.item
		val originalStack = clickedStack.copy()
		val moved = if (isPlayerInventorySlot(clickedSlotIndex)) {
			movePlayerStack(clickedStack, clickedSlotIndex)
		} else {
			moveItemStackTo(clickedStack, 0, PLAYER_INVENTORY_SLOT_COUNT, true)
		}
		if (!moved) return ItemStack.EMPTY

		if (clickedStack.isEmpty) clickedSlot.setByPlayer(ItemStack.EMPTY) else clickedSlot.setChanged()

		if (clickedStack.count == originalStack.count) return ItemStack.EMPTY
		clickedSlot.onTake(player, clickedStack)
		return originalStack
	}

	// Speed upgrades to their slot, the machine's own items to theirs, the rest to the 3x3 inventory.
	private fun movePlayerStack(stack: ItemStack, clickedSlotIndex: Int): Boolean {
		if (stack.`is`(ModItemTags.SPEED_UPGRADES) && moveItemStackTo(stack, UPGRADE_MENU_SLOT, UPGRADE_MENU_SLOT + 1, false)) return true
		if (moveMachineSpecificStack(stack)) return true
		if (moveItemStackTo(stack, FIRST_INVENTORY_MENU_SLOT, UPGRADE_MENU_SLOT, false)) return true

		return if (clickedSlotIndex < HOTBAR_START_INDEX) {
			moveItemStackTo(stack, HOTBAR_START_INDEX, PLAYER_INVENTORY_SLOT_COUNT, false)
		} else {
			moveItemStackTo(stack, 0, HOTBAR_START_INDEX, false)
		}
	}

	protected open fun moveMachineSpecificStack(stack: ItemStack): Boolean = false

	override fun stillValid(player: Player): Boolean = machineContainer.stillValid(player)

	companion object {
		const val CYCLE_REDSTONE_MODE_BUTTON = 0

		const val FIRST_INVENTORY_MENU_SLOT = 36
		const val UPGRADE_MENU_SLOT = FIRST_INVENTORY_MENU_SLOT + MechanicalInteractorBlockEntity.INVENTORY_SIZE
		const val FIRST_MACHINE_SPECIFIC_MENU_SLOT = UPGRADE_MENU_SLOT + 1

		fun buttonId(button: Int, shift: Boolean): Int = button * 2 + if (shift) 1 else 0
	}

}

class MechanicalMinerMenu(
	containerId: Int,
	playerInventory: Inventory,
	machineContainer: Container,
	machineData: ContainerData
) : BaseMechanicalInteractorMenu(ModMenuTypes.MECHANICAL_MINER.get(), containerId, playerInventory, machineContainer, machineData) {

	constructor(containerId: Int, playerInventory: Inventory) :
			this(
				containerId,
				playerInventory,
				SimpleContainer(MechanicalMinerBlockEntity.CONTAINER_SIZE),
				SimpleContainerData(MechanicalMinerBlockEntity.MENU_DATA_SIZE)
			)

	init {
		checkContainerSize(machineContainer, MechanicalMinerBlockEntity.CONTAINER_SIZE)
		checkContainerDataCount(machineData, MechanicalMinerBlockEntity.MENU_DATA_SIZE)
		addSlots(117)
		addDataSlots(machineData)
	}

	override fun addContainerSlots() {
		super.addContainerSlots()
		addSlot(ContainerSlot(machineContainer, MechanicalMinerBlockEntity.ENCHANTMENT_SLOT, 135, 5))
	}

	override fun moveMachineSpecificStack(stack: ItemStack): Boolean {
		if (!stack.`is`(Items.ENCHANTED_BOOK)) return false
		return moveItemStackTo(stack, FIRST_MACHINE_SPECIFIC_MENU_SLOT, FIRST_MACHINE_SPECIFIC_MENU_SLOT + 1, false)
	}

}

class MechanicalUserMenu(
	containerId: Int,
	playerInventory: Inventory,
	machineContainer: Container,
	machineData: ContainerData
) : BaseMechanicalInteractorMenu(ModMenuTypes.MECHANICAL_USER.get(), containerId, playerInventory, machineContainer, machineData) {

	constructor(containerId: Int, playerInventory: Inventory) :
			this(
				containerId,
				playerInventory,
				SimpleContainer(MechanicalInteractorBlockEntity.BASE_CONTAINER_SIZE),
				SimpleContainerData(MechanicalUserBlockEntity.MENU_DATA_SIZE)
			)

	init {
		checkContainerSize(machineContainer, MechanicalInteractorBlockEntity.BASE_CONTAINER_SIZE)
		checkContainerDataCount(machineData, MechanicalUserBlockEntity.MENU_DATA_SIZE)
		addSlots(159)
		addDataSlots(machineData)
	}

	val interactionMode: MechanicalUserBlockEntity.InteractionMode
		get() = MechanicalUserBlockEntity.InteractionMode.fromOrdinal(machineData.get(MechanicalUserBlockEntity.INTERACTION_MODE_DATA_INDEX))

	val isLeftClick: Boolean get() = machineData.get(MechanicalUserBlockEntity.IS_LEFT_CLICK_DATA_INDEX) != 0
	val useUpperLeftSlotOnly: Boolean get() = machineData.get(MechanicalUserBlockEntity.USE_UPPER_LEFT_SLOT_ONLY_DATA_INDEX) != 0
	val isSneaking: Boolean get() = machineData.get(MechanicalUserBlockEntity.SNEAKING_DATA_INDEX) != 0

	private fun toggle(index: Int) {
		machineData.set(index, if (machineData.get(index) != 0) 0 else 1)
	}

	override fun handleButtonPressed(buttonId: Int, isShiftDown: Boolean): Boolean {
		when (buttonId) {
			CYCLE_INTERACTION_MODE_BUTTON -> machineData.set(
				MechanicalUserBlockEntity.INTERACTION_MODE_DATA_INDEX,
				interactionMode.ordinal + if (isShiftDown) -1 else 1
			)

			TOGGLE_LEFT_CLICK_BUTTON -> toggle(MechanicalUserBlockEntity.IS_LEFT_CLICK_DATA_INDEX)
			TOGGLE_UPPER_LEFT_SLOT_ONLY_BUTTON -> toggle(MechanicalUserBlockEntity.USE_UPPER_LEFT_SLOT_ONLY_DATA_INDEX)
			TOGGLE_SNEAKING_BUTTON -> toggle(MechanicalUserBlockEntity.SNEAKING_DATA_INDEX)
			else -> return super.handleButtonPressed(buttonId, isShiftDown)
		}
		return true
	}

	companion object {
		const val CYCLE_INTERACTION_MODE_BUTTON = 1
		const val TOGGLE_LEFT_CLICK_BUTTON = 2
		const val TOGGLE_UPPER_LEFT_SLOT_ONLY_BUTTON = 3
		const val TOGGLE_SNEAKING_BUTTON = 4
	}

}
