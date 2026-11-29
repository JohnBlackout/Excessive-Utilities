package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.recipe.KeepPaintbrushRecipe
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

object ModRecipeSerializers {

	val SERIALIZER_REGISTRY: DeferredRegister<RecipeSerializer<*>> =
		DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, ExcessiveUtilities.MOD_ID)

	val KEEP_PAINTBRUSH: RegistryObject<RecipeSerializer<KeepPaintbrushRecipe>> =
		SERIALIZER_REGISTRY.register("keep_paintbrush") { KeepPaintbrushRecipe.Serializer() }

}
