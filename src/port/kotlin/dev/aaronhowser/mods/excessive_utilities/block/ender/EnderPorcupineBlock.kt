package dev.aaronhowser.mods.excessive_utilities.block.ender

import dev.aaronhowser.mods.excessive_utilities.block.machine.GpDrainBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape

class EnderPorcupineBlock : GpDrainBlock(BlockBehaviour.Properties.copy(Blocks.STONE).noOcclusion()) {

	override fun getBlockEntityType(): BlockEntityType<out GpDrainBlockEntity> = ModBlockEntityTypes.ENDER_PORCUPINE.get()

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

	companion object {
		val SHAPE: VoxelShape = box(2.0, 2.0, 2.0, 14.0, 14.0, 14.0)
	}

}
