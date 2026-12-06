package dev.aaronhowser.mods.excessive_utilities.block_entity.storage

import dev.aaronhowser.mods.aaron.container.ContainerContainer
import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.excessive_utilities.menu.single_slot.SingleSlotMenu
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.loadItems
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.saveItems
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.Container
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ChestMenu
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.SimpleContainer
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.capabilities.ForgeCapabilities
import net.minecraftforge.common.util.LazyOptional
import net.minecraftforge.energy.IEnergyStorage
import net.minecraftforge.fluids.FluidStack
import net.minecraftforge.fluids.capability.IFluidHandler
import net.minecraftforge.items.IItemHandler
import net.minecraftforge.items.wrapper.InvWrapper

/** A block entity with one item container, saved to NBT and exposed to pipes. */
abstract class ContainerBlockEntity(
	type: BlockEntityType<*>,
	pos: BlockPos,
	blockState: BlockState,
	size: Int
) : BlockEntity(type, pos, blockState), MenuProvider, ContainerContainer {

	val container = ImprovedSimpleContainer(this, size)
	override fun getContainers(): List<Container> = listOf(container)

	protected open val itemHandler: IItemHandler by lazy { InvWrapper(container) }
	private val itemLazy: LazyOptional<IItemHandler> = LazyOptional.of { itemHandler }

	override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
		if (!isRemoved && cap == ForgeCapabilities.ITEM_HANDLER) return itemLazy.cast()
		return super.getCapability(cap, side)
	}

	override fun invalidateCaps() {
		super.invalidateCaps()
		itemLazy.invalidate()
	}

	override fun getDisplayName(): Component = blockState.block.name

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.saveItems(container)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		tag.loadItems(container)
	}

}

/** One slot. */
class MiniChestBlockEntity(pos: BlockPos, blockState: BlockState) :
	ContainerBlockEntity(ModBlockEntityTypes.MINI_CHEST.get(), pos, blockState, 1) {

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu =
		SingleSlotMenu(containerId, playerInventory, container)
}

/** Three rows, like a chest, but a full block that does not need air above it. */
class SlightlyLargerChestBlockEntity(pos: BlockPos, blockState: BlockState) :
	ContainerBlockEntity(ModBlockEntityTypes.SLIGHTLY_LARGER_CHEST.get(), pos, blockState, 9 * 3) {

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu =
		ChestMenu.threeRows(containerId, playerInventory, container)
}

/** Holds one item and gives out endless copies of it to pipes and hoppers. */
class CreativeChestBlockEntity(pos: BlockPos, blockState: BlockState) :
	ContainerBlockEntity(ModBlockEntityTypes.CREATIVE_CHEST.get(), pos, blockState, 1), LidBlockEntity {

	// Lid animation and chest sounds (the 1.21 original has none)
	override val lid = ChestLid(this)

	override fun triggerEvent(id: Int, type: Int): Boolean = lid.triggerEvent(id, type) || super.triggerEvent(id, type)

	override val itemHandler: IItemHandler by lazy {
		object : InvWrapper(container) {
			override fun insertItem(slot: Int, stack: ItemStack, simulate: Boolean): ItemStack = stack
			override fun extractItem(slot: Int, amount: Int, simulate: Boolean): ItemStack {
				val stackInSlot = container.getItem(slot)
				return stackInSlot.copyWithCount(minOf(amount, stackInSlot.maxStackSize))
			}
		}
	}

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		lid.onOpen(player)
		return object : SingleSlotMenu(containerId, playerInventory, container) {
			override fun removed(player: Player) {
				super.removed(player)
				if (!player.level().isClientSide) lid.onClose(player)
			}
		}
	}
}

/**
 * Deletes every item put in (by pipes, or by hand in its screen). The item filter slot of the original
 * comes with the filters.
 */
class TrashCanBlockEntity(pos: BlockPos, blockState: BlockState) :
	BlockEntity(ModBlockEntityTypes.TRASH_CAN.get(), pos, blockState), MenuProvider, LidBlockEntity {

	// Only the chest version has a lid (drawn by ChestLidRenderer).
	override val lid = ChestLid(this)

	var isChest: Boolean = false
		set(value) {
			field = value
			setChanged()
		}

	private val itemHandler: IItemHandler =
		object : IItemHandler {
			override fun getSlots(): Int = 27
			override fun getStackInSlot(slot: Int): ItemStack = ItemStack.EMPTY
			override fun extractItem(slot: Int, amount: Int, simulate: Boolean): ItemStack = ItemStack.EMPTY
			override fun getSlotLimit(slot: Int): Int = 64
			override fun isItemValid(slot: Int, stack: ItemStack): Boolean = true
			override fun insertItem(slot: Int, stack: ItemStack, simulate: Boolean): ItemStack = ItemStack.EMPTY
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

	override fun getDisplayName(): Component = blockState.block.name

	// Items put in the screen are in a temporary container that is thrown away when it closes.
	// The chest version opens its lid and sounds like a chest.
	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		if (!isChest) return ChestMenu.oneRow(containerId, playerInventory)

		lid.onOpen(player)
		return object : ChestMenu(MenuType.GENERIC_9x3, containerId, playerInventory, SimpleContainer(27), 3) {
			override fun removed(player: Player) {
				super.removed(player)
				if (!player.level().isClientSide) lid.onClose(player)
			}
		}
	}

	override fun triggerEvent(id: Int, type: Int): Boolean = lid.triggerEvent(id, type) || super.triggerEvent(id, type)

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.putBoolean(IS_CHEST_TAG, isChest)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		isChest = tag.getBoolean(IS_CHEST_TAG)
	}

	companion object {
		const val IS_CHEST_TAG = "IsChest"
	}
}

/** Deletes every fluid piped in. */
class FluidTrashCanBlockEntity(pos: BlockPos, blockState: BlockState) :
	BlockEntity(ModBlockEntityTypes.FLUID_TRASH_CAN.get(), pos, blockState) {

	private val fluidHandler: IFluidHandler =
		object : IFluidHandler {
			override fun getTanks(): Int = 1
			override fun getFluidInTank(tank: Int): FluidStack = FluidStack.EMPTY
			override fun getTankCapacity(tank: Int): Int = Int.MAX_VALUE
			override fun fill(resource: FluidStack, action: IFluidHandler.FluidAction): Int = resource.amount
			override fun drain(resource: FluidStack, action: IFluidHandler.FluidAction): FluidStack = FluidStack.EMPTY
			override fun drain(maxDrain: Int, action: IFluidHandler.FluidAction): FluidStack = FluidStack.EMPTY
			override fun isFluidValid(tank: Int, stack: FluidStack): Boolean = true
		}

	private val fluidLazy: LazyOptional<IFluidHandler> = LazyOptional.of { fluidHandler }

	override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
		if (!isRemoved && cap == ForgeCapabilities.FLUID_HANDLER) return fluidLazy.cast()
		return super.getCapability(cap, side)
	}

	override fun invalidateCaps() {
		super.invalidateCaps()
		fluidLazy.invalidate()
	}
}

/** Accepts and deletes any amount of energy. */
class EnergyTrashCanBlockEntity(pos: BlockPos, blockState: BlockState) :
	BlockEntity(ModBlockEntityTypes.ENERGY_TRASH_CAN.get(), pos, blockState) {

	private val energyStorage: IEnergyStorage =
		object : IEnergyStorage {
			override fun receiveEnergy(toReceive: Int, simulate: Boolean): Int = toReceive
			override fun extractEnergy(toExtract: Int, simulate: Boolean): Int = 0
			override fun getEnergyStored(): Int = 0
			override fun getMaxEnergyStored(): Int = Int.MAX_VALUE
			override fun canExtract(): Boolean = false
			override fun canReceive(): Boolean = true
		}

	private val energyLazy: LazyOptional<IEnergyStorage> = LazyOptional.of { energyStorage }

	override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
		if (!isRemoved && cap == ForgeCapabilities.ENERGY) return energyLazy.cast()
		return super.getCapability(cap, side)
	}

	override fun invalidateCaps() {
		super.invalidateCaps()
		energyLazy.invalidate()
	}
}
