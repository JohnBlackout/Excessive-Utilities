package dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel

import com.google.gson.JsonObject
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeSerializers
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeTypes
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.world.Container
import net.minecraft.world.item.crafting.RecipeManager
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.level.Level
import net.minecraftforge.fluids.FluidStack

class MagmaticFuelRecipe(
	id: ResourceLocation,
	val fluidIngredient: SizedFluidIngredient,
	fePerTick: Int,
	duration: Int
) : GeneratorFuelRecipe(id, fePerTick, duration) {

	override fun matches(container: Container, level: Level): Boolean = false

	override fun getSerializer(): RecipeSerializer<*> = ModRecipeSerializers.MAGMATIC_FUEL.get()
	override fun getType(): RecipeType<*> = ModRecipeTypes.SINGLE_FLUID_FUEL.get()

	companion object {
		fun getRecipe(level: Level, fluidStack: FluidStack): MagmaticFuelRecipe? {
			return getAllRecipes(level.recipeManager).firstOrNull { it.fluidIngredient.test(fluidStack) }
		}

		/** Used by the tank to accept a fluid before there is enough of it to burn. */
		fun isValidFluid(level: Level, fluidStack: FluidStack): Boolean {
			return getAllRecipes(level.recipeManager).any { it.fluidIngredient.matchesFluid(fluidStack) }
		}

		fun getAllRecipes(recipeManager: RecipeManager): List<MagmaticFuelRecipe> {
			return recipeManager.getAllRecipesFor(ModRecipeTypes.SINGLE_FLUID_FUEL.get())
		}
	}

	class Serializer : RecipeSerializer<MagmaticFuelRecipe> {
		override fun fromJson(id: ResourceLocation, json: JsonObject): MagmaticFuelRecipe {
			return MagmaticFuelRecipe(
				id,
				SizedFluidIngredient.fromJson(GsonHelper.getAsJsonObject(json, "ingredient")),
				GsonHelper.getAsInt(json, "fe_per_tick"),
				GsonHelper.getAsInt(json, "duration")
			)
		}

		override fun fromNetwork(id: ResourceLocation, buf: FriendlyByteBuf): MagmaticFuelRecipe {
			return MagmaticFuelRecipe(id, SizedFluidIngredient.fromNetwork(buf), buf.readVarInt(), buf.readVarInt())
		}

		override fun toNetwork(buf: FriendlyByteBuf, recipe: MagmaticFuelRecipe) {
			recipe.fluidIngredient.toNetwork(buf)
			buf.writeVarInt(recipe.fePerTick)
			buf.writeVarInt(recipe.duration)
		}
	}

}
