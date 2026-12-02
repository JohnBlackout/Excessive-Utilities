package dev.aaronhowser.mods.excessive_utilities.block_entity.machine

import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.excessive_utilities.block.machine.CrusherBlock
import dev.aaronhowser.mods.excessive_utilities.item.SpeedUpgradeItem
import dev.aaronhowser.mods.excessive_utilities.menu.crusher.CrusherMenu
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.CrusherRecipe
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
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
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.energy.EnergyStorage
import net.minecraftforge.items.IItemHandler

/** Crushes one input into a primary output and, by chance, a secondary output. */
class CrusherBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : MachineBlockEntity(ModBlockEntityTypes.CRUSHER.get(), pos, blockState) {

	override val energyStorage = EnergyStorage(100_000)

	private val container: ImprovedSimpleContainer =
		object : ImprovedSimpleContainer(this, CONTAINER_SIZE) {
			override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean = when (slot) {
				INPUT_SLOT -> true
				UPGRADE_SLOT -> stack.`is`(ModItemTags.SPEED_UPGRADES)
				else -> false
			}
		}

	override fun getContainers(): List<Container> = listOf(container)

	private val itemHandler: IItemHandler = OutputOnlyItemHandler(container, setOf(PRIMARY_OUTPUT_SLOT, SECONDARY_OUTPUT_SLOT))
	override fun getItemHandler(direction: Direction?): IItemHandler = itemHandler

	override fun getGpUsage(): Double {
		if (recipeCache == null) return 0.0
		return SpeedUpgradeItem.getGpCost(container.getItem(UPGRADE_SLOT).count)
	}

	private var progress: Int = 0
		set(value) {
			if (field == value) return
			field = value
			setChanged()
		}

	private var maxProgress: Int = 0

	override fun serverTick(level: ServerLevel) {
		super.serverTick(level)
		if (isOverloaded()) {
			setActive(CrusherBlock.ENABLED, false)
			return
		}

		val recipe = getRecipe()
		if (recipe == null) {
			progress = 0
			setActive(CrusherBlock.ENABLED, false)
			return
		}

		val fePerTick = recipe.fePerTick
		val speedUpgrades = container.getItem(UPGRADE_SLOT).count
		maxProgress = recipe.ticks

		var success = false

		for (i in 0 until speedUpgrades + 1) {
			if (energyStorage.energyStored < fePerTick) break
			if (getRecipe() == null) break

			progress++
			energyStorage.extractEnergy(fePerTick, false)

			while (progress >= maxProgress && getRecipe() != null) {
				craftRecipe(level, recipe)
				progress -= maxProgress
			}

			success = true
		}

		setActive(CrusherBlock.ENABLED, success)
	}

	private fun craftRecipe(level: ServerLevel, recipe: CrusherRecipe) {
		container.getItem(INPUT_SLOT).shrink(1)

		val primaryOutputStack = recipe.getPrimaryOutput()
		val stackInOutput = container.getItem(PRIMARY_OUTPUT_SLOT)
		if (!stackInOutput.isEmpty) {
			stackInOutput.grow(primaryOutputStack.count)
		} else {
			container.setItem(PRIMARY_OUTPUT_SLOT, primaryOutputStack)
		}

		val secondaryOutputStack = recipe.getSecondaryOutput()
		if (!secondaryOutputStack.isEmpty && level.random.nextFloat() < recipe.secondaryChance) {
			val stackInSecondaryOutput = container.getItem(SECONDARY_OUTPUT_SLOT)

			if (stackInSecondaryOutput.isEmpty) {
				container.setItem(SECONDARY_OUTPUT_SLOT, secondaryOutputStack)
			} else if (ItemStack.isSameItemSameTags(stackInSecondaryOutput, secondaryOutputStack)) {
				val amountCanFit = stackInSecondaryOutput.maxStackSize - stackInSecondaryOutput.count
				if (amountCanFit > 0) {
					stackInSecondaryOutput.grow(secondaryOutputStack.count.coerceAtMost(amountCanFit))
				}
			}
		}

		container.setChanged()
	}

	private var recipeCache: CrusherRecipe? = null

	/** The recipe for the current input, if its primary output still fits. */
	private fun getRecipe(): CrusherRecipe? {
		val level = level ?: return null
		val input = container.getItem(INPUT_SLOT)

		var recipe = recipeCache?.takeIf { it.matches(input) } ?: CrusherRecipe.getRecipe(level, input)

		if (recipe != null) {
			val stackInPrimaryOutput = container.getItem(PRIMARY_OUTPUT_SLOT)
			val recipeOutput = recipe.getPrimaryOutput()
			if (!stackInPrimaryOutput.isEmpty) {
				val fits = ItemStack.isSameItemSameTags(stackInPrimaryOutput, recipeOutput)
						&& stackInPrimaryOutput.count + recipeOutput.count <= stackInPrimaryOutput.maxStackSize
				if (!fits) recipe = null
			}
		}

		if (recipe == null) {
			recipeCache = null
			return null
		}

		if (recipe.id != recipeCache?.id) {
			recipeCache = recipe
			progress = 0
		}

		return recipe
	}

	private val containerData: ContainerData =
		object : ContainerData {
			override fun getCount(): Int = CONTAINER_DATA_SIZE
			override fun get(index: Int): Int = when (index) {
				CURRENT_ENERGY_DATA_INDEX -> energyStorage.energyStored
				MAX_ENERGY_DATA_INDEX -> energyStorage.maxEnergyStored
				PROGRESS_DATA_INDEX -> progress
				MAX_PROGRESS_DATA_INDEX -> maxProgress
				else -> 0
			}

			override fun set(index: Int, value: Int) {}
		}

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		return CrusherMenu(containerId, playerInventory, container, IntSyncedData.wrap(containerData))
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.saveEnergy(ENERGY_NBT, energyStorage)
		tag.saveItems(container)
		tag.putInt(PROGRESS_NBT, progress)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		tag.loadEnergy(ENERGY_NBT, energyStorage)
		tag.loadItems(container)
		progress = tag.getInt(PROGRESS_NBT)
	}

	companion object {
		const val PROGRESS_NBT = "Progress"
		const val ENERGY_NBT = "Energy"

		const val CONTAINER_SIZE = 4
		const val INPUT_SLOT = 0
		const val PRIMARY_OUTPUT_SLOT = 1
		const val SECONDARY_OUTPUT_SLOT = 2
		const val UPGRADE_SLOT = 3

		const val CONTAINER_DATA_SIZE = 4
		const val CURRENT_ENERGY_DATA_INDEX = 0
		const val MAX_ENERGY_DATA_INDEX = 1
		const val PROGRESS_DATA_INDEX = 2
		const val MAX_PROGRESS_DATA_INDEX = 3
	}

}
