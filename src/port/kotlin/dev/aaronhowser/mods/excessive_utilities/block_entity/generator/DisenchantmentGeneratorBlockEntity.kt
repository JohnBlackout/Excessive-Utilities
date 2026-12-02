package dev.aaronhowser.mods.excessive_utilities.block_entity.generator

import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorContainer
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorType
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.Mth
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.level.block.state.BlockState
import kotlin.math.min
import kotlin.math.sqrt

class DisenchantmentGeneratorBlockEntity(
	pos: BlockPos,
	blockState: BlockState,
) : GeneratorBlockEntity(ModBlockEntityTypes.DISENCHANTMENT_GENERATOR.get(), pos, blockState) {

	override val generatorType: GeneratorType = GeneratorType.DISENCHANTMENT

	override fun isValidInput(itemStack: ItemStack): Boolean {
		if (itemStack.isEmpty) return false
		return getPowerFromStack(itemStack) > 0
	}

	override fun tryStartBurning(level: ServerLevel): Boolean {
		if (burnTimeRemaining > 0) return false

		val inputStack = container.getItem(GeneratorContainer.INPUT_SLOT)
		if (inputStack.isEmpty) return false

		val totalPower = getPowerFromStack(inputStack)
		if (totalPower <= 0) return false

		fePerTick = 40
		burnTimeRemaining = Mth.ceil(totalPower / fePerTick.toDouble())

		consumeInputItem(level, inputStack)
		setChanged()

		return true
	}

	companion object {
		fun getPowerFromStack(itemStack: ItemStack): Int {
			// Covers enchanted items and enchanted books (stored enchantments).
			val enchantments = EnchantmentHelper.getEnchantments(itemStack)

			var totalPower = 0
			for ((enchantment, enchantLevel) in enchantments) {
				totalPower += getPowerFromEnchantment(enchantment, enchantLevel)
			}
			return totalPower
		}

		fun getPowerFromEnchantment(enchantment: Enchantment, level: Int): Int {
			val minLevel = enchantment.minLevel
			val maxLevel = enchantment.maxLevel
			// 1.21 reads a numeric weight from the enchantment; in 1.20.1 it comes from its rarity.
			val weight = enchantment.rarity.weight

			val a = sqrt(min(level + 1, maxLevel) / maxLevel.toDouble())
			val b = (maxLevel * maxLevel) * (level + 1)
			val c = minLevel / sqrt(weight.toDouble())

			return Mth.ceil(a * b * c) * 400
		}
	}

}
