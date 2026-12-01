package dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel

import com.google.gson.JsonObject
import net.minecraft.core.registries.Registries
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.TagKey
import net.minecraft.util.GsonHelper
import net.minecraft.world.level.material.Fluid
import net.minecraftforge.fluids.FluidStack
import net.minecraftforge.registries.ForgeRegistries

/**
 * Stand-in for NeoForge's SizedFluidIngredient, which Forge 1.20.1 does not have.
 *
 * JSON: `{"tag": "minecraft:lava", "amount": 250}` or `{"fluid": "minecraft:water", "amount": 1000}`.
 */
class SizedFluidIngredient private constructor(
	val tag: TagKey<Fluid>?,
	val fluid: Fluid?,
	val amount: Int
) {

	/** True if the stack is the right fluid and has at least [amount]. */
	fun test(stack: FluidStack): Boolean = matchesFluid(stack) && stack.amount >= amount

	/** True if the stack is the right fluid, whatever its amount. */
	fun matchesFluid(stack: FluidStack): Boolean {
		if (stack.isEmpty) return false
		val stackFluid = stack.fluid
		if (tag != null) return stackFluid.`is`(tag)
		return fluid != null && stackFluid.isSame(fluid)
	}

	fun amount(): Int = amount

	fun toNetwork(buf: FriendlyByteBuf) {
		buf.writeBoolean(tag != null)
		if (tag != null) {
			buf.writeResourceLocation(tag.location)
		} else {
			buf.writeResourceLocation(ForgeRegistries.FLUIDS.getKey(fluid!!)!!)
		}
		buf.writeVarInt(amount)
	}

	companion object {
		fun fromJson(json: JsonObject): SizedFluidIngredient {
			val amount = GsonHelper.getAsInt(json, "amount", 1000)
			if (json.has("tag")) {
				val tag = TagKey.create(Registries.FLUID, ResourceLocation(GsonHelper.getAsString(json, "tag")))
				return SizedFluidIngredient(tag, null, amount)
			}
			val id = ResourceLocation(GsonHelper.getAsString(json, "fluid"))
			val fluid = ForgeRegistries.FLUIDS.getValue(id)
				?: throw IllegalArgumentException("Unknown fluid $id")
			return SizedFluidIngredient(null, fluid, amount)
		}

		fun fromNetwork(buf: FriendlyByteBuf): SizedFluidIngredient {
			val isTag = buf.readBoolean()
			val id = buf.readResourceLocation()
			val amount = buf.readVarInt()
			return if (isTag) {
				SizedFluidIngredient(TagKey.create(Registries.FLUID, id), null, amount)
			} else {
				SizedFluidIngredient(null, ForgeRegistries.FLUIDS.getValue(id), amount)
			}
		}
	}

}
