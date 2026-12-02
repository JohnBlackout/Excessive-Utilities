package dev.aaronhowser.mods.excessive_utilities.block_entity.machine

import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.excessive_utilities.item.SpeedUpgradeItem
import dev.aaronhowser.mods.excessive_utilities.menu.resonator.ResonatorMenu
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.ResonatorRecipe
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModItemTags
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.loadItems
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.saveItems
import dev.aaronhowser.mods.excessive_utilities.util.IntSyncedData
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.Mth
import net.minecraft.world.Container
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.items.IItemHandler

/** Turns one item into another using only Grid Power (each recipe has its own GP cost), no FE. */
class ResonatorBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : MachineBlockEntity(ModBlockEntityTypes.RESONATOR.get(), pos, blockState) {

	private val container: ImprovedSimpleContainer =
		object : ImprovedSimpleContainer(this, CONTAINER_SIZE) {
			override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean = when (slot) {
				INPUT_SLOT -> true
				UPGRADE_SLOT -> stack.`is`(ModItemTags.SPEED_UPGRADES)
				else -> false
			}
		}

	override fun getContainers(): List<Container> = listOf(container)

	private val itemHandler: IItemHandler = OutputOnlyItemHandler(container, setOf(OUTPUT_SLOT))
	override fun getItemHandler(direction: Direction?): IItemHandler = itemHandler

	override fun getGpUsage(): Double {
		val level = level ?: return 0.0
		val recipe = getRecipe(level) ?: return 0.0
		return recipe.gpCost + SpeedUpgradeItem.getGpCost(getSpeedUpgrades())
	}

	private fun getSpeedUpgrades(): Int = container.getItem(UPGRADE_SLOT).count

	private val containerData: ContainerData =
		object : ContainerData {
			override fun getCount(): Int = CONTAINER_DATA_SIZE
			override fun get(index: Int): Int = when (index) {
				PROGRESS_DATA_INDEX -> progress
				MAX_PROGRESS_DATA_INDEX -> CRAFT_TIME
				GP_HUNDREDTHS_COST_DATA_INDEX -> Mth.ceil(getGpUsage() * 100)
				else -> 0
			}

			override fun set(index: Int, value: Int) {}
		}

	private var progress: Int = 0
		set(value) {
			if (field == value) return
			field = value
			setChanged()
		}

	override fun serverTick(level: ServerLevel) {
		super.serverTick(level)

		val recipe = getRecipe(level)
		if (recipe == null) {
			progress = 0
			return
		}

		if (isOverloaded()) return

		progress += 1 + getSpeedUpgrades()

		while (progress >= CRAFT_TIME) {
			val current = getRecipe(level) ?: break
			craftItem(level, current)
			progress -= CRAFT_TIME
		}
	}

	private fun craftItem(level: ServerLevel, recipe: ResonatorRecipe) {
		val recipeOutput = recipe.getResultItem(level.registryAccess()).copy()
		val stackInOutput = container.getItem(OUTPUT_SLOT)
		if (!stackInOutput.isEmpty) {
			stackInOutput.grow(recipeOutput.count)
		} else {
			container.setItem(OUTPUT_SLOT, recipeOutput)
		}

		container.getItem(INPUT_SLOT).shrink(1)
		container.setChanged()
	}

	/** The recipe for the current input, if its output still fits. */
	fun getRecipe(level: Level): ResonatorRecipe? {
		val recipe = ResonatorRecipe.getRecipe(level, container.getItem(INPUT_SLOT)) ?: return null

		val stackInOutput = container.getItem(OUTPUT_SLOT)
		if (stackInOutput.isEmpty) return recipe

		val recipeOutput = recipe.getResultItem(level.registryAccess())
		val outputCanFit = ItemStack.isSameItemSameTags(stackInOutput, recipeOutput)
				&& stackInOutput.count + recipeOutput.count <= stackInOutput.maxStackSize

		return if (outputCanFit) recipe else null
	}

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		return ResonatorMenu(containerId, playerInventory, container, IntSyncedData.wrap(containerData))
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.saveItems(container)
		tag.putInt(PROGRESS_NBT, progress)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		tag.loadItems(container)
		progress = tag.getInt(PROGRESS_NBT)
	}

	companion object {
		const val PROGRESS_NBT = "Progress"

		const val CONTAINER_SIZE = 3
		const val INPUT_SLOT = 0
		const val OUTPUT_SLOT = 1
		const val UPGRADE_SLOT = 2

		const val CONTAINER_DATA_SIZE = 3
		const val PROGRESS_DATA_INDEX = 0
		const val MAX_PROGRESS_DATA_INDEX = 1
		const val GP_HUNDREDTHS_COST_DATA_INDEX = 2 // GP cost * 100, because container data only holds ints

		const val CRAFT_TIME = 20 * 10
	}

}
