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

class SingleItemFuelRecipe(
	id: ResourceLocation,
	val generatorType: GeneratorType,
	val ingredient: Ingredient,
	fePerTick: Int,
	duration: Int
) : GeneratorFuelRecipe(id, fePerTick, duration) {

	override fun matches(container: Container, level: Level): Boolean {
		return ingredient.test(container.getItem(0))
	}

	fun matches(stack: ItemStack): Boolean = ingredient.test(stack)

	override fun getSerializer(): RecipeSerializer<*> = ModRecipeSerializers.SINGLE_ITEM_FUEL.get()
	override fun getType(): RecipeType<*> = ModRecipeTypes.SINGLE_ITEM_FUEL.get()

	companion object {
		fun getRecipe(level: Level, type: GeneratorType, stack: ItemStack): SingleItemFuelRecipe? {
			if (stack.isEmpty) return null
			return getAllRecipesOfType(type, level.recipeManager).firstOrNull { it.matches(stack) }
		}

		fun getAllRecipesOfType(generatorType: GeneratorType, recipeManager: RecipeManager): List<SingleItemFuelRecipe> {
			return getAllRecipes(recipeManager).filter { it.generatorType == generatorType }
		}

		fun getAllRecipes(recipeManager: RecipeManager): List<SingleItemFuelRecipe> {
			return recipeManager.getAllRecipesFor(ModRecipeTypes.SINGLE_ITEM_FUEL.get())
		}
	}

	enum class GeneratorType(val id: String) {
		ENDER("ender"),
		EXPLOSIVE("explosive"),
		PINK("pink"),
		NETHER_STAR("nether_star"),
		FROSTY("frosty"),
		HALITOSIS("halitosis"),
		DEATH("death")
		;

		companion object {
			fun fromId(id: String): GeneratorType =
				entries.firstOrNull { it.id == id } ?: throw IllegalArgumentException("Unknown generator type $id")
		}
	}

	class Serializer : RecipeSerializer<SingleItemFuelRecipe> {
		override fun fromJson(id: ResourceLocation, json: JsonObject): SingleItemFuelRecipe {
			return SingleItemFuelRecipe(
				id,
				GeneratorType.fromId(GsonHelper.getAsString(json, "generator_type")),
				Ingredient.fromJson(json.get("ingredient")),
				GsonHelper.getAsInt(json, "fe_per_tick"),
				GsonHelper.getAsInt(json, "duration")
			)
		}

		override fun fromNetwork(id: ResourceLocation, buf: FriendlyByteBuf): SingleItemFuelRecipe {
			return SingleItemFuelRecipe(
				id,
				buf.readEnum(GeneratorType::class.java),
				Ingredient.fromNetwork(buf),
				buf.readVarInt(),
				buf.readVarInt()
			)
		}

		override fun toNetwork(buf: FriendlyByteBuf, recipe: SingleItemFuelRecipe) {
			buf.writeEnum(recipe.generatorType)
			recipe.ingredient.toNetwork(buf)
			buf.writeVarInt(recipe.fePerTick)
			buf.writeVarInt(recipe.duration)
		}
	}

}
