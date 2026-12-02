package dev.aaronhowser.mods.excessive_utilities.block_entity.machine

import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.excessive_utilities.block.machine.EnchanterBlock
import dev.aaronhowser.mods.excessive_utilities.item.SpeedUpgradeItem
import dev.aaronhowser.mods.excessive_utilities.menu.enchanter.EnchanterMenu
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.EnchanterRecipe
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
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.EnchantmentTableBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.energy.EnergyStorage
import net.minecraftforge.items.IItemHandler

/** Combines two inputs into an output, with energy, when there are enough bookshelves around (like an enchanting table). */
class EnchanterBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : MachineBlockEntity(ModBlockEntityTypes.ENCHANTER.get(), pos, blockState) {

	override val energyStorage = EnergyStorage(100_000)

	private val container: ImprovedSimpleContainer =
		object : ImprovedSimpleContainer(this, CONTAINER_SIZE) {
			override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean = when (slot) {
				LEFT_INPUT_SLOT, RIGHT_INPUT_SLOT -> true
				UPGRADE_SLOT -> stack.`is`(ModItemTags.SPEED_UPGRADES)
				else -> false
			}
		}

	override fun getContainers(): List<Container> = listOf(container)

	private val itemHandler: IItemHandler = OutputOnlyItemHandler(container, setOf(OUTPUT_SLOT))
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
	private var currentEnchantingPower: Float = 0f

	override fun serverTick(level: ServerLevel) {
		super.serverTick(level)
		if (isOverloaded()) {
			setActive(EnchanterBlock.ENABLED, false)
			return
		}

		if (level.gameTime % 20 == 0L) {
			currentEnchantingPower = getCurrentEnchantingLevel(level)
		}

		val recipe = getRecipe()
		if (recipe == null) {
			progress = 0
			maxProgress = 0
			setActive(EnchanterBlock.ENABLED, false)
			return
		}

		val fePerTick = recipe.fePerTick
		val speedUpgrades = container.getItem(UPGRADE_SLOT).count
		val duration = recipe.ticks

		var success = false

		if (currentEnchantingPower >= recipe.enchantingPower) {
			for (i in 0 until speedUpgrades + 1) {
				if (energyStorage.energyStored < fePerTick) break
				if (getRecipe() == null) break

				progress++
				energyStorage.extractEnergy(fePerTick, false)

				while (progress >= duration && getRecipe() != null) {
					craftRecipe(level, recipe)
					progress -= duration
				}

				success = true
			}
		}

		setActive(EnchanterBlock.ENABLED, success)
	}

	private fun craftRecipe(level: ServerLevel, recipe: EnchanterRecipe) {
		container.getItem(LEFT_INPUT_SLOT).shrink(recipe.leftIngredient.count())
		container.getItem(RIGHT_INPUT_SLOT).shrink(recipe.rightIngredient.count())

		val outputStack = container.getItem(OUTPUT_SLOT)
		val resultStack = recipe.getResultItem(level.registryAccess()).copy()

		if (!outputStack.isEmpty) {
			outputStack.grow(resultStack.count)
		} else {
			container.setItem(OUTPUT_SLOT, resultStack)
		}

		container.setChanged()
	}

	private var recipeCache: EnchanterRecipe? = null

	private fun getRecipe(): EnchanterRecipe? {
		val level = level ?: return null

		val leftStack = container.getItem(LEFT_INPUT_SLOT)
		val rightStack = container.getItem(RIGHT_INPUT_SLOT)

		var recipe = recipeCache?.takeIf { it.matches(leftStack, rightStack) }
			?: EnchanterRecipe.getRecipe(level, leftStack, rightStack)

		if (recipe != null) {
			val stackInOutput = container.getItem(OUTPUT_SLOT)
			val recipeOutput = recipe.output
			if (!stackInOutput.isEmpty) {
				val fits = ItemStack.isSameItemSameTags(stackInOutput, recipeOutput)
						&& stackInOutput.count + recipeOutput.count <= stackInOutput.maxStackSize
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
			maxProgress = recipe.ticks
		}

		return recipe
	}

	/** Enchanting power of the bookshelves around it, counted like the enchanting table does. */
	fun getCurrentEnchantingLevel(level: Level): Float {
		var power = 0f

		for (offset in EnchantmentTableBlock.BOOKSHELF_OFFSETS) {
			if (!EnchantmentTableBlock.isValidBookShelf(level, blockPos, offset)) continue

			val offsetPos = blockPos.offset(offset)
			power += level.getBlockState(offsetPos).getEnchantPowerBonus(level, offsetPos)
		}

		return power
	}

	private val containerData: ContainerData =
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

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		return EnchanterMenu(containerId, playerInventory, container, IntSyncedData.wrap(containerData))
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
		const val LEFT_INPUT_SLOT = 0
		const val RIGHT_INPUT_SLOT = 1
		const val OUTPUT_SLOT = 2
		const val UPGRADE_SLOT = 3

		const val CONTAINER_DATA_SIZE = 4
		const val CURRENT_ENERGY_DATA_INDEX = 0
		const val MAX_ENERGY_DATA_INDEX = 1
		const val PROGRESS_DATA_INDEX = 2
		const val MAX_PROGRESS_DATA_INDEX = 3
	}

}
