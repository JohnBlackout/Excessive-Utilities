package dev.aaronhowser.mods.excessive_utilities.block_entity.mechanical

import com.mojang.authlib.GameProfile
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block.MechanicalInteractorBlock
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.menu.mechanical.MechanicalUserMenu
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.util.ItemCatcher
import net.minecraft.commands.arguments.EntityAnchorArgument
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.TagKey
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import net.minecraftforge.common.util.FakePlayer
import net.minecraftforge.items.ItemHandlerHelper
import java.lang.ref.WeakReference
import java.util.UUID

/** Uses the items of its inventory on the block (or entity) in front of it, like a player would. */
class MechanicalUserBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : MechanicalInteractorBlockEntity(ModBlockEntityTypes.MECHANICAL_USER.get(), pos, blockState, BASE_CONTAINER_SIZE) {

	var interactionMode = InteractionMode.GENERIC_CLICK
		private set
	var isLeftClick = false
		private set
	var useUpperLeftSlotOnly = false
		private set
	var isSneaking = false
		private set

	private var fakePlayerReference: WeakReference<FakePlayer>? = null
	private var fakePlayerUuid: UUID = UUID.randomUUID()

	private val menuData =
		object : ContainerData {
			override fun get(index: Int): Int = when (index) {
				REDSTONE_MODE_DATA_INDEX -> redstoneMode.ordinal
				INTERACTION_MODE_DATA_INDEX -> interactionMode.ordinal
				IS_LEFT_CLICK_DATA_INDEX -> if (isLeftClick) 1 else 0
				USE_UPPER_LEFT_SLOT_ONLY_DATA_INDEX -> if (useUpperLeftSlotOnly) 1 else 0
				SNEAKING_DATA_INDEX -> if (isSneaking) 1 else 0
				else -> 0
			}

			override fun set(index: Int, value: Int) {
				when (index) {
					REDSTONE_MODE_DATA_INDEX -> {
						setRedstoneMode(value)
						return
					}

					INTERACTION_MODE_DATA_INDEX -> interactionMode = InteractionMode.fromOrdinal(value)
					IS_LEFT_CLICK_DATA_INDEX -> isLeftClick = value != 0
					USE_UPPER_LEFT_SLOT_ONLY_DATA_INDEX -> useUpperLeftSlotOnly = value != 0
					SNEAKING_DATA_INDEX -> isSneaking = value != 0
					else -> return
				}
				setChanged()
			}

			override fun getCount(): Int = MENU_DATA_SIZE
		}

	// Its own fake player (not FakePlayerFactory's) so that attacks always hit at full strength.
	private fun getFakePlayer(level: ServerLevel): FakePlayer {
		val existing = fakePlayerReference?.get()
		if (existing != null && existing.level() === level) return existing

		val fakePlayer = MechanicalUserFakePlayer(level, GameProfile(fakePlayerUuid, FAKE_PLAYER_NAME))
		fakePlayer.isSilent = true
		fakePlayer.setOnGround(true)
		fakePlayerReference = WeakReference(fakePlayer)
		return fakePlayer
	}

	private fun getSelectedSlot(level: ServerLevel): Int {
		if (useUpperLeftSlotOnly) return 0

		val populatedSlots = (0 until INVENTORY_SIZE).filter { !container.getItem(it).isEmpty }
		if (populatedSlots.isEmpty()) return 0
		return populatedSlots[level.random.nextInt(populatedSlots.size)]
	}

	override fun operate(level: ServerLevel) {
		val facing = blockState.getValue(MechanicalInteractorBlock.FACING)
		val targetPos = blockPos.relative(facing)

		val fakePlayer = getFakePlayer(level)

		fakePlayer.inventory.clearContent()
		for (slot in 0 until INVENTORY_SIZE) {
			fakePlayer.inventory.setItem(slot, container.getItem(slot).copy())
		}

		val facingVector = Vec3.atLowerCornerOf(facing.normal)
		val eyePosition = Vec3.atCenterOf(blockPos).add(facingVector.scale(FAKE_PLAYER_FACE_OFFSET))

		fakePlayer.inventory.selected = getSelectedSlot(level)
		fakePlayer.isShiftKeyDown = isSneaking
		fakePlayer.setPos(eyePosition.x, eyePosition.y - fakePlayer.eyeHeight, eyePosition.z)
		fakePlayer.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(targetPos))

		val hitResult = BlockHitResult(Vec3.atCenterOf(targetPos), facing.opposite, targetPos, false)

		// Drops (from breaking a block, shearing a sheep...) are kept like the Miner does.
		val caught = ItemCatcher.catchDuring {
			when (interactionMode) {
				InteractionMode.GENERIC_CLICK -> genericClick(level, fakePlayer, targetPos, hitResult)
				InteractionMode.PLACE_BLOCK -> placeBlock(level, fakePlayer, targetPos, hitResult)
				InteractionMode.USE_ITEM_ON_BLOCK -> useItemOnBlock(fakePlayer, hitResult)
				InteractionMode.ACTIVATE_BLOCK_WITH_ITEM -> activateBlock(level, fakePlayer, targetPos, hitResult)
				InteractionMode.USE_ITEM -> useItem(level, fakePlayer)
				InteractionMode.ENTITY -> interactWithEntity(level, fakePlayer, targetPos)
			}
		}

		copyInventoryBack(fakePlayer)
		fakePlayer.isShiftKeyDown = false

		for (itemEntity in caught) storeOrRelease(level, itemEntity)
	}

	private fun genericClick(level: ServerLevel, fakePlayer: FakePlayer, targetPos: BlockPos, hitResult: BlockHitResult) {
		if (isLeftClick) {
			fakePlayer.gameMode.destroyBlock(targetPos)
			return
		}

		val result = fakePlayer.gameMode.useItemOn(fakePlayer, level, fakePlayer.mainHandItem, InteractionHand.MAIN_HAND, hitResult)
		if (result == InteractionResult.PASS) {
			fakePlayer.gameMode.useItem(fakePlayer, level, fakePlayer.mainHandItem, InteractionHand.MAIN_HAND)
		}
	}

	private fun useItemOnBlock(fakePlayer: FakePlayer, hitResult: BlockHitResult) {
		if (isLeftClick) {
			fakePlayer.gameMode.destroyBlock(hitResult.blockPos)
			return
		}

		fakePlayer.mainHandItem.useOn(UseOnContext(fakePlayer, InteractionHand.MAIN_HAND, hitResult))
	}

	private fun placeBlock(level: ServerLevel, fakePlayer: FakePlayer, targetPos: BlockPos, hitResult: BlockHitResult) {
		if (isLeftClick) return
		if (fakePlayer.mainHandItem.item !is BlockItem) return
		if (!level.getBlockState(targetPos).canBeReplaced()) return

		fakePlayer.mainHandItem.useOn(UseOnContext(fakePlayer, InteractionHand.MAIN_HAND, hitResult))
	}

	private fun activateBlock(level: ServerLevel, fakePlayer: FakePlayer, targetPos: BlockPos, hitResult: BlockHitResult) {
		val targetState = level.getBlockState(targetPos)
		if (isLeftClick) {
			targetState.attack(level, targetPos, fakePlayer)
			return
		}

		// 1.20.1 has a single BlockState#use for both "with item" and "without item".
		targetState.use(level, fakePlayer, InteractionHand.MAIN_HAND, hitResult)
	}

	private fun useItem(level: ServerLevel, fakePlayer: FakePlayer) {
		if (!isLeftClick) {
			fakePlayer.gameMode.useItem(fakePlayer, level, fakePlayer.mainHandItem, InteractionHand.MAIN_HAND)
		}
	}

	private fun interactWithEntity(level: ServerLevel, fakePlayer: FakePlayer, targetPos: BlockPos) {
		val targetEntity = level.getEntities(fakePlayer, AABB(targetPos)) { it.isPickable }.firstOrNull() ?: return

		if (isLeftClick) {
			if (targetEntity.type.`is`(LEFT_CLICK_BLACKLIST)) return

			// A fake player never ticks, so the held item's attack damage is applied by hand.
			val modifiers = fakePlayer.mainHandItem.getAttributeModifiers(EquipmentSlot.MAINHAND)
			fakePlayer.attributes.addTransientAttributeModifiers(modifiers)
			try {
				fakePlayer.attack(targetEntity)
			} finally {
				fakePlayer.attributes.removeAttributeModifiers(modifiers)
			}
		} else {
			if (targetEntity.type.`is`(RIGHT_CLICK_BLACKLIST)) return
			fakePlayer.interactOn(targetEntity, InteractionHand.MAIN_HAND)
		}
	}

	private fun copyInventoryBack(fakePlayer: Player) {
		for (slot in 0 until INVENTORY_SIZE) {
			container.setItem(slot, fakePlayer.inventory.getItem(slot).copy())
			fakePlayer.inventory.setItem(slot, ItemStack.EMPTY)
		}

		// Items that ended up elsewhere in the fake player's inventory (a filled bucket, say).
		for (slot in INVENTORY_SIZE until fakePlayer.inventory.containerSize) {
			val stack = fakePlayer.inventory.getItem(slot)
			if (stack.isEmpty) continue

			val remainder = ItemHandlerHelper.insertItemStacked(inventoryHandler, stack.copy(), false)
			if (!remainder.isEmpty) fakePlayer.drop(remainder, false)
		}

		fakePlayer.inventory.clearContent()
	}

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		return MechanicalUserMenu(containerId, playerInventory, container, menuData)
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.putInt(INTERACTION_MODE_NBT, interactionMode.ordinal)
		tag.putBoolean(IS_LEFT_CLICK_NBT, isLeftClick)
		tag.putBoolean(USE_UPPER_LEFT_SLOT_ONLY_NBT, useUpperLeftSlotOnly)
		tag.putBoolean(SNEAKING_NBT, isSneaking)
		tag.putUUID(FAKE_PLAYER_UUID_NBT, fakePlayerUuid)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		interactionMode = InteractionMode.fromOrdinal(tag.getInt(INTERACTION_MODE_NBT))
		isLeftClick = tag.getBoolean(IS_LEFT_CLICK_NBT)
		useUpperLeftSlotOnly = tag.getBoolean(USE_UPPER_LEFT_SLOT_ONLY_NBT)
		isSneaking = tag.getBoolean(SNEAKING_NBT)
		if (tag.hasUUID(FAKE_PLAYER_UUID_NBT)) fakePlayerUuid = tag.getUUID(FAKE_PLAYER_UUID_NBT)
	}

	companion object {
		const val INTERACTION_MODE_DATA_INDEX = 1
		const val IS_LEFT_CLICK_DATA_INDEX = 2
		const val USE_UPPER_LEFT_SLOT_ONLY_DATA_INDEX = 3
		const val SNEAKING_DATA_INDEX = 4
		const val MENU_DATA_SIZE = 5

		private const val INTERACTION_MODE_NBT = "InteractionMode"
		private const val IS_LEFT_CLICK_NBT = "IsLeftClick"
		private const val USE_UPPER_LEFT_SLOT_ONLY_NBT = "UseUpperLeftSlotOnly"
		private const val SNEAKING_NBT = "Sneaking"
		private const val FAKE_PLAYER_UUID_NBT = "FakePlayerUuid"

		private const val FAKE_PLAYER_NAME = "ExcessiveUtilitiesMechanicalUser"
		private const val FAKE_PLAYER_FACE_OFFSET = 0.5001

		val LEFT_CLICK_BLACKLIST: TagKey<EntityType<*>> =
			TagKey.create(Registries.ENTITY_TYPE, ExcessiveUtilities.modResource("mechanical_user_left_click_blacklist"))
		val RIGHT_CLICK_BLACKLIST: TagKey<EntityType<*>> =
			TagKey.create(Registries.ENTITY_TYPE, ExcessiveUtilities.modResource("mechanical_user_right_click_blacklist"))
	}

	enum class InteractionMode(val langKey: String) {
		GENERIC_CLICK(ModMenuLang.MECHANICAL_USER_MODE_GENERIC_CLICK),
		PLACE_BLOCK(ModMenuLang.MECHANICAL_USER_MODE_PLACE_BLOCK),
		USE_ITEM_ON_BLOCK(ModMenuLang.MECHANICAL_USER_MODE_USE_ITEM_ON_BLOCK),
		ACTIVATE_BLOCK_WITH_ITEM(ModMenuLang.MECHANICAL_USER_MODE_ACTIVATE_BLOCK_WITH_ITEM),
		USE_ITEM(ModMenuLang.MECHANICAL_USER_MODE_USE_ITEM),
		ENTITY(ModMenuLang.MECHANICAL_USER_MODE_ENTITY);

		companion object {
			fun fromOrdinal(ordinal: Int): InteractionMode {
				if (ordinal < 0) return entries.last()
				if (ordinal >= entries.size) return entries.first()
				return entries[ordinal]
			}
		}
	}

	private class MechanicalUserFakePlayer(level: ServerLevel, profile: GameProfile) : FakePlayer(level, profile) {
		override fun getAttackStrengthScale(adjustTicks: Float): Float = 1f
	}

}
