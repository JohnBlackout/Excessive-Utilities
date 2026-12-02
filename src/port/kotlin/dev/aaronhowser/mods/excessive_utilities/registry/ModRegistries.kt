package dev.aaronhowser.mods.excessive_utilities.registry

import net.minecraftforge.eventbus.api.IEventBus
import net.minecraftforge.registries.DeferredRegister

object ModRegistries {

	fun register(modBus: IEventBus) {
		val registries: List<DeferredRegister<*>> = listOf(
			ModItems.ITEM_REGISTRY,
			ModBlocks.BLOCK_REGISTRY,
			ModBlockEntityTypes.BLOCK_ENTITY_REGISTRY,
			ModMenuTypes.MENU_TYPE_REGISTRY,
			ModCreativeModeTabs.TABS_REGISTRY,
			ModLootModifiers.LOOT_MODIFIER_REGISTRY,
			ModRecipeSerializers.SERIALIZER_REGISTRY,
			ModRecipeTypes.RECIPE_TYPE_REGISTRY,
			ModMobEffects.EFFECT_REGISTRY,
			ModEntityTypes.ENTITY_TYPE_REGISTRY,
			ModWorldgen.BIOME_SOURCE_REGISTRY,
			ModEnchantments.ENCHANTMENT_REGISTRY,
			ModFeatures.FEATURE_REGISTRY
		)

		for (registry in registries) {
			registry.register(modBus)
		}
	}

}
