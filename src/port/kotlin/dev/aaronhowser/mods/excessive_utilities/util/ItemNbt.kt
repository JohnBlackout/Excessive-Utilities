package dev.aaronhowser.mods.excessive_utilities.util

import net.minecraft.world.item.ItemStack

/** Small replacement for 1.21 data components on stacks: plain values stored in the item's NBT. */
object ItemNbt {

	fun ItemStack.hasNbt(key: String): Boolean = tag?.contains(key) == true

	fun ItemStack.getNbtInt(key: String): Int? = if (hasNbt(key)) orCreateTag.getInt(key) else null

	fun ItemStack.setNbtInt(key: String, value: Int) {
		orCreateTag.putInt(key, value)
	}

	fun ItemStack.removeNbt(key: String) {
		tag?.remove(key)
	}

}
