package dev.aaronhowser.mods.excessive_utilities.registry

import com.mojang.serialization.Codec
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.worldgen.QuantumQuarryBiomeSource
import net.minecraft.core.registries.Registries
import net.minecraft.world.level.biome.BiomeSource
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.RegistryObject

object ModWorldgen {

	val BIOME_SOURCE_REGISTRY: DeferredRegister<Codec<out BiomeSource>> =
		DeferredRegister.create(Registries.BIOME_SOURCE, ExcessiveUtilities.MOD_ID)

	val QUANTUM_QUARRY_BIOME_SOURCE: RegistryObject<Codec<out BiomeSource>> =
		BIOME_SOURCE_REGISTRY.register("quantum_quarry") { QuantumQuarryBiomeSource.CODEC }

}
