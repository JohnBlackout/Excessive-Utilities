package dev.aaronhowser.mods.excessive_utilities.item.tier

import dev.aaronhowser.mods.excessive_utilities.item.misc.OpiniumCoreItem
import net.minecraft.util.Mth
import net.minecraft.world.item.Tier
import net.minecraft.world.item.Tiers
import net.minecraft.world.item.crafting.Ingredient

object OpiniumTier : Tier {
	override fun getUses(): Int = Int.MAX_VALUE
	override fun getSpeed(): Float = Tiers.NETHERITE.speed
	override fun getAttackDamageBonus(): Float = Tiers.NETHERITE.attackDamageBonus
	override fun getLevel(): Int = Tiers.NETHERITE.level
	override fun getEnchantmentValue(): Int = Mth.ceil(Tiers.NETHERITE.enchantmentValue * 1.5)
	override fun getRepairIngredient(): Ingredient = Ingredient.of(OpiniumCoreItem.Tier.PERFECTED.stack())
}
