package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.CrusherRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.EnchanterRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.ResonatorRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.QedRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.WorldInteractionItemRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.WorldInteractionFluidRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel.ItemAndFluidFuelRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel.MagmaticFuelRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel.SingleItemFuelRecipe
import net.minecraft.world.item.crafting.Recipe
import net.minecraft.world.item.crafting.RecipeType
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

object ModRecipeTypes {

	val RECIPE_TYPE_REGISTRY: DeferredRegister<RecipeType<*>> =
		DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, ExcessiveUtilities.MOD_ID)

	// Machines
	val CRUSHER: RegistryObject<RecipeType<CrusherRecipe>> = registerRecipeType("crusher")
	val ENCHANTER: RegistryObject<RecipeType<EnchanterRecipe>> = registerRecipeType("enchanter")
	val RESONATOR: RegistryObject<RecipeType<ResonatorRecipe>> = registerRecipeType("resonator")
	val QED: RegistryObject<RecipeType<QedRecipe>> = registerRecipeType("qed")
	val WORLD_INTERACTION_ITEM: RegistryObject<RecipeType<WorldInteractionItemRecipe>> = registerRecipeType("world_interaction_item")
	val WORLD_INTERACTION_FLUID: RegistryObject<RecipeType<WorldInteractionFluidRecipe>> = registerRecipeType("world_interaction_fluid")

	// Generator fuels
	val SINGLE_ITEM_FUEL: RegistryObject<RecipeType<SingleItemFuelRecipe>> =
		registerRecipeType("single_item_fuel")
	val SINGLE_FLUID_FUEL: RegistryObject<RecipeType<MagmaticFuelRecipe>> =
		registerRecipeType("single_fluid_fuel")
	val ITEM_AND_FLUID_FUEL: RegistryObject<RecipeType<ItemAndFluidFuelRecipe>> =
		registerRecipeType("item_and_fluid_fuel")

	private fun <T : Recipe<*>> registerRecipeType(name: String): RegistryObject<RecipeType<T>> {
		return RECIPE_TYPE_REGISTRY.register(name) {
			RecipeType.simple<T>(ExcessiveUtilities.modResource(name))
		}
	}

}
