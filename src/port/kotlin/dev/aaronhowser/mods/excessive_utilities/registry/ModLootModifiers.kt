package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.loot.AddTableModifier
import com.mojang.serialization.Codec
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.loot.ToolDropsModifier
import net.minecraftforge.common.loot.IGlobalLootModifier
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

object ModLootModifiers {

	val LOOT_MODIFIER_REGISTRY: DeferredRegister<Codec<out IGlobalLootModifier>> =
		DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ExcessiveUtilities.MOD_ID)

	val TOOL_DROPS: RegistryObject<Codec<ToolDropsModifier>> =
		LOOT_MODIFIER_REGISTRY.register("tool_drops") { ToolDropsModifier.CODEC }

	val ADD_TABLE: RegistryObject<Codec<AddTableModifier>> =
		LOOT_MODIFIER_REGISTRY.register("add_table") { AddTableModifier.CODEC }

}
