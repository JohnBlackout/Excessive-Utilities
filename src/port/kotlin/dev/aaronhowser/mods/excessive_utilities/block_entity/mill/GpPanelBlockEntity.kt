package dev.aaronhowser.mods.excessive_utilities.block_entity.mill

import dev.aaronhowser.mods.excessive_utilities.block.mill.GpPanelBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpSourceBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.level.block.state.BlockState

/** Solar Panel (day) and Lunar Panel (night). Both need to see the sky; rain lowers the output by 5%. */
class GpPanelBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : GpSourceBlockEntity(ModBlockEntityTypes.GP_PANEL.get(), pos, blockState) {

	var requiresDay: Boolean = true

	/** The block decides (1.21 copies it into the block entity when placed; this also covers other ways of placing it). */
	private fun isSolar(): Boolean = (blockState.block as? GpPanelBlock)?.requiresDay ?: requiresDay

	override fun getGpGeneration(): Double {
		val level = level ?: return 0.0

		val requiresDay = isSolar()
		val amount = if (requiresDay) {
			ServerConfig.CONFIG.solarPanelGeneration.get()
		} else {
			ServerConfig.CONFIG.lunarPanelGeneration.get()
		}

		val canSeeSky = level.canSeeSky(worldPosition.above())
		val isProducing = canSeeSky && requiresDay == level.isDay

		if (!isProducing) return 0.0
		return if (level.isRaining) amount * 0.95 else amount
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.putBoolean(REQUIRES_DAY_NBT, requiresDay)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		requiresDay = tag.getBoolean(REQUIRES_DAY_NBT)
	}

	companion object {
		const val REQUIRES_DAY_NBT = "RequiresDay"
	}

}
