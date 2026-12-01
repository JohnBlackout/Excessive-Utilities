package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.CulinaryGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.DeathGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.DisenchantmentGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.FurnaceFuelGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.ItemAndFluidInputDataDrivenGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.MagmaticGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.NetherStarGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.SingleInputDataDrivenGeneratorBlockEntity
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

}
