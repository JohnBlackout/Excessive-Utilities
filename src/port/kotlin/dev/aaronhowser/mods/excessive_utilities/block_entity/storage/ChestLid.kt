package dev.aaronhowser.mods.excessive_utilities.block_entity.storage

import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.ChestLidController

/** A block entity whose lid opens while someone has it open (drawn by ChestLidRenderer). */
interface LidBlockEntity {
	val lid: ChestLid
}

/**
 * Counts the players with the chest open (server), sends the count to the clients with a block event like vanilla
 * chests, and animates the lid (client). Plays the chest sounds when the first opens and the last closes.
 */
class ChestLid(private val blockEntity: BlockEntity) {

	private val controller = ChestLidController()
	private var openers = 0

	fun onOpen(player: Player) {
		if (player.isSpectator) return
		openers++
		if (openers == 1) playSound(SoundEvents.CHEST_OPEN)
		sendOpeners()
	}

	fun onClose(player: Player) {
		if (player.isSpectator || openers <= 0) return
		openers--
		if (openers == 0) playSound(SoundEvents.CHEST_CLOSE)
		sendOpeners()
	}

	private fun sendOpeners() {
		val level = blockEntity.level ?: return
		level.blockEvent(blockEntity.blockPos, blockEntity.blockState.block, EVENT_ID, openers)
	}

	/** Call from BlockEntity#triggerEvent. */
	fun triggerEvent(id: Int, param: Int): Boolean {
		if (id != EVENT_ID) return false
		controller.shouldBeOpen(param > 0)
		return true
	}

	/** Call every client tick. */
	fun clientTick() = controller.tickLid()

	fun getOpenness(partialTick: Float): Float = controller.getOpenness(partialTick)

	private fun playSound(sound: SoundEvent) {
		val level = blockEntity.level ?: return
		level.playSound(null, blockEntity.blockPos, sound, SoundSource.BLOCKS, 0.5f, level.random.nextFloat() * 0.1f + 0.9f)
	}

	companion object {
		const val EVENT_ID = 1
	}

}
