package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block.AngelBlock
import dev.aaronhowser.mods.excessive_utilities.block.BlackoutCurtainBlock
import dev.aaronhowser.mods.excessive_utilities.block.ConveyorBeltBlock
import dev.aaronhowser.mods.excessive_utilities.block.EnderCoreBlock
import dev.aaronhowser.mods.excessive_utilities.block.GeneratorBlock
import dev.aaronhowser.mods.excessive_utilities.block.SpikeBlock
import dev.aaronhowser.mods.excessive_utilities.block.MagnumTorchBlock
import dev.aaronhowser.mods.excessive_utilities.block.ChandelierBlock
import dev.aaronhowser.mods.excessive_utilities.block.storage.CreativeChestBlock
import dev.aaronhowser.mods.excessive_utilities.block.storage.DrumBlock
import dev.aaronhowser.mods.excessive_utilities.block.storage.MiniChestBlock
import dev.aaronhowser.mods.excessive_utilities.block.storage.PlayerChestBlock
import dev.aaronhowser.mods.excessive_utilities.block.storage.SlightlyLargerChestBlock
import dev.aaronhowser.mods.excessive_utilities.block.storage.TrashCanBlock
import dev.aaronhowser.mods.excessive_utilities.block.machine.CrusherBlock
import dev.aaronhowser.mods.excessive_utilities.block.machine.EUFurnaceBlock
import dev.aaronhowser.mods.excessive_utilities.block.machine.EnchanterBlock
import dev.aaronhowser.mods.excessive_utilities.block.machine.ResonatorBlock
import dev.aaronhowser.mods.excessive_utilities.block.mill.CreativeMillBlock
import dev.aaronhowser.mods.excessive_utilities.block.mill.DragonEggMillBlock
import dev.aaronhowser.mods.excessive_utilities.block.mill.FireMillBlock
import dev.aaronhowser.mods.excessive_utilities.block.mill.GpPanelBlock
import dev.aaronhowser.mods.excessive_utilities.block.mill.LavaMillBlock
import dev.aaronhowser.mods.excessive_utilities.block.mill.ManualMillBlock
import dev.aaronhowser.mods.excessive_utilities.block.mill.WaterMillBlock
import dev.aaronhowser.mods.excessive_utilities.block.mill.WindMillBlock
import dev.aaronhowser.mods.excessive_utilities.block.MagicalWoodBlock
import dev.aaronhowser.mods.excessive_utilities.block.PlainGlassBlock
import dev.aaronhowser.mods.excessive_utilities.block.SemiPermeableGlassBlock
import dev.aaronhowser.mods.excessive_utilities.block.MoonStoneOreBlock
import dev.aaronhowser.mods.excessive_utilities.block.EnderLilyBlock
import dev.aaronhowser.mods.excessive_utilities.block.RedOrchidBlock
import dev.aaronhowser.mods.excessive_utilities.block.RedstoneLanternBlock
import dev.aaronhowser.mods.excessive_utilities.block.FilingCabinetBlock
import dev.aaronhowser.mods.excessive_utilities.block.PeacefulTableBlock
import dev.aaronhowser.mods.excessive_utilities.block.transfer.TransferNodeBlock
import dev.aaronhowser.mods.excessive_utilities.block.quarry.EnderMarkerBlock
import dev.aaronhowser.mods.excessive_utilities.block.quarry.EnderQuarryBlock
import dev.aaronhowser.mods.excessive_utilities.block.quarry.EnderQuarryUpgradeBlock
import dev.aaronhowser.mods.excessive_utilities.block.quarry.QuantumQuarryActuatorBlock
import dev.aaronhowser.mods.excessive_utilities.block.quarry.QuantumQuarryBlock
import dev.aaronhowser.mods.excessive_utilities.block.ender.EnderCollectorBlock
import dev.aaronhowser.mods.excessive_utilities.block.ender.EnderPorcupineBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.quarry.EnderQuarryUpgradeType
import dev.aaronhowser.mods.excessive_utilities.block.transfer.TransferPipeBlock
import dev.aaronhowser.mods.excessive_utilities.block.wireless.WirelessFeBatteryBlock
import dev.aaronhowser.mods.excessive_utilities.block.wireless.WirelessFeTransmitterBlock
import dev.aaronhowser.mods.excessive_utilities.block.MechanicalInteractorBlock
import dev.aaronhowser.mods.excessive_utilities.block.qed.EnderFluxCrystalBlock
import dev.aaronhowser.mods.excessive_utilities.block.qed.QedBlock
import dev.aaronhowser.mods.excessive_utilities.block.misc.CreativeEnergySourceBlock
import dev.aaronhowser.mods.excessive_utilities.handler.dimension.DepthsPortalBlock
import dev.aaronhowser.mods.excessive_utilities.handler.dimension.LastMillenniumPortalBlock
import dev.aaronhowser.mods.excessive_utilities.block.misc.CompressedBlock
import dev.aaronhowser.mods.excessive_utilities.block.misc.RainbowGeneratorSlabBlock
import dev.aaronhowser.mods.excessive_utilities.block.misc.SoundMufflerBlock
import dev.aaronhowser.mods.excessive_utilities.handler.curse.CursedEarthBlock
import dev.aaronhowser.mods.excessive_utilities.block.misc.CreativeHarvestBlock
import dev.aaronhowser.mods.excessive_utilities.block.misc.MagicalSnowGlobeBlock
import dev.aaronhowser.mods.excessive_utilities.block.misc.RedstoneClockBlock
import dev.aaronhowser.mods.excessive_utilities.block.misc.ResturbedMobSpawnerBlock
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.Item
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.SoulSandBlock
import net.minecraft.world.level.block.RedstoneLampBlock
import net.minecraft.world.level.block.PoweredBlock
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

// Part 1.1: only blocks that are plain `Block`s copying a vanilla block's properties.
// Blocks with their own class or a block entity are ported in later parts.
object ModBlocks {

	val BLOCK_REGISTRY: DeferredRegister<Block> =
		DeferredRegister.create(ForgeRegistries.BLOCKS, ExcessiveUtilities.MOD_ID)

	private fun <T : Block> registerBlock(name: String, withItem: Boolean = true, factory: () -> T): RegistryObject<T> {
		val block = BLOCK_REGISTRY.register(name) { factory() }
		if (withItem) {
			ModItems.ITEM_REGISTRY.register(name) { BlockItem(block.get(), Item.Properties()) }
		}
		return block
	}

	private fun registerCopied(name: String, toCopy: () -> Block, withItem: Boolean = true): RegistryObject<Block> =
		registerBlock(name, withItem) { Block(BlockBehaviour.Properties.copy(toCopy())) }

	// Functional blocks without a block entity

	val MAGICAL_WOOD = registerBlock("magical_wood") { MagicalWoodBlock() }
	val ENDER_CORE = registerBlock("ender_core") { EnderCoreBlock() }
	val BLACKOUT_CURTAIN = registerBlock("blackout_curtain") { BlackoutCurtainBlock() }
	val ANGEL_BLOCK = registerBlock("angel_block", withItem = false) { AngelBlock() } // item: ModItems.ANGEL_BLOCK
	val MOON_STONE_ORE = registerBlock("moon_stone_ore") { MoonStoneOreBlock(Blocks.IRON_ORE) }
	val DEEPSLATE_MOON_STONE_ORE = registerBlock("deepslate_moon_stone_ore") { MoonStoneOreBlock(Blocks.DEEPSLATE_IRON_ORE) }
	val ENDER_LILY = registerBlock("ender_lily", withItem = false) { EnderLilyBlock() } // item: ModItems.ENDER_LILY
	val ETHEREAL_GLASS = registerBlock("ethereal_glass") { SemiPermeableGlassBlock(isInverted = false) }
	val INVERTED_ETHEREAL_GLASS = registerBlock("inverted_ethereal_glass") { SemiPermeableGlassBlock(isInverted = true) }
	val INEFFABLE_GLASS = registerBlock("ineffable_glass") { SemiPermeableGlassBlock(isInverted = false) }
	val INVERTED_INEFFABLE_GLASS = registerBlock("inverted_ineffable_glass") { SemiPermeableGlassBlock(isInverted = true) }
	val DARK_INEFFABLE_GLASS = registerBlock("dark_ineffable_glass") { SemiPermeableGlassBlock.Dark(isInverted = false) }
	val CONVEYOR_BELT = registerBlock("conveyor_belt") { ConveyorBeltBlock() }
	val RED_ORCHID = registerBlock("red_orchid", withItem = false) { RedOrchidBlock() } // item: ModItems.RED_ORCHID
	val REDSTONE_LANTERN = registerBlock("redstone_lantern") { RedstoneLanternBlock() }

	// Generators (machine foundation, stage 2.0)

	val FURNACE_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("furnace_generator") { GeneratorBlock { ModBlockEntityTypes.FURNACE_GENERATOR.get() } }
	val SURVIVALIST_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("survivalist_generator") { GeneratorBlock { ModBlockEntityTypes.SURVIVALIST_GENERATOR.get() } }
	val OVERCLOCKED_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("overclocked_generator") { GeneratorBlock { ModBlockEntityTypes.OVERCLOCKED_GENERATOR.get() } }

	// Generators (stage 2.1)

	val MAGMATIC_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("magmatic_generator") { GeneratorBlock { ModBlockEntityTypes.MAGMATIC_GENERATOR.get() } }
	val ENDER_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("ender_generator") { GeneratorBlock { ModBlockEntityTypes.ENDER_GENERATOR.get() } }
	val HEATED_REDSTONE_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("heated_redstone_generator") { GeneratorBlock { ModBlockEntityTypes.HEATED_REDSTONE_GENERATOR.get() } }
	val CULINARY_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("culinary_generator") { GeneratorBlock { ModBlockEntityTypes.CULINARY_GENERATOR.get() } }
	val EXPLOSIVE_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("explosive_generator") { GeneratorBlock { ModBlockEntityTypes.EXPLOSIVE_GENERATOR.get() } }
	val PINK_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("pink_generator") { GeneratorBlock { ModBlockEntityTypes.PINK_GENERATOR.get() } }
	val NETHER_STAR_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("nether_star_generator") { GeneratorBlock { ModBlockEntityTypes.NETHER_STAR_GENERATOR.get() } }
	val DISENCHANTMENT_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("disenchantment_generator") { GeneratorBlock { ModBlockEntityTypes.DISENCHANTMENT_GENERATOR.get() } }
	val FROSTY_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("frosty_generator") { GeneratorBlock { ModBlockEntityTypes.FROSTY_GENERATOR.get() } }
	val HALITOSIS_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("halitosis_generator") { GeneratorBlock { ModBlockEntityTypes.HALITOSIS_GENERATOR.get() } }
	val SLIMY_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("slimy_generator") { GeneratorBlock { ModBlockEntityTypes.SLIMY_GENERATOR.get() } }
	val DEATH_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("death_generator") { GeneratorBlock { ModBlockEntityTypes.DEATH_GENERATOR.get() } }

	// Grid Power producers (stage 2.2)

	val MANUAL_MILL: RegistryObject<ManualMillBlock> = registerBlock("manual_mill", withItem = false) { ManualMillBlock() } // item: ModItems.MANUAL_MILL
	val WATER_MILL: RegistryObject<WaterMillBlock> = registerBlock("water_mill") { WaterMillBlock() }
	val WIND_MILL: RegistryObject<WindMillBlock> = registerBlock("wind_mill") { WindMillBlock() }
	val FIRE_MILL: RegistryObject<FireMillBlock> = registerBlock("fire_mill") { FireMillBlock() }
	val LAVA_MILL: RegistryObject<LavaMillBlock> = registerBlock("lava_mill") { LavaMillBlock() }
	val SOLAR_PANEL: RegistryObject<GpPanelBlock> = registerBlock("solar_panel") { GpPanelBlock(requiresDay = true) }
	val LUNAR_PANEL: RegistryObject<GpPanelBlock> = registerBlock("lunar_panel") { GpPanelBlock(requiresDay = false) }
	val DRAGON_EGG_MILL: RegistryObject<DragonEggMillBlock> = registerBlock("dragon_egg_mill") { DragonEggMillBlock() }
	val CREATIVE_MILL: RegistryObject<CreativeMillBlock> = registerBlock("creative_mill") { CreativeMillBlock() }

	// Machines (stage 2.3)

	val CRUSHER: RegistryObject<CrusherBlock> = registerBlock("crusher") { CrusherBlock() }
	val FURNACE: RegistryObject<EUFurnaceBlock> = registerBlock("furnace") { EUFurnaceBlock() }
	val ENCHANTER: RegistryObject<EnchanterBlock> = registerBlock("enchanter") { EnchanterBlock() }
	val RESONATOR: RegistryObject<ResonatorBlock> = registerBlock("resonator") { ResonatorBlock() }

	// Spikes (stage 2.4)

	val WOODEN_SPIKE: RegistryObject<SpikeBlock> = registerBlock("wooden_spike") {
		SpikeBlock(damagePerHit = 1f, canKill = false, properties = BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS))
	}
	val STONE_SPIKE: RegistryObject<SpikeBlock> = registerBlock("stone_spike") {
		SpikeBlock(damagePerHit = 2f, properties = BlockBehaviour.Properties.copy(Blocks.COBBLESTONE))
	}
	val IRON_SPIKE: RegistryObject<SpikeBlock> = registerBlock("iron_spike") {
		SpikeBlock(damagePerHit = 4f, properties = BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK))
	}
	val GOLDEN_SPIKE: RegistryObject<SpikeBlock> = registerBlock("golden_spike") {
		SpikeBlock(damagePerHit = 2f, dropsExperience = true, properties = BlockBehaviour.Properties.copy(Blocks.GOLD_BLOCK))
	}
	val DIAMOND_SPIKE: RegistryObject<SpikeBlock> = registerBlock("diamond_spike") {
		SpikeBlock(damagePerHit = 8f, dropsExperience = true, killsAsPlayer = true, properties = BlockBehaviour.Properties.copy(Blocks.DIAMOND_BLOCK))
	}
	val NETHERITE_SPIKE: RegistryObject<SpikeBlock> = registerBlock("netherite_spike") {
		SpikeBlock(damagePerHit = 10f, dropsExperience = true, killsAsPlayer = true, properties = BlockBehaviour.Properties.copy(Blocks.NETHERITE_BLOCK))
	}
	val CREATIVE_SPIKE: RegistryObject<SpikeBlock> = registerBlock("creative_spike") {
		SpikeBlock(damagePerHit = Float.MAX_VALUE, dropsExperience = true, killsAsPlayer = true, properties = BlockBehaviour.Properties.copy(Blocks.OBSIDIAN))
	}

	// Storage (stage 2.4)

	val SLIGHTLY_LARGER_CHEST: RegistryObject<SlightlyLargerChestBlock> = registerBlock("slightly_larger_chest") { SlightlyLargerChestBlock() }
	val MINI_CHEST: RegistryObject<MiniChestBlock> = registerBlock("mini_chest") { MiniChestBlock() }
	val PLAYER_CHEST: RegistryObject<PlayerChestBlock> = registerBlock("player_chest") { PlayerChestBlock() }
	val STONE_DRUM: RegistryObject<DrumBlock> = registerBlock("stone_drum") { DrumBlock() }
	val IRON_DRUM: RegistryObject<DrumBlock> = registerBlock("iron_drum") { DrumBlock() }
	val REINFORCED_LARGE_DRUM: RegistryObject<DrumBlock> = registerBlock("reinforced_large_drum") { DrumBlock() }
	val DEMONICALLY_GARGANTUAN_DRUM: RegistryObject<DrumBlock> = registerBlock("demonically_gargantuan_drum") { DrumBlock() }
	val BEDROCKIUM_DRUM: RegistryObject<DrumBlock> = registerBlock("bedrockium_drum") { DrumBlock() }
	val CREATIVE_DRUM: RegistryObject<DrumBlock> = registerBlock("creative_drum") { DrumBlock() }
	val CREATIVE_CHEST: RegistryObject<CreativeChestBlock> = registerBlock("creative_chest") { CreativeChestBlock() }
	val TRASH_CAN: RegistryObject<TrashCanBlock> = registerBlock("trash_can") { TrashCanBlock(TrashCanBlock.Type.ITEM) }
	val TRASH_CAN_ENERGY: RegistryObject<TrashCanBlock> = registerBlock("trash_can_energy") { TrashCanBlock(TrashCanBlock.Type.ENERGY) }
	val TRASH_CAN_FLUID: RegistryObject<TrashCanBlock> = registerBlock("trash_can_fluid") { TrashCanBlock(TrashCanBlock.Type.FLUID) }
	val TRASH_CAN_CHEST: RegistryObject<TrashCanBlock> = registerBlock("trash_can_chest") { TrashCanBlock(TrashCanBlock.Type.CHEST) }

	val DRUMS: List<RegistryObject<DrumBlock>>
		get() = listOf(STONE_DRUM, IRON_DRUM, REINFORCED_LARGE_DRUM, DEMONICALLY_GARGANTUAN_DRUM, BEDROCKIUM_DRUM, CREATIVE_DRUM)

	// Monster spawn blockers (stage 2.4)

	val MAGNUM_TORCH: RegistryObject<MagnumTorchBlock> = registerBlock("magnum_torch") { MagnumTorchBlock() }
	val CHANDELIER: RegistryObject<ChandelierBlock> = registerBlock("chandelier") { ChandelierBlock() }

	// QED, filing cabinets, peaceful table, mechanical miner/user (stage 2.5)

	val QED: RegistryObject<QedBlock> = registerBlock("qed") { QedBlock() }
	val ENDER_FLUX_CRYSTAL: RegistryObject<EnderFluxCrystalBlock> = registerBlock("ender_flux_crystal") { EnderFluxCrystalBlock() }
	val FILING_CABINET: RegistryObject<FilingCabinetBlock> = registerBlock("filing_cabinet") { FilingCabinetBlock() }
	val ADVANCED_FILING_CABINET: RegistryObject<FilingCabinetBlock> = registerBlock("advanced_filing_cabinet") { FilingCabinetBlock() }
	val PEACEFUL_TABLE: RegistryObject<PeacefulTableBlock> = registerBlock("peaceful_table") { PeacefulTableBlock() }
	val MECHANICAL_MINER: RegistryObject<MechanicalInteractorBlock> =
		registerBlock("mechanical_miner") { MechanicalInteractorBlock { ModBlockEntityTypes.MECHANICAL_MINER.get() } }
	val MECHANICAL_USER: RegistryObject<MechanicalInteractorBlock> =
		registerBlock("mechanical_user") { MechanicalInteractorBlock { ModBlockEntityTypes.MECHANICAL_USER.get() } }

	// Logistics (stage 2.6)

	val TRANSFER_PIPE: RegistryObject<TransferPipeBlock> = registerBlock("transfer_pipe") { TransferPipeBlock() }
	val ITEM_TRANSFER_NODE: RegistryObject<TransferNodeBlock> =
		registerBlock("item_transfer_node") { TransferNodeBlock(TransferNodeBlock.Type.ITEM, isRetrieval = false) }
	val FLUID_TRANSFER_NODE: RegistryObject<TransferNodeBlock> =
		registerBlock("fluid_transfer_node") { TransferNodeBlock(TransferNodeBlock.Type.FLUID, isRetrieval = false) }
	val ENERGY_TRANSFER_NODE: RegistryObject<TransferNodeBlock> =
		registerBlock("energy_transfer_node") { TransferNodeBlock(TransferNodeBlock.Type.ENERGY, isRetrieval = false) }
	val ITEM_RETRIEVAL_NODE: RegistryObject<TransferNodeBlock> =
		registerBlock("item_retrieval_node") { TransferNodeBlock(TransferNodeBlock.Type.ITEM, isRetrieval = true) }
	val FLUID_RETRIEVAL_NODE: RegistryObject<TransferNodeBlock> =
		registerBlock("fluid_retrieval_node") { TransferNodeBlock(TransferNodeBlock.Type.FLUID, isRetrieval = true) }
	val ENERGY_RETRIEVAL_NODE: RegistryObject<TransferNodeBlock> =
		registerBlock("energy_retrieval_node") { TransferNodeBlock(TransferNodeBlock.Type.ENERGY, isRetrieval = true) }

	// Unfinished in the original too (not_yet_implemented): plain blocks, hidden from the creative tab
	val TRANSFER_FILTER: RegistryObject<Block> = registerBlock("transfer_filter") { Block(BlockBehaviour.Properties.of().strength(1.5f)) }
	val TRANSFER_PIPE_FILTER: RegistryObject<Block> = registerBlock("transfer_pipe_filter") { Block(BlockBehaviour.Properties.of().strength(0.5f).noOcclusion()) }
	val INDEXER: RegistryObject<Block> = registerBlock("indexer") { Block(BlockBehaviour.Properties.of().strength(1.5f)) }

	val WIRELESS_FE_BATTERY: RegistryObject<WirelessFeBatteryBlock> = registerBlock("wireless_fe_battery") { WirelessFeBatteryBlock() }
	val WIRELESS_FE_TRANSMITTER: RegistryObject<WirelessFeTransmitterBlock> = registerBlock("wireless_fe_transmitter") { WirelessFeTransmitterBlock() }

	// Quarries, Ender Collector, Ender Porcupine (stage 2.7)

	val ENDER_QUARRY: RegistryObject<EnderQuarryBlock> = registerBlock("ender_quarry") { EnderQuarryBlock() }
	val ENDER_MARKER: RegistryObject<EnderMarkerBlock> = registerBlock("ender_marker") { EnderMarkerBlock() }
	val ENDER_QUARRY_UPGRADE_BASE: RegistryObject<EnderQuarryUpgradeBlock> =
		registerBlock("ender_quarry_upgrade_base") { EnderQuarryUpgradeBlock(EnderQuarryUpgradeType.NONE) }
	val ENDER_QUARRY_FORTUNE_UPGRADE: RegistryObject<EnderQuarryUpgradeBlock> =
		registerBlock("ender_quarry_fortune_upgrade") { EnderQuarryUpgradeBlock(EnderQuarryUpgradeType.FORTUNE_ONE) }
	val ENDER_QUARRY_FORTUNE_TWO_UPGRADE: RegistryObject<EnderQuarryUpgradeBlock> =
		registerBlock("ender_quarry_fortune_two_upgrade") { EnderQuarryUpgradeBlock(EnderQuarryUpgradeType.FORTUNE_TWO) }
	val ENDER_QUARRY_FORTUNE_THREE_UPGRADE: RegistryObject<EnderQuarryUpgradeBlock> =
		registerBlock("ender_quarry_fortune_three_upgrade") { EnderQuarryUpgradeBlock(EnderQuarryUpgradeType.FORTUNE_THREE) }
	val ENDER_QUARRY_SILK_TOUCH_UPGRADE: RegistryObject<EnderQuarryUpgradeBlock> =
		registerBlock("ender_quarry_silk_touch_upgrade") { EnderQuarryUpgradeBlock(EnderQuarryUpgradeType.SILK_TOUCH) }
	val ENDER_QUARRY_SPEED_UPGRADE: RegistryObject<EnderQuarryUpgradeBlock> =
		registerBlock("ender_quarry_speed_upgrade") { EnderQuarryUpgradeBlock(EnderQuarryUpgradeType.SPEED_ONE) }
	val ENDER_QUARRY_SPEED_TWO_UPGRADE: RegistryObject<EnderQuarryUpgradeBlock> =
		registerBlock("ender_quarry_speed_two_upgrade") { EnderQuarryUpgradeBlock(EnderQuarryUpgradeType.SPEED_TWO) }
	val ENDER_QUARRY_SPEED_THREE_UPGRADE: RegistryObject<EnderQuarryUpgradeBlock> =
		registerBlock("ender_quarry_speed_three_upgrade") { EnderQuarryUpgradeBlock(EnderQuarryUpgradeType.SPEED_THREE) }
	val ENDER_QUARRY_WORLD_HOLE_UPGRADE: RegistryObject<EnderQuarryUpgradeBlock> =
		registerBlock("ender_quarry_world_hole_upgrade") { EnderQuarryUpgradeBlock(EnderQuarryUpgradeType.WORLD_HOLE) }
	val QUANTUM_QUARRY: RegistryObject<QuantumQuarryBlock> = registerBlock("quantum_quarry") { QuantumQuarryBlock() }
	val QUANTUM_QUARRY_ACTUATOR: RegistryObject<QuantumQuarryActuatorBlock> = registerBlock("quantum_quarry_actuator") { QuantumQuarryActuatorBlock() }
	val ENDER_COLLECTOR: RegistryObject<EnderCollectorBlock> = registerBlock("ender_collector") { EnderCollectorBlock() }
	val ENDER_PORCUPINE: RegistryObject<EnderPorcupineBlock> = registerBlock("ender_porcupine") { EnderPorcupineBlock() }

	// Creative blocks, redstone clock, spawner, snow globe (stage 2.8)

	val CREATIVE_ENERGY_SOURCE: RegistryObject<CreativeEnergySourceBlock> = registerBlock("creative_energy_source") { CreativeEnergySourceBlock() }
	val CREATIVE_HARVEST: RegistryObject<CreativeHarvestBlock> = registerBlock("creative_harvest") { CreativeHarvestBlock() }
	val REDSTONE_CLOCK: RegistryObject<RedstoneClockBlock> = registerBlock("redstone_clock") { RedstoneClockBlock() }
	val RESTURBED_MOB_SPAWNER: RegistryObject<ResturbedMobSpawnerBlock> = registerBlock("resturbed_mob_spawner") { ResturbedMobSpawnerBlock() }
	val CURSED_EARTH: RegistryObject<CursedEarthBlock> = registerBlock("cursed_earth") { CursedEarthBlock() }
	val MAGICAL_SNOW_GLOBE: RegistryObject<MagicalSnowGlobeBlock> =
		registerBlock("magical_snow_globe", withItem = false) { MagicalSnowGlobeBlock() } // item: ModItems.MAGICAL_SNOW_GLOBE

	// Stage 2.10
	val SOUND_MUFFLER: RegistryObject<SoundMufflerBlock> = registerBlock("sound_muffler") { SoundMufflerBlock() }
	val POTION_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("potion_generator") { GeneratorBlock { ModBlockEntityTypes.POTION_GENERATOR.get() } }
	val RAINBOW_GENERATOR: RegistryObject<GeneratorBlock> = registerBlock("rainbow_generator") { GeneratorBlock { ModBlockEntityTypes.RAINBOW_GENERATOR.get() } }
	val RAINBOW_GENERATOR_TOP_SLAB: RegistryObject<RainbowGeneratorSlabBlock> = registerBlock("rainbow_generator_top_slab") { RainbowGeneratorSlabBlock(isTop = true) }
	val RAINBOW_GENERATOR_BOTTOM_SLAB: RegistryObject<RainbowGeneratorSlabBlock> = registerBlock("rainbow_generator_bottom_slab") { RainbowGeneratorSlabBlock(isTop = false) }

	val DEPTHS_PORTAL: RegistryObject<DepthsPortalBlock> = registerBlock("depths_portal") { DepthsPortalBlock() }
	val LAST_MILLENNIUM_PORTAL: RegistryObject<LastMillenniumPortalBlock> = registerBlock("last_millennium_portal") { LastMillenniumPortalBlock() }

	/** compressed_<base>_1 .. _16: 9^n blocks each, n times as hard. */
	private fun compressedBlocks(baseName: String, baseBlock: () -> Block): List<RegistryObject<CompressedBlock>> =
		List(16) { i ->
			val level = i + 1
			registerBlock("compressed_${baseName}_$level") {
				val base = baseBlock()
				CompressedBlock(
					level,
					BlockBehaviour.Properties.copy(base).strength(base.defaultDestroyTime() * level, base.explosionResistance * level)
				)
			}
		}

	val COMPRESSED_COBBLESTONE = compressedBlocks("cobblestone") { Blocks.COBBLESTONE }
	val COMPRESSED_COBBLED_DEEPSLATE = compressedBlocks("cobbled_deepslate") { Blocks.COBBLED_DEEPSLATE }
	val COMPRESSED_DIRT = compressedBlocks("dirt") { Blocks.DIRT }
	val COMPRESSED_SAND = compressedBlocks("sand") { Blocks.SAND }
	val COMPRESSED_GRAVEL = compressedBlocks("gravel") { Blocks.GRAVEL }

	// Plain blocks in the original too (crafting parts or unfinished machines)
	val SCANNER = registerCopied("scanner", { Blocks.IRON_BLOCK })
	val ENDER_THERMIC_PUMP = registerCopied("ender_thermic_pump", { Blocks.IRON_BLOCK })
	val PLACEHOLDER_MACHINES: List<RegistryObject<Block>> = listOf(
		"trading_post", "terraformer", "climograph_base_unit", "antenna", "cooler", "dehostilifier", "dehumidifier",
		"heater", "humidifier", "magic_absorption", "magic_infuser"
	).map { registerCopied(it, { Blocks.IRON_BLOCK }) }

	// Metal and decorative blocks

	val MACHINE_BLOCK = registerCopied("machine_block", { Blocks.STONE })
	val BLOCK_OF_BEDROCKIUM = registerCopied("block_of_bedrockium", { Blocks.OBSIDIAN })
	val BLOCK_OF_UNSTABLE_INGOT = registerCopied("block_of_unstable_ingot", { Blocks.IRON_BLOCK })
	val BLOCK_OF_EVIL_INFUSED_IRON = registerCopied("block_of_evil_infused_iron", { Blocks.IRON_BLOCK })
	val BLOCK_OF_DEMON_METAL = registerCopied("block_of_demon_metal", { Blocks.IRON_BLOCK }, withItem = false)
	val BLOCK_OF_ENCHANTED_METAL = registerCopied("block_of_enchanted_metal", { Blocks.IRON_BLOCK })
	val ENDER_INFUSED_OBSIDIAN = registerCopied("ender_infused_obsidian", { Blocks.OBSIDIAN })
	val DIAMOND_ETCHED_COMPUTATIONAL_MATRIX =
		registerCopied("diamond_etched_computational_matrix", { Blocks.DIAMOND_BLOCK })
	val ENDER_SAND_ALLOY = registerCopied("ender_sand_alloy", { Blocks.SANDSTONE })
	val GRAVEL_BRICKS = registerCopied("gravel_bricks", { Blocks.GRAVEL })
	val GRAVEL_ROAD = registerCopied("gravel_road", { Blocks.GRAVEL })
	val QUARTZBURNT = registerCopied("quartzburnt", { Blocks.QUARTZ_BLOCK })
	val MAGICAL_PLANKS = registerCopied("magical_planks", { Blocks.OAK_PLANKS })
	val DIAGONAL_WOOD = registerCopied("diagonal_wood", { Blocks.OAK_PLANKS })

	val POLISHED_STONE = registerCopied("polished_stone", { Blocks.STONE })
	val BORDER_STONE = registerCopied("border_stone", { Blocks.STONE })
	val CROSSED_STONE = registerCopied("crossed_stone", { Blocks.STONE })
	val EMINENCE_STONE = registerCopied("eminence_stone", { Blocks.STONE })
	val EDGED_STONE_BRICKS = registerCopied("edged_stone_bricks", { Blocks.STONE })
	val FROSTED_STONE = registerCopied("frosted_stone", { Blocks.STONE })
	val STONEBURNT = registerCopied("stoneburnt", { Blocks.STONE })
	val RAINBOW_STONE = registerCopied("rainbow_stone", { Blocks.STONE })

	// Plain glass (needs the translucent render layer, see ClientEvents)

	private fun plainGlass(name: String): RegistryObject<Block> = registerBlock(name) { PlainGlassBlock() }

	val PLAIN_GLASSES: List<RegistryObject<Block>> = listOf(
		"glass_bricks", "carved_glass", "edged_glass", "golden_edged_glass", "glowing_glass", "heart_glass",
		"obsidian_glass", "reinforced_dark_glass", "square_glass", "swirling_glass", "thickened_glass",
		"patterned_glass", "redstone_glass"
	).map(::plainGlass)

	// The original registers this one as a plain (non-glass) block
	val SANDY_GLASS = registerCopied("sandy_glass", { Blocks.GLASS })

	// Colored blocks (only the families that are plain blocks; redstone block, redstone lamp
	// and soul sand variants have their own classes and come later)

	private fun colorFamily(name: String, toCopy: () -> Block): Map<DyeColor, RegistryObject<Block>> =
		DyeColor.entries.associateWith { color ->
			registerCopied("${name}_${color.serializedName}", toCopy)
		}

	val LAPIS_CAELESTI = colorFamily("lapis_caelestis") { Blocks.LAPIS_BLOCK }
	val COLORED_STONES = colorFamily("colored_stone") { Blocks.STONE }
	val COLORED_COBBLESTONES = colorFamily("colored_cobblestone") { Blocks.COBBLESTONE }
	val COLORED_STONE_BRICKS = colorFamily("colored_stone_bricks") { Blocks.STONE_BRICKS }
	val COLORED_BRICKS = colorFamily("colored_bricks") { Blocks.BRICKS }
	val COLORED_COAL_BLOCKS = colorFamily("colored_coal_block") { Blocks.COAL_BLOCK }
	val COLORED_LAPIS_BLOCKS = colorFamily("colored_lapis_block") { Blocks.LAPIS_BLOCK }
	val COLORED_PLANKS = colorFamily("colored_planks") { Blocks.OAK_PLANKS }
	val COLORED_OBSIDIANS = colorFamily("colored_obsidian") { Blocks.OBSIDIAN }
	val COLORED_QUARTZES = colorFamily("colored_quartz_block") { Blocks.QUARTZ_BLOCK }
	val COLORED_GLOWSTONES = colorFamily("colored_glowstone") { Blocks.GLOWSTONE }

	// Families with their own block class (stage 2.4): powered like a redstone block, lit by redstone, slow like soul sand

	private fun <T : Block> colorFamily(
		name: String,
		toCopy: () -> Block,
		factory: (BlockBehaviour.Properties) -> T
	): Map<DyeColor, RegistryObject<T>> =
		DyeColor.entries.associateWith { color ->
			registerBlock("${name}_${color.serializedName}") { factory(BlockBehaviour.Properties.copy(toCopy()).mapColor(color)) }
		}

	val COLORED_REDSTONE_BLOCKS: Map<DyeColor, RegistryObject<PoweredBlock>> =
		colorFamily("colored_redstone_block", { Blocks.REDSTONE_BLOCK }) { PoweredBlock(it) }
	val COLORED_REDSTONE_LAMPS: Map<DyeColor, RegistryObject<RedstoneLampBlock>> =
		colorFamily("colored_redstone_lamp", { Blocks.REDSTONE_LAMP }) { RedstoneLampBlock(it) }
	val COLORED_SOUL_SANDS: Map<DyeColor, RegistryObject<SoulSandBlock>> =
		colorFamily("colored_soul_sand", { Blocks.SOUL_SAND }) { SoulSandBlock(it) }

}
