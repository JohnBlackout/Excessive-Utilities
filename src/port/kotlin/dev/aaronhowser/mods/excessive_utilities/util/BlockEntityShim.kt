package dev.aaronhowser.mods.excessive_utilities.util

import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.world.Container
import net.minecraft.world.item.ItemStack
import net.minecraftforge.energy.EnergyStorage

/** Stand-ins for the 1.21 Aaron helpers (saveItems/loadItems/saveEnergy/loadEnergy) that 1.20.1 Aaron lacks. */
object BlockEntityShim {

	private const val ITEMS_KEY = "Items"
	private const val SLOT_KEY = "Slot"

	fun CompoundTag.saveItems(container: Container, key: String = ITEMS_KEY) {
		val list = ListTag()
		for (slot in 0 until container.containerSize) {
			val stack = container.getItem(slot)
			if (stack.isEmpty) continue

			val entry = CompoundTag()
			entry.putInt(SLOT_KEY, slot)
			stack.save(entry)
			list.add(entry)
		}
		this.put(key, list)
	}

	fun CompoundTag.loadItems(container: Container, key: String = ITEMS_KEY) {
		container.clearContent()
		val list = this.getList(key, 10)
		for (i in 0 until list.size) {
			val entry = list.getCompound(i)
			val slot = entry.getInt(SLOT_KEY)
			if (slot !in 0 until container.containerSize) continue
			container.setItem(slot, ItemStack.of(entry))
		}
	}

	fun CompoundTag.saveEnergy(key: String, storage: EnergyStorage) {
		this.putInt(key, storage.energyStored)
	}

	fun CompoundTag.loadEnergy(key: String, storage: EnergyStorage) {
		storage.extractEnergy(storage.energyStored, false)
		storage.receiveEnergy(this.getInt(key), false)
	}

}
