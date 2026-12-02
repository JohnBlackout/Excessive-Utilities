package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.excessive_utilities.entity.FlatTransferNodeEntity
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.Item
import net.minecraft.world.item.context.UseOnContext

/** Placed on a face of an inventory (or tank); moves its contents out of that face. */
class FlatTransferNodeItem(
	properties: Properties,
	val isItemNode: Boolean
) : Item(properties) {

	override fun useOn(context: UseOnContext): InteractionResult {
		val level = context.level
		if (level is ServerLevel) {
			val node = FlatTransferNodeEntity.place(level, context.clickedPos, context.clickedFace, isItemNode)
			if (node != null) {
				if (context.player?.abilities?.instabuild != true) context.itemInHand.shrink(1)
				return InteractionResult.SUCCESS
			}
			return InteractionResult.PASS
		}
		return InteractionResult.sidedSuccess(true)
	}

}
