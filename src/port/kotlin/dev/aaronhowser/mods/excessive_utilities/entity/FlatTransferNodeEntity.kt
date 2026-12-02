package dev.aaronhowser.mods.excessive_utilities.entity

import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.item.filter.FilterData
import dev.aaronhowser.mods.excessive_utilities.menu.FlatTransferNodeMenu
import dev.aaronhowser.mods.excessive_utilities.registry.ModEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModItemTags
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import dev.aaronhowser.mods.excessive_utilities.util.Caps
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ClientGamePacketListener
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.Containers
import net.minecraft.world.InteractionResult
import net.minecraft.world.MenuProvider
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import net.minecraftforge.event.entity.player.PlayerInteractEvent
import net.minecraftforge.fluids.capability.IFluidHandler
import net.minecraftforge.items.IItemHandler
import net.minecraftforge.items.ItemHandlerHelper
import net.minecraftforge.network.NetworkHooks

/**
 * A pipe-less node stuck on a face of an inventory (or tank): moves its contents into the block in front of it
 * every tick. Right-click it with a wrench (or another flat node) to set a filter; left-click to remove it.
 * Unlike the original, the filter in its slot is used.
 */
class FlatTransferNodeEntity(
	entityType: EntityType<*>,
	level: Level
) : Entity(entityType, level), MenuProvider {

	init {
		noPhysics = true
	}

	var isItemNode: Boolean
		get() = entityData.get(IS_ITEM_NODE_DATA)
		private set(value) = entityData.set(IS_ITEM_NODE_DATA, value)

	var aiming: Direction
		get() = entityData.get(AIMING_DATA)
		private set(value) {
			entityData.set(AIMING_DATA, value)
			yRot = if (value.axis.isHorizontal) value.toYRot() else 0f
		}

	val container: SimpleContainer =
		object : SimpleContainer(1) {
			override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean =
				stack.`is`(if (isItemNode) ModItems.ITEM_FILTER.get() else ModItems.FLUID_FILTER.get())
		}

	private val originItemHandler: IItemHandler? get() = Caps.items(level(), blockPosition(), aiming)
	private val targetItemHandler: IItemHandler? get() = Caps.items(level(), blockPosition().relative(aiming), aiming.opposite)
	private val originFluidHandler: IFluidHandler? get() = Caps.fluids(level(), blockPosition(), aiming)
	private val targetFluidHandler: IFluidHandler? get() = Caps.fluids(level(), blockPosition().relative(aiming), aiming.opposite)

	override fun tick() {
		super.tick()

		val level = level()
		if (level !is ServerLevel) return

		val hasOrigin = if (isItemNode) originItemHandler != null else originFluidHandler != null
		if (!hasOrigin) {
			discard()
			return
		}

		if (isItemNode) transferItem() else transferFluid()
	}

	fun getAsItemStack(): ItemStack =
		ItemStack(if (isItemNode) ModItems.FLAT_TRANSFER_NODE_ITEMS.get() else ModItems.FLAT_TRANSFER_NODE_FLUIDS.get())

	override fun remove(reason: RemovalReason) {
		if (!level().isClientSide && (reason == RemovalReason.DISCARDED || reason == RemovalReason.KILLED)) {
			val pos = Vec3.atCenterOf(blockPosition().relative(aiming))
			Containers.dropContents(level(), BlockPos.containing(pos), container)
			Containers.dropItemStack(level(), pos.x, pos.y, pos.z, getAsItemStack())
		}
		super.remove(reason)
	}

	private fun passesItemFilter(stack: ItemStack): Boolean {
		val filter = container.getItem(0)
		return filter.isEmpty || FilterData.passesItemFilter(filter, stack)
	}

	private fun transferItem() {
		val source = originItemHandler ?: return
		val target = targetItemHandler ?: return

		var amountToMove = ServerConfig.CONFIG.flatItemTransferNodeSpeed.get()

		for (slot in 0 until source.slots) {
			val simulatedPull = source.extractItem(slot, amountToMove, true)
			if (simulatedPull.isEmpty || !passesItemFilter(simulatedPull)) continue

			val simulatedRemainder = ItemHandlerHelper.insertItemStacked(target, simulatedPull.copy(), true)
			val accepted = simulatedPull.count - simulatedRemainder.count
			if (accepted <= 0) continue

			val extracted = source.extractItem(slot, accepted, false)
			if (extracted.isEmpty) continue

			val count = extracted.count
			val remainder = ItemHandlerHelper.insertItemStacked(target, extracted, false)
			if (!remainder.isEmpty) source.insertItem(slot, remainder, false)

			amountToMove -= count - remainder.count
			if (amountToMove <= 0) return
		}
	}

	private fun transferFluid() {
		val source = originFluidHandler ?: return
		val target = targetFluidHandler ?: return

		val amountToMove = ServerConfig.CONFIG.flatFluidTransferNodeSpeed.get()
		val filter = container.getItem(0)

		val simulated = source.drain(amountToMove, IFluidHandler.FluidAction.SIMULATE)
		if (simulated.isEmpty) return
		if (!filter.isEmpty && !FilterData.passesFluidFilter(filter, simulated)) return

		val accepted = target.fill(simulated, IFluidHandler.FluidAction.SIMULATE)
		if (accepted <= 0) return

		val drained = source.drain(simulated.copy().also { it.amount = accepted }, IFluidHandler.FluidAction.EXECUTE)
		if (!drained.isEmpty) target.fill(drained, IFluidHandler.FluidAction.EXECUTE)
	}

	override fun defineSynchedData() {
		entityData.define(IS_ITEM_NODE_DATA, true)
		entityData.define(AIMING_DATA, Direction.NORTH)
	}

	override fun addAdditionalSaveData(compound: CompoundTag) {
		compound.putBoolean(IS_ITEM_NODE_TAG, isItemNode)
		compound.putString(AIMING_TAG, aiming.serializedName)
		compound.put(FILTER_TAG, container.getItem(0).save(CompoundTag()))
	}

	override fun readAdditionalSaveData(compound: CompoundTag) {
		isItemNode = compound.getBoolean(IS_ITEM_NODE_TAG)
		aiming = Direction.byName(compound.getString(AIMING_TAG)) ?: Direction.NORTH
		container.setItem(0, ItemStack.of(compound.getCompound(FILTER_TAG)))
	}

	override fun getAddEntityPacket(): Packet<ClientGamePacketListener> = ClientboundAddEntityPacket(this)

	override fun isPickable(): Boolean = false
	override fun isPushable(): Boolean = false

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu =
		FlatTransferNodeMenu(containerId, playerInventory, container, this)

	companion object {
		val IS_ITEM_NODE_DATA: EntityDataAccessor<Boolean> =
			SynchedEntityData.defineId(FlatTransferNodeEntity::class.java, EntityDataSerializers.BOOLEAN)
		val AIMING_DATA: EntityDataAccessor<Direction> =
			SynchedEntityData.defineId(FlatTransferNodeEntity::class.java, EntityDataSerializers.DIRECTION)

		const val IS_ITEM_NODE_TAG = "IsItemNode"
		const val AIMING_TAG = "Aiming"
		const val FILTER_TAG = "Filter"

		fun getNodeAt(level: Level, blockPos: BlockPos, direction: Direction): FlatTransferNodeEntity? =
			level.getEntitiesOfClass(FlatTransferNodeEntity::class.java, AABB(blockPos)).firstOrNull {
				it.blockPosition() == blockPos && it.aiming == direction
			}

		fun place(level: ServerLevel, blockPos: BlockPos, direction: Direction, isItemNode: Boolean): FlatTransferNodeEntity? {
			if (getNodeAt(level, blockPos, direction) != null) return null

			val hasHandler = if (isItemNode) Caps.items(level, blockPos, direction) != null else Caps.fluids(level, blockPos, direction) != null
			if (!hasHandler) return null

			val node = FlatTransferNodeEntity(ModEntityTypes.FLAT_TRANSFER_NODE.get(), level)
			node.setPos(blockPos.x + 0.5, blockPos.y.toDouble(), blockPos.z + 0.5)
			node.isItemNode = isItemNode
			node.aiming = direction

			level.addFreshEntity(node)
			return node
		}

		private fun holdsInteractItem(player: Player): Boolean =
			player.mainHandItem.`is`(ModItemTags.INTERACT_WITH_FLAT_TRANSFER_NODES)
					|| player.offhandItem.`is`(ModItemTags.INTERACT_WITH_FLAT_TRANSFER_NODES)

		fun handleRightClickBlock(event: PlayerInteractEvent.RightClickBlock) {
			val player = event.entity
			if (player.isSecondaryUseActive) return
			if (!holdsInteractItem(player)) return

			val direction = event.face ?: return
			val node = getNodeAt(event.level, event.pos, direction) ?: return

			if (player is ServerPlayer) NetworkHooks.openScreen(player, node) { it.writeInt(node.id) }

			event.cancellationResult = InteractionResult.sidedSuccess(event.level.isClientSide)
			event.isCanceled = true
		}

		fun handleLeftClickBlock(event: PlayerInteractEvent.LeftClickBlock) {
			val player = event.entity
			if (!holdsInteractItem(player)) return

			val direction = event.face ?: return
			val node = getNodeAt(event.level, event.pos, direction) ?: return

			if (!event.level.isClientSide) node.kill()
			event.isCanceled = true
		}
	}

}
