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
	val VALID_FOR_DRAGON_EGG_MILL: TagKey<Block> = create("valid_for_dragon_egg_mill")
	val RENDER_GP_WHILE_LOOKING_AT: TagKey<Block> = create("render_gp_while_looking_at")
	val MECHANICAL_MINER_BLACKLIST: TagKey<Block> = create("mechanical_miner_blacklist")
	val FE_TRANSMITTER_BLACKLIST: TagKey<Block> = create("fe_transmitter_blacklist")
	val ENDER_QUARRY_PART: TagKey<Block> = create("ender_quarry_part")
	val ENDER_QUARRY_BLACKLIST: TagKey<Block> = create("ender_quarry_blacklist")
	val ENDER_QUARRY_WORLD_HOLE_BLACKLIST: TagKey<Block> = create("ender_quarry_world_hole_blacklist")
	val CREATIVE_HARVEST_BLACKLIST: TagKey<Block> = create("creative_harvest_blacklist")
	val CURSED_EARTH_REPLACEABLE: TagKey<Block> = create("cursed_earth_replaceable")
	val COLLECTABLE_BY_BOOMEREAPERANG: TagKey<Block> = create("collectable_by_boomereaperang")
	val ENDER_PORCUPINE_BLACKLIST: TagKey<Block> = create("ender_porcupine_blacklist")

	private fun create(path: String): TagKey<Block> =
		TagKey.create(Registries.BLOCK, ExcessiveUtilities.modResource(path))

}
