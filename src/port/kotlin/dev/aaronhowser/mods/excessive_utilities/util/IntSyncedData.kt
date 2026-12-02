package dev.aaronhowser.mods.excessive_utilities.util

import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.inventory.SimpleContainerData

/**
 * In 1.20.1 menu data slots travel to the client as 16-bit shorts, so values above 32767 (stored energy, for one)
 * arrive wrong. Each int is sent as two slots (low and high 16 bits) and put back together on the client.
 */
object IntSyncedData {

	/** Server side: wraps the block entity's data. Has twice as many slots. */
	fun wrap(source: ContainerData): ContainerData =
		object : ContainerData {
			override fun getCount(): Int = source.count * 2
			override fun get(index: Int): Int {
				val value = source.get(index / 2)
				return if (index % 2 == 0) value and 0xFFFF else (value ushr 16) and 0xFFFF
			}

			override fun set(index: Int, value: Int) {}
		}

	/** Client side: holds what the server sends, for [size] ints. */
	fun client(size: Int): ContainerData = SimpleContainerData(size * 2)

	fun slotCount(size: Int): Int = size * 2

	/** Reads int number [index] back from the two slots. */
	fun read(data: ContainerData, index: Int): Int =
		(data.get(index * 2) and 0xFFFF) or ((data.get(index * 2 + 1) and 0xFFFF) shl 16)

}
