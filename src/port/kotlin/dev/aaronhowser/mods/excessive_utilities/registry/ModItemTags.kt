package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import net.minecraft.core.registries.Registries
import net.minecraft.tags.TagKey
import net.minecraft.world.item.Item

object ModItemTags {

	// Contents live in data/excessive_utilities/tags/items/*.json
	val SPEED_UPGRADES: TagKey<Item> = create("speed_upgrades")
	val RENDER_GP_WHILE_HOLDING: TagKey<Item> = create("render_gp_while_holding")

	private fun create(path: String): TagKey<Item> =
		TagKey.create(Registries.ITEM, ExcessiveUtilities.modResource(path))

}
