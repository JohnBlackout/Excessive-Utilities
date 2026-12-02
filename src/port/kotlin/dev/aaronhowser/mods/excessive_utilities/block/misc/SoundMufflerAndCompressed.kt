package dev.aaronhowser.mods.excessive_utilities.block.misc

import dev.aaronhowser.mods.excessive_utilities.config.ClientConfig
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import it.unimi.dsi.fastutil.longs.LongOpenHashSet
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.tags.GameEventTags
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraftforge.client.event.sound.PlaySoundEvent
import net.minecraftforge.event.VanillaGameEvent
import java.util.Locale
import java.util.WeakHashMap
import kotlin.math.pow

/** Silences sounds (client) and sculk/warden vibrations (server) around it. */
class SoundMufflerBlock : Block(BlockBehaviour.Properties.copy(Blocks.WHITE_WOOL)), EntityBlock {
	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = SoundMufflerBlockEntity(pos, state)
}

class SoundMufflerBlockEntity(pos: BlockPos, state: BlockState) : BlockEntity(ModBlockEntityTypes.SOUND_MUFFLER.get(), pos, state) {

	override fun onLoad() {
		super.onLoad()
		level?.let { positions(it).add(blockPos.asLong()) }
	}

	override fun setRemoved() {
		super.setRemoved()
		level?.let { positions(it).remove(blockPos.asLong()) }
	}

	override fun onChunkUnloaded() {
		super.onChunkUnloaded()
		level?.let { positions(it).remove(blockPos.asLong()) }
	}

	override fun clearRemoved() {
		super.clearRemoved()
		level?.let { positions(it).add(blockPos.asLong()) }
	}

	companion object {
		private val POSITIONS: MutableMap<LevelAccessor, LongOpenHashSet> = WeakHashMap()

		private fun positions(level: LevelAccessor): LongOpenHashSet = POSITIONS.getOrPut(level) { LongOpenHashSet() }

		private fun isMufflerInRange(level: LevelAccessor, location: Vec3, radius: Double): Boolean {
			val set = POSITIONS[level] ?: return false
			val radiusSqr = radius * radius
			val iterator = set.iterator()
			while (iterator.hasNext()) {
				val pos = BlockPos.of(iterator.nextLong())
				if (pos.center.distanceToSqr(location) <= radiusSqr) return true
			}
			return false
		}

		fun onPlaySound(event: PlaySoundEvent) {
			val sound = event.sound ?: return
			val level = Minecraft.getInstance().level ?: return
			if (isMufflerInRange(level, Vec3(sound.x, sound.y, sound.z), ClientConfig.CONFIG.soundMufflerRadius.get())) event.sound = null
		}

		fun onVanillaGameEvent(event: VanillaGameEvent) {
			val gameEvent = event.vanillaEvent
			if (!gameEvent.`is`(GameEventTags.VIBRATIONS) && !gameEvent.`is`(GameEventTags.SHRIEKER_CAN_LISTEN) && !gameEvent.`is`(GameEventTags.WARDEN_CAN_LISTEN)) return
			if (isMufflerInRange(event.level, event.eventPosition, ServerConfig.CONFIG.soundMufflerRadius.get())) event.isCanceled = true
		}
	}

}

/** 9^level of the base block in one. */
class CompressedBlock(compressionLevel: Int, properties: BlockBehaviour.Properties) : Block(properties) {

	private val formatted = "%,d".format(Locale.US, 9.0.pow(compressionLevel).toLong())

	override fun appendHoverText(stack: ItemStack, level: BlockGetter?, tooltip: MutableList<Component>, flag: TooltipFlag) {
		tooltip += Component.literal(formatted).withStyle(ChatFormatting.GRAY)
	}

}

/** Decorative half blocks that complete the Rainbow Generator's look. */
class RainbowGeneratorSlabBlock(val isTop: Boolean) : Block(BlockBehaviour.Properties.copy(Blocks.STONE_SLAB)) {

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape =
		if (isTop) TOP_SHAPE else BOTTOM_SHAPE

	companion object {
		val TOP_SHAPE: VoxelShape = box(0.0, 8.0, 0.0, 16.0, 16.0, 16.0)
		val BOTTOM_SHAPE: VoxelShape = box(0.0, 0.0, 0.0, 16.0, 8.0, 16.0)
	}

}
