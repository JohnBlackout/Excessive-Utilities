package dev.aaronhowser.mods.excessive_utilities.handler.bag_of_holding

import dev.aaronhowser.mods.excessive_utilities.item.misc.BagOfHoldingItem
import net.minecraft.core.NonNullList
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.Tag
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.ContainerHelper
import net.minecraft.world.SimpleContainer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.saveddata.SavedData
import java.util.UUID

/** One bag's 54 slots. The contents live in the world's saved data, not on the item. */
class BagOfHolding(val bagUUID: UUID, private val onChanged: () -> Unit) {

	var isActive = true
		private set

	val container = BagOfHoldingContainer()

	fun takeItems(): List<ItemStack> {
		isActive = false
		val items = (0 until container.containerSize).map { container.getItem(it).copy() }
		container.clearContent()
		return items
	}

	fun isEmpty(): Boolean = container.isEmpty

	fun toTag(): CompoundTag {
		val tag = CompoundTag()
		tag.putUUID(UUID_TAG, bagUUID)
		val items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY)
		for (i in 0 until SLOT_COUNT) items[i] = container.getItem(i)
		ContainerHelper.saveAllItems(tag, items)
		return tag
	}

	inner class BagOfHoldingContainer : SimpleContainer(SLOT_COUNT) {
		override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean = isActive && stack.item !is BagOfHoldingItem

		override fun setChanged() {
			super.setChanged()
			if (isActive) onChanged()
		}
	}

	companion object {
		const val UUID_TAG = "BagUUID"
		const val SLOT_COUNT = 9 * 6

		fun fromTag(tag: CompoundTag, onChanged: () -> Unit): BagOfHolding? {
			if (!tag.hasUUID(UUID_TAG)) return null
			val bag = BagOfHolding(tag.getUUID(UUID_TAG), onChanged)
			val items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY)
			ContainerHelper.loadAllItems(tag, items)
			for (i in 0 until SLOT_COUNT) bag.container.setItem(i, items[i])
			return bag
		}
	}

}

class BagOfHoldingHandler : SavedData() {

	private val bags: MutableMap<UUID, BagOfHolding> = mutableMapOf()

	fun getOrCreateBag(uuid: UUID): BagOfHolding = bags.getOrPut(uuid) {
		setDirty()
		BagOfHolding(uuid, ::setDirty)
	}

	fun removeBag(uuid: UUID): List<ItemStack> {
		val bag = bags.remove(uuid) ?: return emptyList()
		setDirty()
		return bag.takeItems()
	}

	override fun save(tag: CompoundTag): CompoundTag {
		val list = ListTag()
		for (bag in bags.values) if (!bag.isEmpty()) list.add(bag.toTag())
		tag.put(BAG_LIST_TAG, list)
		return tag
	}

	companion object {
		const val SAVED_DATA_NAME = "eu_bag_of_holding_handler"
		const val BAG_LIST_TAG = "Bags"

		private fun load(tag: CompoundTag): BagOfHoldingHandler {
			val handler = BagOfHoldingHandler()
			val list = tag.getList(BAG_LIST_TAG, Tag.TAG_COMPOUND.toInt())
			for (i in list.indices) {
				val bag = BagOfHolding.fromTag(list.getCompound(i), handler::setDirty) ?: continue
				handler.bags[bag.bagUUID] = bag
			}
			return handler
		}

		fun get(level: ServerLevel): BagOfHoldingHandler =
			level.server.overworld().dataStorage.computeIfAbsent(::load, ::BagOfHoldingHandler, SAVED_DATA_NAME)
	}

}
