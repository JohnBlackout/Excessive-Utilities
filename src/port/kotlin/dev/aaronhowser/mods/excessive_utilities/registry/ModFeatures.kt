package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.feature.DepthsPillarFeature
import dev.aaronhowser.mods.excessive_utilities.feature.DepthsSculkVeinFeature
import dev.aaronhowser.mods.excessive_utilities.feature.DepthsStalactiteFeature
import dev.aaronhowser.mods.excessive_utilities.feature.RedOrchidFeature
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

object ModFeatures {

	val FEATURE_REGISTRY: DeferredRegister<Feature<*>> = DeferredRegister.create(ForgeRegistries.FEATURES, ExcessiveUtilities.MOD_ID)

	val DEPTHS_PILLAR: RegistryObject<Feature<NoneFeatureConfiguration>> = FEATURE_REGISTRY.register("depths_pillar") { DepthsPillarFeature() }
	val DEPTHS_SCULK_VEIN: RegistryObject<Feature<NoneFeatureConfiguration>> = FEATURE_REGISTRY.register("depths_sculk_vein") { DepthsSculkVeinFeature() }
	val DEPTHS_STALACTITE: RegistryObject<Feature<NoneFeatureConfiguration>> = FEATURE_REGISTRY.register("depths_stalactite") { DepthsStalactiteFeature() }
	val RED_ORCHID: RegistryObject<Feature<NoneFeatureConfiguration>> = FEATURE_REGISTRY.register("red_orchid") { RedOrchidFeature() }

}
