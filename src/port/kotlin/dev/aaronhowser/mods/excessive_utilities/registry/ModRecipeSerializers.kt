package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.recipe.KeepPaintbrushRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel.ItemAndFluidFuelRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel.MagmaticFuelRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel.SingleItemFuelRecipe
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

object ModRecipeSerializers {

	val SERIALIZER_REGISTRY: DeferredRegister<RecipeSerializer<*>> =
		DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, ExcessiveUtilities.MOD_ID)

	val KEEP_PAINTBRUSH: RegistryObject<RecipeSerializer<KeepPaintbrushRecipe>> =
		SERIALIZER_REGISTRY.register("keep_paintbrush") { KeepPaintbrushRecipe.Serializer() }

	// Generator fuels
	val SINGLE_ITEM_FUEL: RegistryObject<RecipeSerializer<SingleItemFuelRecipe>> =
		SERIALIZER_REGISTRY.register("single_item_fuel") { SingleItemFuelRecipe.Serializer() }
	val MAGMATIC_FUEL: RegistryObject<RecipeSerializer<MagmaticFuelRecipe>> =
		SERIALIZER_REGISTRY.register("magmatic_fuel") { MagmaticFuelRecipe.Serializer() }
	val ITEM_AND_FLUID_FUEL: RegistryObject<RecipeSerializer<ItemAndFluidFuelRecipe>> =
		SERIALIZER_REGISTRY.register("item_and_fluid_fuel") { ItemAndFluidFuelRecipe.Serializer() }

}
