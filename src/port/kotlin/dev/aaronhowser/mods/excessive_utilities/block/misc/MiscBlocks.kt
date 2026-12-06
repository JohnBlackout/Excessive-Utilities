package dev.aaronhowser.mods.excessive_utilities.block.misc

import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import dev.aaronhowser.mods.excessive_utilities.util.Caps
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtUtils
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ClientGamePacketListener
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.RandomSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelAccessor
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
import net.minecraft.world.level.material.FluidState
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.capabilities.ForgeCapabilities
import net.minecraftforge.common.util.LazyOptional
import net.minecraftforge.energy.IEnergyStorage

/** Endless FE: pushes as much as its neighbours take every tick, and gives any amount to cables. */
class CreativeEnergySourceBlock : Block(BlockBehaviour.Properties.copy(Blocks.STONE)), EntityBlock {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = CreativeEnergySourceBlockEntity(pos, state)

	override fun <T : BlockEntity> getTicker(level: Level, state: BlockState, type: BlockEntityType<T>): BlockEntityTicker<T>? {
		if (level.isClientSide || type != ModBlockEntityTypes.CREATIVE_ENERGY_SOURCE.get()) return null
		return BlockEntityTicker { tickLevel, pos, _, _ ->
			for (dir in Direction.values()) {
				Caps.energy(tickLevel, pos.relative(dir), dir.opposite)?.receiveEnergy(Int.MAX_VALUE, false)
			}
		}
	}

}

class CreativeEnergySourceBlockEntity(pos: BlockPos, state: BlockState) :
	BlockEntity(ModBlockEntityTypes.CREATIVE_ENERGY_SOURCE.get(), pos, state) {

	private val energyLazy: LazyOptional<IEnergyStorage> = LazyOptional.of {
		object : IEnergyStorage {
			override fun receiveEnergy(maxReceive: Int, simulate: Boolean): Int = 0
			override fun extractEnergy(maxExtract: Int, simulate: Boolean): Int = maxExtract
			override fun getEnergyStored(): Int = Int.MAX_VALUE
			override fun getMaxEnergyStored(): Int = Int.MAX_VALUE
			override fun canExtract(): Boolean = true
			override fun canReceive(): Boolean = false
		}
	}

	override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
		if (!isRemoved && cap == ForgeCapabilities.ENERGY) return energyLazy.cast()
		return super.getCapability(cap, side)
	}

	override fun invalidateCaps() {
		super.invalidateCaps()
		energyLazy.invalidate()
	}

}

/**
 * Right-click with a block to make it look like and drop that block. Breaking it gives the block's drops and leaves it
 * in place (sneak to really break it).
 */
class CreativeHarvestBlock : Block(BlockBehaviour.Properties.copy(Blocks.STONE)), EntityBlock {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = CreativeHarvestBlockEntity(pos, state)

	@Deprecated("Deprecated in Java")
	override fun use(state: BlockState, level: Level, pos: BlockPos, player: Player, hand: InteractionHand, hitResult: BlockHitResult): InteractionResult {
		val harvest = level.getBlockEntity(pos) as? CreativeHarvestBlockEntity ?: return InteractionResult.PASS
		val stack = player.getItemInHand(hand)
		if (stack.isEmpty) return InteractionResult.PASS
		return if (harvest.setMimic(stack)) InteractionResult.sidedSuccess(level.isClientSide) else InteractionResult.FAIL
	}

	override fun canHarvestBlock(state: BlockState, level: BlockGetter, pos: BlockPos, player: Player): Boolean {
		val harvest = level.getBlockEntity(pos) as? CreativeHarvestBlockEntity ?: return super.canHarvestBlock(state, level, pos, player)
		return harvest.mimicBlockState.canHarvestBlock(level, pos, player)
	}

	@Deprecated("Deprecated in Java")
	override fun getDestroyProgress(state: BlockState, player: Player, level: BlockGetter, pos: BlockPos): Float {
		val harvest = level.getBlockEntity(pos) as? CreativeHarvestBlockEntity ?: return super.getDestroyProgress(state, player, level, pos)
		return harvest.mimicBlockState.getDestroyProgress(player, level, pos)
	}

	override fun onDestroyedByPlayer(state: BlockState, level: Level, pos: BlockPos, player: Player, willHarvest: Boolean, fluid: FluidState): Boolean {
		val harvest = level.getBlockEntity(pos) as? CreativeHarvestBlockEntity
		if (player.isSecondaryUseActive || harvest == null) {
			return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid)
		}
		// The client must not remove it either: a new block entity there would show stone until the next update
		if (level !is ServerLevel) return false
		if (!willHarvest) {
			// Creative mode: no drops, the block stays
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS)
			return false
		}

		val params = LootParams.Builder(level)
			.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
			.withParameter(LootContextParams.TOOL, player.mainHandItem)
			.withParameter(LootContextParams.THIS_ENTITY, player)
		for (drop in harvest.mimicBlockState.getDrops(params)) popResource(level, pos, drop)

		// The block stays; resend it in case the client already showed it broken
		level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS)
		return false
	}

	@Deprecated("Deprecated in Java")
	override fun updateShape(state: BlockState, direction: Direction, neighborState: BlockState, level: LevelAccessor, pos: BlockPos, neighborPos: BlockPos): BlockState {
		(level.getBlockEntity(pos) as? CreativeHarvestBlockEntity)?.updateVisibleDirections(level)
		return super.updateShape(state, direction, neighborState, level, pos, neighborPos)
	}

}

class CreativeHarvestBlockEntity(pos: BlockPos, state: BlockState) :
	BlockEntity(ModBlockEntityTypes.CREATIVE_HARVEST.get(), pos, state) {

	var mimicStack: ItemStack = ItemStack(Blocks.STONE)
		private set
	var mimicBlockState: BlockState = Blocks.STONE.defaultBlockState()
		private set
	var visibleDirections: List<Direction> = Direction.Plane.HORIZONTAL.toList()
		private set

	fun updateVisibleDirections(level: LevelAccessor) {
		visibleDirections = Direction.Plane.HORIZONTAL.filter { dir ->
			val there = blockPos.relative(dir)
			!level.getBlockState(there).isFaceSturdy(level, there, dir.opposite)
		}
	}

	fun setMimic(stack: ItemStack): Boolean {
		val blockState = (stack.item as? BlockItem)?.block?.defaultBlockState() ?: return false
		if (blockState.`is`(ModBlockTags.CREATIVE_HARVEST_BLACKLIST)) return false

		mimicStack = stack.copyWithCount(1)
		mimicBlockState = blockState
		setChanged()
		level?.sendBlockUpdated(blockPos, this.blockState, this.blockState, Block.UPDATE_CLIENTS)
		return true
	}

	override fun onLoad() {
		super.onLoad()
		level?.let { updateVisibleDirections(it) }
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.put(MIMIC_BLOCK_NBT, NbtUtils.writeBlockState(mimicBlockState))
		tag.put(MIMIC_STACK_NBT, mimicStack.save(CompoundTag()))
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		if (tag.contains(MIMIC_BLOCK_NBT)) {
			mimicBlockState = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound(MIMIC_BLOCK_NBT))
		}
		if (tag.contains(MIMIC_STACK_NBT)) mimicStack = ItemStack.of(tag.getCompound(MIMIC_STACK_NBT))
	}

	override fun getUpdateTag(): CompoundTag = saveWithoutMetadata()
	override fun getUpdatePacket(): Packet<ClientGamePacketListener> = ClientboundBlockEntityDataPacket.create(this)

	companion object {
		const val MIMIC_STACK_NBT = "MimicStack"
		const val MIMIC_BLOCK_NBT = "MimicBlock"
	}

}

/** While powered, pulses for 1 tick every second. */
class RedstoneClockBlock : Block(BlockBehaviour.Properties.copy(Blocks.STONE)) {

	init {
		registerDefaultState(stateDefinition.any().setValue(POWERED, false).setValue(ENABLED, false))
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(POWERED, ENABLED)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState =
		defaultBlockState().setValue(POWERED, context.level.hasNeighborSignal(context.clickedPos))

	@Deprecated("Deprecated in Java")
	override fun isSignalSource(state: BlockState): Boolean = true

	override fun shouldCheckWeakPower(state: BlockState, level: net.minecraft.world.level.SignalGetter, pos: BlockPos, side: Direction): Boolean = false

	@Deprecated("Deprecated in Java")
	override fun getSignal(state: BlockState, level: BlockGetter, pos: BlockPos, direction: Direction): Int =
		if (state.getValue(POWERED) && state.getValue(ENABLED)) 15 else 0

	@Deprecated("Deprecated in Java")
	override fun neighborChanged(state: BlockState, level: Level, pos: BlockPos, block: Block, fromPos: BlockPos, isMoving: Boolean) {
		val powered = level.hasNeighborSignal(pos)
		if (state.getValue(POWERED) != powered) {
			level.setBlockAndUpdate(pos, state.setValue(POWERED, powered))
			level.scheduleTick(pos, this, 1)
		}
	}

	@Deprecated("Deprecated in Java")
	override fun onPlace(state: BlockState, level: Level, pos: BlockPos, oldState: BlockState, isMoving: Boolean) {
		if (!level.isClientSide && !oldState.`is`(this)) level.scheduleTick(pos, this, 1)
	}

	@Deprecated("Deprecated in Java")
	override fun tick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
		if (!state.getValue(POWERED)) return
		if (state.getValue(ENABLED)) {
			level.setBlockAndUpdate(pos, state.setValue(ENABLED, false))
			level.scheduleTick(pos, this, 19)
		} else {
			level.setBlockAndUpdate(pos, state.setValue(ENABLED, true))
			level.scheduleTick(pos, this, 1)
		}
	}

	companion object {
		val POWERED: BooleanProperty = BlockStateProperties.POWERED
		val ENABLED: BooleanProperty = BlockStateProperties.ENABLED
	}

}
