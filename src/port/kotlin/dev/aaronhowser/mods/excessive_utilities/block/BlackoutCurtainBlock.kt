package dev.aaronhowser.mods.excessive_utilities.block

import net.minecraft.core.BlockPos
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.IronBarsBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape

// The original passed Blocks::never (an access-transformed private method); lambdas do the same without an AT.
class BlackoutCurtainBlock : IronBarsBlock(
	Properties.copy(Blocks.BLACK_WOOL)
		.noOcclusion()
		.isValidSpawn { _, _, _, _ -> false }
		.isRedstoneConductor { _, _, _ -> false }
		.isSuffocating { _, _, _ -> false }
		.isViewBlocking { _, _, _ -> false }
) {

	override fun getCollisionShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape {
		return Shapes.empty()
	}

	override fun propagatesSkylightDown(state: BlockState, reader: BlockGetter, pos: BlockPos): Boolean {
		return false
	}

	override fun getLightBlock(state: BlockState, level: BlockGetter, pos: BlockPos): Int {
		return level.maxLightLevel / 2
	}

}
