package dev.aaronhowser.mods.excessive_utilities.block_entity.mechanical

import com.mojang.authlib.GameProfile
import dev.aaronhowser.mods.excessive_utilities.block.MechanicalInteractorBlock
import dev.aaronhowser.mods.excessive_utilities.menu.mechanical.MechanicalMinerMenu
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import dev.aaronhowser.mods.excessive_utilities.util.ItemCatcher
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.Vec3
import net.minecraftforge.common.util.FakePlayer
import net.minecraftforge.common.util.FakePlayerFactory
import net.minecraftforge.items.IItemHandler
import java.util.UUID

/** Breaks the block in front of it with an unbreakable diamond pickaxe (enchanted by the book) and keeps the drops. */
class MechanicalMinerBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : MechanicalInteractorBlockEntity(ModBlockEntityTypes.MECHANICAL_MINER.get(), pos, blockState, CONTAINER_SIZE) {

	private var fakePlayerUuid: UUID = UUID.randomUUID()

	private val menuData =
		object : ContainerData {
			override fun get(index: Int): Int = if (index == REDSTONE_MODE_DATA_INDEX) redstoneMode.ordinal else 0
			override fun set(index: Int, value: Int) {
				if (index == REDSTONE_MODE_DATA_INDEX) setRedstoneMode(value)
			}

			override fun getCount(): Int = MENU_DATA_SIZE
		}

	private fun getFakePlayer(level: ServerLevel): FakePlayer {
		val fakePlayer = FakePlayerFactory.get(level, GameProfile(fakePlayerUuid, FAKE_PLAYER_NAME))
		fakePlayer.isSilent = true
		fakePlayer.setOnGround(true)
		return fakePlayer
	}

	// Pipes can only take items out.
	private val pipeHandler: IItemHandler =
		object : IItemHandler by inventoryHandler {
			override fun insertItem(slot: Int, stack: ItemStack, simulate: Boolean): ItemStack = stack
		}

	override fun getPipeItemHandler(): IItemHandler = pipeHandler

	override fun canInsertItem(slot: Int, stack: ItemStack): Boolean {
		if (slot == ENCHANTMENT_SLOT) return stack.`is`(Items.ENCHANTED_BOOK)
		return super.canInsertItem(slot, stack)
	}

	override fun operate(level: ServerLevel) {
		val facing = blockState.getValue(MechanicalInteractorBlock.FACING)
		val targetPos = blockPos.relative(facing)
		val targetState = level.getBlockState(targetPos)

		if (targetState.isAir) return
		if (targetState.`is`(ModBlockTags.MECHANICAL_MINER_BLACKLIST)) return
		if (targetState.getDestroySpeed(level, targetPos) < 0f) return

		val fakePlayer = getFakePlayer(level)
		fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, createMiningTool())

		val facingVector = Vec3.atLowerCornerOf(facing.normal)
		val eyePosition = Vec3.atCenterOf(targetPos).subtract(facingVector)
		fakePlayer.setPos(eyePosition.x, eyePosition.y - fakePlayer.eyeHeight, eyePosition.z)

		var blockDestroyed = false
		val droppedItems = ItemCatcher.catchDuring {
			blockDestroyed = fakePlayer.gameMode.destroyBlock(targetPos)
		}
		fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY)

		// Anything caught while not breaking (another mod's doing) is released untouched.
		for (itemEntity in droppedItems) {
			if (blockDestroyed) storeOrRelease(level, itemEntity) else level.addFreshEntity(itemEntity)
		}
	}

	private fun createMiningTool(): ItemStack {
		val miningTool = ItemStack(Items.DIAMOND_PICKAXE)
		miningTool.orCreateTag.putBoolean("Unbreakable", true)

		val enchantedBook = container.getItem(ENCHANTMENT_SLOT)
		if (!enchantedBook.isEmpty) {
			EnchantmentHelper.setEnchantments(EnchantmentHelper.getEnchantments(enchantedBook), miningTool)
		}

		return miningTool
	}

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		return MechanicalMinerMenu(containerId, playerInventory, container, menuData)
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.putUUID(FAKE_PLAYER_UUID_NBT, fakePlayerUuid)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		if (tag.hasUUID(FAKE_PLAYER_UUID_NBT)) fakePlayerUuid = tag.getUUID(FAKE_PLAYER_UUID_NBT)
	}

	companion object {
		const val ENCHANTMENT_SLOT = 10
		const val CONTAINER_SIZE = 11
		const val MENU_DATA_SIZE = 1

		private const val FAKE_PLAYER_NAME = "ExcessiveUtilitiesMechanicalMiner"
		private const val FAKE_PLAYER_UUID_NBT = "FakePlayerUuid"
	}

}
