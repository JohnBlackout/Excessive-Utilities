package dev.aaronhowser.mods.excessive_utilities.block_entity.storage

import net.minecraft.nbt.CompoundTag
import net.minecraftforge.fluids.FluidStack
import net.minecraftforge.fluids.IFluidTank
import net.minecraftforge.fluids.capability.IFluidHandler
import java.util.function.IntSupplier
import kotlin.math.min

/** A single fluid tank whose capacity is read from the config each time (so config changes apply at once). */
open class ConfigurableFluidTank(
	private val capacityGetter: IntSupplier
) : IFluidTank, IFluidHandler {

	private var fluidStack: FluidStack = FluidStack.EMPTY

	override fun getFluid(): FluidStack = fluidStack
	override fun getFluidAmount(): Int = fluidStack.amount
	override fun getCapacity(): Int = capacityGetter.asInt
	override fun isFluidValid(stack: FluidStack): Boolean = true

	protected open fun onContentsChanged() {}

	override fun fill(resource: FluidStack, action: IFluidHandler.FluidAction): Int {
		if (resource.isEmpty || !isFluidValid(resource)) return 0

		if (action.simulate()) {
			if (fluidStack.isEmpty) return min(capacity, resource.amount)
			if (!fluidStack.isFluidEqual(resource)) return 0
			return min(capacity - fluidStack.amount, resource.amount)
		}

		if (fluidStack.isEmpty) {
			fluidStack = FluidStack(resource, min(capacity, resource.amount))
			onContentsChanged()
			return fluidStack.amount
		}

		if (!fluidStack.isFluidEqual(resource)) return 0

		val filled = min(capacity - fluidStack.amount, resource.amount).coerceAtLeast(0)
		if (filled > 0) {
			fluidStack.grow(filled)
			onContentsChanged()
		}

		return filled
	}

	override fun drain(maxDrain: Int, action: IFluidHandler.FluidAction): FluidStack {
		val drained = min(fluidStack.amount, maxDrain)
		if (drained <= 0) return FluidStack.EMPTY

		val stack = FluidStack(fluidStack, drained)
		if (action.execute()) {
			fluidStack.shrink(drained)
			if (fluidStack.isEmpty) fluidStack = FluidStack.EMPTY
			onContentsChanged()
		}

		return stack
	}

	override fun drain(resource: FluidStack, action: IFluidHandler.FluidAction): FluidStack {
		if (resource.isEmpty || !resource.isFluidEqual(fluidStack)) return FluidStack.EMPTY
		return drain(resource.amount, action)
	}

	override fun getTanks(): Int = 1
	override fun getFluidInTank(tank: Int): FluidStack = fluidStack
	override fun getTankCapacity(tank: Int): Int = capacity
	override fun isFluidValid(tank: Int, stack: FluidStack): Boolean = isFluidValid(stack)

	fun writeToNBT(tag: CompoundTag): CompoundTag {
		fluidStack.writeToNBT(tag)
		return tag
	}

	fun readFromNBT(tag: CompoundTag) {
		fluidStack = FluidStack.loadFluidStackFromNBT(tag)
	}

}
