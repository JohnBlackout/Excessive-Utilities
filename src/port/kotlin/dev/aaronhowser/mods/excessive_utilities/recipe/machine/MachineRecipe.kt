package dev.aaronhowser.mods.excessive_utilities.recipe.machine

import com.google.gson.JsonObject
import net.minecraft.core.RegistryAccess
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.world.Container
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.item.crafting.Recipe
import net.minecraft.world.item.crafting.ShapedRecipe
import net.minecraft.world.level.Level

/**
 * Machine recipes are only looked up by the machines, with their own match functions, so the vanilla Recipe
 * methods are minimal.
 */
abstract class MachineRecipe(private val recipeId: ResourceLocation) : Recipe<Container> {
	override fun getId(): ResourceLocation = recipeId
	override fun matches(container: Container, level: Level): Boolean = false
	override fun canCraftInDimensions(width: Int, height: Int): Boolean = true
	override fun assemble(container: Container, registryAccess: RegistryAccess): ItemStack = getResultItem(registryAccess).copy()
	override fun isSpecial(): Boolean = true
}

/** Stand-in for NeoForge's SizedIngredient: an ingredient and how many of it are used. JSON `{"ingredient": {...}, "count": n}`. */
class CountedIngredient(val ingredient: Ingredient, val count: Int) {

	fun test(stack: ItemStack): Boolean = ingredient.test(stack) && stack.count >= count
	fun count(): Int = count

	fun toNetwork(buf: FriendlyByteBuf) {
		ingredient.toNetwork(buf)
		buf.writeVarInt(count)
	}

	companion object {
		fun fromJson(json: JsonObject): CountedIngredient =
			CountedIngredient(Ingredient.fromJson(json.get("ingredient")), GsonHelper.getAsInt(json, "count", 1))

		fun fromNetwork(buf: FriendlyByteBuf): CountedIngredient =
			CountedIngredient(Ingredient.fromNetwork(buf), buf.readVarInt())
	}
}

/** `{"item": "...", "count": n}`, the 1.20.1 item stack format (the converter writes it from 1.21's `{"id", "count"}`). */
fun readStack(json: JsonObject): ItemStack = ShapedRecipe.itemStackFromJson(json)
