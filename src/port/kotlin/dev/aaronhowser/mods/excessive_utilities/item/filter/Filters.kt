package dev.aaronhowser.mods.excessive_utilities.item.filter

import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.ChatFormatting
import net.minecraft.core.NonNullList
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.StringTag
import net.minecraft.nbt.Tag
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent
import net.minecraft.world.ContainerHelper
import net.minecraft.world.item.ItemStack
import net.minecraftforge.fluids.FluidStack
import net.minecraftforge.fluids.FluidUtil

/** The flags of the Item and Fluid Filters. The fluid filter has no IGNORE_DAMAGE. */
enum class FilterFlag(val id: String, val langOn: String, val langOff: String) {
	INVERTED("inverted", ModMenuLang.INVERTED_ON, ModMenuLang.INVERTED_OFF),
	USE_TAGS("use_tags", ModMenuLang.USE_TAGS_ON, ModMenuLang.USE_TAGS_OFF),
	IGNORE_DAMAGE("ignore_damage", ModMenuLang.IGNORE_DAMAGE_ON, ModMenuLang.IGNORE_DAMAGE_OFF),
	IGNORE_ALL_COMPONENTS("ignore_all_components", ModMenuLang.IGNORE_ALL_COMPONENTS_ON, ModMenuLang.IGNORE_ALL_COMPONENTS_OFF);

	fun getMessage(isOn: Boolean): MutableComponent = Component.translatable(if (isOn) langOn else langOff)

	companion object {
		fun byId(id: String): FilterFlag? = values().firstOrNull { it.id == id }
	}
}

/**
 * What a filter stack holds, kept in its NBT (1.21: a data component): 16 example items and the flags.
 * The examples are real items moved in from the player's inventory, as in the original.
 */
object FilterData {

	const val CONTAINER_SIZE = 16
	private const val FILTER_NBT = "Filter"
	private const val FLAGS_NBT = "Flags"

	fun getItems(filterStack: ItemStack): NonNullList<ItemStack> {
		val list = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY)
		val tag = filterStack.tag?.getCompound(FILTER_NBT) ?: return list
		ContainerHelper.loadAllItems(tag, list)
		return list
	}

	fun setItem(filterStack: ItemStack, slot: Int, stack: ItemStack) {
		if (slot !in 0 until CONTAINER_SIZE) return
		val items = getItems(filterStack)
		items[slot] = stack.copy()

		val tag = filterStack.orCreateTag.getCompound(FILTER_NBT)
		tag.remove("Items")
		ContainerHelper.saveAllItems(tag, items, false)
		filterStack.orCreateTag.put(FILTER_NBT, tag)
	}

	fun getFlags(filterStack: ItemStack): Set<FilterFlag> {
		val tag = filterStack.tag?.getCompound(FILTER_NBT) ?: return emptySet()
		val list = tag.getList(FLAGS_NBT, Tag.TAG_STRING.toInt())
		return (0 until list.size).mapNotNull { FilterFlag.byId(list.getString(it)) }.toSet()
	}

	fun toggleFlag(filterStack: ItemStack, flag: FilterFlag) {
		val flags = getFlags(filterStack).toMutableSet()
		if (!flags.remove(flag)) flags.add(flag)

		val list = ListTag()
		for (f in flags) list.add(StringTag.valueOf(f.id))

		val tag = filterStack.orCreateTag.getCompound(FILTER_NBT)
		tag.put(FLAGS_NBT, list)
		filterStack.orCreateTag.put(FILTER_NBT, tag)
	}

	fun appendTooltip(filterStack: ItemStack, tooltip: MutableList<Component>, names: (ItemStack) -> Component?) {
		for (flag in getFlags(filterStack)) {
			tooltip.add(flag.getMessage(true).withStyle(ChatFormatting.BLUE))
		}

		val items = getItems(filterStack)
		for (row in 0 until 4) {
			val rowNames = (0 until 4).mapNotNull { column ->
				val stack = items[row * 4 + column]
				if (stack.isEmpty) null else names(stack)
			}
			if (rowNames.isEmpty()) continue

			val line = Component.empty()
			for ((i, name) in rowNames.withIndex()) {
				line.append(name)
				if (i < rowNames.size - 1) line.append(", ")
			}
			tooltip.add(line.withStyle(ChatFormatting.GRAY))
		}
	}

	// Item filter

	fun passesItemFilter(filterStack: ItemStack, checkedStack: ItemStack): Boolean {
		val flags = getFlags(filterStack)
		val isInverted = FilterFlag.INVERTED in flags
		if (checkedStack.isEmpty) return isInverted

		for (stackInFilter in getItems(filterStack)) {
			if (stackInFilter.isEmpty) continue

			// A filter inside a filter: passing it counts as a match
			if (stackInFilter.`is`(ModItems.ITEM_FILTER.get())) {
				return passesItemFilter(stackInFilter, checkedStack) != isInverted
			}

			if (FilterFlag.USE_TAGS in flags) {
				val tagsMatch = stackInFilter.tags.anyMatch { checkedStack.`is`(it) }
				if (tagsMatch) return !isInverted
			}

			if (!stackInFilter.`is`(checkedStack.item)) continue

			if (FilterFlag.IGNORE_ALL_COMPONENTS in flags) return !isInverted

			if (FilterFlag.IGNORE_DAMAGE in flags) {
				return sameTagsWithoutDamage(stackInFilter, checkedStack) != isInverted
			}

			return ItemStack.isSameItemSameTags(stackInFilter, checkedStack) != isInverted
		}

		return isInverted
	}

	private fun sameTagsWithoutDamage(left: ItemStack, right: ItemStack): Boolean {
		fun withoutDamage(stack: ItemStack): CompoundTag? {
			val tag = stack.tag?.copy() ?: return null
			tag.remove("Damage")
			return if (tag.isEmpty) null else tag
		}
		return withoutDamage(left) == withoutDamage(right)
	}

	// Fluid filter

	fun passesFluidFilter(filterStack: ItemStack, checkedStack: FluidStack): Boolean {
		val flags = getFlags(filterStack)
		val isInverted = FilterFlag.INVERTED in flags
		if (checkedStack.isEmpty) return isInverted

		for (stackInFilter in getItems(filterStack)) {
			if (stackInFilter.isEmpty) continue

			if (stackInFilter.`is`(ModItems.FLUID_FILTER.get())) {
				return passesFluidFilter(stackInFilter, checkedStack) != isInverted
			}

			val filterFluid = FluidUtil.getFluidContained(stackInFilter).orElse(FluidStack.EMPTY)
			if (filterFluid.isEmpty) continue

			if (FilterFlag.USE_TAGS in flags) {
				val tagsMatch = filterFluid.fluid.builtInRegistryHolder().tags().anyMatch { checkedStack.fluid.`is`(it) }
				if (tagsMatch) return !isInverted
			}

			if (FilterFlag.IGNORE_ALL_COMPONENTS in flags && filterFluid.fluid.isSame(checkedStack.fluid)) return !isInverted

			if (filterFluid.isFluidEqual(checkedStack)) return !isInverted
		}

		return isInverted
	}

	fun fluidName(stack: ItemStack): Component? {
		val fluid = FluidUtil.getFluidContained(stack).orElse(FluidStack.EMPTY)
		return if (fluid.isEmpty) null else fluid.displayName
	}

}
