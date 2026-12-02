package dev.aaronhowser.mods.excessive_utilities.block_entity.quarry

import dev.aaronhowser.mods.excessive_utilities.block.quarry.EnderQuarryUpgradeBlock
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState

/** Remembers which quarry part it was attached to, to find its quarry through a chain of upgrades. */
class EnderQuarryUpgradeBlockEntity(
	pos: BlockPos,
	state: BlockState
) : BlockEntity(ModBlockEntityTypes.ENDER_QUARRY_UPGRADE.get(), pos, state) {

	val upgradeType: EnderQuarryUpgradeType
		get() = (blockState.block as? EnderQuarryUpgradeBlock)?.type ?: EnderQuarryUpgradeType.NONE

	var parentBlock: BlockPos? = null
		set(value) {
			if (field == value) return
			field = value
			setChanged()
		}

	fun getQuarryPos(depth: Int = 0): BlockPos? {
		val level = level ?: return null
		val parent = parentBlock ?: return null
		if (depth > 64) return null

		if (level.getBlockState(parent).`is`(ModBlocks.ENDER_QUARRY.get())) return parent

		val parentUpgrade = level.getBlockEntity(parent) as? EnderQuarryUpgradeBlockEntity ?: return null
		return parentUpgrade.getQuarryPos(depth + 1)
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		parentBlock?.let { tag.putLong(PARENT_POS_NBT, it.asLong()) }
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		parentBlock = if (tag.contains(PARENT_POS_NBT)) BlockPos.of(tag.getLong(PARENT_POS_NBT)) else null
	}

	companion object {
		const val PARENT_POS_NBT = "ParentPos"
	}

}
