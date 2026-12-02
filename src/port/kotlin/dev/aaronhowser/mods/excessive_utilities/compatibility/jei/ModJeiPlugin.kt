package dev.aaronhowser.mods.excessive_utilities.compatibility.jei

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.CrusherRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.EnchanterRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.QedRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.ResonatorRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel.ItemAndFluidFuelRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel.MagmaticFuelRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel.SingleItemFuelRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel.SizedFluidIngredient
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeTypes
import mezz.jei.api.IModPlugin
import mezz.jei.api.JeiPlugin
import mezz.jei.api.constants.VanillaTypes
import mezz.jei.api.forge.ForgeTypes
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder
import mezz.jei.api.gui.drawable.IDrawable
import mezz.jei.api.gui.ingredient.IRecipeSlotsView
import mezz.jei.api.helpers.IGuiHelper
import mezz.jei.api.recipe.IFocusGroup
import mezz.jei.api.recipe.RecipeIngredientRole
import mezz.jei.api.recipe.RecipeType
import mezz.jei.api.recipe.category.IRecipeCategory
import mezz.jei.api.registration.IRecipeCatalystRegistration
import mezz.jei.api.registration.IRecipeCategoryRegistration
import mezz.jei.api.registration.IRecipeRegistration
import mezz.jei.api.registration.ISubtypeRegistration
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.core.RegistryAccess
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Recipe
import net.minecraft.world.level.ItemLike
import net.minecraft.world.level.block.Block
import net.minecraftforge.fluids.FluidStack
import net.minecraftforge.registries.ForgeRegistries

/** JEI pages for the machines and generator fuels (the crafting-table recipe types show up as normal crafting). */
@JeiPlugin
class ModJeiPlugin : IModPlugin {

	override fun getPluginUid(): ResourceLocation = ExcessiveUtilities.modResource("jei_plugin")

	override fun registerItemSubtypes(registration: ISubtypeRegistration) {
		registration.useNbtForSubtypes(
			ModItems.OPINIUM_CORE.get(),
			ModItems.ANGEL_RING.get(),
			ModItems.UNSTABLE_INGOT.get(),
			ModItems.DIVISION_SIGIL.get()
		)
	}

	override fun registerCategories(registration: IRecipeCategoryRegistration) {
		val gui = registration.jeiHelpers.guiHelper
		registration.addRecipeCategories(
			CrusherCategory(gui), EnchanterCategory(gui), ResonatorCategory(gui), QedCategory(gui),
			ItemFuelCategory(gui), FluidFuelCategory(gui), ItemAndFluidFuelCategory(gui)
		)
	}

	override fun registerRecipes(registration: IRecipeRegistration) {
		val recipes = Minecraft.getInstance().level?.recipeManager ?: return
		registration.addRecipes(CRUSHER, recipes.getAllRecipesFor(ModRecipeTypes.CRUSHER.get()))
		registration.addRecipes(ENCHANTER, recipes.getAllRecipesFor(ModRecipeTypes.ENCHANTER.get()))
		registration.addRecipes(RESONATOR, recipes.getAllRecipesFor(ModRecipeTypes.RESONATOR.get()))
		registration.addRecipes(QED, recipes.getAllRecipesFor(ModRecipeTypes.QED.get()))
		registration.addRecipes(ITEM_FUEL, recipes.getAllRecipesFor(ModRecipeTypes.SINGLE_ITEM_FUEL.get()))
		registration.addRecipes(FLUID_FUEL, recipes.getAllRecipesFor(ModRecipeTypes.SINGLE_FLUID_FUEL.get()))
		registration.addRecipes(ITEM_AND_FLUID_FUEL, recipes.getAllRecipesFor(ModRecipeTypes.ITEM_AND_FLUID_FUEL.get()))
	}

	override fun registerRecipeCatalysts(registration: IRecipeCatalystRegistration) {
		registration.addRecipeCatalyst(ItemStack(ModBlocks.CRUSHER.get()), CRUSHER)
		registration.addRecipeCatalyst(ItemStack(ModBlocks.ENCHANTER.get()), ENCHANTER)
		registration.addRecipeCatalyst(ItemStack(ModBlocks.RESONATOR.get()), RESONATOR)
		registration.addRecipeCatalyst(ItemStack(ModBlocks.QED.get()), QED)
		for (type in SingleItemFuelRecipe.GeneratorType.entries) generatorFor(type.id)?.let { registration.addRecipeCatalyst(ItemStack(it), ITEM_FUEL) }
		registration.addRecipeCatalyst(ItemStack(ModBlocks.MAGMATIC_GENERATOR.get()), FLUID_FUEL)
		for (type in ItemAndFluidFuelRecipe.GeneratorType.entries) generatorFor(type.id)?.let { registration.addRecipeCatalyst(ItemStack(it), ITEM_AND_FLUID_FUEL) }
	}

	companion object {
		private fun <T> type(path: String, clazz: Class<T>): RecipeType<T> = RecipeType.create(ExcessiveUtilities.MOD_ID, path, clazz)

		val CRUSHER: RecipeType<CrusherRecipe> = type("crusher", CrusherRecipe::class.java)
		val ENCHANTER: RecipeType<EnchanterRecipe> = type("enchanter", EnchanterRecipe::class.java)
		val RESONATOR: RecipeType<ResonatorRecipe> = type("resonator", ResonatorRecipe::class.java)
		val QED: RecipeType<QedRecipe> = type("qed", QedRecipe::class.java)
		val ITEM_FUEL: RecipeType<SingleItemFuelRecipe> = type("item_fuel", SingleItemFuelRecipe::class.java)
		val FLUID_FUEL: RecipeType<MagmaticFuelRecipe> = type("fluid_fuel", MagmaticFuelRecipe::class.java)
		val ITEM_AND_FLUID_FUEL: RecipeType<ItemAndFluidFuelRecipe> = type("item_and_fluid_fuel", ItemAndFluidFuelRecipe::class.java)

		fun generatorFor(typeId: String): Block? =
			ForgeRegistries.BLOCKS.getValue(ExcessiveUtilities.modResource("${typeId}_generator"))?.takeIf { it != net.minecraft.world.level.block.Blocks.AIR }

		fun fluids(ingredient: SizedFluidIngredient): List<FluidStack> {
			ingredient.fluid?.let { return listOf(FluidStack(it, ingredient.amount)) }
			val tag = ingredient.tag ?: return emptyList()
			return BuiltInRegistries.FLUID.getTag(tag).map { set -> set.map { it.value() } }.orElse(emptyList())
				.filter { it.isSource(it.defaultFluidState()) }
				.map { FluidStack(it, ingredient.amount) }
		}
	}

}

/** Plain category: a blank background, an item icon and lines of text under the slots. */
abstract class SimpleCategory<T>(
	protected val gui: IGuiHelper,
	private val type: RecipeType<T>,
	private val titleKey: String,
	icon: ItemLike,
	width: Int,
	height: Int
) : IRecipeCategory<T> {

	private val background: IDrawable = gui.createBlankDrawable(width, height)
	private val iconDrawable: IDrawable = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, ItemStack(icon))
	protected val slot: IDrawable = gui.slotDrawable

	override fun getRecipeType(): RecipeType<T> = type
	override fun getTitle(): Component = Component.translatable(titleKey)
	@Suppress("OVERRIDE_DEPRECATION")
	override fun getBackground(): IDrawable = background
	override fun getIcon(): IDrawable = iconDrawable

	protected abstract fun lines(recipe: T): List<String>

	override fun draw(recipe: T, recipeSlotsView: IRecipeSlotsView, guiGraphics: GuiGraphics, mouseX: Double, mouseY: Double) {
		val font = Minecraft.getInstance().font
		for ((i, line) in lines(recipe).withIndex()) guiGraphics.drawString(font, line, 0, 22 + i * 10, 0x404040, false)
		guiGraphics.drawString(font, "→", arrowX, 5, 0x404040, false)
	}

	protected open val arrowX: Int = 26

	protected fun IRecipeLayoutBuilder.input(x: Int, y: Int) = addSlot(RecipeIngredientRole.INPUT, x, y).setBackground(slot, -1, -1)
	protected fun IRecipeLayoutBuilder.output(x: Int, y: Int) = addSlot(RecipeIngredientRole.OUTPUT, x, y).setBackground(slot, -1, -1)

	protected fun fe(amount: Int): String = "%,d FE/t".format(amount)
	protected fun seconds(ticks: Int): String = "%.1f s".format(ticks / 20f)

	protected fun <R : Recipe<*>> R.result(): ItemStack = getResultItem(RegistryAccess.EMPTY)
}

class CrusherCategory(gui: IGuiHelper) : SimpleCategory<CrusherRecipe>(gui, ModJeiPlugin.CRUSHER, "block.excessive_utilities.crusher", ModBlocks.CRUSHER.get(), 120, 44) {
	override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: CrusherRecipe, focuses: IFocusGroup) {
		builder.input(1, 1).addIngredients(recipe.ingredient)
		builder.output(46, 1).addItemStack(recipe.getPrimaryOutput())
		val secondary = recipe.getSecondaryOutput()
		if (!secondary.isEmpty) builder.output(66, 1).addItemStack(secondary)
	}

	override fun lines(recipe: CrusherRecipe): List<String> = buildList {
		add("${fe(recipe.fePerTick)}, ${seconds(recipe.ticks)}")
		if (!recipe.getSecondaryOutput().isEmpty) add("2nd: %.0f%%".format(recipe.secondaryChance * 100))
	}
}

class EnchanterCategory(gui: IGuiHelper) : SimpleCategory<EnchanterRecipe>(gui, ModJeiPlugin.ENCHANTER, "block.excessive_utilities.enchanter", ModBlocks.ENCHANTER.get(), 120, 44) {
	override val arrowX: Int = 46

	override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: EnchanterRecipe, focuses: IFocusGroup) {
		builder.input(1, 1).addItemStacks(recipe.leftIngredient.ingredient.items.map { it.copyWithCount(recipe.leftIngredient.count) })
		builder.input(21, 1).addItemStacks(recipe.rightIngredient.ingredient.items.map { it.copyWithCount(recipe.rightIngredient.count) })
		builder.output(66, 1).addItemStack(recipe.output)
	}

	override fun lines(recipe: EnchanterRecipe): List<String> =
		listOf("${fe(recipe.fePerTick)}, ${seconds(recipe.ticks)}", "Enchanting power: %.0f".format(recipe.enchantingPower))
}

class ResonatorCategory(gui: IGuiHelper) : SimpleCategory<ResonatorRecipe>(gui, ModJeiPlugin.RESONATOR, "block.excessive_utilities.resonator", ModBlocks.RESONATOR.get(), 120, 34) {
	override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: ResonatorRecipe, focuses: IFocusGroup) {
		builder.input(1, 1).addIngredients(recipe.ingredient)
		builder.output(46, 1).addItemStack(recipe.result())
	}

	override fun lines(recipe: ResonatorRecipe): List<String> = listOf("%.1f GP".format(recipe.gpCost))
}

class QedCategory(gui: IGuiHelper) : SimpleCategory<QedRecipe>(gui, ModJeiPlugin.QED, "block.excessive_utilities.qed", ModBlocks.QED.get(), 120, 66) {
	override val arrowX: Int = 64

	override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: QedRecipe, focuses: IFocusGroup) {
		val shape = recipe.shape
		for ((i, ingredient) in shape.ingredients.withIndex()) {
			val x = i % shape.width
			val y = i / shape.width
			builder.input(1 + x * 18, 1 + y * 18).addIngredients(ingredient)
		}
		builder.output(84, 1).addItemStack(recipe.result())
	}

	override fun draw(recipe: QedRecipe, recipeSlotsView: IRecipeSlotsView, guiGraphics: GuiGraphics, mouseX: Double, mouseY: Double) {
		val font = Minecraft.getInstance().font
		guiGraphics.drawString(font, "→", arrowX, 5, 0x404040, false)
		guiGraphics.drawString(font, seconds(recipe.crystalTicks), 0, 58, 0x404040, false)
	}

	override fun lines(recipe: QedRecipe): List<String> = emptyList()
}

class ItemFuelCategory(gui: IGuiHelper) : SimpleCategory<SingleItemFuelRecipe>(gui, ModJeiPlugin.ITEM_FUEL, "block.excessive_utilities.ender_generator", ModBlocks.ENDER_GENERATOR.get(), 120, 44) {
	override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: SingleItemFuelRecipe, focuses: IFocusGroup) {
		ModJeiPlugin.generatorFor(recipe.generatorType.id)?.let { builder.addSlot(RecipeIngredientRole.CATALYST, 46, 1).addItemStack(ItemStack(it)) }
		builder.input(1, 1).addIngredients(recipe.ingredient)
	}

	override fun lines(recipe: SingleItemFuelRecipe): List<String> = listOf(fe(recipe.fePerTick), seconds(recipe.duration))
}

class FluidFuelCategory(gui: IGuiHelper) : SimpleCategory<MagmaticFuelRecipe>(gui, ModJeiPlugin.FLUID_FUEL, "block.excessive_utilities.magmatic_generator", ModBlocks.MAGMATIC_GENERATOR.get(), 120, 44) {
	override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: MagmaticFuelRecipe, focuses: IFocusGroup) {
		builder.input(1, 1).addIngredients(ForgeTypes.FLUID_STACK, ModJeiPlugin.fluids(recipe.fluidIngredient))
		builder.addSlot(RecipeIngredientRole.CATALYST, 46, 1).addItemStack(ItemStack(ModBlocks.MAGMATIC_GENERATOR.get()))
	}

	override fun lines(recipe: MagmaticFuelRecipe): List<String> = listOf(fe(recipe.fePerTick), seconds(recipe.duration))
}

class ItemAndFluidFuelCategory(gui: IGuiHelper) : SimpleCategory<ItemAndFluidFuelRecipe>(gui, ModJeiPlugin.ITEM_AND_FLUID_FUEL, "block.excessive_utilities.slimy_generator", ModBlocks.SLIMY_GENERATOR.get(), 120, 44) {
	override val arrowX: Int = 46

	override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: ItemAndFluidFuelRecipe, focuses: IFocusGroup) {
		builder.input(1, 1).addIngredients(recipe.itemIngredient)
		builder.input(21, 1).addIngredients(ForgeTypes.FLUID_STACK, ModJeiPlugin.fluids(recipe.fluidIngredient))
		ModJeiPlugin.generatorFor(recipe.generatorType.id)?.let { builder.addSlot(RecipeIngredientRole.CATALYST, 66, 1).addItemStack(ItemStack(it)) }
	}

	override fun lines(recipe: ItemAndFluidFuelRecipe): List<String> = listOf(fe(recipe.fePerTick), seconds(recipe.duration))
}
