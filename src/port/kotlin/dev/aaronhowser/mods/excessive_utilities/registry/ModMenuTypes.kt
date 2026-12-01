package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.aaron.registry.AaronMenuTypesRegistry
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.menu.item_fluid_generator.ItemFluidGeneratorMenu
import dev.aaronhowser.mods.excessive_utilities.menu.item_fluid_generator.ItemFluidGeneratorScreen
import dev.aaronhowser.mods.excessive_utilities.menu.single_fluid_generator.SingleFluidGeneratorMenu
import dev.aaronhowser.mods.excessive_utilities.menu.single_fluid_generator.SingleFluidGeneratorScreen
import dev.aaronhowser.mods.excessive_utilities.menu.single_item_generator.SingleItemGeneratorMenu
import dev.aaronhowser.mods.excessive_utilities.menu.single_item_generator.SingleItemGeneratorScreen
import net.minecraft.client.gui.screens.MenuScreens
import net.minecraft.world.inventory.MenuType
import net.minecraftforge.common.extensions.IForgeMenuType
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

object ModMenuTypes : AaronMenuTypesRegistry() {

	val MENU_TYPE_REGISTRY: DeferredRegister<MenuType<*>> =
		DeferredRegister.create(ForgeRegistries.MENU_TYPES, ExcessiveUtilities.MOD_ID)

	override fun getMenuTypeRegistry(): DeferredRegister<MenuType<*>> = MENU_TYPE_REGISTRY

	val SINGLE_ITEM_GENERATOR = register("single_item_generator") { id, inventory ->
		SingleItemGeneratorMenu(id, inventory)
	}

	// These read the block position sent by the server, to show the tank of the block entity.
	val SINGLE_FLUID_GENERATOR: RegistryObject<MenuType<SingleFluidGeneratorMenu>> =
		MENU_TYPE_REGISTRY.register("single_fluid_generator") {
			IForgeMenuType.create<SingleFluidGeneratorMenu> { id, inventory, data -> SingleFluidGeneratorMenu.fromNetwork(id, inventory, data) }
		}
	val ITEM_FLUID_GENERATOR: RegistryObject<MenuType<ItemFluidGeneratorMenu>> =
		MENU_TYPE_REGISTRY.register("item_fluid_generator") {
			IForgeMenuType.create<ItemFluidGeneratorMenu> { id, inventory, data -> ItemFluidGeneratorMenu.fromNetwork(id, inventory, data) }
		}

	override fun registerScreens(event: FMLClientSetupEvent) {
		event.enqueueWork {
			MenuScreens.register(SINGLE_ITEM_GENERATOR.get()) { menu, inventory, title ->
				SingleItemGeneratorScreen(menu, inventory, title)
			}
			MenuScreens.register(SINGLE_FLUID_GENERATOR.get()) { menu, inventory, title ->
				SingleFluidGeneratorScreen(menu, inventory, title)
			}
			MenuScreens.register(ITEM_FLUID_GENERATOR.get()) { menu, inventory, title ->
				ItemFluidGeneratorScreen(menu, inventory, title)
			}
		}
	}

}
