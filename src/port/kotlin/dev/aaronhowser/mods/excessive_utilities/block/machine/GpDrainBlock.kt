package dev.aaronhowser.mods.excessive_utilities.block.machine

import dev.aaronhowser.mods.aaron.block.SimpleContainerBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import net.minecraftforge.network.NetworkHooks

/**
 * Base of the machines that use Grid Power (Crusher, Furnace, Enchanter, Resonator). The player who places it owns
 * it; its items drop when broken (SimpleContainerBlock); right-click opens its screen.
 */
abstract class GpDrainBlock(properties: Properties) : SimpleContainerBlock(properties), EntityBlock {

	abstract fun getBlockEntityType(): BlockEntityType<out GpDrainBlockEntity>

	override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, placer: LivingEntity?, stack: ItemStack) {
		val blockEntity = level.getBlockEntity(pos)
		if (blockEntity is GpDrainBlockEntity && placer != null) {
			blockEntity.ownerUuid = placer.uuid
		}
	}

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity? {
		return getBlockEntityType().create(pos, state)
	}

	@Suppress("UNCHECKED_CAST")
	override fun <T : BlockEntity> getTicker(
		level: Level,
		state: BlockState,
		blockEntityType: BlockEntityType<T>
	): BlockEntityTicker<T>? {
		if (blockEntityType != getBlockEntityType()) return null

		return BlockEntityTicker { tickLevel, pos, tickState, blockEntity ->
			GpDrainBlockEntity.tick(tickLevel, pos, tickState, blockEntity as GpDrainBlockEntity)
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
		val blockEntity = level.getBlockEntity(pos)
		if (blockEntity is MenuProvider) {
			if (player is ServerPlayer) NetworkHooks.openScreen(player, blockEntity, pos)
			return InteractionResult.sidedSuccess(level.isClientSide)
		}

		return InteractionResult.PASS
	}

}
