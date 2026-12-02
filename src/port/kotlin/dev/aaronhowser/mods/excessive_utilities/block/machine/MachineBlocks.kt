package dev.aaronhowser.mods.excessive_utilities.block.machine

import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.util.RandomSource
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.EnchantmentTableBlock
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.level.block.state.properties.DirectionProperty
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape

/** A machine that faces the player when placed and shows whether it is working through [activeProperty]. */
abstract class FacingMachineBlock(properties: Properties) : GpDrainBlock(properties) {

	/**
	 * A function, not a constructor value: createBlockStateDefinition runs inside the Block constructor, before
	 * the fields of this class exist. Implementations return a constant.
	 */
	abstract fun activeProperty(): BooleanProperty

	init {
		registerDefaultState(
			stateDefinition.any()
				.setValue(FACING, Direction.NORTH)
				.setValue(activeProperty(), false)
		)
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(FACING, activeProperty())
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState? {
		return defaultBlockState().setValue(FACING, context.horizontalDirection.opposite)
	}

	companion object {
		val FACING: DirectionProperty = BlockStateProperties.HORIZONTAL_FACING
	}

}

class CrusherBlock : FacingMachineBlock(BlockBehaviour.Properties.copy(Blocks.STONE)) {

	override fun activeProperty(): BooleanProperty = ENABLED

	override fun getBlockEntityType(): BlockEntityType<out GpDrainBlockEntity> = ModBlockEntityTypes.CRUSHER.get()

	companion object {
		val ENABLED: BooleanProperty = BlockStateProperties.ENABLED
	}

}

class EUFurnaceBlock : FacingMachineBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK)) {

	override fun activeProperty(): BooleanProperty = LIT

	override fun getBlockEntityType(): BlockEntityType<out GpDrainBlockEntity> = ModBlockEntityTypes.FURNACE.get()

	companion object {
		val LIT: BooleanProperty = BlockStateProperties.LIT
	}

}

class EnchanterBlock : FacingMachineBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK)) {

	override fun activeProperty(): BooleanProperty = ENABLED

	override fun getBlockEntityType(): BlockEntityType<out GpDrainBlockEntity> = ModBlockEntityTypes.ENCHANTER.get()

	// Enchanting-table particles flying from the bookshelves while it works.
	override fun animateTick(state: BlockState, level: Level, pos: BlockPos, random: RandomSource) {
		if (!state.getValue(ENABLED)) return

		for (offset in EnchantmentTableBlock.BOOKSHELF_OFFSETS) {
			if (random.nextInt(16) != 0 || !EnchantmentTableBlock.isValidBookShelf(level, pos, offset)) continue

			val targetX = pos.x + 0.2 + random.nextDouble() * 0.6
			val targetZ = pos.z + 0.2 + random.nextDouble() * 0.6

			level.addParticle(
				ParticleTypes.ENCHANT,
				targetX,
				pos.y + 2.0,
				targetZ,
				(offset.x + random.nextFloat()).toDouble() - 0.5,
				(offset.y - random.nextFloat() - 1.0f).toDouble(),
				(offset.z + random.nextFloat()).toDouble() - 0.5
			)
		}
	}

	companion object {
		val ENABLED: BooleanProperty = BlockStateProperties.ENABLED
	}

}

class ResonatorBlock : GpDrainBlock(BlockBehaviour.Properties.copy(Blocks.COAL_BLOCK)) {

	override fun getBlockEntityType(): BlockEntityType<out GpDrainBlockEntity> = ModBlockEntityTypes.RESONATOR.get()

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

	companion object {
		val SHAPE: VoxelShape = box(0.0, 0.0, 0.0, 16.0, 15.0, 16.0)
	}

}
