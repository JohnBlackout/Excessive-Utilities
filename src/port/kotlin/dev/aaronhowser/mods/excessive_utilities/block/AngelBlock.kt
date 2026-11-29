package dev.aaronhowser.mods.excessive_utilities.block

import net.minecraft.world.level.block.Block
import net.minecraft.world.level.material.MapColor

// The 1.21 version also had a BlockDropsEvent handler that teleported the drops to whoever broke the block.
// Forge 1.20.1 has no such event, so that part is not ported yet; the block drops normally for now.
class AngelBlock : Block(
	Properties.of()
		.strength(0f, 1200f)
		.mapColor(MapColor.COLOR_BLACK)
)
