package dev.aaronhowser.mods.excessive_utilities.item.tier

import net.minecraft.util.Mth
import net.minecraft.world.item.Tier
import net.minecraft.world.item.Tiers
import net.minecraft.world.item.crafting.Ingredient

// The original repairs with the Unstable Ingot; that item is not ported yet (the tools are unbreakable anyway).
object UnstableTier : Tier {
	override fun getUses(): Int = Int.MAX_VALUE
	override fun getSpeed(): Float = Tiers.DIAMOND.speed
	override fun getAttackDamageBonus(): Float = Tiers.DIAMOND.attackDamageBonus
	override fun getLevel(): Int = Tiers.DIAMOND.level
	override fun getEnchantmentValue(): Int = Mth.ceil(Tiers.DIAMOND.enchantmentValue * 1.5)
	override fun getRepairIngredient(): Ingredient = Ingredient.EMPTY
}
