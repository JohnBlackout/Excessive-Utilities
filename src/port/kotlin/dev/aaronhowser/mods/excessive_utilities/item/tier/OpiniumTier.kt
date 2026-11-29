package dev.aaronhowser.mods.excessive_utilities.item.tier

import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.util.Mth
import net.minecraft.world.item.Tier
import net.minecraft.world.item.Tiers
import net.minecraft.world.item.crafting.Ingredient

// The original repairs with a "perfected" Opinium Core (data component); the core is not ported yet.
object OpiniumTier : Tier {
	override fun getUses(): Int = Int.MAX_VALUE
	override fun getSpeed(): Float = Tiers.NETHERITE.speed
	override fun getAttackDamageBonus(): Float = Tiers.NETHERITE.attackDamageBonus
	override fun getLevel(): Int = Tiers.NETHERITE.level
	override fun getEnchantmentValue(): Int = Mth.ceil(Tiers.NETHERITE.enchantmentValue * 1.5)
	override fun getRepairIngredient(): Ingredient = Ingredient.EMPTY
}
