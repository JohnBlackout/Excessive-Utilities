package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.damagesource.DamageType
import net.minecraft.world.level.Level

/** Damage types are datapack entries (data/excessive_utilities/damage_type), like in 1.21. */
object ModDamageTypes {

	val DOOM: ResourceKey<DamageType> = ResourceKey.create(Registries.DAMAGE_TYPE, ExcessiveUtilities.modResource("doom"))

	fun source(level: Level, key: ResourceKey<DamageType>): DamageSource {
		val holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key)
		return DamageSource(holder)
	}

}
