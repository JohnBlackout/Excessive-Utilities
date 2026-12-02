package dev.aaronhowser.mods.excessive_utilities.block

import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorType
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.RainbowGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.RainbowGeneratorHandler
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import dev.aaronhowser.mods.aaron.block.SimpleContainerBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorBlockEntity
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.level.block.state.properties.DirectionProperty
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.server.level.ServerPlayer
import net.minecraftforge.fluids.FluidUtil
import net.minecraftforge.network.NetworkHooks

class GeneratorBlock(
	val beTypeGetter: () -> BlockEntityType<out GeneratorBlockEntity>
) : SimpleContainerBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK)), EntityBlock {

	init {
		registerDefaultState(
			stateDefinition.any()
				.setValue(FACING, Direction.NORTH)
				.setValue(LIT, false)
		)
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(FACING, LIT)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState? {
		return defaultBlockState()
			.setValue(FACING, context.horizontalDirection.opposite)
	}

	override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, placer: LivingEntity?, stack: ItemStack) {
		val blockEntity = level.getBlockEntity(pos)
		if (blockEntity is GeneratorBlockEntity && placer != null) {
			blockEntity.ownerUuid = placer.uuid
		}
	}

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity? {
		return beTypeGetter().create(pos, state)
	}

	@Suppress("UNCHECKED_CAST")
	override fun <T : BlockEntity> getTicker(
		level: Level,
		state: BlockState,
		blockEntityType: BlockEntityType<T>
	): BlockEntityTicker<T>? {
		if (blockEntityType != beTypeGetter()) return null

		return BlockEntityTicker { tickLevel, pos, tickState, blockEntity ->
			GeneratorBlockEntity.tick(tickLevel, pos, tickState, blockEntity as GeneratorBlockEntity)
		}
	}

	@Deprecated("Deprecated in Java")
	override fun use(
		state: BlockState,
		level: Level,
		pos: BlockPos,
		player: Player,
		hand: InteractionHand,
		hitResult: BlockHitResult
	): InteractionResult {
		if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hitResult.direction)) {
			return InteractionResult.sidedSuccess(level.isClientSide)
		}

		val blockEntity = level.getBlockEntity(pos)
		if (blockEntity is RainbowGeneratorBlockEntity) {
			if (level is ServerLevel) {
				val owner = blockEntity.ownerUuid ?: player.uuid
				val active = RainbowGeneratorHandler.get(level).getGeneratorNetwork(owner).getActiveGeneratorTypes()
				val (yes, no) = GeneratorType.NON_RAINBOW.partition { it in active }
				player.sendSystemMessage(Component.literal("Rainbow Generator Status: "))
				if (yes.isNotEmpty()) player.sendSystemMessage(Component.literal("Active: " + yes.joinToString(", ") { it.name }))
				if (no.isNotEmpty()) player.sendSystemMessage(Component.literal("Inactive: " + no.joinToString(", ") { it.name }))
			}
			return InteractionResult.sidedSuccess(level.isClientSide)
		}
		if (blockEntity is MenuProvider) {
			// The position is sent so that the fluid generator screens can read the tank of the block entity.
			if (player is ServerPlayer) NetworkHooks.openScreen(player, blockEntity, pos)
			return InteractionResult.sidedSuccess(level.isClientSide)
		}

		return InteractionResult.PASS
	}

	companion object {
		val FACING: DirectionProperty = BlockStateProperties.HORIZONTAL_FACING
		val LIT: BooleanProperty = BlockStateProperties.LIT
	}

}
