package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import net.minecraft.world.item.DiggerItem
import net.minecraft.world.item.Tiers

// Behaviour (drops as if mined with Silk Touch) lives in loot/ToolDropsModifier.
class GlassCutterItem(properties: Properties) :
	DiggerItem(1.5f, -3f, Tiers.IRON, ModBlockTags.GLASS_CUTTER_MINEABLE, properties)
