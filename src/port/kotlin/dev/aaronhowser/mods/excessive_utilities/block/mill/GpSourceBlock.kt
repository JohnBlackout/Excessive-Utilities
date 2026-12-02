package dev.aaronhowser.mods.excessive_utilities.block.mill

import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpSourceBlockEntity
import net.minecraft.core.BlockPos
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState

/** Base of the Grid Power producers. The player who places it owns the GP. */
abstract class GpSourceBlock(
	properties: Properties,
) : Block(properties), EntityBlock {

	abstract fun getBlockEntityType(): BlockEntityType<out GpSourceBlockEntity>

	override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, placer: LivingEntity?, stack: ItemStack) {
		val blockEntity = level.getBlockEntity(pos)
		if (blockEntity is GpSourceBlockEntity && placer != null) {
			blockEntity.ownerUuid = placer.uuid
		}
	}

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity? {
		return getBlockEntityType().create(pos, state)
	}

	// BaseEntityBlock.createTickerHelper is protected in 1.20.1, so the type is checked by hand.
	@Suppress("UNCHECKED_CAST")
	override fun <T : BlockEntity> getTicker(
		level: Level,
		state: BlockState,
		blockEntityType: BlockEntityType<T>
	): BlockEntityTicker<T>? {
		if (blockEntityType != getBlockEntityType()) return null

		return BlockEntityTicker { tickLevel, pos, tickState, blockEntity ->
			GpSourceBlockEntity.tick(tickLevel, pos, tickState, blockEntity as GpSourceBlockEntity)
		}
	}

}
