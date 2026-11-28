package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.excessive_utilities.client.render.bewlr.TesseractBEWLR
import net.minecraft.world.item.Item
import net.minecraftforge.client.extensions.common.IClientItemExtensions
import java.util.function.Consumer

// In 1.20.1 Forge the custom item renderer is attached from the Item class itself.
class TesseractItem(properties: Item.Properties = Item.Properties()) : Item(properties) {

	override fun initializeClient(consumer: Consumer<IClientItemExtensions>) {
		consumer.accept(TesseractBEWLR.ClientItemExtensions)
	}

}
