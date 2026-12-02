package dev.aaronhowser.mods.excessive_utilities.block_entity.storage

import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.Container
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ChestMenu
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.capabilities.ForgeCapabilities
import net.minecraftforge.common.util.LazyOptional
import net.minecraftforge.items.IItemHandler
import net.minecraftforge.items.wrapper.PlayerMainInvWrapper
import java.util.UUID

/**
 * Linked to the inventory of the player who placed it, while that player is online: pipes and hoppers reach the
 * 36 main inventory slots (not the armour or offhand), and right-clicking shows them as a 4-row chest.
 * The original mod never finished this block; this is the Extra Utilities 2 behaviour.
 */
class PlayerChestBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : BlockEntity(ModBlockEntityTypes.PLAYER_CHEST.get(), pos, blockState), MenuProvider, LidBlockEntity {

	override val lid = ChestLid(this)

	var ownerUuid: UUID? = null
		private set
	var ownerName: String = ""
		private set

	fun setOwner(player: Player) {
		ownerUuid = player.uuid
		ownerName = player.gameProfile.name
		setChanged()
	}

	fun getOnlineOwner(): ServerPlayer? {
		val uuid = ownerUuid ?: return null
		val server = level?.server ?: return null
		return server.playerList.getPlayer(uuid)
	}

	// Resolves the owner on every call, so it follows them logging in and out.
	private val itemHandler: IItemHandler =
		object : IItemHandler {
			private fun owner(): IItemHandler? = getOnlineOwner()?.let { PlayerMainInvWrapper(it.inventory) }

			override fun getSlots(): Int = Inventory.INVENTORY_SIZE
			override fun getStackInSlot(slot: Int): ItemStack = owner()?.getStackInSlot(slot) ?: ItemStack.EMPTY
			override fun insertItem(slot: Int, stack: ItemStack, simulate: Boolean): ItemStack =
				owner()?.insertItem(slot, stack, simulate) ?: stack

			override fun extractItem(slot: Int, amount: Int, simulate: Boolean): ItemStack =
				owner()?.extractItem(slot, amount, simulate) ?: ItemStack.EMPTY

			override fun getSlotLimit(slot: Int): Int = 64
			override fun isItemValid(slot: Int, stack: ItemStack): Boolean = owner()?.isItemValid(slot, stack) ?: false
		}

	private val itemLazy: LazyOptional<IItemHandler> = LazyOptional.of { itemHandler }

	override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
		if (!isRemoved && cap == ForgeCapabilities.ITEM_HANDLER) return itemLazy.cast()
		return super.getCapability(cap, side)
	}

	override fun invalidateCaps() {
		super.invalidateCaps()
		itemLazy.invalidate()
	}

	override fun getDisplayName(): Component {
		if (ownerName.isEmpty()) return blockState.block.name
		return blockState.block.name.copy().append(" ($ownerName)")
	}

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu? {
		val owner = getOnlineOwner() ?: return null
		val view = OwnerInventoryView(owner, this)

		lid.onOpen(player)
		return object : ChestMenu(MenuType.GENERIC_9x4, containerId, playerInventory, view, 4) {
			override fun removed(player: Player) {
				super.removed(player)
				if (!player.level().isClientSide) lid.onClose(player)
			}
		}
	}

	override fun triggerEvent(id: Int, type: Int): Boolean = lid.triggerEvent(id, type) || super.triggerEvent(id, type)

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		ownerUuid?.let { tag.putUUID(OWNER_NBT, it) }
		tag.putString(OWNER_NAME_NBT, ownerName)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		ownerUuid = if (tag.hasUUID(OWNER_NBT)) tag.getUUID(OWNER_NBT) else null
		ownerName = tag.getString(OWNER_NAME_NBT)
	}

	companion object {
		const val OWNER_NBT = "Owner"
		const val OWNER_NAME_NBT = "OwnerName"
	}

	/** The owner's 36 main slots as a chest: the 27 inventory slots first, the hotbar in the bottom row. */
	private class OwnerInventoryView(
		private val owner: ServerPlayer,
		private val chest: PlayerChestBlockEntity
	) : Container {

		private fun slotOf(index: Int): Int = if (index < 27) index + 9 else index - 27

		override fun getContainerSize(): Int = Inventory.INVENTORY_SIZE
		override fun isEmpty(): Boolean = (0 until Inventory.INVENTORY_SIZE).all { owner.inventory.getItem(it).isEmpty }
		override fun getItem(index: Int): ItemStack = owner.inventory.getItem(slotOf(index))
		override fun removeItem(index: Int, count: Int): ItemStack = owner.inventory.removeItem(slotOf(index), count)
		override fun removeItemNoUpdate(index: Int): ItemStack = owner.inventory.removeItemNoUpdate(slotOf(index))
		override fun setItem(index: Int, stack: ItemStack) = owner.inventory.setItem(slotOf(index), stack)
		override fun setChanged() = owner.inventory.setChanged()

		// Closes when the owner leaves, the chest is broken, or the viewer walks away.
		override fun stillValid(player: Player): Boolean {
			if (owner.isRemoved || owner.hasDisconnected()) return false
			if (chest.isRemoved) return false
			return Container.stillValidBlockEntity(chest, player)
		}

		override fun clearContent() {}
	}

}
