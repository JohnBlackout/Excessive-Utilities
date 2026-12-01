package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.FurnaceFuelGeneratorBlockEntity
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

}
