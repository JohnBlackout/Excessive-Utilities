package dev.aaronhowser.mods.excessive_utilities.block.storage

import dev.aaronhowser.mods.aaron.block.SimpleContainerBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.ContainerBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.CreativeChestBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.DrumBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.EnergyTrashCanBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.FluidTrashCanBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.MiniChestBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.SlightlyLargerChestBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.TrashCanBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.LidBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.PlayerChestBlockEntity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.DirectionProperty
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraftforge.fluids.FluidStack
import net.minecraftforge.fluids.FluidUtil
import net.minecraftforge.network.NetworkHooks

/** Faces the player when placed, drops its items when broken, opens its screen on right-click. */
abstract class FacingStorageBlock(properties: Properties) : SimpleContainerBlock(properties), EntityBlock {

	init {
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH))
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(FACING)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState? {
		return defaultBlockState().setValue(FACING, context.horizontalDirection.opposite)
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
		val blockEntity = level.getBlockEntity(pos)
		if (blockEntity is MenuProvider) {
			if (player is ServerPlayer) NetworkHooks.openScreen(player, blockEntity, pos)
			return InteractionResult.sidedSuccess(level.isClientSide)
		}
		return InteractionResult.PASS
	}

	// Comparators read how full it is.
	@Deprecated("Deprecated in Java")
	override fun hasAnalogOutputSignal(state: BlockState): Boolean = true

	@Deprecated("Deprecated in Java")
	override fun getAnalogOutputSignal(state: BlockState, level: Level, pos: BlockPos): Int {
		val blockEntity = level.getBlockEntity(pos)
		if (blockEntity is ContainerBlockEntity) {
			return AbstractContainerMenu.getRedstoneSignalFromContainer(blockEntity.container)
		}
		return 0
	}

	companion object {
		val FACING: DirectionProperty = BlockStateProperties.HORIZONTAL_FACING
	}

}

class MiniChestBlock : FacingStorageBlock(BlockBehaviour.Properties.copy(Blocks.CHEST).noOcclusion()) {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = MiniChestBlockEntity(pos, state)

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

	companion object {
		val SHAPE: VoxelShape = box(5.0, 0.0, 5.0, 11.0, 6.0, 11.0)
	}
}

class SlightlyLargerChestBlock : FacingStorageBlock(BlockBehaviour.Properties.copy(Blocks.CHEST)) {
	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = SlightlyLargerChestBlockEntity(pos, state)
}

class CreativeChestBlock : FacingStorageBlock(BlockBehaviour.Properties.copy(Blocks.STONE).noOcclusion()) {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = CreativeChestBlockEntity(pos, state)

	override fun <T : BlockEntity> getTicker(level: Level, state: BlockState, blockEntityType: BlockEntityType<T>): BlockEntityTicker<T>? {
		if (!level.isClientSide) return null
		return BlockEntityTicker { _, _, _, blockEntity -> (blockEntity as? LidBlockEntity)?.lid?.clientTick() }
	}

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

	companion object {
		val SHAPE: VoxelShape = box(1.0, 0.0, 1.0, 15.0, 14.0, 15.0)
	}
}

class TrashCanBlock(val type: Type) : FacingStorageBlock(BlockBehaviour.Properties.copy(Blocks.STONE).noOcclusion()) {

	enum class Type { ITEM, CHEST, FLUID, ENERGY }

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = when (type) {
		Type.ITEM -> TrashCanBlockEntity(pos, state)
		Type.CHEST -> TrashCanBlockEntity(pos, state).also { it.isChest = true }
		Type.FLUID -> FluidTrashCanBlockEntity(pos, state)
		Type.ENERGY -> EnergyTrashCanBlockEntity(pos, state)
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
		// A bucket empties into the fluid trash can.
		if (type == Type.FLUID && FluidUtil.interactWithFluidHandler(player, hand, level, pos, hitResult.direction)) {
			return InteractionResult.sidedSuccess(level.isClientSide)
		}
		return super.use(state, level, pos, player, hand, hitResult)
	}

	@Deprecated("Deprecated in Java")
	override fun hasAnalogOutputSignal(state: BlockState): Boolean = false

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape =
		if (type == Type.CHEST) PlayerChestBlock.SHAPE else SHAPE

	// The chest's lid moves on the client.
	override fun <T : BlockEntity> getTicker(level: Level, state: BlockState, blockEntityType: BlockEntityType<T>): BlockEntityTicker<T>? {
		if (!level.isClientSide || type != Type.CHEST) return null
		return BlockEntityTicker { _, _, _, blockEntity -> (blockEntity as? LidBlockEntity)?.lid?.clientTick() }
	}

	companion object {
		val SHAPE: VoxelShape = Shapes.or(
			box(2.0, 0.0, 2.0, 14.0, 10.0, 14.0),
			box(1.0, 10.0, 1.0, 15.0, 14.0, 15.0)
		)
	}
}

/** Holds one fluid; right-click with a bucket or tank to fill or empty it. Keeps its fluid when broken. */
class DrumBlock : Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).noOcclusion()), EntityBlock {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = DrumBlockEntity(pos, state)

	@Deprecated("Deprecated in Java")
	override fun use(
		state: BlockState,
		level: Level,
		pos: BlockPos,
		player: Player,
		hand: InteractionHand,
		hitResult: BlockHitResult
	): InteractionResult {
		val transferred = FluidUtil.interactWithFluidHandler(player, hand, level, pos, hitResult.direction)
		return if (transferred) InteractionResult.sidedSuccess(level.isClientSide) else InteractionResult.PASS
	}

	// Shows the stored fluid on the item.
	override fun appendHoverText(stack: ItemStack, level: BlockGetter?, tooltip: MutableList<Component>, flag: TooltipFlag) {
		val tankTag = stack.getTagElement("BlockEntityTag")?.getCompound(DrumBlockEntity.TANK_NBT) ?: return
		val fluid = FluidStack.loadFluidStackFromNBT(tankTag)
		if (fluid.isEmpty) return
		tooltip.add(fluid.displayName.copy().append(": %,d mB".format(fluid.amount)))
	}

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

	companion object {
		val SHAPE: VoxelShape = box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0)
	}
}

/**
 * Linked to the inventory of the player who placed it (see PlayerChestBlockEntity). Does not drop anything when
 * broken: the items are the owner's.
 */
class PlayerChestBlock : Block(BlockBehaviour.Properties.copy(Blocks.CHEST).noOcclusion()), EntityBlock {

	init {
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH))
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(FACING)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState? {
		return defaultBlockState().setValue(FACING, context.horizontalDirection.opposite)
	}

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = PlayerChestBlockEntity(pos, state)

	override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, placer: LivingEntity?, stack: ItemStack) {
		super.setPlacedBy(level, pos, state, placer, stack)
		if (placer is Player) (level.getBlockEntity(pos) as? PlayerChestBlockEntity)?.setOwner(placer)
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
		val blockEntity = level.getBlockEntity(pos) as? PlayerChestBlockEntity ?: return InteractionResult.PASS
		if (player is ServerPlayer) {
			if (blockEntity.getOnlineOwner() == null) {
				val owner = blockEntity.ownerName.ifEmpty { "?" }
				player.displayClientMessage(Component.literal("$owner is offline"), true)
			} else {
				NetworkHooks.openScreen(player, blockEntity, pos)
			}
		}
		return InteractionResult.sidedSuccess(level.isClientSide)
	}

	override fun <T : BlockEntity> getTicker(level: Level, state: BlockState, blockEntityType: BlockEntityType<T>): BlockEntityTicker<T>? {
		if (!level.isClientSide) return null
		return BlockEntityTicker { _, _, _, blockEntity -> (blockEntity as? LidBlockEntity)?.lid?.clientTick() }
	}

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

	companion object {
		val FACING: DirectionProperty = BlockStateProperties.HORIZONTAL_FACING
		val SHAPE: VoxelShape = box(1.0, 0.0, 1.0, 15.0, 14.0, 15.0)
	}
}
