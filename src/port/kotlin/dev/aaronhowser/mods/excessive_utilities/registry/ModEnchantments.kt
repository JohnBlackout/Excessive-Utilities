package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.item.misc.MagicalBoomerangItem
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.EnchantmentCategory
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

/**
 * The Magical Boomerang's enchantments (1.21: data-driven). Kaboomerang and Boomereaperang exclude each other.
 * In 1.21 they are not offered by enchanting tables; here they are (the boomerang can be enchanted at a table).
 */
object ModEnchantments {

	val ENCHANTMENT_REGISTRY: DeferredRegister<Enchantment> =
		DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, ExcessiveUtilities.MOD_ID)

	val BOOMERANG: EnchantmentCategory = EnchantmentCategory.create("EXCESSIVE_UTILITIES_BOOMERANG") { it is MagicalBoomerangItem }

	class BoomerangEnchantment(private val maxLevel: Int, private val blockInteraction: Boolean = false) :
		Enchantment(Rarity.VERY_RARE, BOOMERANG, arrayOf(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND)) {

		override fun getMaxLevel(): Int = maxLevel
		override fun getMinCost(level: Int): Int = 4
		override fun getMaxCost(level: Int): Int = 150

		override fun checkCompatibility(other: Enchantment): Boolean {
			if (other is BoomerangEnchantment && other !== this && blockInteraction && other.blockInteraction) return false
			return super.checkCompatibility(other)
		}
	}

	val ZOOMERANG: RegistryObject<Enchantment> = ENCHANTMENT_REGISTRY.register("zoomerang") { BoomerangEnchantment(3) }
	val BLADERANG: RegistryObject<Enchantment> = ENCHANTMENT_REGISTRY.register("bladerang") { BoomerangEnchantment(5) }
	val BURNERANG: RegistryObject<Enchantment> = ENCHANTMENT_REGISTRY.register("burnerang") { BoomerangEnchantment(1) }
	val KABOOMERANG: RegistryObject<Enchantment> = ENCHANTMENT_REGISTRY.register("kaboomerang") { BoomerangEnchantment(3, blockInteraction = true) }
	val BOOMEREAPERANG: RegistryObject<Enchantment> =
		ENCHANTMENT_REGISTRY.register("boomereaperang") { BoomerangEnchantment(1, blockInteraction = true) }

}
