package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.effect.DoomEffect
import net.minecraft.world.effect.MobEffect
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

object ModMobEffects {

	val EFFECT_REGISTRY: DeferredRegister<MobEffect> =
		DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ExcessiveUtilities.MOD_ID)

	// Only Doom so far, for the Death Generator. The other effects come with the items that use them.
	val DOOM: RegistryObject<DoomEffect> = EFFECT_REGISTRY.register("doom") { DoomEffect() }

}
