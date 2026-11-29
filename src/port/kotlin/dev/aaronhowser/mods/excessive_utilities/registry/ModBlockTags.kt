package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import net.minecraft.core.registries.Registries
import net.minecraft.tags.TagKey
import net.minecraft.world.level.block.Block

object ModBlockTags {

	// Contents live in data/excessive_utilities/tags/blocks/mineable/*.json
	val GLASS_CUTTER_MINEABLE: TagKey<Block> = create("mineable/glass_cutter")
	val SICKLE_MINEABLE: TagKey<Block> = create("mineable/sickle")
	val FIRE_AXE_MINEABLE: TagKey<Block> = create("mineable/fire_axe")
	val DESTRUCTION_PICKAXE_TARGET: TagKey<Block> = create("destruction_pickaxe_target")
	val EROSION_SHOVEL_TARGET: TagKey<Block> = create("erosion_shovel_target")
	val TROWEL_MINEABLE: TagKey<Block> = create("mineable/trowel")

	private fun create(path: String): TagKey<Block> =
		TagKey.create(Registries.BLOCK, ExcessiveUtilities.modResource(path))

}
