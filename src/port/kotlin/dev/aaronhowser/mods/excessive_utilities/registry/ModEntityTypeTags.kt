package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import net.minecraft.core.registries.Registries
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.EntityType

object ModEntityTypeTags {

	// Contents live in data/excessive_utilities/tags/entity_types/*.json
	val CURSED_EARTH_BLACKLIST: TagKey<EntityType<*>> = create("cursed_earth_blacklist")
	val INVERSION_RITUAL_SACRIFICE: TagKey<EntityType<*>> = create("inversion_ritual_sacrifice")
	val INVERSION_RITUAL_DESPAWN_ON_START: TagKey<EntityType<*>> = create("inversion_ritual_despawn_on_start")

	private fun create(path: String): TagKey<EntityType<*>> =
		TagKey.create(Registries.ENTITY_TYPE, ExcessiveUtilities.modResource(path))

}
