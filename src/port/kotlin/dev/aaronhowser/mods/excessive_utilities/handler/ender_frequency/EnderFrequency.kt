package dev.aaronhowser.mods.excessive_utilities.handler.ender_frequency

import dev.aaronhowser.mods.excessive_utilities.block.transfer.TransferNodeBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.TransferNodeBlockEntity
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.resources.ResourceKey
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import java.util.UUID
import java.util.WeakHashMap

/** The frequency set on an Ender Transmitter or Receiver (1.21: a data component; here the item's NBT). */
data class EnderFrequency(
	val name: String,
	val owner: UUID?
) {

	val isPrivate: Boolean get() = owner != null

	fun save(): CompoundTag {
		val tag = CompoundTag()
		tag.putString(NAME_NBT, name)
		owner?.let { tag.putUUID(OWNER_NBT, it) }
		return tag
	}

	companion object {
		const val MAX_NAME_LENGTH = 32
		private const val STACK_NBT = "EnderFrequency"
		private const val NAME_NBT = "Name"
		private const val OWNER_NBT = "Owner"

		fun create(name: String, isPrivate: Boolean, playerUuid: UUID): EnderFrequency? {
			val normalizedName = name.trim()
			if (normalizedName.isEmpty() || normalizedName.length > MAX_NAME_LENGTH) return null
			return EnderFrequency(normalizedName, if (isPrivate) playerUuid else null)
		}

		fun get(stack: ItemStack): EnderFrequency? {
			val tag = stack.tag ?: return null
			if (!tag.contains(STACK_NBT)) return null
			val frequencyTag = tag.getCompound(STACK_NBT)
			val name = frequencyTag.getString(NAME_NBT)
			if (name.isEmpty()) return null
			val owner = if (frequencyTag.hasUUID(OWNER_NBT)) frequencyTag.getUUID(OWNER_NBT) else null
			return EnderFrequency(name, owner)
		}

		fun set(stack: ItemStack, frequency: EnderFrequency) {
			stack.orCreateTag.put(STACK_NBT, frequency.save())
		}
	}

}

/**
 * Which Retrieval Nodes listen on each frequency. Rebuilt from the nodes as they load, so nothing is saved
 * (the original's SavedData saved nothing either).
 */
class EnderFrequencyNetwork {

	private val receivers: MutableMap<NetworkKey, LinkedHashSet<Endpoint>> = mutableMapOf()
	private val roundRobinCursors: MutableMap<NetworkKey, Int> = mutableMapOf()

	fun registerReceiver(node: TransferNodeBlockEntity, frequency: EnderFrequency) {
		val level = node.level as? ServerLevel ?: return
		receivers.getOrPut(NetworkKey(frequency, node.nodeType)) { linkedSetOf() }
			.add(Endpoint(level.dimension(), node.blockPos))
	}

	fun unregisterReceiver(node: TransferNodeBlockEntity, frequency: EnderFrequency) {
		val level = node.level as? ServerLevel ?: return
		val key = NetworkKey(frequency, node.nodeType)
		val endpoints = receivers[key] ?: return
		endpoints.remove(Endpoint(level.dimension(), node.blockPos))
		if (endpoints.isEmpty()) {
			receivers.remove(key)
			roundRobinCursors.remove(key)
		}
	}

	/** Visits the receivers in turn (round robin); the visitor says whether it moved anything. */
	fun visitReceivers(
		server: MinecraftServer,
		frequency: EnderFrequency,
		nodeType: TransferNodeBlock.Type,
		visitor: (TransferNodeBlockEntity) -> Boolean
	): Boolean {
		val key = NetworkKey(frequency, nodeType)
		val endpoints = receivers[key] ?: return false
		if (endpoints.isEmpty()) return false

		val snapshot = endpoints.toList()
		val start = (roundRobinCursors[key] ?: 0).mod(snapshot.size)
		var didTransfer = false

		for (offset in snapshot.indices) {
			val index = (start + offset) % snapshot.size
			val endpoint = snapshot[index]
			val level = server.getLevel(endpoint.dimension)

			val node = if (level != null && level.isLoaded(endpoint.pos)) {
				level.getBlockEntity(endpoint.pos) as? TransferNodeBlockEntity
			} else {
				null
			}

			if (node == null || !node.isReceiverFor(frequency, nodeType)) {
				endpoints.remove(endpoint)
				continue
			}

			if (visitor(node)) {
				roundRobinCursors[key] = (index + 1) % snapshot.size
				didTransfer = true
			}
		}

		return didTransfer
	}

	data class NetworkKey(val frequency: EnderFrequency, val nodeType: TransferNodeBlock.Type)
	data class Endpoint(val dimension: ResourceKey<Level>, val pos: BlockPos)

	companion object {
		private val NETWORKS = WeakHashMap<MinecraftServer, EnderFrequencyNetwork>()

		fun get(server: MinecraftServer): EnderFrequencyNetwork = NETWORKS.getOrPut(server) { EnderFrequencyNetwork() }
	}

}
