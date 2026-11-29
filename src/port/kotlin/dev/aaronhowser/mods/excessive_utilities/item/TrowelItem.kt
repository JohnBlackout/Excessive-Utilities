package dev.aaronhowser.mods.excessive_utilities.item

import net.minecraft.world.item.ShovelItem
import net.minecraft.world.item.Tiers

// Behaviour (drops as if mined with Silk Touch) lives in loot/ToolDropsModifier.
class TrowelItem(properties: Properties) : ShovelItem(Tiers.IRON, 1f, -2f, properties)
