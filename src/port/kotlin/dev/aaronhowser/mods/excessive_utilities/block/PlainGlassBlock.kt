package dev.aaronhowser.mods.excessive_utilities.block

import net.minecraft.world.level.block.AbstractGlassBlock

// 1.21's TransparentBlock does not exist in 1.20.1, and AbstractGlassBlock's constructor is protected.
class PlainGlassBlock : AbstractGlassBlock(GlassProperties.glass())
