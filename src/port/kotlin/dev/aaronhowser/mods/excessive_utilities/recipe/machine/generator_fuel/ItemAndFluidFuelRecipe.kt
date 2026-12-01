package dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel

import com.google.gson.JsonObject
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeSerializers
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeTypes
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.world.Container
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.item.crafting.RecipeManager
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.level.Level
import net.minecraftforge.fluids.FluidStack

class ItemAndFluidFuelRecipe(
	id: ResourceLocation,
	val generatorType: GeneratorType,
	val itemIngredient: Ingredient,
	val fluidIngredient: SizedFluidIngredient,
	fePerTick: Int,
	duration: Int
) : GeneratorFuelRecipe(id, fePerTick, duration) {

	override fun matches(container: Container, level: Level): Boolean = false

	fun matches(itemStack: ItemStack, fluidStack: FluidStack): Boolean {
		if (!itemIngredient.isEmpty && !itemIngredient.test(itemStack)) return false
		return fluidIngredient.test(fluidStack)
	}

	override fun getSerializer(): RecipeSerializer<*> = ModRecipeSerializers.ITEM_AND_FLUID_FUEL.get()
	override fun getType(): RecipeType<*> = ModRecipeTypes.ITEM_AND_FLUID_FUEL.get()

	companion object {
		fun isValidFluid(fluidStack: FluidStack, generatorType: GeneratorType, recipeManager: RecipeManager): Boolean {
			return getAllRecipesOfType(generatorType, recipeManager).any { it.fluidIngredient.matchesFluid(fluidStack) }
		}

		fun isValidItem(itemStack: ItemStack, generatorType: GeneratorType, recipeManager: RecipeManager): Boolean {
			return getAllRecipesOfType(generatorType, recipeManager).any { it.itemIngredient.test(itemStack) }
		}

		fun getRecipe(level: Level, type: GeneratorType, itemStack: ItemStack, fluidStack: FluidStack): ItemAndFluidFuelRecipe? {
			return getAllRecipesOfType(type, level.recipeManager).firstOrNull { it.matches(itemStack, fluidStack) }
		}

		fun getAllRecipesOfType(generatorType: GeneratorType, recipeManager: RecipeManager): List<ItemAndFluidFuelRecipe> {
			return getAllRecipes(recipeManager).filter { it.generatorType == generatorType }
		}

		fun getAllRecipes(recipeManager: RecipeManager): List<ItemAndFluidFuelRecipe> {
			return recipeManager.getAllRecipesFor(ModRecipeTypes.ITEM_AND_FLUID_FUEL.get())
		}
	}

	enum class GeneratorType(val id: String) {
		SLIMY("slimy"),
		HEATED_REDSTONE("heated_redstone"),
		;

		companion object {
			fun fromId(id: String): GeneratorType =
				entries.firstOrNull { it.id == id } ?: throw IllegalArgumentException("Unknown generator type $id")
		}
	}

	class Serializer : RecipeSerializer<ItemAndFluidFuelRecipe> {
		override fun fromJson(id: ResourceLocation, json: JsonObject): ItemAndFluidFuelRecipe {
			return ItemAndFluidFuelRecipe(
				id,
				GeneratorType.fromId(GsonHelper.getAsString(json, "generator_type")),
				Ingredient.fromJson(json.get("item_ingredient")),
				SizedFluidIngredient.fromJson(GsonHelper.getAsJsonObject(json, "fluid_ingredient")),
				GsonHelper.getAsInt(json, "fe_per_tick"),
				GsonHelper.getAsInt(json, "duration")
			)
		}

		override fun fromNetwork(id: ResourceLocation, buf: FriendlyByteBuf): ItemAndFluidFuelRecipe {
			return ItemAndFluidFuelRecipe(
				id,
				buf.readEnum(GeneratorType::class.java),
				Ingredient.fromNetwork(buf),
				SizedFluidIngredient.fromNetwork(buf),
				buf.readVarInt(),
				buf.readVarInt()
			)
		}

		override fun toNetwork(buf: FriendlyByteBuf, recipe: ItemAndFluidFuelRecipe) {
			buf.writeEnum(recipe.generatorType)
			recipe.itemIngredient.toNetwork(buf)
			recipe.fluidIngredient.toNetwork(buf)
			buf.writeVarInt(recipe.fePerTick)
			buf.writeVarInt(recipe.duration)
		}
	}

}
