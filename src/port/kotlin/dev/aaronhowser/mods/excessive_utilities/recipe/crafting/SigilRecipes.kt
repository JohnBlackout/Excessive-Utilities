package dev.aaronhowser.mods.excessive_utilities.recipe.crafting

import com.google.gson.JsonObject
import dev.aaronhowser.mods.excessive_utilities.item.misc.DivisionSigilItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.UnstableIngotItem
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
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
import net.minecraft.world.level.Level

/** Shaped recipe with Unstable Ingots: never takes autocrafted ones, and may need stable or counting-down ones. */
class ShapedUnstableRecipe(base: ShapedRecipe, val requiredStability: Stability) : ShapedRecipe(
	base.id, base.group, base.category(), base.width, base.height, base.ingredients, base.getResultItem(RegistryAccess.EMPTY)
) {

	override fun matches(container: CraftingContainer, level: Level): Boolean {
		for (i in 0 until container.containerSize) {
			val stack = container.getItem(i)
			if (!stack.`is`(ModItems.UNSTABLE_INGOT.get())) continue
			if (UnstableIngotItem.isCheesed(stack) || !requiredStability.accepts(stack)) return false
		}
		return super.matches(container, level)
	}

	override fun getSerializer(): RecipeSerializer<*> = ModRecipeSerializers.SHAPED_UNSTABLE.get()

	enum class Stability(val id: String) {
		STABLE("stable"), UNSTABLE("unstable"), EITHER("either");

		fun accepts(stack: ItemStack): Boolean = when (this) {
			STABLE -> UnstableIngotItem.isStable(stack)
			UNSTABLE -> UnstableIngotItem.isUnstableAndCountingDown(stack)
			EITHER -> !UnstableIngotItem.isCheesed(stack)
		}

		companion object {
			fun of(id: String): Stability = entries.firstOrNull { it.id == id } ?: EITHER
		}
	}

	class Serializer : RecipeSerializer<ShapedUnstableRecipe> {
		override fun fromJson(id: ResourceLocation, json: JsonObject): ShapedUnstableRecipe =
			ShapedUnstableRecipe(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json), Stability.of(GsonHelper.getAsString(json, "stability", "either") ?: "either"))

		override fun fromNetwork(id: ResourceLocation, buf: FriendlyByteBuf): ShapedUnstableRecipe {
			val stability = buf.readEnum(Stability::class.java)
			return ShapedUnstableRecipe(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf)!!, stability)
		}

		override fun toNetwork(buf: FriendlyByteBuf, recipe: ShapedUnstableRecipe) {
			buf.writeEnum(recipe.requiredStability)
			RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe)
		}
	}

}

/** Shaped recipe with a Division Sigil: uses one charge (an inverted sigil has endless charges) and gives the sigil back. */
class ShapedDivisionRecipe(base: ShapedRecipe, val requiredInversion: Inversion) : ShapedRecipe(
	base.id, base.group, base.category(), base.width, base.height, base.ingredients, base.getResultItem(RegistryAccess.EMPTY)
) {

	override fun matches(container: CraftingContainer, level: Level): Boolean {
		for (i in 0 until container.containerSize) {
			val stack = container.getItem(i)
			if (!stack.`is`(ModItems.DIVISION_SIGIL.get())) continue
			val inverted = DivisionSigilItem.isInverted(stack)
			if (!requiredInversion.matches(inverted)) return false
			if (!inverted && DivisionSigilItem.getRemainingUses(stack) <= 0) return false
		}
		return super.matches(container, level)
	}

	override fun getRemainingItems(container: CraftingContainer): NonNullList<ItemStack> {
		val list = super.getRemainingItems(container)
		for (i in 0 until container.containerSize) {
			val stack = container.getItem(i)
			if (!stack.`is`(ModItems.DIVISION_SIGIL.get())) continue

			val copy = stack.copy()
			if (!DivisionSigilItem.isInverted(copy)) {
				DivisionSigilItem.setRemainingUses(copy, DivisionSigilItem.getRemainingUses(copy) - 1)
			}
			list[i] = copy
			break
		}
		return list
	}

	override fun getSerializer(): RecipeSerializer<*> = ModRecipeSerializers.SHAPED_DIVISION.get()

	enum class Inversion(val id: String) {
		INVERTED("inverted"), UNINVERTED("uninverted"), EITHER("either");

		fun matches(isInverted: Boolean): Boolean = when (this) {
			INVERTED -> isInverted
			UNINVERTED -> !isInverted
			EITHER -> true
		}

		companion object {
			fun of(id: String): Inversion = entries.firstOrNull { it.id == id } ?: EITHER
		}
	}

	class Serializer : RecipeSerializer<ShapedDivisionRecipe> {
		override fun fromJson(id: ResourceLocation, json: JsonObject): ShapedDivisionRecipe =
			ShapedDivisionRecipe(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json), Inversion.of(GsonHelper.getAsString(json, "inversion", "either") ?: "either"))

		override fun fromNetwork(id: ResourceLocation, buf: FriendlyByteBuf): ShapedDivisionRecipe {
			val inversion = buf.readEnum(Inversion::class.java)
			return ShapedDivisionRecipe(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf)!!, inversion)
		}

		override fun toNetwork(buf: FriendlyByteBuf, recipe: ShapedDivisionRecipe) {
			buf.writeEnum(recipe.requiredInversion)
			RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe)
		}
	}

}

/** Shaped recipe that damages the Glass Cutter by one instead of using it up (Ender Shards from pearls). */
class DamageGlassCutterRecipe(base: ShapedRecipe) : ShapedRecipe(
	base.id, base.group, base.category(), base.width, base.height, base.ingredients, base.getResultItem(RegistryAccess.EMPTY)
) {

	override fun getRemainingItems(container: CraftingContainer): NonNullList<ItemStack> {
		val list = super.getRemainingItems(container)
		for (i in 0 until container.containerSize) {
			val stack = container.getItem(i)
			if (!stack.`is`(ModItems.GLASS_CUTTER.get())) continue
			val nextDamage = stack.damageValue + 1
			if (nextDamage < stack.maxDamage) {
				val copy = stack.copy()
				copy.damageValue = nextDamage
				list[i] = copy
			}
			break
		}
		return list
	}

	override fun getSerializer(): RecipeSerializer<*> = ModRecipeSerializers.DAMAGE_GLASS_CUTTER.get()

	class Serializer : RecipeSerializer<DamageGlassCutterRecipe> {
		override fun fromJson(id: ResourceLocation, json: JsonObject): DamageGlassCutterRecipe =
			DamageGlassCutterRecipe(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json))

		override fun fromNetwork(id: ResourceLocation, buf: FriendlyByteBuf): DamageGlassCutterRecipe =
			DamageGlassCutterRecipe(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf)!!)

		override fun toNetwork(buf: FriendlyByteBuf, recipe: DamageGlassCutterRecipe) =
			RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe)
	}

}
