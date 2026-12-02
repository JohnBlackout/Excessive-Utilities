package dev.aaronhowser.mods.excessive_utilities.block_entity.machine

import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.excessive_utilities.item.SpeedUpgradeItem
import dev.aaronhowser.mods.excessive_utilities.menu.simple_machine.SimpleMachineMenu
import dev.aaronhowser.mods.excessive_utilities.registry.ModItemTags
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.loadEnergy
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.loadItems
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.saveEnergy
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.saveItems
import dev.aaronhowser.mods.excessive_utilities.util.IntSyncedData
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Container
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraftforge.energy.EnergyStorage
import net.minecraftforge.items.IItemHandler

/** One input, one output, energy and speed upgrades. Used by the Furnace. */
abstract class SimpleMachineBlockEntity(
	type: BlockEntityType<*>,
	pos: BlockPos,
	blockState: BlockState
) : MachineBlockEntity(type, pos, blockState) {

	override val energyStorage = EnergyStorage(MAX_ENERGY)

	protected val container: ImprovedSimpleContainer =
		object : ImprovedSimpleContainer(this, CONTAINER_SIZE) {
			override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean {
				return when (slot) {
					INPUT_SLOT -> isValidInput(stack)
					UPGRADE_SLOT -> stack.`is`(ModItemTags.SPEED_UPGRADES)
					else -> false
				}
			}
		}

	private val itemHandler: IItemHandler = OutputOnlyItemHandler(container, setOf(OUTPUT_SLOT))
	override fun getItemHandler(direction: Direction?): IItemHandler = itemHandler
	override fun getContainers(): List<Container> = listOf(container)

	protected val containerData: ContainerData =
		object : ContainerData {
			override fun getCount(): Int = CONTAINER_DATA_SIZE
			override fun get(index: Int): Int = when (index) {
				CURRENT_ENERGY_DATA_INDEX -> energyStorage.energyStored
				MAX_ENERGY_DATA_INDEX -> energyStorage.maxEnergyStored
				PROGRESS_DATA_INDEX -> progress
				MAX_PROGRESS_DATA_INDEX -> maxProgress
				else -> -1
			}

			override fun set(index: Int, value: Int) {}
		}

	abstract val litProperty: BooleanProperty
	abstract fun isValidInput(stack: ItemStack): Boolean

	/** What one input currently makes, or empty if there is no recipe for it. */
	protected abstract fun getResult(level: Level, input: ItemStack): ItemStack
	protected abstract fun getFePerTick(): Int
	protected abstract fun getRecipeDuration(): Int

	override fun getGpUsage(): Double {
		val level = level ?: return 0.0
		if (getResult(level, container.getItem(INPUT_SLOT)).isEmpty) return 0.0
		return SpeedUpgradeItem.getGpCost(container.getItem(UPGRADE_SLOT).count)
	}

	protected var progress = 0
		set(value) {
			if (field != value) {
				field = value
				setChanged()
			}
		}

	protected var maxProgress: Int = 0

	protected var didWorkLastTick = false

	override fun serverTick(level: ServerLevel) {
		super.serverTick(level)
		if (isOverloaded()) {
			didWorkLastTick = false
			setActive(litProperty, false)
			return
		}

		val amountSpeedUpgrades = container.getItem(UPGRADE_SLOT).count
		var worked = false
		for (i in 0..amountSpeedUpgrades) {
			stepCraft(level)
			if (didWorkLastTick) worked = true
		}

		setActive(litProperty, worked)
	}

	protected open fun stepCraft(level: ServerLevel) {
		didWorkLastTick = false

		val stackInInput = container.getItem(INPUT_SLOT)
		val result = getResult(level, stackInInput)
		if (result.isEmpty) {
			progress = 0
			maxProgress = 0
			return
		}

		val feRequired = getFePerTick()
		if (energyStorage.energyStored < feRequired) return
		if (!canOutputFit(result)) return

		didWorkLastTick = true

		val recipeDuration = getRecipeDuration()
		maxProgress = recipeDuration

		progress++

		while (progress >= recipeDuration) {
			progress -= recipeDuration

			val newOutput = getResult(level, stackInInput)
			if (newOutput.isEmpty || !canOutputFit(newOutput)) break

			val stackInOutput = container.getItem(OUTPUT_SLOT)
			if (stackInOutput.isEmpty) {
				container.setItem(OUTPUT_SLOT, newOutput)
			} else {
				stackInOutput.grow(newOutput.count)
			}

			stackInInput.shrink(1)
			energyStorage.extractEnergy(feRequired, false)
			container.setChanged()
		}
	}

	protected fun canOutputFit(newOutput: ItemStack): Boolean {
		val stackInOutput = container.getItem(OUTPUT_SLOT)
		if (stackInOutput.isEmpty) return true
		if (!ItemStack.isSameItemSameTags(stackInOutput, newOutput)) return false
		return stackInOutput.count + newOutput.count <= stackInOutput.maxStackSize
	}

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		return SimpleMachineMenu(containerId, playerInventory, container, IntSyncedData.wrap(containerData))
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.putInt(PROGRESS_NBT, progress)
		tag.saveItems(container)
		tag.saveEnergy(ENERGY_NBT, energyStorage)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		progress = tag.getInt(PROGRESS_NBT)
		tag.loadItems(container)
		tag.loadEnergy(ENERGY_NBT, energyStorage)
	}

	companion object {
		const val CONTAINER_SIZE = 3
		const val INPUT_SLOT = 0
		const val OUTPUT_SLOT = 1
		const val UPGRADE_SLOT = 2

		const val CONTAINER_DATA_SIZE = 4
		const val CURRENT_ENERGY_DATA_INDEX = 0
		const val MAX_ENERGY_DATA_INDEX = 1
		const val PROGRESS_DATA_INDEX = 2
		const val MAX_PROGRESS_DATA_INDEX = 3

		const val PROGRESS_NBT = "Progress"
		const val ENERGY_NBT = "Energy"

		const val MAX_ENERGY = 128_000
	}

}
