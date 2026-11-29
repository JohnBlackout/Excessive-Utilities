package dev.aaronhowser.mods.excessive_utilities.block

import net.minecraft.world.level.block.AbstractGlassBlock
import net.minecraft.world.level.block.Blocks

// 1.21's TransparentBlock does not exist in 1.20.1, and AbstractGlassBlock's constructor is protected.
class PlainGlassBlock : AbstractGlassBlock(Properties.copy(Blocks.GLASS))
