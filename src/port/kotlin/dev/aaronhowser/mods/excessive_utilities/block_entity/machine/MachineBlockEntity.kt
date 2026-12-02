package dev.aaronhowser.mods.excessive_utilities.block_entity.machine

import dev.aaronhowser.mods.aaron.container.ContainerContainer
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import net.minecraft.world.MenuProvider
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.capabilities.ForgeCapabilities
import net.minecraftforge.common.util.LazyOptional
import net.minecraftforge.energy.EnergyStorage
import net.minecraftforge.energy.IEnergyStorage
import net.minecraftforge.items.IItemHandler
import net.minecraftforge.items.wrapper.InvWrapper

/**
 * Shared part of the GP machines: Forge capabilities (1.21 registers them in an event; in 1.20.1 each block entity
 * answers getCapability), the menu title and the working-state block property.
 */
abstract class MachineBlockEntity(
	type: BlockEntityType<*>,
	pos: BlockPos,
	blockState: BlockState
) : GpDrainBlockEntity(type, pos, blockState), ContainerContainer, MenuProvider {

	/** Null for machines without energy (Resonator). */
	protected open val energyStorage: EnergyStorage? = null

	abstract fun getItemHandler(direction: Direction?): IItemHandler

	private val energyLazy: LazyOptional<IEnergyStorage> = LazyOptional.of { energyStorage!! }
	private val itemLazy: LazyOptional<IItemHandler> = LazyOptional.of { getItemHandler(null) }

	override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
		if (!isRemoved) {
			if (cap == ForgeCapabilities.ENERGY && energyStorage != null) return energyLazy.cast()
			if (cap == ForgeCapabilities.ITEM_HANDLER) return itemLazy.cast()
		}
		return super.getCapability(cap, side)
	}

	override fun invalidateCaps() {
		super.invalidateCaps()
		energyLazy.invalidate()
		itemLazy.invalidate()
	}

	override fun getDisplayName(): Component = blockState.block.name

	/** Sets the block's lit/enabled property when it changes. */
	protected fun setActive(property: BooleanProperty, active: Boolean) {
		val level = level ?: return
		if (!blockState.hasProperty(property)) return
		if (blockState.getValue(property) != active) {
			level.setBlockAndUpdate(blockPos, blockState.setValue(property, active))
		}
	}

	/** An item handler that lets pipes take items only from the given slots. */
	protected class OutputOnlyItemHandler(
		container: net.minecraft.world.Container,
		private val outputSlots: Set<Int>
	) : InvWrapper(container) {
		override fun extractItem(slot: Int, amount: Int, simulate: Boolean): ItemStack {
			if (slot !in outputSlots) return ItemStack.EMPTY
			return super.extractItem(slot, amount, simulate)
		}
	}

}
