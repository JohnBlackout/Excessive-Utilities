package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.aaron.registry.AaronMenuTypesRegistry
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.menu.single_item_generator.SingleItemGeneratorMenu
import dev.aaronhowser.mods.excessive_utilities.menu.single_item_generator.SingleItemGeneratorScreen
import net.minecraft.client.gui.screens.MenuScreens
import net.minecraft.world.inventory.MenuType
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries

object ModMenuTypes : AaronMenuTypesRegistry() {

	val MENU_TYPE_REGISTRY: DeferredRegister<MenuType<*>> =
		DeferredRegister.create(ForgeRegistries.MENU_TYPES, ExcessiveUtilities.MOD_ID)

	override fun getMenuTypeRegistry(): DeferredRegister<MenuType<*>> = MENU_TYPE_REGISTRY

	val SINGLE_ITEM_GENERATOR = register("single_item_generator") { id, inventory ->
		SingleItemGeneratorMenu(id, inventory)
	}

	override fun registerScreens(event: FMLClientSetupEvent) {
		event.enqueueWork {
			MenuScreens.register(SINGLE_ITEM_GENERATOR.get()) { menu, inventory, title ->
				SingleItemGeneratorScreen(menu, inventory, title)
			}
		}
	}

}
