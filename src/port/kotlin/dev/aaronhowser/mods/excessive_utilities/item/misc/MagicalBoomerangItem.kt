package dev.aaronhowser.mods.excessive_utilities.item.misc

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.entity.MagicalBoomerangEntity
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level

/** Throw it; it comes back. Only one in the air per boomerang (NBT: Thrown = the entity's UUID). */
class MagicalBoomerangItem(properties: Item.Properties = Item.Properties().stacksTo(1)) : Item(properties) {

	override fun use(level: Level, player: Player, usedHand: InteractionHand): InteractionResultHolder<ItemStack> {
		val stack = player.getItemInHand(usedHand)
		if (isThrown(stack)) return InteractionResultHolder.fail(stack)

		if (!level.isClientSide) {
			val boomerang = MagicalBoomerangEntity(level, player, stack)
			boomerang.shootFromRotation(player, player.xRot, player.yRot, 0f, 1.5f, 0f)
			level.addFreshEntity(boomerang)
			stack.orCreateTag.putUUID(THROWN_NBT, boomerang.uuid)
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide)
	}

	override fun inventoryTick(stack: ItemStack, level: Level, entity: Entity, slotId: Int, isSelected: Boolean) {
		if (level !is ServerLevel) return
		val tag = stack.tag ?: return
		if (tag.hasUUID(THROWN_NBT) && level.getEntity(tag.getUUID(THROWN_NBT)) == null) tag.remove(THROWN_NBT)
	}

	override fun isEnchantable(stack: ItemStack): Boolean = true
	override fun getEnchantmentValue(): Int = 10

	companion object {
		const val THROWN_NBT = "Thrown"
		val THROWN_PREDICATE: ResourceLocation = ExcessiveUtilities.modResource("magical_boomerang_thrown")

		fun isThrown(stack: ItemStack): Boolean = stack.tag?.hasUUID(THROWN_NBT) == true
	}

}
