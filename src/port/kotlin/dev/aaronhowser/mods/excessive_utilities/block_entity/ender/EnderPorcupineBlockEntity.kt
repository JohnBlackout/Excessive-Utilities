package dev.aaronhowser.mods.excessive_utilities.block_entity.ender

import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.menu.ender.EnderPorcupineMenu
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.capabilities.ForgeCapabilities
import net.minecraftforge.common.util.LazyOptional
import net.minecraftforge.energy.IEnergyStorage
import net.minecraftforge.fluids.FluidStack
import net.minecraftforge.fluids.capability.IFluidHandler
import net.minecraftforge.items.IItemHandler
import kotlin.math.absoluteValue

/**
 * Its item, fluid and energy access goes to one block of an area around it, a different block every second
 * (top layer first). Costs GP by how far the current block is.
 */
class EnderPorcupineBlockEntity(
	pos: BlockPos,
	state: BlockState
) : GpDrainBlockEntity(ModBlockEntityTypes.ENDER_PORCUPINE.get(), pos, state), MenuProvider {

	var minimumOffset: BlockPos = BlockPos(-2, -2, -2)
		private set
	var maximumOffset: BlockPos = BlockPos(2, 2, 2)
		private set

	private var allOffsets: List<BlockPos> = computeOffsets()

	private fun computeOffsets(): List<BlockPos> =
		BlockPos.betweenClosed(minimumOffset, maximumOffset).map { it.immutable() }.sortedByDescending { it.y }

	private fun setOffsets(min: BlockPos, max: BlockPos) {
		minimumOffset = clamp(min)
		maximumOffset = clamp(max)
		allOffsets = computeOffsets()
		setChanged()
	}

	private fun clamp(pos: BlockPos): BlockPos = BlockPos(
		pos.x.coerceIn(-MAX_OFFSET, MAX_OFFSET),
		pos.y.coerceIn(-MAX_OFFSET, MAX_OFFSET),
		pos.z.coerceIn(-MAX_OFFSET, MAX_OFFSET)
	)

	fun getCurrentOffset(): BlockPos {
		val volume = allOffsets.size
		if (volume == 0) return BlockPos.ZERO
		val level = level ?: return BlockPos.ZERO
		val step = (level.gameTime / ServerConfig.CONFIG.enderPorcupineMarchTime.get()).toInt()
		return allOffsets[Math.floorMod(step, volume)]
	}

	private fun getLinkedPosition(): BlockPos? {
		val offset = getCurrentOffset()
		if (offset == BlockPos.ZERO) return null
		val linked = blockPos.offset(offset)
		val level = level ?: return null
		if (!level.isLoaded(linked)) return null
		if (level.getBlockState(linked).`is`(ModBlockTags.ENDER_PORCUPINE_BLACKLIST)) return null
		return linked
	}

	private fun <T> target(cap: Capability<T>, side: Direction?): T? {
		val linked = getLinkedPosition() ?: return null
		val blockEntity = level?.getBlockEntity(linked) ?: return null
		if (blockEntity is EnderPorcupineBlockEntity) return null
		return blockEntity.getCapability(cap, side).resolve().orElse(null)
	}

	override fun getGpUsage(): Double {
		val offset = getCurrentOffset()
		return (offset.x.absoluteValue + offset.y.absoluteValue + offset.z.absoluteValue).toDouble()
	}

	private inner class ItemProxy(private val side: Direction?) : IItemHandler {
		private fun t(): IItemHandler? = target(ForgeCapabilities.ITEM_HANDLER, side)
		override fun getSlots(): Int = t()?.slots ?: 0
		override fun getStackInSlot(slot: Int): ItemStack = t()?.getStackInSlot(slot) ?: ItemStack.EMPTY
		override fun insertItem(slot: Int, stack: ItemStack, simulate: Boolean): ItemStack = t()?.insertItem(slot, stack, simulate) ?: stack
		override fun extractItem(slot: Int, amount: Int, simulate: Boolean): ItemStack = t()?.extractItem(slot, amount, simulate) ?: ItemStack.EMPTY
		override fun getSlotLimit(slot: Int): Int = t()?.getSlotLimit(slot) ?: 0
		override fun isItemValid(slot: Int, stack: ItemStack): Boolean = t()?.isItemValid(slot, stack) ?: false
	}

	private inner class FluidProxy(private val side: Direction?) : IFluidHandler {
		private fun t(): IFluidHandler? = target(ForgeCapabilities.FLUID_HANDLER, side)
		override fun getTanks(): Int = t()?.tanks ?: 0
		override fun getFluidInTank(tank: Int): FluidStack = t()?.getFluidInTank(tank) ?: FluidStack.EMPTY
		override fun getTankCapacity(tank: Int): Int = t()?.getTankCapacity(tank) ?: 0
		override fun isFluidValid(tank: Int, stack: FluidStack): Boolean = t()?.isFluidValid(tank, stack) ?: false
		override fun fill(resource: FluidStack, action: IFluidHandler.FluidAction): Int = t()?.fill(resource, action) ?: 0
		override fun drain(resource: FluidStack, action: IFluidHandler.FluidAction): FluidStack = t()?.drain(resource, action) ?: FluidStack.EMPTY
		override fun drain(maxDrain: Int, action: IFluidHandler.FluidAction): FluidStack = t()?.drain(maxDrain, action) ?: FluidStack.EMPTY
	}

	private inner class EnergyProxy(private val side: Direction?) : IEnergyStorage {
		private fun t(): IEnergyStorage? = target(ForgeCapabilities.ENERGY, side)
		override fun receiveEnergy(maxReceive: Int, simulate: Boolean): Int = t()?.receiveEnergy(maxReceive, simulate) ?: 0
		override fun extractEnergy(maxExtract: Int, simulate: Boolean): Int = t()?.extractEnergy(maxExtract, simulate) ?: 0
		override fun getEnergyStored(): Int = t()?.energyStored ?: 0
		override fun getMaxEnergyStored(): Int = t()?.maxEnergyStored ?: 0
		override fun canExtract(): Boolean = t()?.canExtract() ?: false
		override fun canReceive(): Boolean = t()?.canReceive() ?: false
	}

	private val sides: List<Direction?> = listOf(null) + Direction.values()
	private val itemCaps = sides.associateWith { side -> LazyOptional.of<IItemHandler> { ItemProxy(side) } }
	private val fluidCaps = sides.associateWith { side -> LazyOptional.of<IFluidHandler> { FluidProxy(side) } }
	private val energyCaps = sides.associateWith { side -> LazyOptional.of<IEnergyStorage> { EnergyProxy(side) } }

	override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
		if (!isRemoved) {
			when (cap) {
				ForgeCapabilities.ITEM_HANDLER -> return itemCaps.getValue(side).cast()
				ForgeCapabilities.FLUID_HANDLER -> return fluidCaps.getValue(side).cast()
				ForgeCapabilities.ENERGY -> return energyCaps.getValue(side).cast()
			}
		}
		return super.getCapability(cap, side)
	}

	override fun invalidateCaps() {
		super.invalidateCaps()
		(itemCaps.values + fluidCaps.values + energyCaps.values).forEach { it.invalidate() }
	}

	private val containerData: ContainerData =
		object : ContainerData {
			override fun getCount(): Int = CONTAINER_DATA_SIZE

			override fun get(index: Int): Int = when (index) {
				MIN_X_DATA_INDEX -> minimumOffset.x
				MIN_Y_DATA_INDEX -> minimumOffset.y
				MIN_Z_DATA_INDEX -> minimumOffset.z
				MAX_X_DATA_INDEX -> maximumOffset.x
				MAX_Y_DATA_INDEX -> maximumOffset.y
				MAX_Z_DATA_INDEX -> maximumOffset.z
				CURRENT_OFFSET_X_DATA_INDEX -> getCurrentOffset().x
				CURRENT_OFFSET_Y_DATA_INDEX -> getCurrentOffset().y
				CURRENT_OFFSET_Z_DATA_INDEX -> getCurrentOffset().z
				else -> 0
			}

			override fun set(index: Int, value: Int) {
				val min = minimumOffset
				val max = maximumOffset
				when (index) {
					MIN_X_DATA_INDEX -> setOffsets(BlockPos(value, min.y, min.z), max)
					MIN_Y_DATA_INDEX -> setOffsets(BlockPos(min.x, value, min.z), max)
					MIN_Z_DATA_INDEX -> setOffsets(BlockPos(min.x, min.y, value), max)
					MAX_X_DATA_INDEX -> setOffsets(min, BlockPos(value, max.y, max.z))
					MAX_Y_DATA_INDEX -> setOffsets(min, BlockPos(max.x, value, max.z))
					MAX_Z_DATA_INDEX -> setOffsets(min, BlockPos(max.x, max.y, value))
				}
			}
		}

	override fun getDisplayName(): Component = blockState.block.name

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu =
		EnderPorcupineMenu(containerId, containerData, this)

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.putLong(MINIMUM_OFFSET_NBT, minimumOffset.asLong())
		tag.putLong(MAXIMUM_OFFSET_NBT, maximumOffset.asLong())
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		if (tag.contains(MINIMUM_OFFSET_NBT) && tag.contains(MAXIMUM_OFFSET_NBT)) {
			minimumOffset = clamp(BlockPos.of(tag.getLong(MINIMUM_OFFSET_NBT)))
			maximumOffset = clamp(BlockPos.of(tag.getLong(MAXIMUM_OFFSET_NBT)))
			allOffsets = computeOffsets()
		}
	}

	companion object {
		const val MINIMUM_OFFSET_NBT = "MinimumOffset"
		const val MAXIMUM_OFFSET_NBT = "MaximumOffset"
		const val MAX_OFFSET = 64

		const val CONTAINER_DATA_SIZE = 9
		const val MIN_X_DATA_INDEX = 0
		const val MIN_Y_DATA_INDEX = 1
		const val MIN_Z_DATA_INDEX = 2
		const val MAX_X_DATA_INDEX = 3
		const val MAX_Y_DATA_INDEX = 4
		const val MAX_Z_DATA_INDEX = 5
		const val CURRENT_OFFSET_X_DATA_INDEX = 6
		const val CURRENT_OFFSET_Y_DATA_INDEX = 7
		const val CURRENT_OFFSET_Z_DATA_INDEX = 8
	}

}
