package dev.aaronhowser.mods.excessive_utilities.block_entity

import dev.aaronhowser.mods.aaron.container.ContainerContainer
import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.menu.qed.QedMenu
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.QedRecipe
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.loadItems
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.saveItems
import dev.aaronhowser.mods.excessive_utilities.util.IntSyncedData
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Container
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.capabilities.ForgeCapabilities
import net.minecraftforge.common.util.LazyOptional
import net.minecraftforge.items.IItemHandler
import net.minecraftforge.items.wrapper.InvWrapper

/**
 * Crafts its 3x3 grid into the output without energy: each Ender Flux Crystal within range adds one tick of
 * progress per tick.
 */
class QedBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : BlockEntity(ModBlockEntityTypes.QED.get(), pos, blockState), ContainerContainer, MenuProvider {

	private val container: ImprovedSimpleContainer =
		object : ImprovedSimpleContainer(this, CONTAINER_SIZE) {
			override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean = slot != OUTPUT_SLOT
		}

	override fun getContainers(): List<Container> = listOf(container)

	// Pipes take only the output.
	private val itemHandler: IItemHandler =
		object : InvWrapper(container) {
			override fun extractItem(slot: Int, amount: Int, simulate: Boolean): ItemStack =
				if (slot == OUTPUT_SLOT) super.extractItem(slot, amount, simulate) else ItemStack.EMPTY

			override fun insertItem(slot: Int, stack: ItemStack, simulate: Boolean): ItemStack = stack
		}

	private val itemLazy: LazyOptional<IItemHandler> = LazyOptional.of { itemHandler }

	override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
		if (!isRemoved && cap == ForgeCapabilities.ITEM_HANDLER) return itemLazy.cast()
		return super.getCapability(cap, side)
	}

	override fun invalidateCaps() {
		super.invalidateCaps()
		itemLazy.invalidate()
	}

	private var amountNearbyCrystals = 0
	private var progress = 0
		set(value) {
			if (field != value) {
				field = value
				setChanged()
			}
		}

	private var maxProgress = 0

	private fun serverTick(level: ServerLevel) {
		if (level.gameTime % 60 == 0L) {
			updateNearbyCrystals(level)
		}

		val recipe = getRecipe(level)
		if (recipe == null) {
			progress = 0
			maxProgress = 0
			return
		}

		if (!canOutputFit(level, recipe)) return

		maxProgress = recipe.crystalTicks
		progress += amountNearbyCrystals

		while (progress >= maxProgress) {
			val newOutput = recipe.getResultItem(level.registryAccess())
			val stackInOutput = container.getItem(OUTPUT_SLOT)
			if (stackInOutput.isEmpty) {
				container.setItem(OUTPUT_SLOT, newOutput)
			} else {
				if (!ItemStack.isSameItemSameTags(stackInOutput, newOutput)) break
				if (stackInOutput.count + newOutput.count > stackInOutput.maxStackSize) break
				stackInOutput.grow(newOutput.count)
			}

			for (i in 0 until 9) {
				container.getItem(i).shrink(1)
			}
			container.setChanged()

			progress -= maxProgress
			if (getRecipe(level) !== recipe) {
				progress = 0
				break
			}
		}
	}

	private fun grid(): List<ItemStack> = (0 until 9).map { container.getItem(it) }

	private var recipeCache: QedRecipe? = null

	private fun getRecipe(level: Level): QedRecipe? {
		val grid = grid()
		val cache = recipeCache
		if (cache != null && cache.matches(grid, level)) return cache

		val recipe = QedRecipe.getRecipe(level, grid)
		recipeCache = recipe
		return recipe
	}

	private fun canOutputFit(level: ServerLevel, recipe: QedRecipe): Boolean {
		val stackInOutput = container.getItem(OUTPUT_SLOT)
		if (stackInOutput.isEmpty) return true

		val newOutput = recipe.getResultItem(level.registryAccess())
		if (!ItemStack.isSameItemSameTags(stackInOutput, newOutput)) return false
		return stackInOutput.count + newOutput.count <= stackInOutput.maxStackSize
	}

	/** Counts the Ender Flux Crystals within the configured radius (every 3 seconds and when opened). */
	fun updateNearbyCrystals(level: ServerLevel) {
		val radius = ServerConfig.CONFIG.qedRadius.get()
		val crystal = ModBlocks.ENDER_FLUX_CRYSTAL.get()
		amountNearbyCrystals = BlockPos.betweenClosed(
			blockPos.offset(-radius, -radius, -radius),
			blockPos.offset(radius, radius, radius)
		).count { level.getBlockState(it).`is`(crystal) }
	}

	private val containerData =
		object : ContainerData {
			override fun getCount(): Int = CONTAINER_DATA_SIZE
			override fun get(index: Int): Int = when (index) {
				CURRENT_PROGRESS_DATA_INDEX -> progress
				MAX_PROGRESS_DATA_INDEX -> maxProgress
				AMOUNT_NEARBY_CRYSTALS_DATA_INDEX -> amountNearbyCrystals
				else -> 0
			}

			override fun set(index: Int, value: Int) {}
		}

	override fun getDisplayName(): Component = blockState.block.name

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		return QedMenu(containerId, playerInventory, container, IntSyncedData.wrap(containerData))
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.putInt(PROGRESS_NBT, progress)
		tag.saveItems(container)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		progress = tag.getInt(PROGRESS_NBT)
		tag.loadItems(container)
	}

	companion object {
		const val OUTPUT_SLOT = 9
		const val CONTAINER_SIZE = 10

		const val CONTAINER_DATA_SIZE = 3
		const val CURRENT_PROGRESS_DATA_INDEX = 0
		const val MAX_PROGRESS_DATA_INDEX = 1
		const val AMOUNT_NEARBY_CRYSTALS_DATA_INDEX = 2

		const val PROGRESS_NBT = "Progress"

		fun tick(level: Level, blockPos: BlockPos, blockState: BlockState, blockEntity: QedBlockEntity) {
			if (level is ServerLevel) blockEntity.serverTick(level)
		}
	}

}
