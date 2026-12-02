package dev.aaronhowser.mods.excessive_utilities.client

import net.minecraft.world.level.material.Fluid
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions

/**
 * A colour for a fluid, for tinting the Drums. Fluids like water have a tint colour; fluids whose texture is
 * already coloured (lava) report white, so the map colour of their block is used instead.
 */
object FluidColors {

	private const val WHITE = 0xFFFFFFFF.toInt()
	private val cache: MutableMap<Fluid, Int> = HashMap()

	fun get(fluid: Fluid): Int = cache.getOrPut(fluid) { compute(fluid) }

	private fun compute(fluid: Fluid): Int {
		val tint = IClientFluidTypeExtensions.of(fluid).tintColor
		if (tint != WHITE) return tint

		@Suppress("DEPRECATION")
		val mapColor = fluid.defaultFluidState().createLegacyBlock().block.defaultMapColor().col
		return if (mapColor == 0) WHITE else (0xFF000000.toInt() or mapColor)
	}

}
