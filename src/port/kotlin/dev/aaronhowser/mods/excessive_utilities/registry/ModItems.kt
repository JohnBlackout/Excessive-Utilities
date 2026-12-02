package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.item.misc.WateringCanItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.EntityLassoItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.MagicalBoomerangItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.BagOfHoldingItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.ChickenWingRingItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.FlyingSquidRingItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.AngelRingItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.RedCoalItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.WardensWakeItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.SoulFragmentItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.DropOfEvilItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.DivisionSigilItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.UnstableIngotItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.OpiniumCoreItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.EthericSwordItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.KikokuItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.HeatingCoilItem
import dev.aaronhowser.mods.excessive_utilities.block.misc.MagicalSnowGlobeBlockItem
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.item.AngelBlockItem
import dev.aaronhowser.mods.excessive_utilities.item.BedrockiumIngotItem
import dev.aaronhowser.mods.excessive_utilities.item.CompoundBowItem
import dev.aaronhowser.mods.excessive_utilities.item.MagicalAppleItem
import dev.aaronhowser.mods.excessive_utilities.item.SpeedUpgradeItem
import dev.aaronhowser.mods.excessive_utilities.item.EnderFrequencyItem
import dev.aaronhowser.mods.excessive_utilities.item.FlatTransferNodeItem
import dev.aaronhowser.mods.excessive_utilities.item.filter.FilterItem
import dev.aaronhowser.mods.excessive_utilities.item.PaintbrushItem
import dev.aaronhowser.mods.excessive_utilities.item.DestructionWandItem
import dev.aaronhowser.mods.excessive_utilities.item.BuildersWandItem
import dev.aaronhowser.mods.excessive_utilities.item.PortableScanner
import dev.aaronhowser.mods.excessive_utilities.item.ErosionShovelItem
import dev.aaronhowser.mods.excessive_utilities.item.DestructionPickaxeItem
import dev.aaronhowser.mods.excessive_utilities.item.BiomeMarkerItem
import dev.aaronhowser.mods.excessive_utilities.item.SunCrystalItem
import dev.aaronhowser.mods.excessive_utilities.item.SickleItem
import dev.aaronhowser.mods.excessive_utilities.item.ReversingHoeItem
import dev.aaronhowser.mods.excessive_utilities.item.HealingAxeItem
import dev.aaronhowser.mods.excessive_utilities.item.FireAxeItem
import dev.aaronhowser.mods.excessive_utilities.item.GlassCutterItem
import dev.aaronhowser.mods.excessive_utilities.item.TrowelItem
import dev.aaronhowser.mods.excessive_utilities.item.TesseractItem
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import dev.aaronhowser.mods.excessive_utilities.item.ManualMillBlockItem
import dev.aaronhowser.mods.excessive_utilities.item.PowerManagerItem
import net.minecraft.world.item.Tier
import net.minecraft.world.item.Tiers
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

// Part 1.1: only the items that are plain `Item`s in the original. Items with their own
// class (tools, filters, rings, ...) are ported in later parts.
object ModItems {

	val ITEM_REGISTRY: DeferredRegister<Item> =
		DeferredRegister.create(ForgeRegistries.ITEMS, ExcessiveUtilities.MOD_ID)

	private fun basic(name: String, properties: () -> Item.Properties = { Item.Properties() }): RegistryObject<Item> =
		ITEM_REGISTRY.register(name) { Item(properties()) }

	// Items that belong to blocks with a special placement rule (no automatic BlockItem)

	val RED_ORCHID: RegistryObject<Item> =
		ITEM_REGISTRY.register("red_orchid") { BlockItem(ModBlocks.RED_ORCHID.get(), Item.Properties()) }

	val MANUAL_MILL: RegistryObject<Item> =
		ITEM_REGISTRY.register("manual_mill") { ManualMillBlockItem(ModBlocks.MANUAL_MILL.get(), Item.Properties()) }

	val POWER_MANAGER: RegistryObject<Item> =
		ITEM_REGISTRY.register("power_manager") { PowerManagerItem(Item.Properties().stacksTo(1)) }

	val ANGEL_BLOCK: RegistryObject<Item> =
		ITEM_REGISTRY.register("angel_block") { AngelBlockItem(Item.Properties()) }

	val ENDER_LILY: RegistryObject<Item> =
		ITEM_REGISTRY.register("ender_lily") { BlockItem(ModBlocks.ENDER_LILY.get(), Item.Properties()) }

	val MAGICAL_APPLE: RegistryObject<Item> =
		ITEM_REGISTRY.register("magical_apple") { MagicalAppleItem(MagicalAppleItem.properties()) }
	val COMPOUND_BOW: RegistryObject<Item> =
		ITEM_REGISTRY.register("compound_bow") { CompoundBowItem(Item.Properties()) }

	val SPEED_UPGRADE: RegistryObject<Item> =
		ITEM_REGISTRY.register("speed_upgrade") { SpeedUpgradeItem(SpeedUpgradeItem.basicProperties()) }
	val SPEED_UPGRADE_MAGICAL: RegistryObject<Item> =
		ITEM_REGISTRY.register("speed_upgrade_magical") { SpeedUpgradeItem(SpeedUpgradeItem.magicalProperties(), glint = true) }
	val SPEED_UPGRADE_ULTIMATE: RegistryObject<Item> =
		ITEM_REGISTRY.register("speed_upgrade_ultimate") { SpeedUpgradeItem(SpeedUpgradeItem.ultimateProperties(), glint = true) }

	// Tools

	private fun sickle(name: String, tier: Tier): RegistryObject<Item> =
		ITEM_REGISTRY.register(name) { SickleItem(tier, SickleItem.properties(tier)) }

	val WOODEN_SICKLE = sickle("wooden_sickle", Tiers.WOOD)
	val STONE_SICKLE = sickle("stone_sickle", Tiers.STONE)
	val IRON_SICKLE = sickle("iron_sickle", Tiers.IRON)
	val GOLDEN_SICKLE = sickle("golden_sickle", Tiers.GOLD)
	val DIAMOND_SICKLE = sickle("diamond_sickle", Tiers.DIAMOND)
	val NETHERITE_SICKLE = sickle("netherite_sickle", Tiers.NETHERITE)

	val FIRE_AXE: RegistryObject<Item> =
		ITEM_REGISTRY.register("fire_axe") { FireAxeItem(FireAxeItem.properties()) }
	val HEALING_AXE: RegistryObject<Item> =
		ITEM_REGISTRY.register("healing_axe") { HealingAxeItem(HealingAxeItem.properties()) }
	val REVERSING_HOE: RegistryObject<Item> =
		ITEM_REGISTRY.register("reversing_hoe") { ReversingHoeItem(ReversingHoeItem.properties()) }
	val DESTRUCTION_PICKAXE: RegistryObject<Item> =
		ITEM_REGISTRY.register("destruction_pickaxe") { DestructionPickaxeItem(DestructionPickaxeItem.properties()) }
	val EROSION_SHOVEL: RegistryObject<Item> =
		ITEM_REGISTRY.register("erosion_shovel") { ErosionShovelItem(ErosionShovelItem.properties()) }
	val BIOME_MARKER: RegistryObject<Item> =
		ITEM_REGISTRY.register("biome_marker") { BiomeMarkerItem(Item.Properties()) }
	val PORTABLE_SCANNER: RegistryObject<Item> =
		ITEM_REGISTRY.register("portable_scanner") { PortableScanner(Item.Properties().stacksTo(1)) }
	val PAINTBRUSH: RegistryObject<Item> =
		ITEM_REGISTRY.register("paintbrush") { PaintbrushItem(PaintbrushItem.properties()) }

	val BUILDERS_WAND: RegistryObject<Item> =
		ITEM_REGISTRY.register("builders_wand") { BuildersWandItem(9, BuildersWandItem.properties()) }
	val CREATIVE_BUILDERS_WAND: RegistryObject<Item> =
		ITEM_REGISTRY.register("creative_builders_wand") { BuildersWandItem(47, BuildersWandItem.properties()) }
	val DESTRUCTION_WAND: RegistryObject<Item> =
		ITEM_REGISTRY.register("destruction_wand") { DestructionWandItem(9, DestructionWandItem.properties()) }
	val CREATIVE_DESTRUCTION_WAND: RegistryObject<Item> =
		ITEM_REGISTRY.register("creative_destruction_wand") { DestructionWandItem(47, DestructionWandItem.properties()) }

	val SUN_CRYSTAL: RegistryObject<Item> =
		ITEM_REGISTRY.register("sun_crystal") { SunCrystalItem(SunCrystalItem.properties()) }

	val TROWEL: RegistryObject<Item> = ITEM_REGISTRY.register("trowel") { TrowelItem(Item.Properties()) }
	val GLASS_CUTTER: RegistryObject<Item> = ITEM_REGISTRY.register("glass_cutter") { GlassCutterItem(Item.Properties()) }

	// Ingredients

	val BEDROCKIUM_INGOT: RegistryObject<Item> =
		ITEM_REGISTRY.register("bedrockium_ingot") { BedrockiumIngotItem(Item.Properties()) }
	val ENDER_SHARD = basic("ender_shard")
	val DEMON_INGOT = basic("demon_ingot") { Item.Properties().fireResistant() }
	val DEMON_NUGGET = basic("demon_nugget") { Item.Properties().fireResistant() }
	val ENCHANTED_INGOT = basic("enchanted_ingot")
	val EVIL_INFUSED_IRON_INGOT = basic("evil_infused_iron_ingot")
	val EVIL_INFUSED_IRON_NUGGET = basic("evil_infused_iron_nugget")
	val EYE_OF_REDSTONE = basic("eye_of_redstone")
	val LUNAR_REACTIVE_DUST = basic("lunar_reactive_dust")
	val MOON_STONE = basic("moon_stone")
	val REDSTONE_GEAR = basic("redstone_gear")
	val RESONATING_REDSTONE_CRYSTAL = basic("resonating_redstone_crystal")
	val UPGRADE_BASE = basic("upgrade_base")
	val SEMI_UNSTABLE_NUGGET = basic("semi_unstable_nugget")
	val TESSERACT: RegistryObject<Item> = ITEM_REGISTRY.register("tesseract") { TesseractItem() }

	// Materials and weapons with their own behaviour (stage 2.9)

	val RED_COAL: RegistryObject<Item> = ITEM_REGISTRY.register("red_coal") { RedCoalItem() }
	val WARDENS_WAKE: RegistryObject<Item> = ITEM_REGISTRY.register("wardens_wake") { WardensWakeItem() }
	val SOUL_FRAGMENT: RegistryObject<Item> = ITEM_REGISTRY.register("soul_fragment") { SoulFragmentItem() }
	val DROP_OF_EVIL: RegistryObject<Item> = ITEM_REGISTRY.register("drop_of_evil") { DropOfEvilItem() }
	val DIVISION_SIGIL: RegistryObject<Item> = ITEM_REGISTRY.register("division_sigil") { DivisionSigilItem() }
	val UNSTABLE_INGOT: RegistryObject<Item> = ITEM_REGISTRY.register("unstable_ingot") { UnstableIngotItem() }
	val OPINIUM_CORE: RegistryObject<Item> = ITEM_REGISTRY.register("opinium_core") { OpiniumCoreItem() }
	val ETHERIC_SWORD: RegistryObject<Item> = ITEM_REGISTRY.register("etheric_sword") { EthericSwordItem() }
	val KIKOKU: RegistryObject<Item> = ITEM_REGISTRY.register("kikoku") { KikokuItem() }
	val HEATING_COIL: RegistryObject<Item> = ITEM_REGISTRY.register("heating_coil") { HeatingCoilItem() }
	val WATERING_CAN: RegistryObject<Item> = ITEM_REGISTRY.register("watering_can") { WateringCanItem(isReinforced = false) }
	val REINFORCED_WATERING_CAN: RegistryObject<Item> = ITEM_REGISTRY.register("reinforced_watering_can") { WateringCanItem(isReinforced = true) }
	val GOLDEN_LASSO: RegistryObject<Item> = ITEM_REGISTRY.register("golden_lasso") { EntityLassoItem(canHoldHostileMobs = false) }
	val CURSED_LASSO: RegistryObject<Item> = ITEM_REGISTRY.register("cursed_lasso") { EntityLassoItem(canHoldHostileMobs = true) }
	val MAGICAL_BOOMERANG: RegistryObject<Item> = ITEM_REGISTRY.register("magical_boomerang") { MagicalBoomerangItem() }
	val BAG_OF_HOLDING: RegistryObject<Item> = ITEM_REGISTRY.register("bag_of_holding") { BagOfHoldingItem() }
	val CHICKEN_WING_RING: RegistryObject<Item> = ITEM_REGISTRY.register("chicken_wing_ring") { ChickenWingRingItem() }
	val RING_OF_THE_FLYING_SQUID: RegistryObject<Item> = ITEM_REGISTRY.register("ring_of_the_flying_squid") { FlyingSquidRingItem() }
	val ANGEL_RING: RegistryObject<Item> = ITEM_REGISTRY.register("angel_ring") { AngelRingItem() }
	val BLOCK_OF_DEMON_METAL: RegistryObject<Item> =
		ITEM_REGISTRY.register("block_of_demon_metal") { BlockItem(ModBlocks.BLOCK_OF_DEMON_METAL.get(), Item.Properties().fireResistant()) }

	// Tools and gadgets that are still plain placeholders in the original

	val PRECISION_SHEARS = basic("precision_shears")
	val PIPE_WRENCH = basic("pipe_wrench")
	val INDEXER_REMOTE = basic("indexer_remote")
	val LUX_SABER = basic("lux_saber")
	val SONAR_GOGGLES = basic("sonar_goggles")

	// Upgrades

	val STACK_UPGRADE = basic("stack_upgrade")
	val WORLD_INTERACTION_UPGRADE = basic("world_interaction_upgrade")
	val BREADTH_FIRST_SEARCH_UPGRADE = basic("breadth_first_search_upgrade")
	val DEPTH_FIRST_SEARCH_UPGRADE = basic("depth_first_search_upgrade")
	val PSEUDO_ROUND_ROBIN_UPGRADE = basic("pseudo_round_robin_upgrade")
	val CREATIVE_UPGRADE = basic("creative_upgrade")

	// Logistics (stage 2.6)
	val ITEM_FILTER: RegistryObject<Item> =
		ITEM_REGISTRY.register("item_filter") { FilterItem(isFluidFilter = false, Item.Properties().stacksTo(1)) }
	val FLUID_FILTER: RegistryObject<Item> =
		ITEM_REGISTRY.register("fluid_filter") { FilterItem(isFluidFilter = true, Item.Properties().stacksTo(1)) }
	val FLAT_TRANSFER_NODE_ITEMS: RegistryObject<Item> =
		ITEM_REGISTRY.register("flat_transfer_node_items") { FlatTransferNodeItem(Item.Properties().stacksTo(16), isItemNode = true) }
	val FLAT_TRANSFER_NODE_FLUIDS: RegistryObject<Item> =
		ITEM_REGISTRY.register("flat_transfer_node_fluids") { FlatTransferNodeItem(Item.Properties().stacksTo(16), isItemNode = false) }
	val ENDER_TRANSMITTER: RegistryObject<Item> =
		ITEM_REGISTRY.register("ender_transmitter") { EnderFrequencyItem(EnderFrequencyItem.Role.TRANSMITTER, Item.Properties()) }
	val ENDER_RECEIVER: RegistryObject<Item> =
		ITEM_REGISTRY.register("ender_receiver") { EnderFrequencyItem(EnderFrequencyItem.Role.RECEIVER, Item.Properties()) }

	val MAGICAL_SNOW_GLOBE: RegistryObject<Item> =
		ITEM_REGISTRY.register("magical_snow_globe") { MagicalSnowGlobeBlockItem(Item.Properties().stacksTo(1)) }

	// Items the original author tags excessive_utilities:not_yet_implemented. They exist but are
	// hidden from the creative tab. (Hardcoded until tags are ported.)
	// Block items of blocks the original also leaves unfinished, by id
	val NOT_YET_IMPLEMENTED_BLOCK_ITEMS: Set<String> = setOf(
		"transfer_filter", "transfer_pipe_filter", "indexer", "ender_thermic_pump", "trading_post", "terraformer",
		"climograph_base_unit", "antenna", "cooler", "dehostilifier", "dehumidifier", "heater", "humidifier",
		"magic_absorption", "magic_infuser"
	)

	val NOT_YET_IMPLEMENTED: Set<RegistryObject<Item>> = setOf(
		PRECISION_SHEARS,
		SONAR_GOGGLES,
		LUX_SABER,
		INDEXER_REMOTE
	)

}
