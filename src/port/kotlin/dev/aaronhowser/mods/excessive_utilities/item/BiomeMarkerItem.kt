package dev.aaronhowser.mods.excessive_utilities.item

import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.Level

// The 1.21 "biome" data component is stored as a string ("biome") in the item's NBT.
class BiomeMarkerItem(properties: Properties) : Item(properties) {

	override fun useOn(context: UseOnContext): InteractionResult {
		val level = context.level
		val biomeKey = level.getBiome(context.clickedPos).unwrapKey().orElse(null) ?: return InteractionResult.PASS

		context.itemInHand.orCreateTag.putString(BIOME_KEY, biomeKey.location().toString())

		return InteractionResult.sidedSuccess(level.isClientSide)
	}

	override fun appendHoverText(
		stack: ItemStack,
		level: Level?,
		tooltipComponents: MutableList<Component>,
		tooltipFlag: TooltipFlag
	) {
		val biomeId = getBiomeId(stack) ?: return
		tooltipComponents += Component.translatable("biome.${biomeId.namespace}.${biomeId.path}").withStyle(ChatFormatting.GRAY)
	}

	companion object {
		const val BIOME_KEY = "biome"

		fun getBiomeId(stack: ItemStack): ResourceLocation? {
			val tag = stack.tag ?: return null
			if (!tag.contains(BIOME_KEY)) return null
			return ResourceLocation.tryParse(tag.getString(BIOME_KEY))
		}
	}

}
