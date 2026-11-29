package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.util.AaronShim.toComponent
import dev.aaronhowser.mods.excessive_utilities.util.ItemNbt.getNbtInt
import dev.aaronhowser.mods.excessive_utilities.util.ItemNbt.setNbtInt
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import java.awt.Color

// The 1.21 "charge" data component is stored as an int in the item's NBT ("charge").
class SunCrystalItem(properties: Properties) : Item(properties) {

	override fun onEntityItemUpdate(stack: ItemStack, entity: ItemEntity): Boolean {
		val level = entity.level()
		if (level.isClientSide) return false

		val charge = getCharge(stack)
		if (charge >= MAX_CHARGE) return false

		if (!level.isDay) return false
		if (!level.canSeeSky(entity.blockPosition())) return false

		stack.setNbtInt(CHARGE_KEY, charge + 1)
		entity.item = stack.copy()

		return false
	}

	override fun getBarColor(stack: ItemStack): Int = Color.YELLOW.rgb

	override fun isBarVisible(stack: ItemStack): Boolean {
		val charge = getCharge(stack)
		return charge in 1 until MAX_CHARGE
	}

	override fun getBarWidth(stack: ItemStack): Int {
		return (getCharge(stack) / MAX_CHARGE.toFloat() * 13).toInt()
	}

	override fun appendHoverText(
		stack: ItemStack,
		level: Level?,
		tooltipComponents: MutableList<Component>,
		tooltipFlag: TooltipFlag
	) {
		val percent = (getCharge(stack) / MAX_CHARGE.toFloat() * 100).toInt()
		tooltipComponents += ModMenuLang.SOLAR_POWER.toComponent(percent)
	}

	companion object {
		const val MAX_CHARGE = 20 * 30
		const val CHARGE_KEY = "charge"

		fun getCharge(stack: ItemStack): Int = stack.getNbtInt(CHARGE_KEY) ?: 0

		fun properties(): Properties = Properties().stacksTo(1)

		fun getItemColor(stack: ItemStack, tintIndex: Int): Int {
			if (tintIndex != 1) return 0xFFFFFFFF.toInt()

			val percent = getCharge(stack).toFloat() / MAX_CHARGE.toFloat()

			val startA = 0x3E
			val endA = 0xFF
			val a = (startA + ((endA - startA) * percent)).toInt()

			return (a shl 24) or 0xFFFFFF
		}
	}

}
