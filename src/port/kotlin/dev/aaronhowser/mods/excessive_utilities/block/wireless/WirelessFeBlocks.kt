package dev.aaronhowser.mods.excessive_utilities.block.wireless

import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.wireless.WirelessFeBatteryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.wireless.WirelessFeTransmitterBlockEntity
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape

class WirelessFeBatteryBlock : Block(BlockBehaviour.Properties.copy(Blocks.REDSTONE_BLOCK)), EntityBlock {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = WirelessFeBatteryBlockEntity(pos, state)

	override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, placer: LivingEntity?, stack: ItemStack) {
		super.setPlacedBy(level, pos, state, placer, stack)
		val blockEntity = level.getBlockEntity(pos) as? WirelessFeBatteryBlockEntity ?: return
		if (placer != null) blockEntity.ownerUuid = placer.uuid
	}

}

class WirelessFeTransmitterBlock : Block(BlockBehaviour.Properties.copy(Blocks.REDSTONE_BLOCK).noOcclusion()), EntityBlock {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = WirelessFeTransmitterBlockEntity(pos, state)

	override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, placer: LivingEntity?, stack: ItemStack) {
		super.setPlacedBy(level, pos, state, placer, stack)
		val blockEntity = level.getBlockEntity(pos) as? WirelessFeTransmitterBlockEntity ?: return
		if (placer != null) blockEntity.ownerUuid = placer.uuid
	}

	@Suppress("UNCHECKED_CAST")
	override fun <T : BlockEntity> getTicker(level: Level, state: BlockState, type: BlockEntityType<T>): BlockEntityTicker<T>? {
		if (type != ModBlockEntityTypes.WIRELESS_FE_TRANSMITTER.get()) return null
		return BlockEntityTicker { tickLevel, pos, tickState, blockEntity ->
			GpDrainBlockEntity.tick(tickLevel, pos, tickState, blockEntity as GpDrainBlockEntity)
		}
	}

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

	companion object {
		val SHAPE: VoxelShape = box(4.0, 0.0, 4.0, 12.0, 2.0, 12.0)
	}

}
