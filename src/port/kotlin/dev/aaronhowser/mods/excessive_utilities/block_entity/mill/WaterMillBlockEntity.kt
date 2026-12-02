package dev.aaronhowser.mods.excessive_utilities.block_entity.mill

import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpSourceBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.tags.FluidTags
import net.minecraft.world.level.block.state.BlockState

class WaterMillBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : GpSourceBlockEntity(ModBlockEntityTypes.WATER_MILL.get(), pos, blockState) {

	// Flowing water on each horizontal side adds to the generation (source blocks do not).
	override fun getGpGeneration(): Double {
		val level = level ?: return 0.0
		val amountTouchingWater = Direction.Plane.HORIZONTAL.count { dir ->
			val fluidStateThere = level.getFluidState(worldPosition.relative(dir))
			fluidStateThere.`is`(FluidTags.WATER) && !fluidStateThere.isSource
		}
		return amountTouchingWater * ServerConfig.CONFIG.waterMillGenerationPerSide.get()
	}
}
