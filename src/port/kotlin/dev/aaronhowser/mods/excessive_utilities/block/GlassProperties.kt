package dev.aaronhowser.mods.excessive_utilities.block

import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockBehaviour

object GlassProperties {

	/**
	 * 1.21's `ofFullCopy(GLASS)` also copied isSuffocating/isViewBlocking/isRedstoneConductor/isValidSpawn; 1.20.1's `copy`
	 * does not, so they are set here (without it, walking through a semi-permeable glass suffocated the player).
	 */
	fun glass(): BlockBehaviour.Properties =
		BlockBehaviour.Properties.copy(Blocks.GLASS)
			.isValidSpawn { _, _, _, _ -> false }
			.isRedstoneConductor { _, _, _ -> false }
			.isSuffocating { _, _, _ -> false }
			.isViewBlocking { _, _, _ -> false }

}
