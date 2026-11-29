package dev.aaronhowser.mods.excessive_utilities.config

import dev.aaronhowser.mods.aaron.misc.AaronDsls.section
import dev.aaronhowser.mods.excessive_utilities.attachment.SoulDebt
import net.minecraftforge.registries.ForgeRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraftforge.fml.config.ModConfig
import net.minecraftforge.common.ForgeConfigSpec
import org.apache.commons.lang3.tuple.Pair

class ServerConfig(
	private val builder: ForgeConfigSpec.Builder
) {

	lateinit var chandelierRadius: ForgeConfigSpec.IntValue
	lateinit var magnumTorchRadius: ForgeConfigSpec.IntValue
	lateinit var soundMufflerRadius: ForgeConfigSpec.DoubleValue
	lateinit var basicFilingCabinetCapacity: ForgeConfigSpec.IntValue
	lateinit var advancedFilingCabinetCapacity: ForgeConfigSpec.IntValue
	lateinit var flatItemTransferNodeSpeed: ForgeConfigSpec.IntValue
	lateinit var flatFluidTransferNodeSpeed: ForgeConfigSpec.IntValue
	lateinit var transferNodesResetPingAfterTransfer: ForgeConfigSpec.BooleanValue
	lateinit var peacefulTableOnlyInPeaceful: ForgeConfigSpec.BooleanValue
	lateinit var peacefulTableChancePerTick: ForgeConfigSpec.DoubleValue
	lateinit var healthPerSoulFragment: ForgeConfigSpec.DoubleValue
	lateinit var soulFragmentResetOnDeath: ForgeConfigSpec.EnumValue<SoulDebt.OnDeathConfig>
	lateinit var healingAxeChancePerTick: ForgeConfigSpec.DoubleValue
	lateinit var healingAxeFoodAmount: ForgeConfigSpec.IntValue
	lateinit var healingAxeSaturationAmount: ForgeConfigSpec.DoubleValue
	lateinit var healingAxeHealthTransferAmount: ForgeConfigSpec.DoubleValue
	lateinit var conveyorBeltSpeed: ForgeConfigSpec.DoubleValue
	lateinit var funnyEnderLilyTeleporting: ForgeConfigSpec.BooleanValue
	lateinit var enderPorcupineMarchTime: ForgeConfigSpec.IntValue
	lateinit var tlmChunkDistance: ForgeConfigSpec.IntValue
	lateinit var oilyFireDamageFactor: ForgeConfigSpec.DoubleValue

	lateinit var heatingCoilBurnTime: ForgeConfigSpec.IntValue
	lateinit var heatingCoilBurnCost: ForgeConfigSpec.IntValue
	lateinit var heatingCoilMaxEnergy: ForgeConfigSpec.IntValue

	lateinit var stoneDrumCapacity: ForgeConfigSpec.IntValue
	lateinit var ironDrumCapacity: ForgeConfigSpec.IntValue
	lateinit var reinforcedLargeDrumCapacity: ForgeConfigSpec.IntValue
	lateinit var demonicallyGargantuanDrumCapacity: ForgeConfigSpec.IntValue
	lateinit var bedrockDrumCapacity: ForgeConfigSpec.IntValue

	lateinit var manualMillGenerationPerPlayer: ForgeConfigSpec.DoubleValue
	lateinit var solarPanelGeneration: ForgeConfigSpec.DoubleValue
	lateinit var lunarPanelGeneration: ForgeConfigSpec.DoubleValue
	lateinit var lavaMillGeneration: ForgeConfigSpec.DoubleValue
	lateinit var fireMillGeneration: ForgeConfigSpec.DoubleValue
	lateinit var waterMillGenerationPerSide: ForgeConfigSpec.DoubleValue
	lateinit var dragonEggMillGeneration: ForgeConfigSpec.DoubleValue
	lateinit var creativeMillGeneration: ForgeConfigSpec.DoubleValue

	lateinit var redCoalGpCost: ForgeConfigSpec.DoubleValue
	lateinit var redCoalBurnTimeMultiplier: ForgeConfigSpec.DoubleValue
	lateinit var speedUpgradeGpCostMultiplier: ForgeConfigSpec.DoubleValue
	lateinit var chickenWingRingGpCost: ForgeConfigSpec.DoubleValue
	lateinit var flyingSquidRingGpCost: ForgeConfigSpec.DoubleValue
	lateinit var angelRingGpCost: ForgeConfigSpec.DoubleValue
	lateinit var wirelessFeTransmitterGpCostPerConnection: ForgeConfigSpec.DoubleValue

	lateinit var furnaceGeneratorBurnTimeMultiplier: ForgeConfigSpec.DoubleValue
	lateinit var furnaceGeneratorFePerTick: ForgeConfigSpec.IntValue
	lateinit var survivalistGeneratorBurnTimeMultiplier: ForgeConfigSpec.DoubleValue
	lateinit var survivalistGeneratorFePerTick: ForgeConfigSpec.IntValue
	lateinit var overclockedGeneratorFePerBurnTick: ForgeConfigSpec.IntValue
	lateinit var netherStarGeneratorEffectRadius: ForgeConfigSpec.DoubleValue
	lateinit var deathGeneratorEffectRadius: ForgeConfigSpec.DoubleValue
	lateinit var rainbowGeneratorFePerTick: ForgeConfigSpec.IntValue

	lateinit var isWateringCanBreakable: ForgeConfigSpec.BooleanValue
	lateinit var wateringCanRadius: ForgeConfigSpec.IntValue
	lateinit var wateringCanTickChance: ForgeConfigSpec.DoubleValue
	lateinit var wateringCanWaterUsagePerTick: ForgeConfigSpec.IntValue
	lateinit var reinforcedWateringCanRadius: ForgeConfigSpec.IntValue
	lateinit var reinforcedWateringCanTickChance: ForgeConfigSpec.DoubleValue
	lateinit var reinforcedWateringCanWaterUsagePerTick: ForgeConfigSpec.IntValue

	lateinit var enderQuarryFencePerimeterLimit: ForgeConfigSpec.IntValue
	lateinit var enderQuarryMarkerSearchDistance: ForgeConfigSpec.IntValue

	lateinit var chickenWingRingFallSpeed: ForgeConfigSpec.DoubleValue
	lateinit var chickenWingRingDurationTicks: ForgeConfigSpec.IntValue
	lateinit var chickenWingRingRechargeTicks: ForgeConfigSpec.IntValue

	lateinit var flyingSquidRingThrustMultiplier: ForgeConfigSpec.DoubleValue
	lateinit var flyingSquidRingMaxUpwardSpeed: ForgeConfigSpec.DoubleValue
	lateinit var flyingSquidRingDurationTicks: ForgeConfigSpec.IntValue
	lateinit var flyingSquidRingRechargeTicks: ForgeConfigSpec.IntValue

	lateinit var enderQuarryFePerBlock: ForgeConfigSpec.DoubleValue
	lateinit var enderQuarryBlocksPerTick: ForgeConfigSpec.DoubleValue
	lateinit var enderQuarryReplacementBlockId: ForgeConfigSpec.ConfigValue<String>
	var enderQuarryReplacementBlock: Block = Blocks.DIRT
		private set

	lateinit var eqSpeedOneSpeedMultiplier: ForgeConfigSpec.DoubleValue
	lateinit var eqSpeedTwoSpeedMultiplier: ForgeConfigSpec.DoubleValue
	lateinit var eqSpeedThreeSpeedMultiplier: ForgeConfigSpec.DoubleValue
	lateinit var eqWorldHoleIgnoresBlacklist: ForgeConfigSpec.BooleanValue

	lateinit var eqSilkTouchCostMultiplier: ForgeConfigSpec.DoubleValue
	lateinit var eqFortuneOneCostMultiplier: ForgeConfigSpec.DoubleValue
	lateinit var eqFortuneTwoCostMultiplier: ForgeConfigSpec.DoubleValue
	lateinit var eqFortuneThreeCostMultiplier: ForgeConfigSpec.DoubleValue
	lateinit var eqSpeedOneCostMultiplier: ForgeConfigSpec.DoubleValue
	lateinit var eqSpeedTwoCostMultiplier: ForgeConfigSpec.DoubleValue
	lateinit var eqSpeedThreeCostMultiplier: ForgeConfigSpec.DoubleValue
	lateinit var eqWorldHoleCostMultiplier: ForgeConfigSpec.DoubleValue

	lateinit var quantumQuarryFePerBlock: ForgeConfigSpec.DoubleValue
	lateinit var quantumQuarryBlocksPerTick: ForgeConfigSpec.DoubleValue

	lateinit var boomerangFlightDurationSeconds: ForgeConfigSpec.IntValue
	lateinit var boomerangItemPickupRadius: ForgeConfigSpec.DoubleValue
	lateinit var boomereaperangRadius: ForgeConfigSpec.DoubleValue

	lateinit var cursedEarthBurnInDay: ForgeConfigSpec.BooleanValue
	lateinit var cursedEarthMaxSpawnedMobs: ForgeConfigSpec.IntValue
	lateinit var cursedEarthCheckRadius: ForgeConfigSpec.DoubleValue
	lateinit var cursedEarthBonusStrength: ForgeConfigSpec.DoubleValue
	lateinit var cursedEarthBonusSpeed: ForgeConfigSpec.DoubleValue
	lateinit var cursedMobSoundPitchReduction: ForgeConfigSpec.DoubleValue

	lateinit var inversionRitualInterval: ForgeConfigSpec.IntValue
	lateinit var inversionRitualSpawnsPer: ForgeConfigSpec.IntValue
	lateinit var inversionRitualMaxSpawnedMonsters: ForgeConfigSpec.IntValue
	lateinit var inversionRitualKillsRequired: ForgeConfigSpec.IntValue

	lateinit var qedRadius: ForgeConfigSpec.IntValue

	lateinit var furnaceFePerTick: ForgeConfigSpec.IntValue
	lateinit var furnaceTicksPerRecipe: ForgeConfigSpec.IntValue

	lateinit var wirelessFeTransmitterRange: ForgeConfigSpec.IntValue
	lateinit var wirelessFeTransmitterRate: ForgeConfigSpec.IntValue

	lateinit var deepDarkDamageAmount: ForgeConfigSpec.DoubleValue
	lateinit var deepDarkDamageInterval: ForgeConfigSpec.IntValue
	lateinit var deepDarkSafeLightLevel: ForgeConfigSpec.IntValue

	init {
		general()

		machines()
		gridPower()
		wateringCan()
		rings()
	}

	private fun machines() {
		builder.section("machines") {
			feGenerators()

			builder.section("furnace") {
				furnaceFePerTick = builder
					.comment("The amount of FE the Furnace will burn per tick while active.")
					.defineInRange("furnaceFePerTick", 20, 0, Int.MAX_VALUE)

				furnaceTicksPerRecipe = builder
					.comment("The number of ticks it takes for the Furnace to complete a recipe.")
					.defineInRange("furnaceTicksPerRecipe", 20 * 5, 1, Int.MAX_VALUE)
			}

			builder.section("wireless_fe_transmitter") {
				wirelessFeTransmitterRange = builder
					.comment("The maximum distance in blocks that Wireless FE Transmitters will connect to blocks.")
					.defineInRange("wirelessFeTransmitterRange", 4, 1, Int.MAX_VALUE)

				wirelessFeTransmitterRate = builder
					.comment("The amount of FE per tick that Wireless FE Transmitters will transmit.")
					.defineInRange("wirelessFeTransmitterRate", 80, 1, Int.MAX_VALUE)
			}

			qedRadius = builder
				.comment("The radius that the QED looks for Ender-Flux Crystals")
				.defineInRange("qedRadius", 4, 1, Int.MAX_VALUE)

			enderQuarry()
			quantumQuarry()
		}
	}

	private fun quantumQuarry() {
		builder.section("quantum_quarry") {
			quantumQuarryFePerBlock = builder
				.comment("The amount of FE the Quantum Quarry will use per block mined.")
				.defineInRange("quantumQuarryFePerBlock", 20_000.0, 0.0, Double.MAX_VALUE)

			quantumQuarryBlocksPerTick = builder
				.comment("The maximum number of blocks the Quantum Quarry will mine per tick.")
				.defineInRange("quantumQuarryBlocksPerTick", 2.0, 0.0, Double.MAX_VALUE)
		}
	}

	private fun enderQuarry() {
		builder.section("ender_quarry") {
			enderQuarryFencePerimeterLimit = builder
				.comment("The maximum number of fence blocks that can be used to create the perimeter for an Ender Quarry.")
				.defineInRange("enderQuarryFencePerimeterLimit", 100_000, 4, Int.MAX_VALUE)

			enderQuarryMarkerSearchDistance = builder
				.comment("The maximum distance in blocks that the Ender Quarry will search for its markers.")
				.defineInRange("enderQuarryMarkerSearchDistance", 1_000, 1, Int.MAX_VALUE)

			enderQuarryFePerBlock = builder
				.comment("The amount of FE the Ender Quarry will use per block mined.")
				.defineInRange("enderQuarryFePerBlock", 10.0, 0.0, Double.MAX_VALUE)

			enderQuarryBlocksPerTick = builder
				.comment("The maximum number of blocks the Ender Quarry will mine per tick.")
				.defineInRange("enderQuarryBlocksPerTick", 0.5, 0.0, Double.MAX_VALUE)

			enderQuarryReplacementBlockId = builder
				.comment("The block that the Ender Quarry replaces mined blocks with when it does not have a World Hole Upgrade.")
				.define("enderQuarryReplacementBlock", "minecraft:dirt")

			builder.section("eq_upgrades") {
				eqSpeedOneSpeedMultiplier = builder
					.comment("How many times faster the Ender Quarry mines with a Speed I Upgrade.")
					.defineInRange("eqSpeedOneSpeedMultiplier", 1.5, 0.0, Double.MAX_VALUE)

				eqSpeedTwoSpeedMultiplier = builder
					.comment("How many times faster the Ender Quarry mines with a Speed II Upgrade.")
					.defineInRange("eqSpeedTwoSpeedMultiplier", 2.0, 0.0, Double.MAX_VALUE)

				eqSpeedThreeSpeedMultiplier = builder
					.comment("How many times faster the Ender Quarry mines with a Speed III Upgrade.")
					.defineInRange("eqSpeedThreeSpeedMultiplier", 3.0, 0.0, Double.MAX_VALUE)

				eqWorldHoleIgnoresBlacklist = builder
					.comment(
						"Whether the World Hole Upgrade removes blocks in the Ender Quarry blacklist without collecting their drops.",
						"Blocks in the Ender Quarry World Hole blacklist are never removed."
					)
					.define("eqWorldHoleIgnoresBlacklist", false)

				builder.section("eq_upgrade_costs") {
					eqSilkTouchCostMultiplier = builder
						.comment("How many times more FE the Ender Quarry will drain when it has a Silk Touch Upgrade.")
						.defineInRange("eqSilkTouchCostMultiplier", 1.5, 0.0, Double.MAX_VALUE)

					eqFortuneOneCostMultiplier = builder
						.comment("How many times more FE the Ender Quarry will drain when it has a Fortune I Upgrade.")
						.defineInRange("eqFortuneOneCostMultiplier", 5.0, 0.0, Double.MAX_VALUE)

					eqFortuneTwoCostMultiplier = builder
						.comment("How many times more FE the Ender Quarry will drain when it has a Fortune II Upgrade.")
						.defineInRange("eqFortuneTwoCostMultiplier", 20.0, 0.0, Double.MAX_VALUE)

					eqFortuneThreeCostMultiplier = builder
						.comment("How many times more FE the Ender Quarry will drain when it has a Fortune III Upgrade.")
						.defineInRange("eqFortuneThreeCostMultiplier", 80.0, 0.0, Double.MAX_VALUE)

					eqSpeedOneCostMultiplier = builder
						.comment("How many times more FE the Ender Quarry will drain when it has a Speed I Upgrade.")
						.defineInRange("eqSpeedOneCostMultiplier", 1.0, 0.0, Double.MAX_VALUE)

					eqSpeedTwoCostMultiplier = builder
						.comment("How many times more FE the Ender Quarry will drain when it has a Speed II Upgrade.")
						.defineInRange("eqSpeedTwoCostMultiplier", 1.5, 0.0, Double.MAX_VALUE)

					eqSpeedThreeCostMultiplier = builder
						.comment("How many times more FE the Ender Quarry will drain when it has a Speed III Upgrade.")
						.defineInRange("eqSpeedThreeCostMultiplier", 2.0, 0.0, Double.MAX_VALUE)

					eqWorldHoleCostMultiplier = builder
						.comment("How many times more FE the Ender Quarry will drain when it has a World Hole Upgrade.")
						.defineInRange("eqWorldHoleCostMultiplier", 1.0, 0.0, Double.MAX_VALUE)
				}
			}
		}
	}

	private fun rings() {
		builder.section("rings") {
			builder.comment("GP costs are defined elsewhere!")

			builder.section("chicken_wing_ring") {
				chickenWingRingFallSpeed = builder
					.comment("The max fall speed when using a Chicken Wing Ring.")
					.defineInRange("chickenWingRingFallSpeed", 0.1, 0.0, Double.MAX_VALUE)

				chickenWingRingDurationTicks = builder
					.comment("The number of ticks that the Chicken Wing Ring will last.")
					.defineInRange("chickenWingRingDurationTicks", 20 * 10, 1, Int.MAX_VALUE)

				chickenWingRingRechargeTicks = builder
					.comment("The number of ticks that the Chicken Wing Ring will take to fully recharge.")
					.defineInRange("chickenWingRingRechargeTicks", 20 * 5, 1, Int.MAX_VALUE)
			}

			builder.section("flying_squid_ring") {
				flyingSquidRingThrustMultiplier = builder
					.comment("How many times stronger than your gravity the upward thrust of the Ring of the Flying Squid is.")
					.defineInRange("flyingSquidRingThrustMultiplier", 1.1, 0.0, Double.MAX_VALUE)

				flyingSquidRingMaxUpwardSpeed = builder
					.comment("The maximum upward speed in blocks per tick that the Ring of the Flying Squid will push you.")
					.defineInRange("flyingSquidRingMaxUpwardSpeed", 1.0, 0.0, Double.MAX_VALUE)

				flyingSquidRingDurationTicks = builder
					.comment("The number of ticks that the Ring of the Flying Squid will last.")
					.defineInRange("flyingSquidRingDurationTicks", 20 * 15, 1, Int.MAX_VALUE)

				flyingSquidRingRechargeTicks = builder
					.comment("The number of ticks that the Ring of the Flying Squid will take to fully recharge.")
					.defineInRange("flyingSquidRingRechargeTicks", 20 * 10, 1, Int.MAX_VALUE)
			}
		}
	}

	private fun wateringCan() {
		builder.section("watering_can") {
			isWateringCanBreakable = builder
				.comment("Whether the Watering Can should be broken when used by a fake player.")
				.define("isWateringCanBreakable", true)

			wateringCanRadius = builder
				.comment("The radius in blocks around the player that the Watering Can will effect.")
				.defineInRange("wateringCanRadius", 3, 1, Int.MAX_VALUE)

			wateringCanTickChance = builder
				.comment("The chance that each block in the radius will get ticked when the Watering Can is used.")
				.defineInRange("wateringCanTickChance", 0.3, 0.0, 1.0)

			wateringCanWaterUsagePerTick = builder
				.comment(
					"The amount of water in millibuckets that the Watering Can will use per tick.",
					"Setting this to 0 will make it not require water at all."
				)
				.defineInRange("wateringCanWaterUsagePerTick", 10, 0, Int.MAX_VALUE)

			reinforcedWateringCanRadius = builder
				.comment("The radius in blocks around the player that the Reinforced Watering Can will effect.")
				.defineInRange("reinforcedWateringCanRadius", 5, 1, Int.MAX_VALUE)

			reinforcedWateringCanTickChance = builder
				.comment("The chance that each block in the radius will get ticked when the Reinforced Watering Can is used.")
				.defineInRange("reinforcedWateringCanTickChance", 0.5, 0.0, 1.0)

			reinforcedWateringCanWaterUsagePerTick = builder
				.comment(
					"The amount of water in millibuckets that the Reinforced Watering Can will use per tick.",
					"Setting this to 0 will make it not require water at all."
				)
				.defineInRange("reinforcedWateringCanWaterUsagePerTick", 10, 0, Int.MAX_VALUE)
		}
	}

	private fun feGenerators() {
		builder.section("fe_generators") {
			furnaceGeneratorBurnTimeMultiplier = builder
				.comment("How many times longer should a furnace fuel burn in the Furnace Generator compared to a regular furnace.")
				.defineInRange("furnaceGeneratorBurnTimeMultiplier", 2.5, 0.0, Double.MAX_VALUE)

			furnaceGeneratorFePerTick = builder
				.comment("How much FE per tick the Furnace Generator produces when active.")
				.defineInRange("furnaceGeneratorFePerTick", 40, 1, Int.MAX_VALUE)

			survivalistGeneratorBurnTimeMultiplier = builder
				.comment("How many times longer should a furnace fuel burn in the Survivalist Generator compared to a regular furnace.")
				.defineInRange("survivalistGeneratorBurnTimeMultiplier", 100.0, 0.0, Double.MAX_VALUE)

			survivalistGeneratorFePerTick = builder
				.comment("How much FE per tick the Survivalist Generator produces when active.")
				.defineInRange("survivalistGeneratorFePerTick", 5, 1, Int.MAX_VALUE)

			overclockedGeneratorFePerBurnTick = builder
				.comment("How much FE the Overclocked Generator burns for each tick tha the item would have burned in a Furnace.")
				.defineInRange("overclockedGeneratorFePerBurnTick", 40, 1, Int.MAX_VALUE)

			netherStarGeneratorEffectRadius = builder
				.comment("The radius in blocks that the Nether Star Generator applies the Withering II effect while active.")
				.defineInRange("netherStarGeneratorEffectRadius", 10.0, 0.0, Double.MAX_VALUE)

			deathGeneratorEffectRadius = builder
				.comment("The radius in blocks that the Death Generator applies the Doom effect while active.")
				.defineInRange("deathGeneratorEffectRadius", 3.0, 0.0, Double.MAX_VALUE)

			rainbowGeneratorFePerTick = builder
				.comment("How much FE per tick the Rainbow Generator produces when active.")
				.defineInRange("rainbowGeneratorFePerTick", 25_000_000, 1, Int.MAX_VALUE)
		}
	}

	private fun gridPower() {
		builder.section("grid_power") {
			builder.section("gp_generation") {
				manualMillGenerationPerPlayer = builder
					.comment("The amount of GP the Manual Mill generates per player cranking it.")
					.defineInRange("manualMillGenerationPerPlayer", 15.0, 1.0, Double.MAX_VALUE)

				solarPanelGeneration = builder
					.comment("The amount of GP the Solar Panel generates when it can see the sun.")
					.defineInRange("solarPanelGeneration", 1.0, 1.0, Double.MAX_VALUE)

				lunarPanelGeneration = builder
					.comment("The amount of GP the Lunar Panel generates when it can see the moon.")
					.defineInRange("lunarPanelGeneration", 1.0, 1.0, Double.MAX_VALUE)

				lavaMillGeneration = builder
					.comment("The amount of GP the Lava Mill generates when Lava is adjacent.")
					.defineInRange("lavaMillGeneration", 2.0, 1.0, Double.MAX_VALUE)

				fireMillGeneration = builder
					.comment("The amount of GP the Fire Mill generates when Fire is below it.")
					.defineInRange("fireMillGeneration", 4.0, 1.0, Double.MAX_VALUE)

				waterMillGenerationPerSide = builder
					.comment("The amount of GP the Water Mill generates per side with flowing water adjacent.")
					.defineInRange("waterMillGenerationPerSide", 4.0, 1.0, Double.MAX_VALUE)

				dragonEggMillGeneration = builder
					.comment("The amount of GP the Dragon Egg Mill generates when a Dragon Egg is on top of it.")
					.defineInRange("dragonEggMillGeneration", 500.0, 1.0, Double.MAX_VALUE)

				creativeMillGeneration = builder
					.comment("The amount of GP the Creative Mill generates.")
					.defineInRange("creativeMillGeneration", 10_000.0, 1.0, Double.MAX_VALUE)
			}

			builder.section("gp_usage") {
				redCoalGpCost = builder
					.comment("The amount of GP to be occupied while a piece of Red Coal is burning in a Furnace.")
					.defineInRange("redCoalGpCost", 4.0, 0.0, Double.MAX_VALUE)

				redCoalBurnTimeMultiplier = builder
					.comment("How many times longer should a piece of Red Coal burn in a Furnace compared to regular coal.")
					.defineInRange("redCoalBurnTimeMultiplier", 8.0, 0.0, Double.MAX_VALUE)

				speedUpgradeGpCostMultiplier = builder
					.comment(
						"The multiplier applied to the GP cost of Speed Upgrades.",
						"Note that you can also change the GP cost formula directly using KubeJS.",
					)
					.defineInRange("speedUpgradeGpCostMultiplier", 1.0, 0.0, Double.MAX_VALUE)

				chickenWingRingGpCost = builder
					.comment("The amount of GP to be occupied while using a Chicken Wing Ring.")
					.defineInRange("chickenWingRingGpCost", 1.0, 0.0, Double.MAX_VALUE)

				flyingSquidRingGpCost = builder
					.comment("The amount of GP to be occupied while using a Flying Squid Ring.")
					.defineInRange("flyingSquidRingGpCost", 16.0, 0.0, Double.MAX_VALUE)

				angelRingGpCost = builder
					.comment("The amount of GP to be occupied while flying with an Angel Ring.")
					.defineInRange("angelRingGpCost", 64.0, 0.0, Double.MAX_VALUE)

				wirelessFeTransmitterGpCostPerConnection = builder
					.comment("The amount of GP to be occupied per connection while using a Wireless FE Transmitter.")
					.defineInRange("wirelessFeTransmitterGpCostPerConnection", 1.0, 0.0, Double.MAX_VALUE)
			}
		}
	}

	private fun general() {
		builder.section("general") {
			chandelierRadius = builder
				.comment("The radius in blocks that a Chandelier prevents monster spawns.")
				.defineInRange("chandelierRadius", 16, 1, Int.MAX_VALUE)

			magnumTorchRadius = builder
				.comment("The radius in blocks that a Magnum Torch prevents monster spawns.")
				.defineInRange("magnumTorchRadius", 64, 1, Int.MAX_VALUE)

			soundMufflerRadius = builder
				.comment("The radius in blocks that a Sound Muffler prevents Sculk Sensors, Shriekers, and Wardens from hearing vibrations.")
				.defineInRange("soundMufflerRadius", 8.0, 0.0, Double.MAX_VALUE)

			conveyorBeltSpeed = builder
				.comment("The speed in blocks per tick that Conveyor Belts will move entities.")
				.defineInRange("conveyorBeltSpeed", 0.1, 0.0, Double.MAX_VALUE)

			funnyEnderLilyTeleporting = builder
				.comment("Whether Ender Lilies should teleport away when they get wet.")
				.define("funnyEnderLilyTeleporting", true)

			enderPorcupineMarchTime = builder
				.comment("The number of ticks that the Ender Porcupine will wait at each position before moving to the next one")
				.defineInRange("enderPorcupineMarchTime", 20, 1, Int.MAX_VALUE)

			tlmChunkDistance = builder
				.comment("How many chunks are between each player's \"home location\" in The Last Millennium")
				.defineInRange("tlmChunkDistance", 1024, 2, 100)

			oilyFireDamageFactor = builder
				.comment("How much to multiply incoming fire damage when you have the Oily potion applied")
				.defineInRange("oilyFireDamageFactor", 1.2, 0.0, Double.MAX_VALUE)

			builder.section("healing_axe") {
				healingAxeChancePerTick = builder
					.comment("The chance per tick that the Healing Axe will feed you a bit.")
					.defineInRange("healingAxeChancePerTick", 1.0 / 100, 0.0, 1.0)

				healingAxeFoodAmount = builder
					.comment("The amount of hunger points that the Healing Axe will restore when it feeds you.")
					.defineInRange("healingAxeFoodAmount", 1, 0, Int.MAX_VALUE)

				healingAxeSaturationAmount = builder
					.comment("The amount of saturation points that the Healing Axe will restore when it feeds you.")
					.defineInRange("healingAxeSaturationAmount", 0.2, 0.0, Double.MAX_VALUE)

				healingAxeHealthTransferAmount = builder
					.comment("The amount of health that the Healing Axe will transfer between you and the entity you hit.")
					.defineInRange("healingAxeHealthTransferAmount", 4.0, 0.0, Double.MAX_VALUE)
			}

			builder.section("filing_cabinets") {
				basicFilingCabinetCapacity = builder
					.comment("The maximum number of items that a Basic Filing Cabinet can hold.")
					.defineInRange("basicFilingCabinetCapacity", 270, 1, Int.MAX_VALUE)

				advancedFilingCabinetCapacity = builder
					.comment("The maximum number of items that an Advanced Filing Cabinet can hold.")
					.defineInRange("advancedFilingCabinetCapacity", 540, 1, Int.MAX_VALUE)
			}

			builder.section("flat_transfer_nodes") {
				flatItemTransferNodeSpeed = builder
					.comment("The number of items per tick that Flat Item Transfer Nodes will transfer.")
					.defineInRange("flatItemTransferNodeSpeed", 64 / (20 * 2), 1, Int.MAX_VALUE)

				flatFluidTransferNodeSpeed = builder
					.comment("The amount of fluid in millibuckets per tick that Flat Fluid Transfer Nodes will transfer.")
					.defineInRange("flatFluidTransferNodeSpeed", 1000 / 20, 1, Int.MAX_VALUE)
			}

			transferNodesResetPingAfterTransfer = builder
				.comment("Whether Transfer Nodes should restart their search after they finish inserting their buffered contents into an inventory.")
				.define("transferNodesResetPingAfterTransfer", true)

			builder.section("peaceful_table") {
				peacefulTableOnlyInPeaceful = builder
					.comment("Whether the Peaceful Table should only work when the difficulty is set to Peaceful.")
					.define("peacefulTableOnlyInPeaceful", true)

				peacefulTableChancePerTick = builder
					.comment("The chance per tick that the Peaceful Table will try to generate a drop.")
					.defineInRange("peacefulTableChancePerTick", 1.0 / 20 / 30, 0.0, 1.0)
			}

			builder.section("cursed_earth") {
				cursedEarthBurnInDay = builder
					.comment("Should Cursed Earth burn when exposed to sunlight?")
					.define("cursedEarthBurnInDay", true)

				cursedEarthMaxSpawnedMobs = builder
					.comment("The maximum number of mobs around a Cursed Earth before it stops trying to spawn more.")
					.defineInRange("cursedEarthMaxSpawnedMobs", 10, 1, Int.MAX_VALUE)

				cursedEarthCheckRadius = builder
					.comment("The radius in blocks around a Cursed Earth block that it checks for nearby mobs before trying to spawn more.")
					.defineInRange("cursedEarthCheckRadius", 8.0, 0.0, Double.MAX_VALUE)

				cursedEarthBonusStrength = builder
					.comment("How many times more damage mobs spawned by Cursed Earth inflict.")
					.defineInRange("cursedEarthBonusStrength", 1.5, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY)

				cursedEarthBonusSpeed = builder
					.comment("How many times faster mobs spawned by Cursed Earth move.")
					.defineInRange("cursedEarthBonusSpeed", 0.2, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY)

				cursedMobSoundPitchReduction = builder
					.comment("How much lower the pitch of sounds played by cursed mobs should be.")
					.defineInRange("cursedMobSoundPitchReduction", 0.2, 0.0, 1.0)
			}

			builder.section("inversion_ritual") {
				inversionRitualInterval = builder
					.comment("The number of ticks between each time the Ritual tries to spawn a new wave of monsters.")
					.defineInRange("inversionRitualInterval", 20, 1, Int.MAX_VALUE)

				inversionRitualSpawnsPer = builder
					.comment("How many monsters are spawned in each wave.")
					.defineInRange("inversionRitualSpawnsPer", 1, 1, Int.MAX_VALUE)

				inversionRitualMaxSpawnedMonsters = builder
					.comment("The maximum number of monsters the Ritual can have spawned at once.")
					.defineInRange("inversionRitualMaxSpawnedMonsters", 100, 1, Int.MAX_VALUE)

				inversionRitualKillsRequired = builder
					.comment("How many monsters must be killed to complete the Ritual.")
					.defineInRange("inversionRitualKillsPer", 100, 1, Int.MAX_VALUE)
			}

			builder.section("the_depths") {
				deepDarkDamageAmount = builder
					.comment("How many points of damage you get from being in darkness in the Deep Dark.")
					.defineInRange("deepDarkDamageAmount", 1.0, 0.0, Double.MAX_VALUE)

				deepDarkDamageInterval = builder
					.comment("How many ticks you have to be in darkness in the Deep Dark before getting hurt.")
					.defineInRange("deepDarkDamageInterval", 100, 0, Int.MAX_VALUE)

				deepDarkSafeLightLevel = builder
					.comment("What light level provides safety in the Deep Dark.")
					.defineInRange("deepDarkSafeLightLevel", 4, 0, 15)
			}

			builder.section("heating_coil") {
				heatingCoilBurnTime = builder
					.comment("The number of ticks a Heating Coil will burn in a Furnace.")
					.defineInRange("heatingCoilBurnTime", 20, 1, Int.MAX_VALUE)

				heatingCoilBurnCost = builder
					.comment("How much FE will be spent when a Heating Coil is used as Furnace fuel.")
					.defineInRange("heatingCoilBurnCost", 50, 1, Int.MAX_VALUE)

				heatingCoilMaxEnergy = builder
					.comment("The maximum amount of FE a Heating Coil can store.")
					.defineInRange("heatingCoilMaxEnergy", 1_500_000, 1, Int.MAX_VALUE)
			}

			builder.section("drums") {
				stoneDrumCapacity = builder
					.comment("The fluid capacity of Stone Drums in millibuckets.")
					.defineInRange("stoneDrumCapacity", 16_000, 1, Int.MAX_VALUE)

				ironDrumCapacity = builder
					.comment("The fluid capacity of Iron Drums in millibuckets.")
					.defineInRange("ironDrumCapacity", 256_000, 1, Int.MAX_VALUE)

				reinforcedLargeDrumCapacity = builder
					.comment("The fluid capacity of Reinforced Large Drums in millibuckets.")
					.defineInRange("reinforcedLargeDrumCapacity", 4_096_000, 1, Int.MAX_VALUE)

				demonicallyGargantuanDrumCapacity = builder
					.comment("The fluid capacity of Demonically Gargantuan Drums in millibuckets.")
					.defineInRange("demonicallyGargantuanDrumCapacity", 65_536_000, 1, Int.MAX_VALUE)

				bedrockDrumCapacity = builder
					.comment("The fluid capacity of Bedrock Drums in millibuckets.")
					.defineInRange("bedrockDrumCapacity", 1_048_576_000, 1, Int.MAX_VALUE)
			}

			builder.section("boomerang") {
				boomerangFlightDurationSeconds = builder
					.comment("The number of seconds a Boomerang will fly before returning to its owner.")
					.defineInRange("boomerangFlightDurationSeconds", 3, 1, Int.MAX_VALUE / 20)

				boomerangItemPickupRadius = builder
					.comment("The radius in blocks around the Boomerang that it will pick up items.")
					.defineInRange("boomerangItemPickupRadius", 4.0, 0.0, Double.MAX_VALUE)

				boomereaperangRadius = builder
					.comment("The radius in blocks around the Boomerang that it will break plants if it has the Boomereaperang enchantment.")
					.defineInRange("boomereaperangRadius", 4.0, 0.0, Double.MAX_VALUE)
			}

			builder.section("soul_fragments") {
				healthPerSoulFragment = builder
					.comment("The amount of health that each Soul Fragment is worth.")
					.defineInRange("healthPerSoulFragment", 2.0, 0.0, Double.MAX_VALUE)

				soulFragmentResetOnDeath = builder
					.comment(
						"What should happen to your Soul Debt/Surplus when you die.",
						"KEEP: You keep all of your Soul Debt/Surplus",
						"RESET: You reset to having 0 Soul Debt/Surplus",
						"REMOVE_NEGATIVE: You keep Soul Surplus, but reset Soul Debt to 0"
					)
					.defineEnum("soulFragmentResetOnDeath", SoulDebt.OnDeathConfig.KEEP)
			}
		}
	}

	companion object {
		private val configPair: Pair<ServerConfig, ForgeConfigSpec> = ForgeConfigSpec.Builder().configure(::ServerConfig)

		@JvmField
		val CONFIG: ServerConfig = configPair.left
		val CONFIG_SPEC: ForgeConfigSpec = configPair.right

		fun updateCachedValues(config: ModConfig) {
			if (config.getSpec() !== CONFIG_SPEC) return

			val configuredBlockId = CONFIG.enderQuarryReplacementBlockId.get()
			val replacementBlockId = ResourceLocation.tryParse(configuredBlockId)

			CONFIG.enderQuarryReplacementBlock = if (replacementBlockId != null) {
				ForgeRegistries.BLOCKS.getValue(replacementBlockId)?.takeIf { it != Blocks.AIR } ?: Blocks.DIRT
			} else {
				Blocks.DIRT
			}
		}
	}

}