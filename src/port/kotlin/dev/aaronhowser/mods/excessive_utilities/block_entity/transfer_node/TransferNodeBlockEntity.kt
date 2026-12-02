package dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node

import dev.aaronhowser.mods.aaron.container.ContainerContainer
import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.excessive_utilities.block.transfer.TransferNodeBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.handler.ender_frequency.EnderFrequency
import dev.aaronhowser.mods.excessive_utilities.handler.ender_frequency.EnderFrequencyNetwork
import dev.aaronhowser.mods.excessive_utilities.item.EnderFrequencyItem
import dev.aaronhowser.mods.excessive_utilities.item.SpeedUpgradeItem
import dev.aaronhowser.mods.excessive_utilities.registry.ModItemTags
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.loadItems
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.saveItems
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.particles.DustParticleOptions
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Container
import net.minecraft.world.MenuProvider
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState

/**
 * Base of the item, fluid and energy Transfer/Retrieval Nodes. Every second (faster with speed upgrades, which
 * cost GP) a transfer node pulls from the block it is on into its buffer and pushes the buffer into whatever the
 * ping finds next to the pipes; a retrieval node does the opposite.
 */
abstract class TransferNodeBlockEntity(
	type: BlockEntityType<*>,
	pos: BlockPos,
	blockState: BlockState
) : GpDrainBlockEntity(type, pos, blockState), ContainerContainer, MenuProvider {

	val nodeType: TransferNodeBlock.Type
		get() = (blockState.block as TransferNodeBlock).type

	protected val placedOnDirection: Direction = blockState.getValue(TransferNodeBlock.PLACED_ON)
	protected val placedOnPos: BlockPos = pos.relative(placedOnDirection)

	protected var ping: TransferNodePing = TransferNodePing.SearchMode.RANDOM.create(pos, placedOnDirection)
		private set

	var isRetrieval: Boolean = false
		set(value) {
			field = value
			setChanged()
		}

	protected var didWorkThisTick: Boolean = false

	val upgradeContainer: ImprovedSimpleContainer =
		object : ImprovedSimpleContainer(this, UPGRADE_CONTAINER_SIZE) {
			override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean = canPlaceUpgrade(stack)
			override fun canAddItem(stack: ItemStack): Boolean = super.canAddItem(stack) && canPlaceUpgrade(stack)
		}

	private var registeredReceiverFrequency: EnderFrequency? = null

	private fun upgradeStacks(): List<ItemStack> = (0 until upgradeContainer.containerSize).map { upgradeContainer.getItem(it) }

	private fun countUpgrade(item: Item): Int = upgradeContainer.countItem(item)

	private fun canPlaceUpgrade(stack: ItemStack): Boolean {
		val tag = if (isRetrieval) ModItemTags.RETRIEVAL_NODE_UPGRADES else ModItemTags.TRANSFER_NODE_UPGRADES
		if (!stack.`is`(tag)) return false

		if (stack.item is EnderFrequencyItem && upgradeStacks().any { it.item is EnderFrequencyItem }) return false

		if (isSearchUpgrade(stack)) {
			return countUpgrade(ModItems.DEPTH_FIRST_SEARCH_UPGRADE.get()) == 0
					&& countUpgrade(ModItems.BREADTH_FIRST_SEARCH_UPGRADE.get()) == 0
		}

		return true
	}

	override fun getContainers(): List<Container> = listOf(upgradeContainer)

	protected fun hasStackUpgrade(): Boolean = countUpgrade(ModItems.STACK_UPGRADE.get()) > 0
	protected fun hasCreativeUpgrade(): Boolean = countUpgrade(ModItems.CREATIVE_UPGRADE.get()) > 0
	protected fun hasWorldInteractionUpgrade(): Boolean = countUpgrade(ModItems.WORLD_INTERACTION_UPGRADE.get()) > 0
	private fun hasPseudoRoundRobinUpgrade(): Boolean = countUpgrade(ModItems.PSEUDO_ROUND_ROBIN_UPGRADE.get()) > 0
	private fun hasDepthFirstSearchUpgrade(): Boolean = countUpgrade(ModItems.DEPTH_FIRST_SEARCH_UPGRADE.get()) > 0
	private fun hasBreadthFirstSearchUpgrade(): Boolean = countUpgrade(ModItems.BREADTH_FIRST_SEARCH_UPGRADE.get()) > 0

	private fun getSpeedUpgradeCount(): Int = upgradeStacks().filter { it.`is`(ModItemTags.SPEED_UPGRADES) }.sumOf { it.count }

	override fun getGpUsage(): Double {
		if (!didWorkThisTick) return 0.0
		return upgradeStacks().filter { it.`is`(ModItemTags.SPEED_UPGRADES) }.sumOf { SpeedUpgradeItem.getGpCost(it.count) }
	}

	private var cooldown = 20

	override fun serverTick(level: ServerLevel) {
		refreshEnderFrequencyRegistration()
		super.serverTick(level)

		val overloaded = isOverloaded() && getGpUsage() > 0.0
		didWorkThisTick = false
		if (overloaded) return

		cooldown -= 1 + getSpeedUpgradeCount()

		// Several steps per tick with many speed upgrades, but never an unbounded number
		var steps = 0
		while (cooldown <= 0 && steps < MAX_STEPS_PER_TICK) {
			activeTick(level)
			cooldown += 20
			steps++
		}
		if (cooldown < 0) cooldown = 0
	}

	override fun onLoad() {
		super.onLoad()
		refreshEnderFrequencyRegistration()
	}

	override fun setRemoved() {
		unregisterEnderReceiver()
		super.setRemoved()
	}

	private fun refreshEnderFrequencyRegistration() {
		val serverLevel = level as? ServerLevel ?: return
		val current = if (isRetrieval) getEnderFrequency(EnderFrequencyItem.Role.RECEIVER) else null
		if (current == registeredReceiverFrequency) return

		unregisterEnderReceiver()
		if (current != null) {
			EnderFrequencyNetwork.get(serverLevel.server).registerReceiver(this, current)
			registeredReceiverFrequency = current
		}
	}

	private fun unregisterEnderReceiver() {
		val frequency = registeredReceiverFrequency ?: return
		(level as? ServerLevel)?.let { EnderFrequencyNetwork.get(it.server).unregisterReceiver(this, frequency) }
		registeredReceiverFrequency = null
	}

	private fun getTransmitterFrequency(): EnderFrequency? =
		if (isRetrieval) null else getEnderFrequency(EnderFrequencyItem.Role.TRANSMITTER)

	protected fun hasConfiguredTransmitter(): Boolean = getTransmitterFrequency() != null

	protected fun visitEnderReceivers(level: ServerLevel, visitor: (TransferNodeBlockEntity) -> Boolean): Boolean {
		val frequency = getTransmitterFrequency() ?: return false
		return EnderFrequencyNetwork.get(level.server).visitReceivers(level.server, frequency, nodeType, visitor)
	}

	protected fun hasConfiguredReceiver(): Boolean =
		isRetrieval && getEnderFrequency(EnderFrequencyItem.Role.RECEIVER) != null

	private fun getEnderFrequency(role: EnderFrequencyItem.Role): EnderFrequency? {
		for (stack in upgradeStacks()) {
			val item = stack.item as? EnderFrequencyItem ?: continue
			if (item.role != role) continue
			return EnderFrequency.get(stack)
		}
		return null
	}

	fun isReceiverFor(frequency: EnderFrequency, type: TransferNodeBlock.Type): Boolean =
		isRetrieval && nodeType == type && getEnderFrequency(EnderFrequencyItem.Role.RECEIVER) == frequency

	protected open fun activeTick(level: ServerLevel) {
		if (isRetrieval) pullerTick(level) else pusherTick(level)
		spawnParticles(level)
	}

	// 1.21 sends a packet; the server can send the particles itself.
	private fun spawnParticles(level: ServerLevel) {
		val pos = ping.currentPingPos
		level.sendParticles(DustParticleOptions.REDSTONE, pos.x + 0.5, pos.y + 0.5, pos.z + 0.5, 3, 0.25, 0.25, 0.25, 0.0)
	}

	private fun pullerTick(level: ServerLevel) {
		pushIntoParent(level)

		if (getBufferAmount() > 0) {
			if (!hasPseudoRoundRobinUpgrade()) ping.reset()
			return
		}

		pullFromPingPos(level)

		if (getBufferAmount() <= 0 || hasPseudoRoundRobinUpgrade()) {
			updatePingSearchMode()
			ping.march(level)
		}
	}

	private fun pusherTick(level: ServerLevel) {
		pullFromParent(level)

		if (getBufferAmount() <= 0) {
			if (!hasPseudoRoundRobinUpgrade()) ping.reset()
			return
		}

		val amountBefore = getBufferAmount()
		pushIntoPingPos(level)
		val transferred = getBufferAmount() < amountBefore

		if (getBufferAmount() <= 0
			&& !hasPseudoRoundRobinUpgrade()
			&& ServerConfig.CONFIG.transferNodesResetPingAfterTransfer.get()
		) {
			ping.reset()
		}

		if (!transferred || hasPseudoRoundRobinUpgrade()) {
			updatePingSearchMode()
			ping.march(level)
		}
	}

	private fun updatePingSearchMode() {
		val searchMode = when {
			hasBreadthFirstSearchUpgrade() -> TransferNodePing.SearchMode.BREADTH_FIRST
			hasDepthFirstSearchUpgrade() || hasPseudoRoundRobinUpgrade() -> TransferNodePing.SearchMode.DEPTH_FIRST
			else -> TransferNodePing.SearchMode.RANDOM
		}

		if (ping.searchMode == searchMode) return
		ping = searchMode.create(blockPos, placedOnDirection)
	}

	protected abstract fun getBufferAmount(): Int
	protected abstract fun pullFromParent(level: ServerLevel)
	protected abstract fun pushIntoParent(level: ServerLevel)
	protected abstract fun pullFromPingPos(level: ServerLevel)
	protected abstract fun pushIntoPingPos(level: ServerLevel)

	/** The handlers next to the ping, on the sides its pipe lets it reach. */
	protected fun <T : Any> getCapabilitiesAroundPing(
		level: ServerLevel,
		getCapability: (BlockPos, Direction) -> T?
	): List<T> {
		val capabilities = mutableListOf<T>()
		for (direction in ping.getNextDirections(level)) {
			val neighborPos = ping.currentPingPos.relative(direction)
			if (neighborPos == blockPos) continue
			getCapability(neighborPos, direction.opposite)?.let { capabilities.add(it) }
		}
		return capabilities
	}

	protected open fun getContainerDataCount(): Int = PING_CONTAINER_DATA_SIZE

	protected open fun getContainerData(index: Int): Int = when (index) {
		X_DATA_INDEX -> ping.currentPingPos.x
		Y_DATA_INDEX -> ping.currentPingPos.y
		Z_DATA_INDEX -> ping.currentPingPos.z
		else -> 0
	}

	protected val containerData: ContainerData =
		object : ContainerData {
			override fun getCount(): Int = getContainerDataCount()
			override fun get(index: Int): Int = getContainerData(index)
			override fun set(index: Int, value: Int) {}
		}

	override fun getDisplayName(): Component = blockState.block.name

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.putBoolean(IS_RETRIEVAL_NBT, isRetrieval)

		val upgradeTag = CompoundTag()
		upgradeTag.saveItems(upgradeContainer)
		tag.put(UPGRADES_NBT, upgradeTag)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		isRetrieval = tag.getBoolean(IS_RETRIEVAL_NBT)
		if (tag.contains(UPGRADES_NBT)) tag.getCompound(UPGRADES_NBT).loadItems(upgradeContainer)
	}

	companion object {
		const val UPGRADE_CONTAINER_SIZE = 6
		const val PING_CONTAINER_DATA_SIZE = 3

		const val X_DATA_INDEX = 0
		const val Y_DATA_INDEX = 1
		const val Z_DATA_INDEX = 2

		const val UPGRADES_NBT = "Upgrades"
		const val IS_RETRIEVAL_NBT = "IsRetrieval"

		private const val MAX_STEPS_PER_TICK = 20

		fun isSearchUpgrade(stack: ItemStack): Boolean =
			stack.`is`(ModItems.DEPTH_FIRST_SEARCH_UPGRADE.get()) || stack.`is`(ModItems.BREADTH_FIRST_SEARCH_UPGRADE.get())
	}

}
