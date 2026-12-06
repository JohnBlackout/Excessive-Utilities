package dev.aaronhowser.mods.excessive_utilities.item.misc

import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.ChatFormatting
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ResultContainer
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import net.minecraftforge.event.entity.player.ItemTooltipEvent
import net.minecraftforge.event.entity.player.PlayerEvent

/**
 * Crafted with a Division Sigil it is unstable: it must be used within 10 seconds without leaving the crafting table,
 * or it explodes. Without a countdown it is the stable "Mobius" ingot. NBT: Countdown, CraftedInMenu.
 */
class UnstableIngotItem(properties: Item.Properties = Item.Properties()) : Item(properties) {

	override fun getMaxStackSize(stack: ItemStack): Int = if (isStable(stack)) super.getMaxStackSize(stack) else 1

	override fun inventoryTick(stack: ItemStack, level: Level, entity: Entity, slotId: Int, isSelected: Boolean) {
		if (level.isClientSide || entity !is Player) return
		val tag = stack.tag ?: return
		if (!tag.contains(COUNTDOWN_NBT)) return
		val countdown = tag.getInt(COUNTDOWN_NBT)

		val currentMenu = getCurrentMenuId(entity)
		// The crafted event can miss the stack (shift-click, or crafting tables from other mods); then the first
		// screen it is seen in counts. With no screen open it has already left the table.
		if (!tag.contains(MENU_NBT)) {
			if (currentMenu == null) {
				explode(level, entity, stack)
				return
			}
			tag.putString(MENU_NBT, currentMenu.toString())
		}
		val requiredMenu = tag.getString(MENU_NBT)

		if (countdown <= 0 || currentMenu?.toString() != requiredMenu) {
			explode(level, entity, stack)
		} else {
			tag.putInt(COUNTDOWN_NBT, countdown - 1)
		}
	}

	override fun onEntityItemUpdate(stack: ItemStack, entity: ItemEntity): Boolean {
		val level = entity.level()
		if (level.isClientSide || isStable(stack) || stack.tag?.contains(MENU_NBT) != true) return false
		explode(level, entity, stack)
		entity.discard()
		return true
	}

	override fun getName(stack: ItemStack): Component =
		if (isStable(stack)) Component.translatable("item.excessive_utilities.mobius_ingot") else super.getName(stack)

	override fun appendHoverText(stack: ItemStack, level: Level?, tooltip: MutableList<Component>, flag: TooltipFlag) {
		val tag = stack.tag ?: return
		if (!tag.contains(COUNTDOWN_NBT)) return
		tooltip += Component.translatable("message.excessive_utilities.seconds_until_explosion", "%.1f".format(tag.getInt(COUNTDOWN_NBT) / 20f))
			.withStyle(ChatFormatting.RED)
	}

	companion object {
		const val COUNTDOWN_NBT = "Countdown"
		const val MENU_NBT = "CraftedInMenu"
		const val MAX_COUNTDOWN = 20 * 10
		const val EXPLOSION_RADIUS = 2.0f

		private fun getCurrentMenuId(player: Player): ResourceLocation? {
			val type = try {
				player.containerMenu.type
			} catch (e: UnsupportedOperationException) {
				return null
			}
			return BuiltInRegistries.MENU.getKey(type)
		}

		private fun explode(level: Level, entity: Entity, stack: ItemStack) {
			stack.count = 0
			level.explode(entity, entity.x, entity.y, entity.z, EXPLOSION_RADIUS, Level.ExplosionInteraction.MOB)
		}

		fun isStable(stack: ItemStack): Boolean = stack.tag?.contains(COUNTDOWN_NBT) != true

		/** Has a countdown but was not crafted by hand (autocrafter etc.). */
		fun isCheesed(stack: ItemStack): Boolean = !isStable(stack) && stack.tag?.contains(MENU_NBT) != true

		fun isUnstableAndCountingDown(stack: ItemStack): Boolean =
			!isStable(stack) && stack.tag!!.getInt(COUNTDOWN_NBT) > 0 && stack.tag!!.contains(MENU_NBT)

		fun getColor(stack: ItemStack, tintIndex: Int): Int {
			val tag = stack.tag
			if (tag == null || !tag.contains(COUNTDOWN_NBT)) return -1
			val percent = ((MAX_COUNTDOWN - tag.getInt(COUNTDOWN_NBT)).toFloat() / MAX_COUNTDOWN).coerceIn(0f, 1f)
			val gb = Mth.lerp(percent, 255f, 0f).toInt()
			return (0xFF shl 24) or (0xFF shl 16) or (gb shl 8) or gb
		}

		fun handleCraftEvent(event: PlayerEvent.ItemCraftedEvent) {
			val stack = event.crafting
			if (!stack.`is`(ModItems.UNSTABLE_INGOT.get()) || isStable(stack)) return
			val menu = getCurrentMenuId(event.entity) ?: return
			stack.orCreateTag.putString(MENU_NBT, menu.toString())
		}

		fun handleTooltip(event: ItemTooltipEvent) {
			val stack = event.itemStack
			if (!stack.`is`(ModItems.UNSTABLE_INGOT.get()) || !isCheesed(stack)) return
			val menu = event.entity?.containerMenu ?: return

			val slot = menu.slots.firstOrNull { it.item === stack } ?: return
			if (slot.container is ResultContainer) return

			event.toolTip += Component.translatable("tooltip.excessive_utilities.unstable_ingot.cheesed_1").withStyle(ChatFormatting.RED)
			event.toolTip += Component.translatable("tooltip.excessive_utilities.unstable_ingot.cheesed_2").withStyle(ChatFormatting.RED)
			event.toolTip += Component.translatable("tooltip.excessive_utilities.unstable_ingot.cheesed_3").withStyle(ChatFormatting.RED)
		}
	}

}
