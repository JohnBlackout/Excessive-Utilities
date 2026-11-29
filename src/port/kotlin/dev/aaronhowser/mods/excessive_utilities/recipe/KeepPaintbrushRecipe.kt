package dev.aaronhowser.mods.excessive_utilities.recipe

import com.google.gson.JsonObject
import dev.aaronhowser.mods.excessive_utilities.item.PaintbrushItem
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeSerializers
import net.minecraft.core.NonNullList
import net.minecraft.core.RegistryAccess
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.world.inventory.CraftingContainer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.ShapedRecipe

/**
 * A shaped recipe that hands the Paintbrush back after crafting. In the 1.21 data the shaped part is nested under "pattern":
 * { "type": "excessive_utilities:keep_paintbrush", "pattern": { "key": ..., "pattern": [...] }, "result": ... }
 */
class KeepPaintbrushRecipe(shaped: ShapedRecipe) : ShapedRecipe(
	shaped.id,
	shaped.group,
	shaped.category(),
	shaped.width,
	shaped.height,
	shaped.ingredients,
	shaped.getResultItem(RegistryAccess.EMPTY),
	shaped.showNotification()
) {

	override fun getSerializer(): RecipeSerializer<*> = ModRecipeSerializers.KEEP_PAINTBRUSH.get()

	override fun getRemainingItems(container: CraftingContainer): NonNullList<ItemStack> {
		val remaining = super.getRemainingItems(container)

		for (slot in 0 until container.containerSize) {
			val stack = container.getItem(slot)
			if (stack.item is PaintbrushItem) {
				remaining[slot] = stack.copyWithCount(1)
			}
		}

		return remaining
	}

	class Serializer : RecipeSerializer<KeepPaintbrushRecipe> {

		override fun fromJson(recipeId: ResourceLocation, json: JsonObject): KeepPaintbrushRecipe {
			val nested = GsonHelper.getAsJsonObject(json, "pattern")

			val flat = JsonObject()
			flat.add("key", nested.get("key"))
			flat.add("pattern", nested.get("pattern"))
			flat.add("result", json.get("result"))

			return KeepPaintbrushRecipe(RecipeSerializer.SHAPED_RECIPE.fromJson(recipeId, flat))
		}

		override fun fromNetwork(recipeId: ResourceLocation, buffer: FriendlyByteBuf): KeepPaintbrushRecipe {
			return KeepPaintbrushRecipe(RecipeSerializer.SHAPED_RECIPE.fromNetwork(recipeId, buffer)!!)
		}

		override fun toNetwork(buffer: FriendlyByteBuf, recipe: KeepPaintbrushRecipe) {
			RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer, recipe)
		}

	}

}
