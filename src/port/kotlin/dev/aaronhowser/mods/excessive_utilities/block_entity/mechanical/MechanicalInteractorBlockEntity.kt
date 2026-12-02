package dev.aaronhowser.mods.excessive_utilities.block_entity.mechanical

import dev.aaronhowser.mods.aaron.container.ContainerContainer
import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.item.SpeedUpgradeItem
import dev.aaronhowser.mods.excessive_utilities.registry.ModItemTags
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.loadItems
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.saveItems
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Container
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.capabilities.ForgeCapabilities
import net.minecraftforge.common.util.LazyOptional
import net.minecraftforge.items.IItemHandler
import net.minecraftforge.items.ItemHandlerHelper
import net.minecraftforge.items.wrapper.InvWrapper
import net.minecraftforge.items.wrapper.RangedWrapper

/**
 * Base of the Mechanical Miner and User: a 3x3 inventory, a speed upgrade slot, a redstone mode, and an action
 * every second (faster with upgrades, which cost GP).
 */
abstract class MechanicalInteractorBlockEntity(
	type: BlockEntityType<*>,
	pos: BlockPos,
	blockState: BlockState,
	containerSize: Int
) : GpDrainBlockEntity(type, pos, blockState), MenuProvider, ContainerContainer {

	protected val container: ImprovedSimpleContainer =
		object : ImprovedSimpleContainer(this, containerSize) {
			override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean = canInsertItem(slot, stack)
		}

	/** The 3x3 inventory, for pipes and for storing what the machine gets. */
	protected val inventoryHandler: IItemHandler = RangedWrapper(InvWrapper(container), 0, INVENTORY_SIZE)

	var redstoneMode = RedstoneMode.ALWAYS_ON
		private set
	private var isPowered = false
	private var pendingPulses = 0
	private var cooldown = 0

	protected open fun canInsertItem(slot: Int, stack: ItemStack): Boolean {
		if (slot == UPGRADE_SLOT) return stack.`is`(ModItemTags.SPEED_UPGRADES)
		return slot < INVENTORY_SIZE
	}

	override fun getContainers(): List<Container> = listOf(container)

	protected open fun getPipeItemHandler(): IItemHandler = inventoryHandler

	private val itemLazy: LazyOptional<IItemHandler> = LazyOptional.of { getPipeItemHandler() }

	override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
		if (!isRemoved && cap == ForgeCapabilities.ITEM_HANDLER) return itemLazy.cast()
		return super.getCapability(cap, side)
	}

	override fun invalidateCaps() {
		super.invalidateCaps()
		itemLazy.invalidate()
	}

	fun updateRedstoneState(powered: Boolean) {
		if (powered && !isPowered && redstoneMode == RedstoneMode.ON_PULSE) {
			pendingPulses++
		}
		if (powered != isPowered) {
			isPowered = powered
			setChanged()
		}
	}

	private fun shouldOperate(): Boolean = when (redstoneMode) {
		RedstoneMode.ALWAYS_ON -> true
		RedstoneMode.WHILE_POWERED -> isPowered
		RedstoneMode.WHILE_UNPOWERED -> !isPowered
		RedstoneMode.ON_PULSE -> pendingPulses > 0
	}

	override fun getGpUsage(): Double = SpeedUpgradeItem.getGpCost(container.getItem(UPGRADE_SLOT).count)

	override fun serverTick(level: ServerLevel) {
		super.serverTick(level)
		if (isOverloaded()) return
		if (!shouldOperate()) return

		cooldown -= 1 + container.getItem(UPGRADE_SLOT).count
		if (cooldown > 0) return

		cooldown += BASE_COOLDOWN
		if (cooldown < 0) cooldown = 0
		if (redstoneMode == RedstoneMode.ON_PULSE) pendingPulses--

		operate(level)
		setChanged()
	}

	protected abstract fun operate(level: ServerLevel)

	fun setRedstoneMode(value: Int) {
		redstoneMode = RedstoneMode.fromOrdinal(value)
		pendingPulses = 0
		setChanged()
	}

	/** Stores a caught item; what does not fit goes back into the world where it was. */
	protected fun storeOrRelease(level: ServerLevel, itemEntity: ItemEntity) {
		val remainder = ItemHandlerHelper.insertItemStacked(inventoryHandler, itemEntity.item.copy(), false)
		if (remainder.isEmpty) return

		itemEntity.item = remainder
		level.addFreshEntity(itemEntity)
	}

	override fun getDisplayName(): Component = blockState.block.name

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.saveItems(container)
		tag.putInt(REDSTONE_MODE_NBT, redstoneMode.ordinal)
		tag.putBoolean(POWERED_NBT, isPowered)
		tag.putInt(PENDING_PULSES_NBT, pendingPulses)
		tag.putInt(COOLDOWN_NBT, cooldown)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		tag.loadItems(container)
		redstoneMode = RedstoneMode.fromOrdinal(tag.getInt(REDSTONE_MODE_NBT))
		isPowered = tag.getBoolean(POWERED_NBT)
		pendingPulses = tag.getInt(PENDING_PULSES_NBT)
		cooldown = tag.getInt(COOLDOWN_NBT)
	}

	companion object {
		const val INVENTORY_SIZE = 9
		const val UPGRADE_SLOT = 9
		const val BASE_CONTAINER_SIZE = 10
		const val BASE_COOLDOWN = 20

		const val REDSTONE_MODE_DATA_INDEX = 0
		private const val REDSTONE_MODE_NBT = "RedstoneMode"
		private const val POWERED_NBT = "Powered"
		private const val PENDING_PULSES_NBT = "PendingPulses"
		private const val COOLDOWN_NBT = "Cooldown"
	}

	enum class RedstoneMode(val langKey: String) {
		ALWAYS_ON(ModMenuLang.MECHANICAL_INTERACTOR_ALWAYS_ON),
		WHILE_POWERED(ModMenuLang.MECHANICAL_INTERACTOR_REDSTONE_ON),
		WHILE_UNPOWERED(ModMenuLang.MECHANICAL_INTERACTOR_REDSTONE_OFF),
		ON_PULSE(ModMenuLang.MECHANICAL_INTERACTOR_REDSTONE_PULSE);

		companion object {
			fun fromOrdinal(ordinal: Int): RedstoneMode {
				if (ordinal < 0) return entries.last()
				if (ordinal >= entries.size) return entries.first()
				return entries[ordinal]
			}
		}
	}

}
