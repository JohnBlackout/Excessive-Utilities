package dev.aaronhowser.mods.excessive_utilities.block.mill

import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpSourceBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.mill.GpPanelBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.mill.ManualMillBlockEntity
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape

// The nine Grid Power producers. In 1.21 each is its own file; they are short, so they are kept together here.

private fun stone(): BlockBehaviour.Properties = BlockBehaviour.Properties.copy(Blocks.STONE)

class ManualMillBlock : GpSourceBlock(stone().noOcclusion()) {

	override fun getBlockEntityType(): BlockEntityType<out GpSourceBlockEntity> = ModBlockEntityTypes.MANUAL_MILL.get()

	@Deprecated("Deprecated in Java")
	override fun use(
		state: BlockState,
		level: Level,
		pos: BlockPos,
		player: Player,
		hand: InteractionHand,
		hitResult: BlockHitResult
	): InteractionResult {
		if (!player.getItemInHand(hand).isEmpty) return InteractionResult.PASS

		val blockEntity = level.getBlockEntity(pos)
		if (blockEntity is ManualMillBlockEntity) {
			blockEntity.startCranking(player)
			return InteractionResult.sidedSuccess(level.isClientSide)
		}

		return InteractionResult.PASS
	}

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

	companion object {
		val SHAPE: VoxelShape = box(0.0, 0.0, 0.0, 16.0, 6.0, 16.0)
	}

}

class WaterMillBlock : GpSourceBlock(stone()) {
	override fun getBlockEntityType(): BlockEntityType<out GpSourceBlockEntity> = ModBlockEntityTypes.WATER_MILL.get()
}

class LavaMillBlock : GpSourceBlock(stone()) {
	override fun getBlockEntityType(): BlockEntityType<out GpSourceBlockEntity> = ModBlockEntityTypes.LAVA_MILL.get()
}

class DragonEggMillBlock : GpSourceBlock(stone()) {
	override fun getBlockEntityType(): BlockEntityType<out GpSourceBlockEntity> = ModBlockEntityTypes.DRAGON_EGG_MILL.get()
}

class CreativeMillBlock : GpSourceBlock(stone()) {
	override fun getBlockEntityType(): BlockEntityType<out GpSourceBlockEntity> = ModBlockEntityTypes.CREATIVE_MILL.get()
}

class WindMillBlock : GpSourceBlock(stone().noOcclusion()) {

	override fun getBlockEntityType(): BlockEntityType<out GpSourceBlockEntity> = ModBlockEntityTypes.WIND_MILL.get()

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

	companion object {
		val SHAPE: VoxelShape =
			Shapes.or(
				box(0.0, 15.0, 0.0, 16.0, 16.0, 16.0),
				box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0),
				box(0.0, 1.0, 0.0, 1.0, 15.0, 16.0),
				box(15.0, 1.0, 0.0, 16.0, 15.0, 16.0),
				box(1.0, 1.0, 7.0, 15.0, 15.0, 7.1)
			)
	}

}

class FireMillBlock : GpSourceBlock(stone().noOcclusion()) {

	override fun getBlockEntityType(): BlockEntityType<out GpSourceBlockEntity> = ModBlockEntityTypes.FIRE_MILL.get()

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

	companion object {
		val SHAPE: VoxelShape =
			Shapes.or(
				box(0.0, 0.0, 0.0, 1.0, 16.0, 16.0),
				box(0.0, 0.0, 0.0, 16.0, 16.0, 1.0),
				box(15.0, 0.0, 0.0, 16.0, 16.0, 16.0),
				box(0.0, 0.0, 15.0, 16.0, 16.0, 16.0),
				box(1.0, 7.0, 1.0, 15.0, 7.1, 15.0)
			)
	}

}

class GpPanelBlock(
	val requiresDay: Boolean
) : GpSourceBlock(BlockBehaviour.Properties.copy(Blocks.DAYLIGHT_DETECTOR).noOcclusion()) {

	override fun getBlockEntityType(): BlockEntityType<out GpSourceBlockEntity> = ModBlockEntityTypes.GP_PANEL.get()

	override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, placer: LivingEntity?, stack: ItemStack) {
		super.setPlacedBy(level, pos, state, placer, stack)
		val blockEntity = level.getBlockEntity(pos)
		if (blockEntity is GpPanelBlockEntity) {
			blockEntity.requiresDay = requiresDay
		}
	}

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

	companion object {
		val SHAPE: VoxelShape = box(0.0, 0.0, 0.0, 16.0, 4.0, 16.0)
	}

}
