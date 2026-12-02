package dev.aaronhowser.mods.excessive_utilities.block_entity.quarry

import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig

enum class EnderQuarryUpgradeType(val costMultiplier: () -> Double) {
	NONE({ 1.0 }),
	SILK_TOUCH({ ServerConfig.CONFIG.eqSilkTouchCostMultiplier.get() }),
	FORTUNE_ONE({ ServerConfig.CONFIG.eqFortuneOneCostMultiplier.get() }),
	FORTUNE_TWO({ ServerConfig.CONFIG.eqFortuneTwoCostMultiplier.get() }),
	FORTUNE_THREE({ ServerConfig.CONFIG.eqFortuneThreeCostMultiplier.get() }),
	SPEED_ONE({ ServerConfig.CONFIG.eqSpeedOneCostMultiplier.get() }),
	SPEED_TWO({ ServerConfig.CONFIG.eqSpeedTwoCostMultiplier.get() }),
	SPEED_THREE({ ServerConfig.CONFIG.eqSpeedThreeCostMultiplier.get() }),
	WORLD_HOLE({ ServerConfig.CONFIG.eqWorldHoleCostMultiplier.get() });

	/** Upgrades that cannot be used together (only one drop modifier and one speed). */
	fun getIncompatibleUpgrades(): List<EnderQuarryUpgradeType> {
		val drops = listOf(SILK_TOUCH, FORTUNE_ONE, FORTUNE_TWO, FORTUNE_THREE)
		val speed = listOf(SPEED_ONE, SPEED_TWO, SPEED_THREE)
		return when (this) {
			in drops -> drops
			in speed -> speed
			else -> listOf(this)
		}
	}
}
