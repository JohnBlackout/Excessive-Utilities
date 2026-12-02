package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.ItemStack
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.RegistryObject

object ModCreativeModeTabs {

	val TABS_REGISTRY: DeferredRegister<CreativeModeTab> =
		DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ExcessiveUtilities.MOD_ID)

	val MOD_TAB: RegistryObject<CreativeModeTab> = TABS_REGISTRY.register("creative_tab") {
		CreativeModeTab.builder()
			.title(Component.translatable("itemGroup.${ExcessiveUtilities.MOD_ID}"))
			.icon { ItemStack(ModBlocks.MACHINE_BLOCK.get()) }
			.displayItems { _, output ->
				for (item in ModItems.ITEM_REGISTRY.entries) {
					if (item in ModItems.NOT_YET_IMPLEMENTED) continue
					if (item.id.path in ModItems.NOT_YET_IMPLEMENTED_BLOCK_ITEMS) continue
					output.accept(item.get())
				}
			}
			.build()
	}

}
