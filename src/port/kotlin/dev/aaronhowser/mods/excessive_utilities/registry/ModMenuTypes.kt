package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.aaron.registry.AaronMenuTypesRegistry
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.menu.crusher.CrusherMenu
import dev.aaronhowser.mods.excessive_utilities.menu.single_slot.SingleSlotMenu
import dev.aaronhowser.mods.excessive_utilities.menu.single_slot.SingleSlotScreen
import dev.aaronhowser.mods.excessive_utilities.menu.crusher.CrusherScreen
import dev.aaronhowser.mods.excessive_utilities.menu.enchanter.EnchanterMenu
import dev.aaronhowser.mods.excessive_utilities.menu.enchanter.EnchanterScreen
import dev.aaronhowser.mods.excessive_utilities.menu.resonator.ResonatorMenu
import dev.aaronhowser.mods.excessive_utilities.menu.resonator.ResonatorScreen
import dev.aaronhowser.mods.excessive_utilities.menu.qed.QedMenu
import dev.aaronhowser.mods.excessive_utilities.menu.mechanical.MechanicalMinerMenu
import dev.aaronhowser.mods.excessive_utilities.menu.mechanical.MechanicalMinerScreen
import dev.aaronhowser.mods.excessive_utilities.menu.mechanical.MechanicalUserMenu
import dev.aaronhowser.mods.excessive_utilities.menu.mechanical.MechanicalUserScreen
import dev.aaronhowser.mods.excessive_utilities.menu.qed.QedScreen
import dev.aaronhowser.mods.excessive_utilities.menu.simple_machine.SimpleMachineMenu
import dev.aaronhowser.mods.excessive_utilities.menu.simple_machine.SimpleMachineScreen
import dev.aaronhowser.mods.excessive_utilities.menu.item_fluid_generator.ItemFluidGeneratorMenu
import dev.aaronhowser.mods.excessive_utilities.menu.item_fluid_generator.ItemFluidGeneratorScreen
import dev.aaronhowser.mods.excessive_utilities.menu.single_fluid_generator.SingleFluidGeneratorMenu
import dev.aaronhowser.mods.excessive_utilities.menu.single_fluid_generator.SingleFluidGeneratorScreen
import dev.aaronhowser.mods.excessive_utilities.menu.single_item_generator.SingleItemGeneratorMenu
import dev.aaronhowser.mods.excessive_utilities.menu.single_item_generator.SingleItemGeneratorScreen
import net.minecraft.client.gui.screens.MenuScreens
import dev.aaronhowser.mods.excessive_utilities.menu.quarry.QuantumQuarryMenu
import dev.aaronhowser.mods.excessive_utilities.menu.quarry.QuantumQuarryScreen
import dev.aaronhowser.mods.excessive_utilities.menu.ender.EnderPorcupineMenu
import dev.aaronhowser.mods.excessive_utilities.menu.ender.EnderPorcupineScreen
import dev.aaronhowser.mods.excessive_utilities.menu.FlatTransferNodeMenu
import dev.aaronhowser.mods.excessive_utilities.menu.FlatTransferNodeScreen
import dev.aaronhowser.mods.excessive_utilities.menu.ender_frequency.EnderFrequencyMenu
import dev.aaronhowser.mods.excessive_utilities.menu.ender_frequency.EnderFrequencyScreen
import dev.aaronhowser.mods.excessive_utilities.menu.filter.FilterMenu
import dev.aaronhowser.mods.excessive_utilities.menu.filter.FilterScreen
import dev.aaronhowser.mods.excessive_utilities.menu.transfer_node.TransferNodeMenu
import dev.aaronhowser.mods.excessive_utilities.menu.transfer_node.TransferNodeScreen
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

	// Machines (stage 2.3)
	val SIMPLE_MACHINE: RegistryObject<MenuType<SimpleMachineMenu>> = register("simple_machine") { id, inventory -> SimpleMachineMenu(id, inventory) }
	val CRUSHER: RegistryObject<MenuType<CrusherMenu>> = register("crusher") { id, inventory -> CrusherMenu(id, inventory) }
	val ENCHANTER: RegistryObject<MenuType<EnchanterMenu>> = register("enchanter") { id, inventory -> EnchanterMenu(id, inventory) }
	val RESONATOR: RegistryObject<MenuType<ResonatorMenu>> = register("resonator") { id, inventory -> ResonatorMenu(id, inventory) }
	val QED: RegistryObject<MenuType<QedMenu>> = register("qed") { id, inventory -> QedMenu(id, inventory) }
	val MECHANICAL_MINER: RegistryObject<MenuType<MechanicalMinerMenu>> = register("mechanical_miner") { id, inventory -> MechanicalMinerMenu(id, inventory) }
	val MECHANICAL_USER: RegistryObject<MenuType<MechanicalUserMenu>> = register("mechanical_user") { id, inventory -> MechanicalUserMenu(id, inventory) }

	val QUANTUM_QUARRY: RegistryObject<MenuType<QuantumQuarryMenu>> = register("quantum_quarry") { id, inventory -> QuantumQuarryMenu(id, inventory) }
	val ENDER_PORCUPINE: RegistryObject<MenuType<EnderPorcupineMenu>> = register("ender_porcupine") { id, inventory -> EnderPorcupineMenu(id, inventory) }

	// Logistics (stage 2.6)
	val ITEM_TRANSFER_NODE: RegistryObject<MenuType<TransferNodeMenu>> = MENU_TYPE_REGISTRY.register("item_transfer_node") {
		IForgeMenuType.create<TransferNodeMenu> { id, inventory, _ -> TransferNodeMenu.client(TransferNodeMenu.Kind.ITEM, id, inventory) }
	}
	val FLUID_TRANSFER_NODE: RegistryObject<MenuType<TransferNodeMenu>> = MENU_TYPE_REGISTRY.register("fluid_transfer_node") {
		IForgeMenuType.create<TransferNodeMenu> { id, inventory, _ -> TransferNodeMenu.client(TransferNodeMenu.Kind.FLUID, id, inventory) }
	}
	val ENERGY_TRANSFER_NODE: RegistryObject<MenuType<TransferNodeMenu>> = MENU_TYPE_REGISTRY.register("energy_transfer_node") {
		IForgeMenuType.create<TransferNodeMenu> { id, inventory, _ -> TransferNodeMenu.client(TransferNodeMenu.Kind.ENERGY, id, inventory) }
	}
	val ITEM_FILTER: RegistryObject<MenuType<FilterMenu>> = MENU_TYPE_REGISTRY.register("item_filter") {
		IForgeMenuType.create<FilterMenu> { id, inventory, data -> FilterMenu.fromNetwork(id, inventory, data) }
	}
	val FLUID_FILTER: RegistryObject<MenuType<FilterMenu>> = MENU_TYPE_REGISTRY.register("fluid_filter") {
		IForgeMenuType.create<FilterMenu> { id, inventory, data -> FilterMenu.fromNetwork(id, inventory, data) }
	}
	val ENDER_FREQUENCY: RegistryObject<MenuType<EnderFrequencyMenu>> = MENU_TYPE_REGISTRY.register("ender_frequency") {
		IForgeMenuType.create<EnderFrequencyMenu> { id, inventory, data -> EnderFrequencyMenu.fromNetwork(id, inventory, data) }
	}
	val FLAT_TRANSFER_NODE: RegistryObject<MenuType<FlatTransferNodeMenu>> = MENU_TYPE_REGISTRY.register("flat_transfer_node") {
		IForgeMenuType.create<FlatTransferNodeMenu> { id, inventory, data -> FlatTransferNodeMenu.fromNetwork(id, inventory, data) }
	}

	val SINGLE_SLOT: RegistryObject<MenuType<SingleSlotMenu>> = register("single_slot") { id, inventory -> SingleSlotMenu(id, inventory) }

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
			MenuScreens.register(SINGLE_SLOT.get()) { menu, inventory, title -> SingleSlotScreen(menu, inventory, title) }
			MenuScreens.register(SIMPLE_MACHINE.get()) { menu, inventory, title -> SimpleMachineScreen(menu, inventory, title) }
			MenuScreens.register(CRUSHER.get()) { menu, inventory, title -> CrusherScreen(menu, inventory, title) }
			MenuScreens.register(ENCHANTER.get()) { menu, inventory, title -> EnchanterScreen(menu, inventory, title) }
			MenuScreens.register(RESONATOR.get()) { menu, inventory, title -> ResonatorScreen(menu, inventory, title) }
			MenuScreens.register(QED.get()) { menu, inventory, title -> QedScreen(menu, inventory, title) }
			MenuScreens.register(MECHANICAL_MINER.get()) { menu, inventory, title -> MechanicalMinerScreen(menu, inventory, title) }
			MenuScreens.register(MECHANICAL_USER.get()) { menu, inventory, title -> MechanicalUserScreen(menu, inventory, title) }
			MenuScreens.register(ITEM_TRANSFER_NODE.get()) { menu, inventory, title -> TransferNodeScreen(menu, inventory, title) }
			MenuScreens.register(FLUID_TRANSFER_NODE.get()) { menu, inventory, title -> TransferNodeScreen(menu, inventory, title) }
			MenuScreens.register(ENERGY_TRANSFER_NODE.get()) { menu, inventory, title -> TransferNodeScreen(menu, inventory, title) }
			MenuScreens.register(ITEM_FILTER.get()) { menu, inventory, title -> FilterScreen(menu, inventory, title) }
			MenuScreens.register(FLUID_FILTER.get()) { menu, inventory, title -> FilterScreen(menu, inventory, title) }
			MenuScreens.register(ENDER_FREQUENCY.get()) { menu, inventory, title -> EnderFrequencyScreen(menu, inventory, title) }
			MenuScreens.register(FLAT_TRANSFER_NODE.get()) { menu, inventory, title -> FlatTransferNodeScreen(menu, inventory, title) }
			MenuScreens.register(QUANTUM_QUARRY.get()) { menu, inventory, title -> QuantumQuarryScreen(menu, inventory, title) }
			MenuScreens.register(ENDER_PORCUPINE.get()) { menu, inventory, title -> EnderPorcupineScreen(menu, inventory, title) }
		}
	}

}
