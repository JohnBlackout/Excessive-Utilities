package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.util.AaronShim.toComponent
import net.minecraft.network.chat.Component
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Rarity
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level

class SpeedUpgradeItem(properties: Properties, private val glint: Boolean = false) : Item(properties) {

	override fun isFoil(stack: ItemStack): Boolean = glint || super.isFoil(stack)

	override fun appendHoverText(
		stack: ItemStack,
		level: Level?,
		tooltipComponents: MutableList<Component>,
		tooltipFlag: TooltipFlag
	) {
		val gpCost = getGpCost(stack.count)
		val formattedGpCost = "%.2f".format(gpCost)

		tooltipComponents += ModMenuLang.GP_COST.toComponent(formattedGpCost)
	}

	companion object {
		fun basicProperties(): Properties = Properties().stacksTo(4).rarity(Rarity.UNCOMMON)
		fun magicalProperties(): Properties = Properties().stacksTo(16).rarity(Rarity.RARE)
		fun ultimateProperties(): Properties = Properties().stacksTo(64).rarity(Rarity.EPIC)

		private var gpCostCalculator: (Int) -> Double = { stackSize ->
			if (stackSize <= 0) {
				0.0
			} else {
				stackSize * (122 + 4 * stackSize) / 126.0
			}
		}

		fun getGpCost(stackSize: Int): Double {
			val baseCost = gpCostCalculator(stackSize)
			val multiplier = ServerConfig.CONFIG.speedUpgradeGpCostMultiplier.get()

			return baseCost * multiplier
		}

		@JvmStatic
		fun setGpCostCalculator(newFunction: (Int) -> Double) {
			gpCostCalculator = newFunction
		}
	}

}
