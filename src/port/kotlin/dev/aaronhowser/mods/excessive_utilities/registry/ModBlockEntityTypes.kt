package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.handler.dimension.LastMillenniumPortalBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block.misc.SoundMufflerBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.PotionGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.RainbowGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block.misc.CreativeEnergySourceBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block.misc.CreativeHarvestBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block.misc.MagicalSnowGlobeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block.misc.ResturbedMobSpawnerBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.FilingCabinetBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.PeacefulTableBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.QedBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.quarry.EnderQuarryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.quarry.EnderQuarryUpgradeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.quarry.QuantumQuarryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block.quarry.QuantumQuarryActuatorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block.ender.EnderCollectorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.ender.EnderPorcupineBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.EnergyTransferNodeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.FluidTransferNodeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.ItemTransferNodeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.wireless.WirelessFeBatteryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.wireless.WirelessFeTransmitterBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.PlayerChestBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.mechanical.MechanicalMinerBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.mechanical.MechanicalUserBlockEntity
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.CulinaryGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.DeathGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.DisenchantmentGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.FurnaceFuelGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.ItemAndFluidInputDataDrivenGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.MagmaticGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.NetherStarGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.SingleInputDataDrivenGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block.SpawnBlockerBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.CreativeChestBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.DrumBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.EnergyTrashCanBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.FluidTrashCanBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.MiniChestBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.SlightlyLargerChestBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.TrashCanBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.machine.CrusherBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.machine.EUFurnaceBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.machine.EnchanterBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.machine.ResonatorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.mill.CreativeMillBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.mill.DragonEggMillBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.mill.FireMillBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.mill.GpPanelBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.mill.LavaMillBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.mill.ManualMillBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.mill.WaterMillBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.mill.WindMillBlockEntity
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

object ModBlockEntityTypes {

	val BLOCK_ENTITY_REGISTRY: DeferredRegister<BlockEntityType<*>> =
		DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ExcessiveUtilities.MOD_ID)

	private fun <T : BlockEntity> register(
		name: String,
		supplier: BlockEntityType.BlockEntitySupplier<T>,
		vararg blocks: RegistryObject<out Block>
	): RegistryObject<BlockEntityType<T>> {
		return BLOCK_ENTITY_REGISTRY.register(name) {
			BlockEntityType.Builder.of(supplier, *blocks.map { it.get() }.toTypedArray()).build(null)
		}
	}

	val FURNACE_GENERATOR: RegistryObject<BlockEntityType<FurnaceFuelGeneratorBlockEntity>> = register<FurnaceFuelGeneratorBlockEntity>(
		"furnace_generator",
		BlockEntityType.BlockEntitySupplier { pos, state -> FurnaceFuelGeneratorBlockEntity.furnace(pos, state) },
		ModBlocks.FURNACE_GENERATOR
	)
	val SURVIVALIST_GENERATOR: RegistryObject<BlockEntityType<FurnaceFuelGeneratorBlockEntity>> = register<FurnaceFuelGeneratorBlockEntity>(
		"survivalist_generator",
		BlockEntityType.BlockEntitySupplier { pos, state -> FurnaceFuelGeneratorBlockEntity.survival(pos, state) },
		ModBlocks.SURVIVALIST_GENERATOR
	)
	val OVERCLOCKED_GENERATOR: RegistryObject<BlockEntityType<FurnaceFuelGeneratorBlockEntity>> = register<FurnaceFuelGeneratorBlockEntity>(
		"overclocked_generator",
		BlockEntityType.BlockEntitySupplier { pos, state -> FurnaceFuelGeneratorBlockEntity.overclocked(pos, state) },
		ModBlocks.OVERCLOCKED_GENERATOR
	)

	// Stage 2.1

	val MAGMATIC_GENERATOR: RegistryObject<BlockEntityType<MagmaticGeneratorBlockEntity>> = register<MagmaticGeneratorBlockEntity>(
		"magmatic_generator",
		BlockEntityType.BlockEntitySupplier { pos, state -> MagmaticGeneratorBlockEntity(pos, state) },
		ModBlocks.MAGMATIC_GENERATOR
	)
	val CULINARY_GENERATOR: RegistryObject<BlockEntityType<CulinaryGeneratorBlockEntity>> = register<CulinaryGeneratorBlockEntity>(
		"culinary_generator",
		BlockEntityType.BlockEntitySupplier { pos, state -> CulinaryGeneratorBlockEntity(pos, state) },
		ModBlocks.CULINARY_GENERATOR
	)
	val DISENCHANTMENT_GENERATOR: RegistryObject<BlockEntityType<DisenchantmentGeneratorBlockEntity>> = register<DisenchantmentGeneratorBlockEntity>(
		"disenchantment_generator",
		BlockEntityType.BlockEntitySupplier { pos, state -> DisenchantmentGeneratorBlockEntity(pos, state) },
		ModBlocks.DISENCHANTMENT_GENERATOR
	)
	val ENDER_GENERATOR: RegistryObject<BlockEntityType<SingleInputDataDrivenGeneratorBlockEntity>> = register<SingleInputDataDrivenGeneratorBlockEntity>(
		"ender_generator",
		BlockEntityType.BlockEntitySupplier { pos, state -> SingleInputDataDrivenGeneratorBlockEntity.ender(pos, state) },
		ModBlocks.ENDER_GENERATOR
	)
	val EXPLOSIVE_GENERATOR: RegistryObject<BlockEntityType<SingleInputDataDrivenGeneratorBlockEntity>> = register<SingleInputDataDrivenGeneratorBlockEntity>(
		"explosive_generator",
		BlockEntityType.BlockEntitySupplier { pos, state -> SingleInputDataDrivenGeneratorBlockEntity.explosive(pos, state) },
		ModBlocks.EXPLOSIVE_GENERATOR
	)
	val PINK_GENERATOR: RegistryObject<BlockEntityType<SingleInputDataDrivenGeneratorBlockEntity>> = register<SingleInputDataDrivenGeneratorBlockEntity>(
		"pink_generator",
		BlockEntityType.BlockEntitySupplier { pos, state -> SingleInputDataDrivenGeneratorBlockEntity.pink(pos, state) },
		ModBlocks.PINK_GENERATOR
	)
	val FROSTY_GENERATOR: RegistryObject<BlockEntityType<SingleInputDataDrivenGeneratorBlockEntity>> = register<SingleInputDataDrivenGeneratorBlockEntity>(
		"frosty_generator",
		BlockEntityType.BlockEntitySupplier { pos, state -> SingleInputDataDrivenGeneratorBlockEntity.frosty(pos, state) },
		ModBlocks.FROSTY_GENERATOR
	)
	val HALITOSIS_GENERATOR: RegistryObject<BlockEntityType<SingleInputDataDrivenGeneratorBlockEntity>> = register<SingleInputDataDrivenGeneratorBlockEntity>(
		"halitosis_generator",
		BlockEntityType.BlockEntitySupplier { pos, state -> SingleInputDataDrivenGeneratorBlockEntity.halitosis(pos, state) },
		ModBlocks.HALITOSIS_GENERATOR
	)
	val NETHER_STAR_GENERATOR: RegistryObject<BlockEntityType<NetherStarGeneratorBlockEntity>> = register<NetherStarGeneratorBlockEntity>(
		"nether_star_generator",
		BlockEntityType.BlockEntitySupplier { pos, state -> NetherStarGeneratorBlockEntity(pos, state) },
		ModBlocks.NETHER_STAR_GENERATOR
	)
	val DEATH_GENERATOR: RegistryObject<BlockEntityType<DeathGeneratorBlockEntity>> = register<DeathGeneratorBlockEntity>(
		"death_generator",
		BlockEntityType.BlockEntitySupplier { pos, state -> DeathGeneratorBlockEntity(pos, state) },
		ModBlocks.DEATH_GENERATOR
	)
	val SLIMY_GENERATOR: RegistryObject<BlockEntityType<ItemAndFluidInputDataDrivenGeneratorBlockEntity>> = register<ItemAndFluidInputDataDrivenGeneratorBlockEntity>(
		"slimy_generator",
		BlockEntityType.BlockEntitySupplier { pos, state -> ItemAndFluidInputDataDrivenGeneratorBlockEntity.slimy(pos, state) },
		ModBlocks.SLIMY_GENERATOR
	)
	val HEATED_REDSTONE_GENERATOR: RegistryObject<BlockEntityType<ItemAndFluidInputDataDrivenGeneratorBlockEntity>> = register<ItemAndFluidInputDataDrivenGeneratorBlockEntity>(
		"heated_redstone_generator",
		BlockEntityType.BlockEntitySupplier { pos, state -> ItemAndFluidInputDataDrivenGeneratorBlockEntity.heatedRedstone(pos, state) },
		ModBlocks.HEATED_REDSTONE_GENERATOR
	)

	// Grid Power producers (stage 2.2)

	val MANUAL_MILL: RegistryObject<BlockEntityType<ManualMillBlockEntity>> = register<ManualMillBlockEntity>(
		"manual_mill",
		BlockEntityType.BlockEntitySupplier { pos, state -> ManualMillBlockEntity(pos, state) },
		ModBlocks.MANUAL_MILL
	)
	val WIND_MILL: RegistryObject<BlockEntityType<WindMillBlockEntity>> = register<WindMillBlockEntity>(
		"wind_mill",
		BlockEntityType.BlockEntitySupplier { pos, state -> WindMillBlockEntity(pos, state) },
		ModBlocks.WIND_MILL
	)
	val GP_PANEL: RegistryObject<BlockEntityType<GpPanelBlockEntity>> = register<GpPanelBlockEntity>(
		"gp_panel",
		BlockEntityType.BlockEntitySupplier { pos, state -> GpPanelBlockEntity(pos, state) },
		ModBlocks.SOLAR_PANEL, ModBlocks.LUNAR_PANEL
	)
	val LAVA_MILL: RegistryObject<BlockEntityType<LavaMillBlockEntity>> = register<LavaMillBlockEntity>(
		"lava_mill",
		BlockEntityType.BlockEntitySupplier { pos, state -> LavaMillBlockEntity(pos, state) },
		ModBlocks.LAVA_MILL
	)
	val FIRE_MILL: RegistryObject<BlockEntityType<FireMillBlockEntity>> = register<FireMillBlockEntity>(
		"fire_mill",
		BlockEntityType.BlockEntitySupplier { pos, state -> FireMillBlockEntity(pos, state) },
		ModBlocks.FIRE_MILL
	)
	val WATER_MILL: RegistryObject<BlockEntityType<WaterMillBlockEntity>> = register<WaterMillBlockEntity>(
		"water_mill",
		BlockEntityType.BlockEntitySupplier { pos, state -> WaterMillBlockEntity(pos, state) },
		ModBlocks.WATER_MILL
	)
	val DRAGON_EGG_MILL: RegistryObject<BlockEntityType<DragonEggMillBlockEntity>> = register<DragonEggMillBlockEntity>(
		"dragon_egg_mill",
		BlockEntityType.BlockEntitySupplier { pos, state -> DragonEggMillBlockEntity(pos, state) },
		ModBlocks.DRAGON_EGG_MILL
	)
	val CREATIVE_MILL: RegistryObject<BlockEntityType<CreativeMillBlockEntity>> = register<CreativeMillBlockEntity>(
		"creative_mill",
		BlockEntityType.BlockEntitySupplier { pos, state -> CreativeMillBlockEntity(pos, state) },
		ModBlocks.CREATIVE_MILL
	)

	// Machines (stage 2.3)

	val CRUSHER: RegistryObject<BlockEntityType<CrusherBlockEntity>> = register<CrusherBlockEntity>(
		"crusher",
		BlockEntityType.BlockEntitySupplier { pos, state -> CrusherBlockEntity(pos, state) },
		ModBlocks.CRUSHER
	)
	val FURNACE: RegistryObject<BlockEntityType<EUFurnaceBlockEntity>> = register<EUFurnaceBlockEntity>(
		"furnace",
		BlockEntityType.BlockEntitySupplier { pos, state -> EUFurnaceBlockEntity(pos, state) },
		ModBlocks.FURNACE
	)
	val ENCHANTER: RegistryObject<BlockEntityType<EnchanterBlockEntity>> = register<EnchanterBlockEntity>(
		"enchanter",
		BlockEntityType.BlockEntitySupplier { pos, state -> EnchanterBlockEntity(pos, state) },
		ModBlocks.ENCHANTER
	)
	val RESONATOR: RegistryObject<BlockEntityType<ResonatorBlockEntity>> = register<ResonatorBlockEntity>(
		"resonator",
		BlockEntityType.BlockEntitySupplier { pos, state -> ResonatorBlockEntity(pos, state) },
		ModBlocks.RESONATOR
	)

	// Storage and spawn blockers (stage 2.4)

	val DRUM: RegistryObject<BlockEntityType<DrumBlockEntity>> = register<DrumBlockEntity>(
		"drum",
		BlockEntityType.BlockEntitySupplier { pos, state -> DrumBlockEntity(pos, state) },
		ModBlocks.STONE_DRUM, ModBlocks.IRON_DRUM, ModBlocks.REINFORCED_LARGE_DRUM, ModBlocks.DEMONICALLY_GARGANTUAN_DRUM, ModBlocks.BEDROCKIUM_DRUM, ModBlocks.CREATIVE_DRUM
	)
	val MINI_CHEST: RegistryObject<BlockEntityType<MiniChestBlockEntity>> = register<MiniChestBlockEntity>(
		"mini_chest",
		BlockEntityType.BlockEntitySupplier { pos, state -> MiniChestBlockEntity(pos, state) },
		ModBlocks.MINI_CHEST
	)
	val SLIGHTLY_LARGER_CHEST: RegistryObject<BlockEntityType<SlightlyLargerChestBlockEntity>> = register<SlightlyLargerChestBlockEntity>(
		"slightly_larger_chest",
		BlockEntityType.BlockEntitySupplier { pos, state -> SlightlyLargerChestBlockEntity(pos, state) },
		ModBlocks.SLIGHTLY_LARGER_CHEST
	)
	val CREATIVE_CHEST: RegistryObject<BlockEntityType<CreativeChestBlockEntity>> = register<CreativeChestBlockEntity>(
		"creative_chest",
		BlockEntityType.BlockEntitySupplier { pos, state -> CreativeChestBlockEntity(pos, state) },
		ModBlocks.CREATIVE_CHEST
	)
	val TRASH_CAN: RegistryObject<BlockEntityType<TrashCanBlockEntity>> = register<TrashCanBlockEntity>(
		"trash_can",
		BlockEntityType.BlockEntitySupplier { pos, state -> TrashCanBlockEntity(pos, state) },
		ModBlocks.TRASH_CAN, ModBlocks.TRASH_CAN_CHEST
	)
	val FLUID_TRASH_CAN: RegistryObject<BlockEntityType<FluidTrashCanBlockEntity>> = register<FluidTrashCanBlockEntity>(
		"fluid_trash_can",
		BlockEntityType.BlockEntitySupplier { pos, state -> FluidTrashCanBlockEntity(pos, state) },
		ModBlocks.TRASH_CAN_FLUID
	)
	val ENERGY_TRASH_CAN: RegistryObject<BlockEntityType<EnergyTrashCanBlockEntity>> = register<EnergyTrashCanBlockEntity>(
		"energy_trash_can",
		BlockEntityType.BlockEntitySupplier { pos, state -> EnergyTrashCanBlockEntity(pos, state) },
		ModBlocks.TRASH_CAN_ENERGY
	)
	val MAGNUM_TORCH: RegistryObject<BlockEntityType<SpawnBlockerBlockEntity>> = register<SpawnBlockerBlockEntity>(
		"magnum_torch",
		BlockEntityType.BlockEntitySupplier { pos, state -> SpawnBlockerBlockEntity.magnumTorch(pos, state) },
		ModBlocks.MAGNUM_TORCH
	)
	val CHANDELIER: RegistryObject<BlockEntityType<SpawnBlockerBlockEntity>> = register<SpawnBlockerBlockEntity>(
		"chandelier",
		BlockEntityType.BlockEntitySupplier { pos, state -> SpawnBlockerBlockEntity.chandelier(pos, state) },
		ModBlocks.CHANDELIER
	)

	// QED, filing cabinets, peaceful table (stage 2.5)

	val QED: RegistryObject<BlockEntityType<QedBlockEntity>> = register<QedBlockEntity>(
		"qed",
		BlockEntityType.BlockEntitySupplier { pos, state -> QedBlockEntity(pos, state) },
		ModBlocks.QED
	)
	val FILING_CABINET: RegistryObject<BlockEntityType<FilingCabinetBlockEntity>> = register<FilingCabinetBlockEntity>(
		"filing_cabinet",
		BlockEntityType.BlockEntitySupplier { pos, state -> FilingCabinetBlockEntity(pos, state) },
		ModBlocks.FILING_CABINET, ModBlocks.ADVANCED_FILING_CABINET
	)
	val PEACEFUL_TABLE: RegistryObject<BlockEntityType<PeacefulTableBlockEntity>> = register<PeacefulTableBlockEntity>(
		"peaceful_table",
		BlockEntityType.BlockEntitySupplier { pos, state -> PeacefulTableBlockEntity(pos, state) },
		ModBlocks.PEACEFUL_TABLE
	)
	val MECHANICAL_MINER: RegistryObject<BlockEntityType<MechanicalMinerBlockEntity>> = register<MechanicalMinerBlockEntity>(
		"mechanical_miner",
		BlockEntityType.BlockEntitySupplier { pos, state -> MechanicalMinerBlockEntity(pos, state) },
		ModBlocks.MECHANICAL_MINER
	)
	val MECHANICAL_USER: RegistryObject<BlockEntityType<MechanicalUserBlockEntity>> = register<MechanicalUserBlockEntity>(
		"mechanical_user",
		BlockEntityType.BlockEntitySupplier { pos, state -> MechanicalUserBlockEntity(pos, state) },
		ModBlocks.MECHANICAL_USER
	)
	val PLAYER_CHEST: RegistryObject<BlockEntityType<PlayerChestBlockEntity>> = register<PlayerChestBlockEntity>(
		"player_chest",
		BlockEntityType.BlockEntitySupplier { pos, state -> PlayerChestBlockEntity(pos, state) },
		ModBlocks.PLAYER_CHEST
	)

	// Logistics (stage 2.6)
	val ITEM_TRANSFER_NODE: RegistryObject<BlockEntityType<ItemTransferNodeBlockEntity>> = register<ItemTransferNodeBlockEntity>(
		"item_transfer_node",
		BlockEntityType.BlockEntitySupplier { pos, state -> ItemTransferNodeBlockEntity(pos, state) },
		ModBlocks.ITEM_TRANSFER_NODE, ModBlocks.ITEM_RETRIEVAL_NODE
	)
	val FLUID_TRANSFER_NODE: RegistryObject<BlockEntityType<FluidTransferNodeBlockEntity>> = register<FluidTransferNodeBlockEntity>(
		"fluid_transfer_node",
		BlockEntityType.BlockEntitySupplier { pos, state -> FluidTransferNodeBlockEntity(pos, state) },
		ModBlocks.FLUID_TRANSFER_NODE, ModBlocks.FLUID_RETRIEVAL_NODE
	)
	val ENERGY_TRANSFER_NODE: RegistryObject<BlockEntityType<EnergyTransferNodeBlockEntity>> = register<EnergyTransferNodeBlockEntity>(
		"energy_transfer_node",
		BlockEntityType.BlockEntitySupplier { pos, state -> EnergyTransferNodeBlockEntity(pos, state) },
		ModBlocks.ENERGY_TRANSFER_NODE, ModBlocks.ENERGY_RETRIEVAL_NODE
	)
	val WIRELESS_FE_BATTERY: RegistryObject<BlockEntityType<WirelessFeBatteryBlockEntity>> = register<WirelessFeBatteryBlockEntity>(
		"wireless_fe_battery",
		BlockEntityType.BlockEntitySupplier { pos, state -> WirelessFeBatteryBlockEntity(pos, state) },
		ModBlocks.WIRELESS_FE_BATTERY
	)
	val WIRELESS_FE_TRANSMITTER: RegistryObject<BlockEntityType<WirelessFeTransmitterBlockEntity>> = register<WirelessFeTransmitterBlockEntity>(
		"wireless_fe_transmitter",
		BlockEntityType.BlockEntitySupplier { pos, state -> WirelessFeTransmitterBlockEntity(pos, state) },
		ModBlocks.WIRELESS_FE_TRANSMITTER
	)

	// Quarries, Ender Collector, Ender Porcupine (stage 2.7)
	val ENDER_QUARRY: RegistryObject<BlockEntityType<EnderQuarryBlockEntity>> = register<EnderQuarryBlockEntity>(
		"ender_quarry", BlockEntityType.BlockEntitySupplier { pos, state -> EnderQuarryBlockEntity(pos, state) }, ModBlocks.ENDER_QUARRY
	)
	val ENDER_QUARRY_UPGRADE: RegistryObject<BlockEntityType<EnderQuarryUpgradeBlockEntity>> = register<EnderQuarryUpgradeBlockEntity>(
		"ender_quarry_upgrade",
		BlockEntityType.BlockEntitySupplier { pos, state -> EnderQuarryUpgradeBlockEntity(pos, state) },
		ModBlocks.ENDER_QUARRY_UPGRADE_BASE, ModBlocks.ENDER_QUARRY_FORTUNE_UPGRADE, ModBlocks.ENDER_QUARRY_FORTUNE_TWO_UPGRADE,
		ModBlocks.ENDER_QUARRY_FORTUNE_THREE_UPGRADE, ModBlocks.ENDER_QUARRY_SILK_TOUCH_UPGRADE, ModBlocks.ENDER_QUARRY_SPEED_UPGRADE,
		ModBlocks.ENDER_QUARRY_SPEED_TWO_UPGRADE, ModBlocks.ENDER_QUARRY_SPEED_THREE_UPGRADE, ModBlocks.ENDER_QUARRY_WORLD_HOLE_UPGRADE
	)
	val QUANTUM_QUARRY: RegistryObject<BlockEntityType<QuantumQuarryBlockEntity>> = register<QuantumQuarryBlockEntity>(
		"quantum_quarry", BlockEntityType.BlockEntitySupplier { pos, state -> QuantumQuarryBlockEntity(pos, state) }, ModBlocks.QUANTUM_QUARRY
	)
	val QUANTUM_QUARRY_ACTUATOR: RegistryObject<BlockEntityType<QuantumQuarryActuatorBlockEntity>> = register<QuantumQuarryActuatorBlockEntity>(
		"quantum_quarry_actuator", BlockEntityType.BlockEntitySupplier { pos, state -> QuantumQuarryActuatorBlockEntity(pos, state) }, ModBlocks.QUANTUM_QUARRY_ACTUATOR
	)
	val ENDER_COLLECTOR: RegistryObject<BlockEntityType<EnderCollectorBlockEntity>> = register<EnderCollectorBlockEntity>(
		"ender_collector", BlockEntityType.BlockEntitySupplier { pos, state -> EnderCollectorBlockEntity(pos, state) }, ModBlocks.ENDER_COLLECTOR
	)
	val ENDER_PORCUPINE: RegistryObject<BlockEntityType<EnderPorcupineBlockEntity>> = register<EnderPorcupineBlockEntity>(
		"ender_porcupine", BlockEntityType.BlockEntitySupplier { pos, state -> EnderPorcupineBlockEntity(pos, state) }, ModBlocks.ENDER_PORCUPINE
	)

	// Stage 2.10
	val SOUND_MUFFLER: RegistryObject<BlockEntityType<SoundMufflerBlockEntity>> = register<SoundMufflerBlockEntity>(
		"sound_muffler", BlockEntityType.BlockEntitySupplier { pos, state -> SoundMufflerBlockEntity(pos, state) }, ModBlocks.SOUND_MUFFLER
	)
	val POTION_GENERATOR: RegistryObject<BlockEntityType<PotionGeneratorBlockEntity>> = register<PotionGeneratorBlockEntity>(
		"potion_generator", BlockEntityType.BlockEntitySupplier { pos, state -> PotionGeneratorBlockEntity(pos, state) }, ModBlocks.POTION_GENERATOR
	)
	val RAINBOW_GENERATOR: RegistryObject<BlockEntityType<RainbowGeneratorBlockEntity>> = register<RainbowGeneratorBlockEntity>(
		"rainbow_generator", BlockEntityType.BlockEntitySupplier { pos, state -> RainbowGeneratorBlockEntity(pos, state) }, ModBlocks.RAINBOW_GENERATOR
	)

	val LAST_MILLENNIUM_PORTAL: RegistryObject<BlockEntityType<LastMillenniumPortalBlockEntity>> = register<LastMillenniumPortalBlockEntity>(
		"last_millennium_portal", BlockEntityType.BlockEntitySupplier { pos, state -> LastMillenniumPortalBlockEntity(pos, state) }, ModBlocks.LAST_MILLENNIUM_PORTAL
	)

	// Stage 2.8
	val CREATIVE_ENERGY_SOURCE: RegistryObject<BlockEntityType<CreativeEnergySourceBlockEntity>> = register<CreativeEnergySourceBlockEntity>(
		"creative_energy_source", BlockEntityType.BlockEntitySupplier { pos, state -> CreativeEnergySourceBlockEntity(pos, state) }, ModBlocks.CREATIVE_ENERGY_SOURCE
	)
	val CREATIVE_HARVEST: RegistryObject<BlockEntityType<CreativeHarvestBlockEntity>> = register<CreativeHarvestBlockEntity>(
		"creative_harvest", BlockEntityType.BlockEntitySupplier { pos, state -> CreativeHarvestBlockEntity(pos, state) }, ModBlocks.CREATIVE_HARVEST
	)
	val RESTURBED_MOB_SPAWNER: RegistryObject<BlockEntityType<ResturbedMobSpawnerBlockEntity>> = register<ResturbedMobSpawnerBlockEntity>(
		"resturbed_mob_spawner", BlockEntityType.BlockEntitySupplier { pos, state -> ResturbedMobSpawnerBlockEntity(pos, state) }, ModBlocks.RESTURBED_MOB_SPAWNER
	)
	val MAGICAL_SNOW_GLOBE: RegistryObject<BlockEntityType<MagicalSnowGlobeBlockEntity>> = register<MagicalSnowGlobeBlockEntity>(
		"magical_snow_globe", BlockEntityType.BlockEntitySupplier { pos, state -> MagicalSnowGlobeBlockEntity(pos, state) }, ModBlocks.MAGICAL_SNOW_GLOBE
	)

}
