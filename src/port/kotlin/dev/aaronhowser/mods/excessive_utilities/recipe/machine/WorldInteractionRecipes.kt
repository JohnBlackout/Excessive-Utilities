package dev.aaronhowser.mods.excessive_utilities.recipe.machine

import com.google.gson.JsonObject
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeSerializers
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeTypes
import net.minecraft.core.RegistryAccess
import net.minecraft.core.registries.Registries
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.TagKey
import net.minecraft.util.GsonHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.RecipeManager
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.fluids.FluidStack
import net.minecraftforge.registries.ForgeRegistries

/** A block id (`"minecraft:lava"`) or a block tag (`"#forge:stone"`). */
class BlockStateIngredient(private val text: String) {

	private val tag: TagKey<Block>? =
		if (text.startsWith("#")) TagKey.create(Registries.BLOCK, ResourceLocation(text.substring(1))) else null
	private val block: Block? =
		if (tag == null) ForgeRegistries.BLOCKS.getValue(ResourceLocation(text)) else null

	fun test(state: BlockState): Boolean {
		if (tag != null) return state.`is`(tag)
		return block != null && state.`is`(block)
	}

	fun write(buf: FriendlyByteBuf) = buf.writeUtf(text)

	companion object {
		fun read(buf: FriendlyByteBuf) = BlockStateIngredient(buf.readUtf())
	}
}

/** The blocks around the block a node with a World Interaction Upgrade sits on. */
class WorldInteractionInput(
	val onBlock: BlockState,
	val adjacentBlocks: List<BlockState>,
	val blockBehind: BlockState
)

/**
 * Shared by the item and fluid versions: the block the node is on, blocks touching it (each required one matched
 * by a different block) and the block behind it. JSON `on`, `adjacent` (list), `behind`: see [BlockStateIngredient].
 */
abstract class WorldInteractionRecipe(
	id: ResourceLocation,
	val requiredOnBlock: BlockStateIngredient?,
	val requiredAdjacentBlocks: List<BlockStateIngredient>,
	val requiredBlockBehind: BlockStateIngredient?
) : MachineRecipe(id) {

	fun matches(input: WorldInteractionInput): Boolean {
		if (requiredOnBlock != null && !requiredOnBlock.test(input.onBlock)) return false

		val adjacentBlocks = input.adjacentBlocks.toMutableList()
		for (requiredAdjacent in requiredAdjacentBlocks) {
			val match = adjacentBlocks.indexOfFirst { requiredAdjacent.test(it) }
			if (match < 0) return false
			adjacentBlocks.removeAt(match)
		}

		return requiredBlockBehind == null || requiredBlockBehind.test(input.blockBehind)
	}

	/** The most specific recipes are checked first. */
	val specificity: Int
		get() = (if (requiredOnBlock != null) 1000 else 0) + requiredAdjacentBlocks.size * 10 + (if (requiredBlockBehind != null) 1 else 0)

	protected fun writeBlocks(buf: FriendlyByteBuf) {
		buf.writeNullable(requiredOnBlock) { b, ingredient -> ingredient.write(b) }
		buf.writeCollection(requiredAdjacentBlocks) { b, ingredient -> ingredient.write(b) }
		buf.writeNullable(requiredBlockBehind) { b, ingredient -> ingredient.write(b) }
	}

	class Blocks(
		val on: BlockStateIngredient?,
		val adjacent: List<BlockStateIngredient>,
		val behind: BlockStateIngredient?
	)

	companion object {
		fun readBlocks(json: JsonObject): Blocks = Blocks(
			if (json.has("on")) BlockStateIngredient(GsonHelper.getAsString(json, "on")) else null,
			GsonHelper.getAsJsonArray(json, "adjacent", null)?.map { BlockStateIngredient(it.asString) } ?: emptyList(),
			if (json.has("behind")) BlockStateIngredient(GsonHelper.getAsString(json, "behind")) else null
		)

		fun readBlocks(buf: FriendlyByteBuf): Blocks = Blocks(
			buf.readNullable { BlockStateIngredient.read(it) },
			buf.readList { BlockStateIngredient.read(it) },
			buf.readNullable { BlockStateIngredient.read(it) }
		)
	}
}

class WorldInteractionItemRecipe(
	id: ResourceLocation,
	on: BlockStateIngredient?,
	adjacent: List<BlockStateIngredient>,
	behind: BlockStateIngredient?,
	val output: ItemStack
) : WorldInteractionRecipe(id, on, adjacent, behind) {

	override fun getResultItem(registryAccess: RegistryAccess): ItemStack = output.copy()
	override fun getSerializer(): RecipeSerializer<*> = ModRecipeSerializers.WORLD_INTERACTION_ITEM.get()
	override fun getType(): RecipeType<*> = ModRecipeTypes.WORLD_INTERACTION_ITEM.get()

	companion object {
		fun getRecipe(recipeManager: RecipeManager, input: WorldInteractionInput): WorldInteractionItemRecipe? =
			recipeManager.getAllRecipesFor(ModRecipeTypes.WORLD_INTERACTION_ITEM.get())
				.sortedByDescending { it.specificity }
				.firstOrNull { it.matches(input) }
	}

	class Serializer : RecipeSerializer<WorldInteractionItemRecipe> {
		override fun fromJson(id: ResourceLocation, json: JsonObject): WorldInteractionItemRecipe {
			val blocks = WorldInteractionRecipe.readBlocks(json)
			return WorldInteractionItemRecipe(id, blocks.on, blocks.adjacent, blocks.behind, readStack(GsonHelper.getAsJsonObject(json, "output")))
		}

		override fun fromNetwork(id: ResourceLocation, buf: FriendlyByteBuf): WorldInteractionItemRecipe {
			val blocks = WorldInteractionRecipe.readBlocks(buf)
			return WorldInteractionItemRecipe(id, blocks.on, blocks.adjacent, blocks.behind, buf.readItem())
		}

		override fun toNetwork(buf: FriendlyByteBuf, recipe: WorldInteractionItemRecipe) {
			recipe.writeBlocksTo(buf)
			buf.writeItem(recipe.output)
		}
	}

	fun writeBlocksTo(buf: FriendlyByteBuf) = writeBlocks(buf)
}

class WorldInteractionFluidRecipe(
	id: ResourceLocation,
	on: BlockStateIngredient?,
	adjacent: List<BlockStateIngredient>,
	behind: BlockStateIngredient?,
	val output: FluidStack
) : WorldInteractionRecipe(id, on, adjacent, behind) {

	override fun getResultItem(registryAccess: RegistryAccess): ItemStack = ItemStack.EMPTY
	override fun getSerializer(): RecipeSerializer<*> = ModRecipeSerializers.WORLD_INTERACTION_FLUID.get()
	override fun getType(): RecipeType<*> = ModRecipeTypes.WORLD_INTERACTION_FLUID.get()

	companion object {
		fun getRecipe(recipeManager: RecipeManager, input: WorldInteractionInput): WorldInteractionFluidRecipe? =
			recipeManager.getAllRecipesFor(ModRecipeTypes.WORLD_INTERACTION_FLUID.get())
				.sortedByDescending { it.specificity }
				.firstOrNull { it.matches(input) }
	}

	class Serializer : RecipeSerializer<WorldInteractionFluidRecipe> {
		override fun fromJson(id: ResourceLocation, json: JsonObject): WorldInteractionFluidRecipe {
			val blocks = WorldInteractionRecipe.readBlocks(json)
			val outputJson = GsonHelper.getAsJsonObject(json, "output")
			val fluid = ForgeRegistries.FLUIDS.getValue(ResourceLocation(GsonHelper.getAsString(outputJson, "fluid")))
				?: throw IllegalArgumentException("Unknown fluid in $id")
			val output = FluidStack(fluid, GsonHelper.getAsInt(outputJson, "amount", 1000))
			return WorldInteractionFluidRecipe(id, blocks.on, blocks.adjacent, blocks.behind, output)
		}

		override fun fromNetwork(id: ResourceLocation, buf: FriendlyByteBuf): WorldInteractionFluidRecipe {
			val blocks = WorldInteractionRecipe.readBlocks(buf)
			return WorldInteractionFluidRecipe(id, blocks.on, blocks.adjacent, blocks.behind, buf.readFluidStack())
		}

		override fun toNetwork(buf: FriendlyByteBuf, recipe: WorldInteractionFluidRecipe) {
			recipe.writeBlocksTo(buf)
			buf.writeFluidStack(recipe.output)
		}
	}

	fun writeBlocksTo(buf: FriendlyByteBuf) = writeBlocks(buf)
}
