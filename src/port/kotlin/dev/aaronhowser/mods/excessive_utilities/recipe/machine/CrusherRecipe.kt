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

class CrusherRecipe(
	id: ResourceLocation,
	val ingredient: Ingredient,
	private val primaryOutput: ItemStack,
	private val secondaryOutput: ItemStack,
	val secondaryChance: Float,
	val ticks: Int,
	val fePerTick: Int
) : MachineRecipe(id) {

	fun getPrimaryOutput(): ItemStack = primaryOutput.copy()
	fun getSecondaryOutput(): ItemStack = secondaryOutput.copy()

	fun matches(stack: ItemStack): Boolean = ingredient.test(stack)

	override fun getResultItem(registryAccess: RegistryAccess): ItemStack = primaryOutput.copy()
	override fun getSerializer(): RecipeSerializer<*> = ModRecipeSerializers.CRUSHER.get()
	override fun getType(): RecipeType<*> = ModRecipeTypes.CRUSHER.get()

	companion object {
		const val DEFAULT_SECONDARY_CHANCE = 0f
		const val DEFAULT_TICKS = 200
		const val DEFAULT_FE_PER_TICK = 20

		fun getRecipe(level: Level, input: ItemStack): CrusherRecipe? {
			if (input.isEmpty) return null
			return getAllRecipes(level.recipeManager).firstOrNull { it.matches(input) }
		}

		fun getAllRecipes(recipeManager: RecipeManager): List<CrusherRecipe> =
			recipeManager.getAllRecipesFor(ModRecipeTypes.CRUSHER.get())
	}

	class Serializer : RecipeSerializer<CrusherRecipe> {
		override fun fromJson(id: ResourceLocation, json: JsonObject): CrusherRecipe {
			return CrusherRecipe(
				id,
				Ingredient.fromJson(json.get("ingredient")),
				readStack(GsonHelper.getAsJsonObject(json, "primary_output")),
				if (json.has("secondary_output")) readStack(GsonHelper.getAsJsonObject(json, "secondary_output")) else ItemStack.EMPTY,
				GsonHelper.getAsFloat(json, "secondary_chance", DEFAULT_SECONDARY_CHANCE),
				GsonHelper.getAsInt(json, "ticks", DEFAULT_TICKS),
				GsonHelper.getAsInt(json, "fe_per_tick", DEFAULT_FE_PER_TICK)
			)
		}

		override fun fromNetwork(id: ResourceLocation, buf: FriendlyByteBuf): CrusherRecipe {
			return CrusherRecipe(
				id,
				Ingredient.fromNetwork(buf),
				buf.readItem(),
				buf.readItem(),
				buf.readFloat(),
				buf.readVarInt(),
				buf.readVarInt()
			)
		}

		override fun toNetwork(buf: FriendlyByteBuf, recipe: CrusherRecipe) {
			recipe.ingredient.toNetwork(buf)
			buf.writeItem(recipe.primaryOutput)
			buf.writeItem(recipe.secondaryOutput)
			buf.writeFloat(recipe.secondaryChance)
			buf.writeVarInt(recipe.ticks)
			buf.writeVarInt(recipe.fePerTick)
		}
	}

}
