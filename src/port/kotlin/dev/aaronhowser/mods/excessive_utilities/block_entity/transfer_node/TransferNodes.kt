package dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node

import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.excessive_utilities.item.filter.FilterData
import dev.aaronhowser.mods.excessive_utilities.menu.transfer_node.TransferNodeMenu
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.WorldInteractionFluidRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.WorldInteractionInput
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.WorldInteractionItemRecipe
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.loadEnergy
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.loadItems
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.saveEnergy
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.saveItems
import dev.aaronhowser.mods.excessive_utilities.util.Caps
import dev.aaronhowser.mods.excessive_utilities.util.IntSyncedData
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Container
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.AABB
import net.minecraftforge.energy.EnergyStorage
import net.minecraftforge.energy.IEnergyStorage
import net.minecraftforge.fluids.FluidStack
import net.minecraftforge.fluids.capability.IFluidHandler
import net.minecraftforge.fluids.capability.templates.FluidTank
import net.minecraftforge.items.IItemHandler
import net.minecraftforge.items.ItemHandlerHelper

/** The blocks around the block a node is on, for the World Interaction Upgrade. */
private fun TransferNodeBlockEntity.worldInput(level: ServerLevel, placedOnPos: BlockPos, placedOnDirection: Direction): WorldInteractionInput {
	val adjacent = Direction.values()
		.filter { it.axis != placedOnDirection.axis }
		.map { level.getBlockState(placedOnPos.relative(it)) }
	return WorldInteractionInput(
		level.getBlockState(placedOnPos),
		adjacent,
		level.getBlockState(placedOnPos.relative(placedOnDirection))
	)
}

class ItemTransferNodeBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : TransferNodeBlockEntity(ModBlockEntityTypes.ITEM_TRANSFER_NODE.get(), pos, blockState) {

	val bufferContainer = ImprovedSimpleContainer(this, 1)

	val filterContainer: ImprovedSimpleContainer =
		object : ImprovedSimpleContainer(this, 1) {
			override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean = stack.`is`(ModItems.ITEM_FILTER.get())
		}

	override fun getContainers(): List<Container> = listOf(bufferContainer, upgradeContainer, filterContainer)

	private fun passesFilter(stack: ItemStack): Boolean {
		val filterStack = filterContainer.getItem(0)
		return filterStack.isEmpty || FilterData.passesItemFilter(filterStack, stack)
	}

	private fun amountPerOperation(): Int = if (hasStackUpgrade()) 64 else 1

	private fun getParentItemHandler(level: ServerLevel): IItemHandler? = Caps.items(level, placedOnPos, placedOnDirection.opposite)

	private fun getItemHandlersAroundPing(level: ServerLevel): List<IItemHandler> =
		getCapabilitiesAroundPing(level) { neighborPos, side -> Caps.items(level, neighborPos, side) }

	override fun getBufferAmount(): Int = bufferContainer.getItem(0).count

	override fun pushIntoPingPos(level: ServerLevel) {
		val stackInBuffer = bufferContainer.getItem(0)
		if (stackInBuffer.isEmpty) return

		if (hasConfiguredTransmitter()) {
			val remaining = stackInBuffer.copy()
			visitEnderReceivers(level) { receiver -> transferToEnderReceiver(receiver, remaining) }
			if (!hasCreativeUpgrade()) bufferContainer.setItem(0, remaining)
			if (bufferContainer.getItem(0).isEmpty) return
		}

		for (handler in getItemHandlersAroundPing(level)) {
			val current = bufferContainer.getItem(0)
			if (current.isEmpty) break

			val simulatedRemainder = ItemHandlerHelper.insertItemStacked(handler, current.copy(), true)
			if (simulatedRemainder.count >= current.count) continue

			val remainder = ItemHandlerHelper.insertItemStacked(handler, current.copy(), false)
			if (!hasCreativeUpgrade()) bufferContainer.setItem(0, remainder)
			didWorkThisTick = true
			if (remainder.isEmpty) break
		}
	}

	override fun pullFromPingPos(level: ServerLevel) {
		if (hasConfiguredReceiver()) return

		val amount = amountPerOperation()
		for (handler in getItemHandlersAroundPing(level)) {
			for (slot in 0 until handler.slots) {
				val simulated = handler.extractItem(slot, amount, true)
				if (simulated.isEmpty || !passesFilter(simulated)) continue

				bufferContainer.setItem(0, handler.extractItem(slot, amount, false))
				didWorkThisTick = true
				return
			}
		}
	}

	fun receiveEnderTransfer(stack: ItemStack): Int {
		if (!passesFilter(stack)) return 0

		val current = bufferContainer.getItem(0)
		if (!current.isEmpty && !ItemStack.isSameItemSameTags(current, stack)) return 0

		val capacity = if (current.isEmpty) stack.maxStackSize else current.maxStackSize - current.count
		val accepted = stack.count.coerceAtMost(capacity)
		if (accepted <= 0) return 0

		bufferContainer.setItem(0, if (current.isEmpty) stack.copyWithCount(accepted) else current.copyWithCount(current.count + accepted))
		return accepted
	}

	private fun transferToEnderReceiver(receiver: TransferNodeBlockEntity, remaining: ItemStack): Boolean {
		if (remaining.isEmpty || receiver !is ItemTransferNodeBlockEntity) return false

		val accepted = receiver.receiveEnderTransfer(remaining)
		if (accepted <= 0) return false

		if (!hasCreativeUpgrade()) remaining.shrink(accepted)
		didWorkThisTick = true
		return true
	}

	override fun pushIntoParent(level: ServerLevel) {
		val parentHandler = getParentItemHandler(level) ?: return
		val stackInBuffer = bufferContainer.getItem(0)
		if (stackInBuffer.isEmpty) return

		val simulated = ItemHandlerHelper.insertItemStacked(parentHandler, stackInBuffer.copy(), true)
		if (simulated.count >= stackInBuffer.count) return

		val remainder = ItemHandlerHelper.insertItemStacked(parentHandler, stackInBuffer.copy(), false)
		if (!hasCreativeUpgrade()) bufferContainer.setItem(0, remainder)
		didWorkThisTick = true
	}

	override fun pullFromParent(level: ServerLevel) {
		if (hasWorldInteractionUpgrade() && (tryCraftRecipe(level) || tryPickupItems(level))) return

		val parentHandler = getParentItemHandler(level) ?: return
		val stackInBuffer = bufferContainer.getItem(0)
		if (!stackInBuffer.isEmpty && stackInBuffer.count >= stackInBuffer.maxStackSize) return

		var amount = amountPerOperation()
		if (!stackInBuffer.isEmpty) amount = amount.coerceAtMost(stackInBuffer.maxStackSize - stackInBuffer.count)

		for (slot in 0 until parentHandler.slots) {
			val simulated = parentHandler.extractItem(slot, amount, true)
			if (simulated.isEmpty) continue
			if (stackInBuffer.isEmpty) {
				if (!passesFilter(simulated)) continue
			} else if (!ItemStack.isSameItemSameTags(simulated, stackInBuffer)) {
				continue
			}

			val extracted = parentHandler.extractItem(slot, amount, false)
			if (stackInBuffer.isEmpty) {
				bufferContainer.setItem(0, extracted)
			} else {
				bufferContainer.setItem(0, stackInBuffer.copyWithCount(stackInBuffer.count + extracted.count))
			}
			didWorkThisTick = true
			return
		}
	}

	private fun addToBuffer(stack: ItemStack): Int {
		val current = bufferContainer.getItem(0)
		if (current.isEmpty) {
			bufferContainer.setItem(0, stack.copy())
			return stack.count
		}
		if (!ItemStack.isSameItemSameTags(current, stack)) return 0

		val toAdd = stack.count.coerceAtMost(current.maxStackSize - current.count)
		if (toAdd <= 0) return 0
		bufferContainer.setItem(0, current.copyWithCount(current.count + toAdd))
		return toAdd
	}

	private fun tryCraftRecipe(level: ServerLevel): Boolean {
		val recipe = WorldInteractionItemRecipe.getRecipe(level.recipeManager, worldInput(level, placedOnPos, placedOnDirection)) ?: return false
		val output = recipe.output.copyWithCount(amountPerOperation())
		if (addToBuffer(output) <= 0) return false
		didWorkThisTick = true
		return true
	}

	private fun tryPickupItems(level: ServerLevel): Boolean {
		val amount = amountPerOperation()
		for (itemEntity in level.getEntitiesOfClass(ItemEntity::class.java, AABB(placedOnPos))) {
			val entityStack = itemEntity.item
			if (!passesFilter(entityStack)) continue

			val added = addToBuffer(entityStack.copyWithCount(entityStack.count.coerceAtMost(amount)))
			if (added <= 0) continue

			val newEntityStack = entityStack.copy()
			newEntityStack.shrink(added)
			if (newEntityStack.isEmpty) itemEntity.discard() else itemEntity.item = newEntityStack

			didWorkThisTick = true
			return true
		}
		return false
	}

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu =
		TransferNodeMenu.item(containerId, playerInventory, this, IntSyncedData.wrap(containerData))

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.saveItems(bufferContainer)
		val filterTag = CompoundTag()
		filterTag.saveItems(filterContainer)
		tag.put(FILTER_NBT, filterTag)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		tag.loadItems(bufferContainer)
		if (tag.contains(FILTER_NBT)) tag.getCompound(FILTER_NBT).loadItems(filterContainer)
	}

	companion object {
		const val FILTER_NBT = "Filter"
	}

}

class FluidTransferNodeBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : TransferNodeBlockEntity(ModBlockEntityTypes.FLUID_TRANSFER_NODE.get(), pos, blockState) {

	val bufferTank: FluidTank =
		object : FluidTank(TANK_SIZE) {
			override fun onContentsChanged() = this@FluidTransferNodeBlockEntity.setChanged()
		}

	val filterContainer: ImprovedSimpleContainer =
		object : ImprovedSimpleContainer(this, 1) {
			override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean = stack.`is`(ModItems.FLUID_FILTER.get())
		}

	override fun getContainers(): List<Container> = listOf(upgradeContainer, filterContainer)

	private fun passesFilter(stack: FluidStack): Boolean {
		val filterStack = filterContainer.getItem(0)
		return filterStack.isEmpty || FilterData.passesFluidFilter(filterStack, stack)
	}

	private fun maxPerOperation(): Int = if (hasStackUpgrade()) 1_000 else 200

	private fun getParentFluidHandler(level: ServerLevel): IFluidHandler? = Caps.fluids(level, placedOnPos, placedOnDirection.opposite)

	private fun getFluidHandlersAroundPing(level: ServerLevel): List<IFluidHandler> =
		getCapabilitiesAroundPing(level) { neighborPos, side -> Caps.fluids(level, neighborPos, side) }

	override fun getBufferAmount(): Int = bufferTank.fluidAmount

	override fun pushIntoPingPos(level: ServerLevel) {
		if (bufferTank.isEmpty) return

		if (hasConfiguredTransmitter()) {
			visitEnderReceivers(level) { receiver -> transferToEnderReceiver(receiver) }
			if (bufferTank.isEmpty) return
		}

		for (handler in getFluidHandlersAroundPing(level)) {
			if (bufferTank.isEmpty) break
			val inserted = handler.fill(bufferTank.fluid.copy(), IFluidHandler.FluidAction.EXECUTE)
			if (inserted <= 0) continue

			if (!hasCreativeUpgrade()) bufferTank.drain(inserted, IFluidHandler.FluidAction.EXECUTE)
			didWorkThisTick = true
		}
	}

	override fun pullFromPingPos(level: ServerLevel) {
		if (hasConfiguredReceiver()) return

		val space = bufferTank.capacity - bufferTank.fluidAmount
		if (space <= 0) return
		val amount = space.coerceAtMost(maxPerOperation())

		for (handler in getFluidHandlersAroundPing(level)) {
			val simulated = handler.drain(amount, IFluidHandler.FluidAction.SIMULATE)
			if (simulated.isEmpty || !passesFilter(simulated)) continue
			if (!bufferTank.isEmpty && !bufferTank.fluid.isFluidEqual(simulated)) continue

			val drained = handler.drain(amount, IFluidHandler.FluidAction.EXECUTE)
			if (drained.isEmpty) continue

			bufferTank.fill(drained, IFluidHandler.FluidAction.EXECUTE)
			didWorkThisTick = true
			return
		}
	}

	fun receiveEnderTransfer(stack: FluidStack): Int {
		if (!passesFilter(stack)) return 0
		return bufferTank.fill(stack, IFluidHandler.FluidAction.EXECUTE)
	}

	private fun transferToEnderReceiver(receiver: TransferNodeBlockEntity): Boolean {
		if (bufferTank.isEmpty || receiver !is FluidTransferNodeBlockEntity) return false

		val accepted = receiver.receiveEnderTransfer(bufferTank.fluid.copy())
		if (accepted <= 0) return false

		if (!hasCreativeUpgrade()) bufferTank.drain(accepted, IFluidHandler.FluidAction.EXECUTE)
		didWorkThisTick = true
		return true
	}

	override fun pushIntoParent(level: ServerLevel) {
		val parentHandler = getParentFluidHandler(level) ?: return
		if (bufferTank.isEmpty) return

		val inserted = parentHandler.fill(bufferTank.fluid.copy(), IFluidHandler.FluidAction.EXECUTE)
		if (inserted <= 0) return

		if (!hasCreativeUpgrade()) bufferTank.drain(inserted, IFluidHandler.FluidAction.EXECUTE)
		didWorkThisTick = true
	}

	override fun pullFromParent(level: ServerLevel) {
		if (hasWorldInteractionUpgrade() && tryCraftRecipe(level)) return

		val parentHandler = getParentFluidHandler(level) ?: return
		val space = bufferTank.capacity - bufferTank.fluidAmount
		if (space <= 0) return
		val amount = space.coerceAtMost(maxPerOperation())

		val simulated = parentHandler.drain(amount, IFluidHandler.FluidAction.SIMULATE)
		if (simulated.isEmpty) return
		if (!bufferTank.isEmpty && !bufferTank.fluid.isFluidEqual(simulated)) return

		val drained = parentHandler.drain(amount, IFluidHandler.FluidAction.EXECUTE)
		if (drained.isEmpty) return

		bufferTank.fill(drained, IFluidHandler.FluidAction.EXECUTE)
		didWorkThisTick = true
	}

	private fun tryCraftRecipe(level: ServerLevel): Boolean {
		val recipe = WorldInteractionFluidRecipe.getRecipe(level.recipeManager, worldInput(level, placedOnPos, placedOnDirection)) ?: return false
		val output = FluidStack(recipe.output, if (hasStackUpgrade()) 1_000 else 25)

		if (!bufferTank.isEmpty && !bufferTank.fluid.isFluidEqual(output)) return false
		if (bufferTank.fill(output, IFluidHandler.FluidAction.EXECUTE) <= 0) return false

		didWorkThisTick = true
		return true
	}

	override fun getContainerDataCount(): Int = CONTAINER_DATA_SIZE

	// The fluid is sent by registry id (the screen draws it); its NBT is not needed for that.
	override fun getContainerData(index: Int): Int = when (index) {
		FLUID_ID_DATA_INDEX -> if (bufferTank.isEmpty) -1 else BuiltInRegistries.FLUID.getId(bufferTank.fluid.fluid)
		FLUID_AMOUNT_DATA_INDEX -> bufferTank.fluidAmount
		else -> super.getContainerData(index)
	}

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu =
		TransferNodeMenu.fluid(containerId, playerInventory, this, IntSyncedData.wrap(containerData))

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.put(BUFFER_NBT, bufferTank.writeToNBT(CompoundTag()))
		val filterTag = CompoundTag()
		filterTag.saveItems(filterContainer)
		tag.put(FILTER_NBT, filterTag)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		bufferTank.readFromNBT(tag.getCompound(BUFFER_NBT))
		if (tag.contains(FILTER_NBT)) tag.getCompound(FILTER_NBT).loadItems(filterContainer)
	}

	companion object {
		const val FILTER_NBT = "Filter"
		const val BUFFER_NBT = "BufferTank"
		const val TANK_SIZE = 16_000
		const val CONTAINER_DATA_SIZE = 5
		const val FLUID_ID_DATA_INDEX = 3
		const val FLUID_AMOUNT_DATA_INDEX = 4
	}

}

class EnergyTransferNodeBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : TransferNodeBlockEntity(ModBlockEntityTypes.ENERGY_TRANSFER_NODE.get(), pos, blockState) {

	private val bufferEnergyStorage = EnergyStorage(1_000_000)

	private fun getAmountPerOperation(): Int = if (hasStackUpgrade()) 192_000 else 3_000

	private fun getParentEnergyStorage(level: ServerLevel): IEnergyStorage? = Caps.energy(level, placedOnPos, placedOnDirection.opposite)

	private fun getEnergyStorageAroundPing(level: ServerLevel): List<IEnergyStorage> =
		getCapabilitiesAroundPing(level) { neighborPos, side -> Caps.energy(level, neighborPos, side) }

	override fun getBufferAmount(): Int = bufferEnergyStorage.energyStored

	override fun pullFromPingPos(level: ServerLevel) {
		if (hasConfiguredReceiver()) return

		for (storage in getEnergyStorageAroundPing(level)) {
			val space = bufferEnergyStorage.maxEnergyStored - bufferEnergyStorage.energyStored
			if (space <= 0) return

			val extracted = storage.extractEnergy(getAmountPerOperation().coerceAtMost(space), false)
			if (extracted <= 0) continue

			bufferEnergyStorage.receiveEnergy(extracted, false)
			didWorkThisTick = true
		}
	}

	override fun pushIntoParent(level: ServerLevel) {
		val parent = getParentEnergyStorage(level) ?: return
		val stored = bufferEnergyStorage.energyStored
		if (stored <= 0) return

		val pushed = parent.receiveEnergy(stored, false)
		if (pushed <= 0) return

		if (!hasCreativeUpgrade()) bufferEnergyStorage.extractEnergy(pushed, false)
		didWorkThisTick = true
	}

	override fun pushIntoPingPos(level: ServerLevel) {
		var energyToPush = bufferEnergyStorage.energyStored
		if (energyToPush <= 0) return

		visitEnderReceivers(level) { receiver ->
			if (receiver !is EnergyTransferNodeBlockEntity || energyToPush <= 0) return@visitEnderReceivers false
			val accepted = receiver.receiveEnderTransfer(energyToPush)
			if (accepted <= 0) return@visitEnderReceivers false

			if (!hasCreativeUpgrade()) bufferEnergyStorage.extractEnergy(accepted, false)
			energyToPush -= accepted
			didWorkThisTick = true
			true
		}
		if (energyToPush <= 0) return

		for (storage in getEnergyStorageAroundPing(level)) {
			val accepted = storage.receiveEnergy(energyToPush, false)
			if (accepted <= 0) continue

			if (!hasCreativeUpgrade()) bufferEnergyStorage.extractEnergy(accepted, false)
			energyToPush -= accepted
			didWorkThisTick = true
			if (energyToPush <= 0) break
		}
	}

	override fun pullFromParent(level: ServerLevel) {
		val parent = getParentEnergyStorage(level) ?: return
		val space = bufferEnergyStorage.maxEnergyStored - bufferEnergyStorage.energyStored
		if (space <= 0) return

		val extracted = parent.extractEnergy(getAmountPerOperation().coerceAtMost(space), false)
		if (extracted <= 0) return

		bufferEnergyStorage.receiveEnergy(extracted, false)
		didWorkThisTick = true
	}

	fun receiveEnderTransfer(maxAmount: Int): Int = bufferEnergyStorage.receiveEnergy(maxAmount, false)

	override fun getContainerDataCount(): Int = CONTAINER_DATA_SIZE

	override fun getContainerData(index: Int): Int = when (index) {
		STORED_ENERGY_DATA_INDEX -> bufferEnergyStorage.energyStored
		MAX_ENERGY_DATA_INDEX -> bufferEnergyStorage.maxEnergyStored
		else -> super.getContainerData(index)
	}

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu =
		TransferNodeMenu.energy(containerId, playerInventory, this, IntSyncedData.wrap(containerData))

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.saveEnergy(BUFFER_ENERGY_NBT, bufferEnergyStorage)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		tag.loadEnergy(BUFFER_ENERGY_NBT, bufferEnergyStorage)
	}

	companion object {
		const val BUFFER_ENERGY_NBT = "BufferEnergy"
		const val CONTAINER_DATA_SIZE = 5
		const val STORED_ENERGY_DATA_INDEX = 3
		const val MAX_ENERGY_DATA_INDEX = 4
	}

}
