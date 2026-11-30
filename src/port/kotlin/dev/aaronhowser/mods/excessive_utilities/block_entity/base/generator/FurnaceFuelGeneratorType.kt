package dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator

import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import net.minecraft.util.StringRepresentable

enum class FurnaceFuelGeneratorType(
	val id: String,
	val baseGeneratorType: GeneratorType,
	private val burnTimeMultiplierGetter: () -> Double,
	private val fePerTickGetter: () -> Int
) : StringRepresentable {
	FURNACE(
		"furnace",
		GeneratorType.FURNACE,
		{ ServerConfig.CONFIG.furnaceGeneratorBurnTimeMultiplier.get() },
		{ ServerConfig.CONFIG.furnaceGeneratorFePerTick.get() }
	),
	SURVIVAL(
		"survival",
		GeneratorType.SURVIVALIST,
		{ ServerConfig.CONFIG.survivalistGeneratorBurnTimeMultiplier.get() },
		{ ServerConfig.CONFIG.survivalistGeneratorFePerTick.get() }
	),
	OVERCLOCKED(
		"overclocked",
		GeneratorType.OVERCLOCKED,
		{ 0.0 }, // Burn time is zero ticks, it just burns the whole item instantly
		{ ServerConfig.CONFIG.overclockedGeneratorFePerBurnTick.get() }
	)

	;

	val burnTimeMultiplier: Double
		get() = burnTimeMultiplierGetter()

	val fePerTick: Int
		get() = fePerTickGetter()

	override fun getSerializedName(): String = id

}
