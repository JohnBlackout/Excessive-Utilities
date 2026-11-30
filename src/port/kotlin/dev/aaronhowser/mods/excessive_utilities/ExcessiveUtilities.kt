package dev.aaronhowser.mods.excessive_utilities

import dev.aaronhowser.mods.excessive_utilities.client.ClientEvents
import dev.aaronhowser.mods.excessive_utilities.config.ClientConfig
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.event.CommonEvents
import dev.aaronhowser.mods.excessive_utilities.packet.ModPacketHandler
import dev.aaronhowser.mods.excessive_utilities.registry.ModRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.fml.ModLoadingContext
import net.minecraftforge.fml.common.Mod
import net.minecraftforge.fml.config.ModConfig
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import thedarkcolour.kotlinforforge.forge.FORGE_BUS
import thedarkcolour.kotlinforforge.forge.MOD_BUS
import thedarkcolour.kotlinforforge.forge.runWhenOn

// Port of the 1.21.1 NeoForge entry point. Config screens come back in a later part.
@Mod(ExcessiveUtilities.MOD_ID)
object ExcessiveUtilities {

	const val MOD_ID = "excessive_utilities"

	@JvmField
	val LOGGER: Logger = LogManager.getLogger(MOD_ID)

	fun modResource(path: String): ResourceLocation = ResourceLocation(MOD_ID, path)

	init {
		val context = ModLoadingContext.get()
		context.registerConfig(ModConfig.Type.SERVER, ServerConfig.CONFIG_SPEC)
		context.registerConfig(ModConfig.Type.CLIENT, ClientConfig.CONFIG_SPEC)

		ModRegistries.register(MOD_BUS)
		CommonEvents.registerModBus(MOD_BUS)
		MOD_BUS.addListener { event: FMLCommonSetupEvent -> ModPacketHandler.registerPackets(event) }
		CommonEvents.registerForgeBus(FORGE_BUS)

		runWhenOn(Dist.CLIENT) {
			ClientEvents.register(MOD_BUS)
			ClientEvents.registerForgeBus(FORGE_BUS)
		}
	}

}
