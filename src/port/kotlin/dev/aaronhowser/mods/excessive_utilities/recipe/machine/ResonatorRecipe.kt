package dev.aaronhowser.mods.excessive_utilities.recipe.machine

import com.google.gson.JsonObject
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeSerializers
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeTypes
import net.minecraft.core.RegistryAccess
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.item.crafting.RecipeManager
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.level.Level

class ResonatorRecipe(
	id: ResourceLocation,
	val ingredient: Ingredient,
	private val result: ItemStack,
	val gpCost: Double
) : MachineRecipe(id) {

	fun matches(stack: ItemStack): Boolean = ingredient.test(stack)

	override fun getResultItem(registryAccess: RegistryAccess): ItemStack = result.copy()
	override fun getSerializer(): RecipeSerializer<*> = ModRecipeSerializers.RESONATOR.get()
	override fun getType(): RecipeType<*> = ModRecipeTypes.RESONATOR.get()

	companion object {
		fun getRecipe(level: Level, input: ItemStack): ResonatorRecipe? {
			if (input.isEmpty) return null
			return getAllRecipes(level.recipeManager).firstOrNull { it.matches(input) }
		}

		fun getAllRecipes(recipeManager: RecipeManager): List<ResonatorRecipe> =
			recipeManager.getAllRecipesFor(ModRecipeTypes.RESONATOR.get())
	}

	class Serializer : RecipeSerializer<ResonatorRecipe> {
		override fun fromJson(id: ResourceLocation, json: JsonObject): ResonatorRecipe {
			return ResonatorRecipe(
				id,
				Ingredient.fromJson(json.get("ingredient")),
				readStack(GsonHelper.getAsJsonObject(json, "output")),
				GsonHelper.getAsDouble(json, "gp_cost")
			)
		}

		override fun fromNetwork(id: ResourceLocation, buf: FriendlyByteBuf): ResonatorRecipe =
			ResonatorRecipe(id, Ingredient.fromNetwork(buf), buf.readItem(), buf.readDouble())

		override fun toNetwork(buf: FriendlyByteBuf, recipe: ResonatorRecipe) {
			recipe.ingredient.toNetwork(buf)
			buf.writeItem(recipe.result)
			buf.writeDouble(recipe.gpCost)
		}
	}

}
