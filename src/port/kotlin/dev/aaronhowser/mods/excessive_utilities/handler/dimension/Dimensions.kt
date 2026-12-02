package dev.aaronhowser.mods.excessive_utilities.handler.dimension

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.feature.DepthsDimConstants
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.registry.ModDamageTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.Tag
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.util.Mth
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.damagesource.DamageType
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.CaveVines
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.levelgen.structure.BoundingBox
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.phys.BlockHitResult
import net.minecraftforge.event.TickEvent
import java.util.UUID
import kotlin.math.sqrt

private fun teleport(entity: Entity, level: ServerLevel, x: Double, y: Double, z: Double) {
	entity.teleportTo(level, x, y, z, emptySet(), entity.yRot, entity.xRot)
}

private fun returnInfo(level: ServerLevel, pos: BlockPos): CompoundTag {
	val tag = CompoundTag()
	tag.putString("from_dimension", level.dimension().location().toString())
	tag.putLong("from_pos", pos.asLong())
	return tag
}

/** Back to where the entity came from (or world spawn). Returns the position used. */
private fun returnFrom(entity: Entity, key: String) {
	val level = entity.level() as? ServerLevel ?: return
	val data = entity.persistentData
	if (!data.contains(key)) {
		val overworld = level.server.overworld()
		val spawn = overworld.sharedSpawnPos
		teleport(entity, overworld, spawn.x + 0.5, spawn.y.toDouble(), spawn.z + 0.5)
		return
	}

	val info = data.getCompound(key)
	val dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation(info.getString("from_dimension")))
	val target = level.server.getLevel(dimension) ?: return
	val pos = BlockPos.of(info.getLong("from_pos"))
	data.remove(key)
	teleport(entity, target, pos.x + 0.5, pos.y + 1.0, pos.z + 0.5)
}

// region The Depths

/**
 * The Depths: a dark cave dimension. Each portal in another dimension gets a small room (with a return portal) at the same
 * x/z; nearby portals share a room. Darkness hurts there (the Grue).
 */
class DepthsHandler : SavedData() {

	private data class Room(val originPortalPos: BlockPos, val structureMin: BlockPos) {
		val portalPos: BlockPos = structureMin.offset(PORTAL_OFFSET)
		val bounds: BoundingBox = bounds(structureMin)
	}

	private val rooms = mutableListOf<Room>()

	fun teleportIntoDimension(entity: Entity, originLevel: ServerLevel, originPortalPos: BlockPos) {
		val depths = depthsLevel(originLevel) ?: return
		entity.persistentData.put(RETURN_INFO, returnInfo(originLevel, originPortalPos))

		val room = getOrCreateRoom(originPortalPos)
		placeStructureIfNeeded(depths, room)
		teleport(entity, depths, room.portalPos.x + 0.5, room.portalPos.y + 1.0, room.portalPos.z + 0.5)
	}

	fun returnFromDimension(entity: Entity) = returnFrom(entity, RETURN_INFO)

	private fun getOrCreateRoom(originPortalPos: BlockPos): Room {
		rooms.firstOrNull { it.originPortalPos == originPortalPos }?.let { return it }

		val wantedMin = BlockPos(originPortalPos.x, TARGET_Y, originPortalPos.z).subtract(PORTAL_OFFSET)
		val wantedBounds = bounds(wantedMin)
		rooms.firstOrNull { it.bounds.intersects(wantedBounds) }?.let { return it }

		val room = Room(originPortalPos, wantedMin)
		rooms += room
		setDirty()
		return room
	}

	private fun placeStructureIfNeeded(level: ServerLevel, room: Room) {
		if (level.getBlockState(room.portalPos).`is`(ModBlocks.DEPTHS_PORTAL.get())) return

		val template = level.structureManager.get(STRUCTURE).orElse(null)
		if (template == null) {
			ExcessiveUtilities.LOGGER.error("Missing structure $STRUCTURE")
			level.setBlockAndUpdate(room.portalPos, ModBlocks.DEPTHS_PORTAL.get().defaultBlockState())
			return
		}
		template.placeInWorld(level, room.structureMin, BlockPos.ZERO, StructurePlaceSettings(), level.random, Block.UPDATE_ALL_IMMEDIATE)

		// Glow berries hanging around the room
		repeat(8) {
			val pos = room.portalPos.offset(Mth.nextInt(level.random, -16, 15), -10, Mth.nextInt(level.random, -16, 15)).mutable()
			while (level.isInWorldBounds(pos) && !level.isEmptyBlock(pos)) pos.move(Direction.DOWN)
			val length = Mth.nextInt(level.random, 3, 8)
			for (dy in 0..length) {
				var state = Blocks.CAVE_VINES_PLANT.defaultBlockState()
				if (dy == 0 || level.random.nextInt(5) == 0) state = state.setValue(CaveVines.BERRIES, true)
				level.setBlockAndUpdate(pos, state)
				pos.move(Direction.DOWN)
			}
		}
	}

	override fun save(tag: CompoundTag): CompoundTag {
		val list = ListTag()
		for (room in rooms) {
			val roomTag = CompoundTag()
			roomTag.putLong("OriginPortalPos", room.originPortalPos.asLong())
			roomTag.putLong("StructureMin", room.structureMin.asLong())
			list.add(roomTag)
		}
		tag.put("Rooms", list)
		return tag
	}

	companion object {
		const val RETURN_INFO = "eu_depths_return_info"
		private const val TARGET_Y = DepthsDimConstants.CEILING_BOTTOM + 20
		private val STRUCTURE = ExcessiveUtilities.modResource("depths_room")
		private val PORTAL_OFFSET = BlockPos(3, 0, 3)
		private val STRUCTURE_SIZE = BlockPos(7, 6, 7)
		val DARKNESS: ResourceKey<DamageType> = ResourceKey.create(Registries.DAMAGE_TYPE, ExcessiveUtilities.modResource("darkness"))

		private fun bounds(min: BlockPos): BoundingBox = BoundingBox.fromCorners(min, min.offset(STRUCTURE_SIZE).offset(-1, -1, -1))

		private fun load(tag: CompoundTag): DepthsHandler {
			val handler = DepthsHandler()
			val list = tag.getList("Rooms", Tag.TAG_COMPOUND.toInt())
			for (i in list.indices) {
				val roomTag = list.getCompound(i)
				handler.rooms += Room(BlockPos.of(roomTag.getLong("OriginPortalPos")), BlockPos.of(roomTag.getLong("StructureMin")))
			}
			return handler
		}

		private fun depthsLevel(level: ServerLevel): ServerLevel? = level.server.getLevel(DepthsDimConstants.LEVEL_KEY)

		fun get(level: ServerLevel): DepthsHandler? =
			depthsLevel(level)?.dataStorage?.computeIfAbsent(::load, ::DepthsHandler, "eu_depths")

		/** Darkness hurts in the Depths. */
		fun onPlayerTick(event: TickEvent.PlayerTickEvent) {
			if (event.phase != TickEvent.Phase.END) return
			val player = event.player as? ServerPlayer ?: return
			val level = player.serverLevel()
			if (level.dimension() != DepthsDimConstants.LEVEL_KEY || player.isCreative || player.isSpectator) return
			if (level.gameTime % ServerConfig.CONFIG.deepDarkDamageInterval.get() != 0L) return
			if (level.getMaxLocalRawBrightness(player.blockPosition()) >= ServerConfig.CONFIG.deepDarkSafeLightLevel.get()) return
			player.hurt(ModDamageTypes.source(level, DARKNESS), ServerConfig.CONFIG.deepDarkDamageAmount.get().toFloat())
		}
	}

}

class DepthsPortalBlock : Block(BlockBehaviour.Properties.copy(Blocks.STONE)) {

	@Deprecated("Deprecated in Java")
	override fun use(state: BlockState, level: Level, pos: BlockPos, player: Player, hand: InteractionHand, hitResult: BlockHitResult): InteractionResult {
		if (level !is ServerLevel) return InteractionResult.SUCCESS
		val handler = DepthsHandler.get(level) ?: return InteractionResult.FAIL
		if (level.dimension() == DepthsDimConstants.LEVEL_KEY) handler.returnFromDimension(player)
		else handler.teleportIntoDimension(player, level, pos)
		return InteractionResult.SUCCESS
	}

}

// endregion

// region The Last Millennium

/** The Last Millennium: an empty, frozen-time world. Each portal owner has an island (structure) in their own chunk. */
class LastMillenniumHandler : SavedData() {

	private val playerChunks: MutableMap<UUID, ChunkPos> = mutableMapOf()

	fun teleportIntoDimension(entity: Entity, owner: UUID) {
		val level = entity.level() as? ServerLevel ?: return
		val target = level.server.getLevel(LEVEL_KEY) ?: return
		val chunk = getChunk(owner)

		entity.persistentData.put(RETURN_INFO, returnInfo(level, entity.blockPosition().below()))
		placeStructureIfNeeded(target, chunk)
		val pos = chunk.getMiddleBlockPosition(64)
		teleport(entity, target, pos.x + 0.5, pos.y.toDouble(), pos.z + 0.5)
	}

	fun returnFromDimension(entity: Entity) = returnFrom(entity, RETURN_INFO)

	private fun placeStructureIfNeeded(level: ServerLevel, chunk: ChunkPos) {
		val minPos = chunk.worldPosition.atY(63)
		val portalPos = minPos.offset(8, 0, 8)
		if (level.getBlockState(portalPos).`is`(ModBlocks.LAST_MILLENNIUM_PORTAL.get())) return

		val template = level.structureManager.get(STRUCTURE).orElse(null)
		if (template == null) {
			ExcessiveUtilities.LOGGER.error("Missing structure $STRUCTURE")
			level.setBlockAndUpdate(portalPos, ModBlocks.LAST_MILLENNIUM_PORTAL.get().defaultBlockState())
			return
		}
		template.placeInWorld(level, minPos, BlockPos.ZERO, StructurePlaceSettings(), level.random, Block.UPDATE_ALL_IMMEDIATE)
	}

	fun getChunk(uuid: UUID): ChunkPos = playerChunks[uuid] ?: nextFreeChunk().also {
		playerChunks[uuid] = it
		setDirty()
	}

	fun getAssignedChunk(uuid: UUID): ChunkPos? = playerChunks[uuid]

	/** Gives the player back the chunk a portal remembers, unless someone else has it now. */
	fun restoreChunk(uuid: UUID, chunk: ChunkPos): Boolean {
		playerChunks[uuid]?.let { return it == chunk }
		val holder = playerChunks.entries.firstOrNull { it.value == chunk }?.key
		if (holder != null && holder != uuid) return false
		playerChunks[uuid] = chunk
		setDirty()
		return true
	}

	private fun nextFreeChunk(): ChunkPos {
		val spacing = ServerConfig.CONFIG.tlmChunkDistance.get()
		val occupied = playerChunks.values.toSet()
		var index = 0
		while (true) {
			val (x, z) = gridSpiralPos(index)
			val chunk = ChunkPos(x * spacing, z * spacing)
			if (chunk !in occupied) return chunk
			index++
		}
	}

	override fun save(tag: CompoundTag): CompoundTag {
		val list = ListTag()
		for ((uuid, chunk) in playerChunks) {
			val entry = CompoundTag()
			entry.putUUID("Player", uuid)
			entry.putLong("Chunk", chunk.toLong())
			list.add(entry)
		}
		tag.put("Chunks", list)
		return tag
	}

	companion object {
		const val RETURN_INFO = "eu_tlm_return_info"
		private val STRUCTURE = ExcessiveUtilities.modResource("the_last_millennium")
		val LEVEL_KEY: ResourceKey<Level> = ResourceKey.create(Registries.DIMENSION, ExcessiveUtilities.modResource("the_last_millennium"))

		private fun load(tag: CompoundTag): LastMillenniumHandler {
			val handler = LastMillenniumHandler()
			val list = tag.getList("Chunks", Tag.TAG_COMPOUND.toInt())
			for (i in list.indices) {
				val entry = list.getCompound(i)
				handler.playerChunks[entry.getUUID("Player")] = ChunkPos(entry.getLong("Chunk"))
			}
			return handler
		}

		fun get(level: ServerLevel): LastMillenniumHandler =
			level.server.overworld().dataStorage.computeIfAbsent(::load, ::LastMillenniumHandler, "eu_last_millennium")

		/** Square spiral around 0,0: index 0 is the center, then ring by ring. */
		fun gridSpiralPos(index: Int): Pair<Int, Int> {
			if (index == 0) return 0 to 0
			val ring = Mth.ceil((sqrt(index + 1.0) - 1) / 2.0)
			val ringStart = (2 * ring - 1) * (2 * ring - 1)
			val sideLength = 2 * ring
			val posInRing = index - ringStart
			val side = posInRing / sideLength
			val offset = posInRing % sideLength
			return when (side) {
				0 -> ring - posInRing to -ring
				1 -> -ring to -ring + offset
				2 -> -ring + offset to ring
				else -> ring to ring - offset
			}
		}
	}

}

class LastMillenniumPortalBlock : Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK)), EntityBlock {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = LastMillenniumPortalBlockEntity(pos, state)

	override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, placer: LivingEntity?, stack: ItemStack) {
		if (placer != null && !level.isClientSide) (level.getBlockEntity(pos) as? LastMillenniumPortalBlockEntity)?.setOwner(placer.uuid)
	}

	@Deprecated("Deprecated in Java")
	override fun use(state: BlockState, level: Level, pos: BlockPos, player: Player, hand: InteractionHand, hitResult: BlockHitResult): InteractionResult {
		if (level !is ServerLevel) return InteractionResult.SUCCESS
		val handler = LastMillenniumHandler.get(level)

		if (level.dimension() == LastMillenniumHandler.LEVEL_KEY) {
			handler.returnFromDimension(player)
			return InteractionResult.SUCCESS
		}

		val portal = level.getBlockEntity(pos) as? LastMillenniumPortalBlockEntity ?: return InteractionResult.PASS
		var chunk = handler.getAssignedChunk(portal.owner)
		val cached = portal.destinationChunk
		if (chunk == null && cached != null) {
			if (!handler.restoreChunk(portal.owner, cached)) {
				player.displayClientMessage(Component.translatable("message.excessive_utilities.tlm.destination_conflict"), true)
				return InteractionResult.FAIL
			}
			chunk = cached
		}
		portal.setDestinationChunk(chunk ?: handler.getChunk(portal.owner))
		handler.teleportIntoDimension(player, portal.owner)
		return InteractionResult.SUCCESS
	}

	/** Can't be broken inside the Last Millennium (you would be stuck). */
	@Deprecated("Deprecated in Java")
	override fun getDestroyProgress(state: BlockState, player: Player, level: BlockGetter, pos: BlockPos): Float {
		if (level is Level && level.dimension() == LastMillenniumHandler.LEVEL_KEY) return 0f
		return super.getDestroyProgress(state, player, level, pos)
	}

}

class LastMillenniumPortalBlockEntity(pos: BlockPos, state: BlockState) :
	BlockEntity(ModBlockEntityTypes.LAST_MILLENNIUM_PORTAL.get(), pos, state) {

	var owner: UUID = UUID.randomUUID()
		private set
	var destinationChunk: ChunkPos? = null
		private set

	fun setOwner(owner: UUID) {
		this.owner = owner
		destinationChunk = null
		setChanged()
	}

	fun setDestinationChunk(chunk: ChunkPos) {
		if (destinationChunk == chunk) return
		destinationChunk = chunk
		setChanged()
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.putUUID("Owner", owner)
		destinationChunk?.let { tag.putLong("DestinationChunk", it.toLong()) }
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner")
		destinationChunk = if (tag.contains("DestinationChunk", Tag.TAG_LONG.toInt())) ChunkPos(tag.getLong("DestinationChunk")) else null
	}

}

// endregion
