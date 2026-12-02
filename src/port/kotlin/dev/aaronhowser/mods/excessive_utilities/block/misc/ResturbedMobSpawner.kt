package dev.aaronhowser.mods.excessive_utilities.block.misc

import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ClientGamePacketListener
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.SpawnEggItem
import net.minecraft.world.level.BaseSpawner
import net.minecraft.world.level.Level
import net.minecraft.world.level.SpawnData
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult

/** A mob spawner that can be broken and moved, turned off by redstone. Right-click with a spawn egg to set the mob. */
class ResturbedMobSpawnerBlock : Block(BlockBehaviour.Properties.copy(Blocks.SPAWNER)), EntityBlock {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = ResturbedMobSpawnerBlockEntity(pos, state)

	@Suppress("UNCHECKED_CAST")
	override fun <T : BlockEntity> getTicker(level: Level, state: BlockState, type: BlockEntityType<T>): BlockEntityTicker<T>? {
		if (type != ModBlockEntityTypes.RESTURBED_MOB_SPAWNER.get()) return null
		return BlockEntityTicker { tickLevel, pos, _, blockEntity -> (blockEntity as ResturbedMobSpawnerBlockEntity).tick(tickLevel, pos) }
	}

	@Deprecated("Deprecated in Java")
	override fun use(state: BlockState, level: Level, pos: BlockPos, player: Player, hand: InteractionHand, hitResult: BlockHitResult): InteractionResult {
		val stack = player.getItemInHand(hand)
		val egg = stack.item as? SpawnEggItem ?: return InteractionResult.PASS
		val spawner = level.getBlockEntity(pos) as? ResturbedMobSpawnerBlockEntity ?: return InteractionResult.PASS

		if (!level.isClientSide) {
			spawner.spawner.setEntityId(egg.getType(stack.tag), level, level.random, pos)
			spawner.setChanged()
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL)
			if (!player.abilities.instabuild) stack.shrink(1)
		}
		return InteractionResult.sidedSuccess(level.isClientSide)
	}

}

class ResturbedMobSpawnerBlockEntity(pos: BlockPos, state: BlockState) :
	BlockEntity(ModBlockEntityTypes.RESTURBED_MOB_SPAWNER.get(), pos, state) {

	val spawner: BaseSpawner =
		object : BaseSpawner() {
			override fun broadcastEvent(level: Level, pos: BlockPos, eventId: Int) {
				level.blockEvent(pos, blockState.block, eventId, 0)
			}

			override fun setNextSpawnData(level: Level?, pos: BlockPos, nextSpawnData: SpawnData) {
				super.setNextSpawnData(level, pos, nextSpawnData)
				if (level != null) {
					val state = level.getBlockState(pos)
					level.sendBlockUpdated(pos, state, state, Block.UPDATE_INVISIBLE)
				}
			}

			override fun getSpawnerBlockEntity(): BlockEntity = this@ResturbedMobSpawnerBlockEntity
		}

	fun tick(level: Level, pos: BlockPos) {
		if (level.hasNeighborSignal(pos)) {
			// Stops spinning too
			return
		}
		if (level is ServerLevel) spawner.serverTick(level, pos) else spawner.clientTick(level, pos)
	}

	override fun triggerEvent(id: Int, type: Int): Boolean {
		val level = level
		return (level != null && spawner.onEventTriggered(level, id)) || super.triggerEvent(id, type)
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		spawner.save(tag)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		spawner.load(level, blockPos, tag)
	}

	override fun getUpdateTag(): CompoundTag {
		val tag = saveWithoutMetadata()
		tag.remove("SpawnPotentials")
		return tag
	}

	override fun getUpdatePacket(): Packet<ClientGamePacketListener> = ClientboundBlockEntityDataPacket.create(this)

	override fun onlyOpCanSetNbt(): Boolean = true

}
