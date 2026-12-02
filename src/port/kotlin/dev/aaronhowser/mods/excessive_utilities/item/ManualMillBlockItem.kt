package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.excessive_utilities.client.render.ManualMillItemRenderer
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer
import net.minecraft.world.item.BlockItem
import net.minecraft.world.level.block.Block
import net.minecraftforge.client.extensions.common.IClientItemExtensions
import java.util.function.Consumer

/** The Manual Mill's item is drawn by a renderer (its model is builtin/entity), to show the turning gear. */
class ManualMillBlockItem(block: Block, properties: Properties) : BlockItem(block, properties) {

	override fun initializeClient(consumer: Consumer<IClientItemExtensions>) {
		consumer.accept(object : IClientItemExtensions {
			override fun getCustomRenderer(): BlockEntityWithoutLevelRenderer = ManualMillItemRenderer.INSTANCE
		})
	}

}
