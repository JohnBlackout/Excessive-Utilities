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
import net.minecraft.world.item.crafting.ShapelessRecipe
import net.minecraftforge.common.Tags
import net.minecraft.tags.ItemTags
import net.minecraft.world.level.Level
import net.minecraftforge.registries.ForgeRegistries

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
				?: getOreRecipe(input)
				?: getDyeRecipe(level, input)
		}

		// Values may be null (no recipe): containsKey is checked so a miss is not searched again every tick.
		private val dyeRecipeCache: MutableMap<net.minecraft.world.item.Item, CrusherRecipe?> = mutableMapOf()

		/**
		 * The 1.21 data lists the vanilla flowers (each gives twice the dye its crafting recipe gives). Flowers of other
		 * mods get the same: if one item alone crafts into a dye (a shapeless recipe), the Crusher gives double.
		 */
		private fun getDyeRecipe(level: Level, input: ItemStack): CrusherRecipe? {
			if (dyeRecipeCache.containsKey(input.item)) return dyeRecipeCache[input.item]

			val found = run {
				val craftingRecipe = level.recipeManager.getAllRecipesFor(RecipeType.CRAFTING)
					.filterIsInstance<ShapelessRecipe>()
					.firstOrNull { recipe ->
						recipe.ingredients.size == 1
								&& recipe.ingredients[0].test(input)
								&& recipe.getResultItem(level.registryAccess()).`is`(Tags.Items.DYES)
					}
					?: return@run null

				val dye = craftingRecipe.getResultItem(level.registryAccess())
				CrusherRecipe(
					ResourceLocation("excessive_utilities", "crusher/dye_fallback/" + ForgeRegistries.ITEMS.getKey(input.item)!!.path),
					Ingredient.of(input.item),
					ItemStack(dye.item, dye.count * 2),
					ItemStack.EMPTY,
					DEFAULT_SECONDARY_CHANCE,
					DEFAULT_TICKS,
					DEFAULT_FE_PER_TICK
				)
			}

			dyeRecipeCache[input.item] = found
			return found
		}

		private const val ORES_PREFIX = "ores/"
		private val OUTPUT_KINDS = listOf("raw_materials", "gems", "dusts")
		private val oreRecipeCache: MutableMap<String, CrusherRecipe?> = mutableMapOf()

		/**
		 * The 1.21 data only lists the vanilla ores. Any other ore (from mods: tin, osmium, uranium...) that is in a
		 * `forge:ores/<name>` tag gives two of `forge:raw_materials/<name>` (or the gem or dust of that name), like
		 * iron and gold ores do. A vanilla item is preferred when the output tag holds several.
		 */
		private fun getOreRecipe(input: ItemStack): CrusherRecipe? {
			val oreTag = input.tags.toList()
				.filter { it.location.namespace == "forge" && it.location.path.startsWith(ORES_PREFIX) }
				.map { it.location.path.removePrefix(ORES_PREFIX) }
				.firstOrNull { it.isNotEmpty() && !it.contains('/') }
				?: return null

			if (oreRecipeCache.containsKey(oreTag)) return oreRecipeCache[oreTag]
			val built = buildOreRecipe(oreTag)
			oreRecipeCache[oreTag] = built
			return built
		}

		private fun buildOreRecipe(name: String): CrusherRecipe? {
			val tagManager = ForgeRegistries.ITEMS.tags() ?: return null

			for (kind in OUTPUT_KINDS) {
				val outputTag = ItemTags.create(ResourceLocation("forge", "$kind/$name"))
				val items = tagManager.getTag(outputTag).stream().toList()
				if (items.isEmpty()) continue

				val output = items.firstOrNull { ForgeRegistries.ITEMS.getKey(it)?.namespace == "minecraft" } ?: items.first()
				val oreIngredient = Ingredient.of(ItemTags.create(ResourceLocation("forge", "$ORES_PREFIX$name")))

				return CrusherRecipe(
					ResourceLocation("excessive_utilities", "crusher/ore_fallback/$name"),
					oreIngredient,
					ItemStack(output, 2),
					ItemStack.EMPTY,
					DEFAULT_SECONDARY_CHANCE,
					DEFAULT_TICKS,
					DEFAULT_FE_PER_TICK
				)
			}

			return null
		}

		/** Tags change on /reload; the ore outputs are worked out again after that. */
		fun clearOreCache() {
			oreRecipeCache.clear()
			dyeRecipeCache.clear()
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
