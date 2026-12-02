package dev.aaronhowser.mods.excessive_utilities.item.misc

import dev.aaronhowser.mods.excessive_utilities.handler.division_sigil.DivisionSigilActivation
import dev.aaronhowser.mods.excessive_utilities.handler.division_sigil.DivisionSigilInversion
import dev.aaronhowser.mods.excessive_utilities.handler.division_sigil.DivisionSigilSetupResult
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks

/**
 * Right-click an Enchanting Table (activation) or a Beacon (inversion) to check the ritual setup.
 * NBT: RemainingUses (absent = full, 256), Inverted (the Pseudo-Inversion Sigil, endless uses).
 */
class DivisionSigilItem(properties: Item.Properties = Item.Properties().stacksTo(1).fireResistant()) : Item(properties) {

	override fun useOn(context: UseOnContext): InteractionResult {
		val level = context.level as? ServerLevel ?: return InteractionResult.PASS
		val player = context.player ?: return InteractionResult.SUCCESS
		if (isInverted(context.itemInHand)) return InteractionResult.PASS

		val pos = context.clickedPos
		val state = level.getBlockState(pos)
		val result: DivisionSigilSetupResult = when {
			state.`is`(Blocks.ENCHANTING_TABLE) -> DivisionSigilActivation.isValidSetup(level, pos)
			state.`is`(Blocks.BEACON) -> DivisionSigilInversion.isValidSetup(level, pos)
			else -> return InteractionResult.PASS
		}
		for (message in result.messages) player.displayClientMessage(message, false)
		return InteractionResult.SUCCESS
	}

	override fun getName(stack: ItemStack): Component =
		if (isInverted(stack)) Component.translatable("item.excessive_utilities.pseudo_inversion_sigil") else super.getName(stack)

	override fun isFoil(stack: ItemStack): Boolean = isInverted(stack)

	override fun appendHoverText(stack: ItemStack, level: Level?, tooltip: MutableList<Component>, flag: TooltipFlag) {
		tooltip += if (isInverted(stack)) {
			Component.translatable("tooltip.excessive_utilities.infinite_uses")
		} else {
			Component.translatable("tooltip.excessive_utilities.remaining_uses", getRemainingUses(stack))
		}
	}

	override fun isBarVisible(stack: ItemStack): Boolean = !isInverted(stack)
	override fun getBarWidth(stack: ItemStack): Int = (getRemainingUses(stack) * 13) / USES_AFTER_ACTIVATION
	override fun getBarColor(stack: ItemStack): Int = 0x8B3FD9

	companion object {
		const val USES_AFTER_ACTIVATION = 256
		const val USES_NBT = "RemainingUses"
		const val INVERTED_NBT = "Inverted"

		fun isInverted(stack: ItemStack): Boolean = stack.tag?.getBoolean(INVERTED_NBT) == true

		fun getRemainingUses(stack: ItemStack): Int {
			val tag = stack.tag
			return if (tag != null && tag.contains(USES_NBT)) tag.getInt(USES_NBT) else USES_AFTER_ACTIVATION
		}

		fun setRemainingUses(stack: ItemStack, uses: Int) = stack.orCreateTag.putInt(USES_NBT, uses.coerceAtLeast(0))

		fun invert(stack: ItemStack) {
			val tag = stack.orCreateTag
			tag.remove(USES_NBT)
			tag.putBoolean(INVERTED_NBT, true)
		}
	}

}
