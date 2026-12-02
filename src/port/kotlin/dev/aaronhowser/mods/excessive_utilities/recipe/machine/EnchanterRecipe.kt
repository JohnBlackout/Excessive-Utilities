package dev.aaronhowser.mods.excessive_utilities.recipe.machine

import com.google.gson.JsonObject
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeSerializers
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeTypes
import net.minecraft.core.RegistryAccess
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.RecipeManager
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.level.Level

class EnchanterRecipe(
	id: ResourceLocation,
	val leftIngredient: CountedIngredient,
	val rightIngredient: CountedIngredient,
	val fePerTick: Int,
	val ticks: Int,
	val enchantingPower: Float,
	private val result: ItemStack
) : MachineRecipe(id) {

	val output: ItemStack
		get() = result.copy()

	fun matches(left: ItemStack, right: ItemStack): Boolean = leftIngredient.test(left) && rightIngredient.test(right)

	override fun getResultItem(registryAccess: RegistryAccess): ItemStack = result.copy()
	override fun getSerializer(): RecipeSerializer<*> = ModRecipeSerializers.ENCHANTER.get()
	override fun getType(): RecipeType<*> = ModRecipeTypes.ENCHANTER.get()

	companion object {
		const val DEFAULT_ENCHANTING_POWER = 15f

		fun getRecipe(level: Level, leftInput: ItemStack, rightInput: ItemStack): EnchanterRecipe? =
			getAllRecipes(level.recipeManager).firstOrNull { it.matches(leftInput, rightInput) }

		fun getAllRecipes(recipeManager: RecipeManager): List<EnchanterRecipe> =
			recipeManager.getAllRecipesFor(ModRecipeTypes.ENCHANTER.get())
	}

	class Serializer : RecipeSerializer<EnchanterRecipe> {
		override fun fromJson(id: ResourceLocation, json: JsonObject): EnchanterRecipe {
			return EnchanterRecipe(
				id,
				CountedIngredient.fromJson(GsonHelper.getAsJsonObject(json, "left")),
				CountedIngredient.fromJson(GsonHelper.getAsJsonObject(json, "right")),
				GsonHelper.getAsInt(json, "fe_per_tick"),
				GsonHelper.getAsInt(json, "ticks"),
				GsonHelper.getAsFloat(json, "enchanting_power", DEFAULT_ENCHANTING_POWER),
				readStack(GsonHelper.getAsJsonObject(json, "output"))
			)
		}

		override fun fromNetwork(id: ResourceLocation, buf: FriendlyByteBuf): EnchanterRecipe {
			return EnchanterRecipe(
				id,
				CountedIngredient.fromNetwork(buf),
				CountedIngredient.fromNetwork(buf),
				buf.readVarInt(),
				buf.readVarInt(),
				buf.readFloat(),
				buf.readItem()
			)
		}

		override fun toNetwork(buf: FriendlyByteBuf, recipe: EnchanterRecipe) {
			recipe.leftIngredient.toNetwork(buf)
			recipe.rightIngredient.toNetwork(buf)
			buf.writeVarInt(recipe.fePerTick)
			buf.writeVarInt(recipe.ticks)
			buf.writeFloat(recipe.enchantingPower)
			buf.writeItem(recipe.result)
		}
	}

}
