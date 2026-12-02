package dev.aaronhowser.mods.excessive_utilities.block_entity.mill

import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpSourceBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ClientGamePacketListener
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult

/** Generates GP while players right-click it and keep looking at it. */
class ManualMillBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : GpSourceBlockEntity(ModBlockEntityTypes.MANUAL_MILL.get(), pos, blockState) {

	private val playersCranking: MutableSet<Player> = mutableSetOf()
	private var isBeingCranked: Boolean = false

	var prevTurnDegrees: Float = 0f
	var turnDegrees: Float = 0f
		set(value) {
			field = value % 360f
		}

	override fun getGpGeneration(): Double {
		return ServerConfig.CONFIG.manualMillGenerationPerPlayer.get() * playersCranking.size
	}

	fun startCranking(player: Player) {
		playersCranking.add(player)
	}

	override fun serverTick(level: ServerLevel) {
		super.serverTick(level)

		playersCranking.removeIf { player -> player.isRemoved || !isLookingAtThis(player) }

		val wasBeingCranked = isBeingCranked
		isBeingCranked = playersCranking.isNotEmpty()

		if (wasBeingCranked != isBeingCranked) {
			setChanged()
			level.sendBlockUpdated(blockPos, blockState, blockState, Block.UPDATE_ALL_IMMEDIATE)
		}

		for (player in playersCranking) {
			player.swing(InteractionHand.MAIN_HAND, true)
		}
	}

	/** Stand-in for Aaron's getPovResult (not in the 1.20.1 version): the block the player is looking at. */
	private fun isLookingAtThis(player: Player): Boolean {
		val hit = player.pick(player.blockReach, 1f, false)
		return hit.type == HitResult.Type.BLOCK && (hit as BlockHitResult).blockPos == blockPos
	}

	override fun clientTick(level: Level) {
		prevTurnDegrees = turnDegrees
		if (isBeingCranked) {
			turnDegrees += 15f
		}
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.putBoolean(IS_BEING_CRANKED_KEY, isBeingCranked)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		isBeingCranked = tag.getBoolean(IS_BEING_CRANKED_KEY)
	}

	// Syncs the cranking state with the client, for the turning gear.
	override fun getUpdateTag(): CompoundTag = saveWithoutMetadata()
	override fun getUpdatePacket(): Packet<ClientGamePacketListener> = ClientboundBlockEntityDataPacket.create(this)

	companion object {
		const val IS_BEING_CRANKED_KEY = "IsBeingCranked"
	}

}
