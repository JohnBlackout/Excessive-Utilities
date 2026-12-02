package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.entity.FlatTransferNodeEntity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.MobCategory
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

object ModEntityTypes {

	val ENTITY_TYPE_REGISTRY: DeferredRegister<EntityType<*>> =
		DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ExcessiveUtilities.MOD_ID)

	val FLAT_TRANSFER_NODE: RegistryObject<EntityType<FlatTransferNodeEntity>> =
		ENTITY_TYPE_REGISTRY.register("flat_transfer_node") {
			EntityType.Builder.of<FlatTransferNodeEntity>({ type, level -> FlatTransferNodeEntity(type, level) }, MobCategory.MISC)
				.sized(0.5f, 0.5f)
				.clientTrackingRange(8)
				.updateInterval(20)
				.build("flat_transfer_node")
		}

}
