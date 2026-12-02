package dev.aaronhowser.mods.excessive_utilities.recipe.machine

import com.google.gson.JsonObject
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeSerializers
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeTypes
import net.minecraft.core.RegistryAccess
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.TransientCraftingContainer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.RecipeManager
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.item.crafting.ShapedRecipe
import net.minecraft.world.level.Level

/**
 * A shaped 3x3 recipe crafted by the QED over time, faster with more Ender Flux Crystals nearby.
 * 1.20.1 has no ShapedRecipePattern, so the pattern is kept as a vanilla ShapedRecipe and matched with it.
 *
 * JSON: the vanilla shaped fields (`pattern`, `key`, `result`) plus `crystal_ticks`.
 */
class QedRecipe(
	id: ResourceLocation,
	val shape: ShapedRecipe,
	val crystalTicks: Int
) : MachineRecipe(id) {

	fun matches(grid: List<ItemStack>, level: Level): Boolean {
		val container = TransientCraftingContainer(DummyMenu, 3, 3)
		for (i in 0 until minOf(9, grid.size)) container.setItem(i, grid[i])
		return shape.matches(container, level)
	}

	override fun getResultItem(registryAccess: RegistryAccess): ItemStack = shape.getResultItem(registryAccess).copy()
	override fun getSerializer(): RecipeSerializer<*> = ModRecipeSerializers.QED.get()
	override fun getType(): RecipeType<*> = ModRecipeTypes.QED.get()

	companion object {
		fun getAllRecipes(recipeManager: RecipeManager): List<QedRecipe> = recipeManager.getAllRecipesFor(ModRecipeTypes.QED.get())

		fun getRecipe(level: Level, grid: List<ItemStack>): QedRecipe? {
			if (grid.all { it.isEmpty }) return null
			return getAllRecipes(level.recipeManager).firstOrNull { it.matches(grid, level) }
		}
	}

	/** The crafting container needs a menu; it is only told about changes, which nothing listens to here. */
	private object DummyMenu : AbstractContainerMenu(null, -1) {
		override fun quickMoveStack(player: Player, index: Int): ItemStack = ItemStack.EMPTY
		override fun stillValid(player: Player): Boolean = false
	}

	class Serializer : RecipeSerializer<QedRecipe> {
		override fun fromJson(id: ResourceLocation, json: JsonObject): QedRecipe {
			val shape = RecipeSerializer.SHAPED_RECIPE.fromJson(id, json)
			return QedRecipe(id, shape, GsonHelper.getAsInt(json, "crystal_ticks"))
		}

		override fun fromNetwork(id: ResourceLocation, buf: FriendlyByteBuf): QedRecipe {
			val shape = RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf)!!
			return QedRecipe(id, shape, buf.readVarInt())
		}

		override fun toNetwork(buf: FriendlyByteBuf, recipe: QedRecipe) {
			RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe.shape)
			buf.writeVarInt(recipe.crystalTicks)
		}
	}

}
