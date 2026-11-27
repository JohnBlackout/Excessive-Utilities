package dev.aaronhowser.mods.excessive_utilities

import dev.aaronhowser.mods.excessive_utilities.registry.ModRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraftforge.fml.common.Mod
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import thedarkcolour.kotlinforforge.forge.MOD_BUS

// Port of the 1.21.1 NeoForge entry point. Config screens and configs come back in a later part.
@Mod(ExcessiveUtilities.MOD_ID)
object ExcessiveUtilities {

	const val MOD_ID = "excessive_utilities"

	@JvmField
	val LOGGER: Logger = LogManager.getLogger(MOD_ID)

	fun modResource(path: String): ResourceLocation = ResourceLocation(MOD_ID, path)

	init {
		ModRegistries.register(MOD_BUS)
	}

}
