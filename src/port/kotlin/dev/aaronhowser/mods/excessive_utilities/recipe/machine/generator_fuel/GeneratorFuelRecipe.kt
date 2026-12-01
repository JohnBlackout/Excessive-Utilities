package dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel

import net.minecraft.core.RegistryAccess
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.Container
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Recipe

/**
 * Generator fuels are stored as recipes, like in 1.21. They are only looked up by the generators, so the
 * crafting-related methods return nothing.
 */
abstract class GeneratorFuelRecipe(
	private val recipeId: ResourceLocation,
	val fePerTick: Int,
	val duration: Int
) : Recipe<Container> {

	override fun getId(): ResourceLocation = recipeId
	override fun canCraftInDimensions(width: Int, height: Int): Boolean = true
	override fun getResultItem(registryAccess: RegistryAccess): ItemStack = ItemStack.EMPTY
	override fun assemble(container: Container, registryAccess: RegistryAccess): ItemStack = ItemStack.EMPTY
	override fun isSpecial(): Boolean = true

}
