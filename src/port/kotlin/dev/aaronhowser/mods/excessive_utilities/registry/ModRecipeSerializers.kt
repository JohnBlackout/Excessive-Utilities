package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.recipe.KeepPaintbrushRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.CrusherRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.EnchanterRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.ResonatorRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.QedRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.WorldInteractionItemRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.WorldInteractionFluidRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel.ItemAndFluidFuelRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel.MagmaticFuelRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel.SingleItemFuelRecipe
import dev.aaronhowser.mods.excessive_utilities.block.misc.SnowGlobeRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.crafting.DamageGlassCutterRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.crafting.ShapedDivisionRecipe
import dev.aaronhowser.mods.excessive_utilities.recipe.crafting.ShapedUnstableRecipe
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

object ModRecipeSerializers {

	val SERIALIZER_REGISTRY: DeferredRegister<RecipeSerializer<*>> =
		DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, ExcessiveUtilities.MOD_ID)

	val KEEP_PAINTBRUSH: RegistryObject<RecipeSerializer<KeepPaintbrushRecipe>> =
		SERIALIZER_REGISTRY.register("keep_paintbrush") { KeepPaintbrushRecipe.Serializer() }

	val SNOW_GLOBE: RegistryObject<RecipeSerializer<SnowGlobeRecipe>> =
		SERIALIZER_REGISTRY.register("snow_globe") { SnowGlobeRecipe.Serializer() }

	val SHAPED_UNSTABLE: RegistryObject<RecipeSerializer<ShapedUnstableRecipe>> =
		SERIALIZER_REGISTRY.register("shaped_unstable") { ShapedUnstableRecipe.Serializer() }
	val SHAPED_DIVISION: RegistryObject<RecipeSerializer<ShapedDivisionRecipe>> =
		SERIALIZER_REGISTRY.register("shaped_division") { ShapedDivisionRecipe.Serializer() }

	val DAMAGE_GLASS_CUTTER: RegistryObject<RecipeSerializer<DamageGlassCutterRecipe>> =
		SERIALIZER_REGISTRY.register("damage_glass_cutter") { DamageGlassCutterRecipe.Serializer() }

	// Machines
	val CRUSHER: RegistryObject<RecipeSerializer<CrusherRecipe>> =
		SERIALIZER_REGISTRY.register("crusher") { CrusherRecipe.Serializer() }
	val ENCHANTER: RegistryObject<RecipeSerializer<EnchanterRecipe>> =
		SERIALIZER_REGISTRY.register("enchanter") { EnchanterRecipe.Serializer() }
	val RESONATOR: RegistryObject<RecipeSerializer<ResonatorRecipe>> =
		SERIALIZER_REGISTRY.register("resonator") { ResonatorRecipe.Serializer() }
	val QED: RegistryObject<RecipeSerializer<QedRecipe>> =
		SERIALIZER_REGISTRY.register("qed") { QedRecipe.Serializer() }
	val WORLD_INTERACTION_ITEM: RegistryObject<RecipeSerializer<WorldInteractionItemRecipe>> =
		SERIALIZER_REGISTRY.register("world_interaction_item") { WorldInteractionItemRecipe.Serializer() }
	val WORLD_INTERACTION_FLUID: RegistryObject<RecipeSerializer<WorldInteractionFluidRecipe>> =
		SERIALIZER_REGISTRY.register("world_interaction_fluid") { WorldInteractionFluidRecipe.Serializer() }

	// Generator fuels
	val SINGLE_ITEM_FUEL: RegistryObject<RecipeSerializer<SingleItemFuelRecipe>> =
		SERIALIZER_REGISTRY.register("single_item_fuel") { SingleItemFuelRecipe.Serializer() }
	val MAGMATIC_FUEL: RegistryObject<RecipeSerializer<MagmaticFuelRecipe>> =
		SERIALIZER_REGISTRY.register("magmatic_fuel") { MagmaticFuelRecipe.Serializer() }
	val ITEM_AND_FLUID_FUEL: RegistryObject<RecipeSerializer<ItemAndFluidFuelRecipe>> =
		SERIALIZER_REGISTRY.register("item_and_fluid_fuel") { ItemAndFluidFuelRecipe.Serializer() }

}
