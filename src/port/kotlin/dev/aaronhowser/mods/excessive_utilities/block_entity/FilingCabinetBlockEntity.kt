package dev.aaronhowser.mods.excessive_utilities.block_entity

import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.Tag
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.Clearable
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.capabilities.ForgeCapabilities
import net.minecraftforge.common.util.LazyOptional
import net.minecraftforge.items.IItemHandler
import net.minecraftforge.registries.ForgeRegistries

/**
 * Stores a lot of one item, in all its variants (different NBT, like damaged tools or enchanted books).
 * Only pipes and hoppers move items in and out; right-click shows the count. 1.21 keys the variants by
 * data components; 1.20.1 by the item's NBT tag.
 */
class FilingCabinetBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : BlockEntity(ModBlockEntityTypes.FILING_CABINET.get(), pos, blockState), Clearable {

	private var storedItem: Item? = null

	// Key: the stack's NBT (null for none). LinkedHashMap keeps the slot order stable.
	private val storedEntries: LinkedHashMap<CompoundTag?, Int> = LinkedHashMap()

	fun getItemCount(): Int {
		var total = 0L
		for (count in storedEntries.values) total += count
		return total.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
	}

	fun getMaxAmount(): Int {
		return if (blockState.`is`(ModBlocks.FILING_CABINET.get())) {
			ServerConfig.CONFIG.basicFilingCabinetCapacity.get()
		} else {
			ServerConfig.CONFIG.advancedFilingCabinetCapacity.get()
		}
	}

	private val itemHandler: IItemHandler = FilingCabinetItemHandler()
	private val itemLazy: LazyOptional<IItemHandler> = LazyOptional.of { itemHandler }

	override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
		if (!isRemoved && cap == ForgeCapabilities.ITEM_HANDLER) return itemLazy.cast()
		return super.getCapability(cap, side)
	}

	override fun invalidateCaps() {
		super.invalidateCaps()
		itemLazy.invalidate()
	}

	fun dropAllItems() {
		val level = level ?: return
		val item = storedItem ?: return

		for ((data, count) in storedEntries) {
			var remaining = count
			while (remaining > 0) {
				val stack = recreateStack(item, data)
				stack.count = remaining.coerceAtMost(stack.maxStackSize)
				Block.popResource(level, worldPosition, stack)
				remaining -= stack.count
			}
		}

		clearContent()
	}

	override fun clearContent() {
		storedItem = null
		storedEntries.clear()
		setChanged()
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)

		val item = storedItem ?: return
		tag.putString(ITEM_NBT, ForgeRegistries.ITEMS.getKey(item).toString())

		val entriesList = ListTag()
		for ((data, count) in storedEntries) {
			val entryTag = CompoundTag()
			entryTag.putInt(COUNT_NBT, count)
			if (data != null) entryTag.put(DATA_NBT, data.copy())
			entriesList.add(entryTag)
		}
		tag.put(ENTRIES_NBT, entriesList)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)

		storedItem = null
		storedEntries.clear()

		val itemString = tag.getString(ITEM_NBT)
		if (itemString.isEmpty()) return
		val item = ResourceLocation.tryParse(itemString)?.let { ForgeRegistries.ITEMS.getValue(it) } ?: return

		val entriesList = tag.getList(ENTRIES_NBT, Tag.TAG_COMPOUND.toInt())
		for (i in entriesList.indices) {
			val entryTag = entriesList.getCompound(i)
			val savedCount = entryTag.getInt(COUNT_NBT)
			if (savedCount <= 0) continue

			val data = if (entryTag.contains(DATA_NBT)) entryTag.getCompound(DATA_NBT) else null
			val combined = storedEntries.getOrDefault(data, 0).toLong() + savedCount
			storedEntries[data] = combined.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
		}

		if (storedEntries.isNotEmpty()) storedItem = item
	}

	companion object {
		const val ITEM_NBT = "StoredItem"
		const val ENTRIES_NBT = "StoredEntries"
		const val COUNT_NBT = "Count"
		const val DATA_NBT = "Data"

		private fun recreateStack(item: Item, data: CompoundTag?): ItemStack {
			val stack = ItemStack(item)
			if (data != null) stack.tag = data.copy()
			return stack
		}
	}

	private inner class FilingCabinetItemHandler : IItemHandler {

		// One slot per stored variant, plus room to add a new one.
		override fun getSlots(): Int = storedEntries.size + 1

		override fun getStackInSlot(slot: Int): ItemStack {
			val item = storedItem ?: return ItemStack.EMPTY
			val (data, count) = storedEntries.entries.elementAtOrNull(slot) ?: return ItemStack.EMPTY
			val stack = recreateStack(item, data)
			stack.count = count.coerceAtMost(stack.maxStackSize)
			return stack
		}

		override fun insertItem(slot: Int, stack: ItemStack, simulate: Boolean): ItemStack {
			if (stack.isEmpty) return stack

			val item = storedItem
			if (item != null && stack.item != item) return stack

			val amountToInsert = stack.count.coerceAtMost(getMaxAmount() - getItemCount())
			if (amountToInsert <= 0) return stack

			val key = stack.tag?.copy()
			if (!simulate) {
				if (storedItem == null) storedItem = stack.item
				storedEntries[key] = storedEntries.getOrDefault(key, 0) + amountToInsert
				setChanged()
			}

			return stack.copyWithCount(stack.count - amountToInsert)
		}

		override fun extractItem(slot: Int, amount: Int, simulate: Boolean): ItemStack {
			val item = storedItem ?: return ItemStack.EMPTY
			if (amount <= 0) return ItemStack.EMPTY

			val (data, amountStored) = storedEntries.entries.elementAtOrNull(slot) ?: return ItemStack.EMPTY

			val stack = recreateStack(item, data)
			val amountToRemove = amount.coerceAtMost(amountStored).coerceAtMost(stack.maxStackSize)
			if (amountToRemove <= 0) return ItemStack.EMPTY

			if (!simulate) {
				val newCount = amountStored - amountToRemove
				if (newCount <= 0) {
					storedEntries.remove(data)
					if (storedEntries.isEmpty()) storedItem = null
				} else {
					storedEntries[data] = newCount
				}
				setChanged()
			}

			stack.count = amountToRemove
			return stack
		}

		override fun getSlotLimit(slot: Int): Int = getMaxAmount()

		override fun isItemValid(slot: Int, stack: ItemStack): Boolean {
			if (stack.isEmpty) return false
			return storedItem == null || stack.item == storedItem
		}
	}

}
