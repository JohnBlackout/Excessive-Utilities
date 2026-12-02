package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import net.minecraft.core.registries.Registries
import net.minecraft.tags.TagKey
import net.minecraft.world.item.Item

object ModItemTags {

	// Contents live in data/excessive_utilities/tags/items/*.json
	val SPEED_UPGRADES: TagKey<Item> = create("speed_upgrades")
	val RENDER_GP_WHILE_HOLDING: TagKey<Item> = create("render_gp_while_holding")
	val TRANSFER_NODE_UPGRADES: TagKey<Item> = create("transfer_node_upgrades")
	val RETRIEVAL_NODE_UPGRADES: TagKey<Item> = create("retrieval_node_upgrades")
	val INTERACT_WITH_FLAT_TRANSFER_NODES: TagKey<Item> = create("interact_with_flat_transfer_nodes")

	val CHILDREN_OF_FIRE: TagKey<Item> = create("children_of_fire")
	val GIFTS_OF_EARTH: TagKey<Item> = create("gifts_of_earth")
	val DESCENDANTS_OF_WATER: TagKey<Item> = create("descendants_of_water")
	val SPICES_OF_AIR: TagKey<Item> = create("spices_of_air")

	private fun create(path: String): TagKey<Item> =
		TagKey.create(Registries.ITEM, ExcessiveUtilities.modResource(path))

}
