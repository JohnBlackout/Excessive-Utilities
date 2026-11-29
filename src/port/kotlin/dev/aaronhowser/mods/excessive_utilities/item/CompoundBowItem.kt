package dev.aaronhowser.mods.excessive_utilities.item

import net.minecraft.world.item.BowItem

// Arrows fly without gravity; that part is applied in CommonEvents.onEntityJoinLevel.
class CompoundBowItem(properties: Properties) : BowItem(properties)
