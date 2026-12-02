package dev.aaronhowser.mods.excessive_utilities.block_entity.machine

import dev.aaronhowser.mods.excessive_utilities.block.machine.EUFurnaceBlock
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.world.SimpleContainer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.item.crafting.SmeltingRecipe
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BooleanProperty

/** An electric furnace: smelts with FE instead of fuel. */
class EUFurnaceBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : SimpleMachineBlockEntity(ModBlockEntityTypes.FURNACE.get(), pos, blockState) {

	override val litProperty: BooleanProperty = EUFurnaceBlock.LIT

	override fun isValidInput(stack: ItemStack): Boolean {
		val level = level ?: return false
		return findRecipe(level, stack) != null
	}

	override fun getFePerTick(): Int = ServerConfig.CONFIG.furnaceFePerTick.get()
	override fun getRecipeDuration(): Int = ServerConfig.CONFIG.furnaceTicksPerRecipe.get()

	private var recipeCache: SmeltingRecipe? = null

	private fun findRecipe(level: Level, stack: ItemStack): SmeltingRecipe? {
		if (stack.isEmpty) return null
		val input = SimpleContainer(stack)

		val cache = recipeCache
		if (cache != null && cache.matches(input, level)) return cache

		val recipe = level.recipeManager.getRecipeFor(RecipeType.SMELTING, input, level).orElse(null)
		recipeCache = recipe
		return recipe
	}

	override fun getResult(level: Level, input: ItemStack): ItemStack {
		val recipe = findRecipe(level, input) ?: return ItemStack.EMPTY
		return recipe.assemble(SimpleContainer(input), level.registryAccess())
	}

}
