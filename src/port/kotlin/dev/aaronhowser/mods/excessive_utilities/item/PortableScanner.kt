package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.tell
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.UseOnContext

//TODO: Open a menu instead
class PortableScanner(properties: Properties) : Item(properties) {

	override fun interactLivingEntity(
		stack: ItemStack,
		player: Player,
		interactionTarget: LivingEntity,
		usedHand: InteractionHand
	): InteractionResult {
		val entityTag = CompoundTag()
		interactionTarget.save(entityTag)

		for (key in entityTag.allKeys) {
			player.tell("$key: ${entityTag.get(key)}")
		}

		return InteractionResult.SUCCESS
	}

	override fun useOn(context: UseOnContext): InteractionResult {
		val player = context.player ?: return InteractionResult.PASS
		val level = context.level
		if (level.isClientSide) return InteractionResult.SUCCESS

		val blockPos = context.clickedPos
		player.tell(level.getBlockState(blockPos).toString())

		val blockEntity = level.getBlockEntity(blockPos)
		if (blockEntity != null) {
			val tag = blockEntity.saveWithoutMetadata()
			for (key in tag.allKeys) {
				player.tell("$key: ${tag.get(key)}")
			}
		}

		return InteractionResult.SUCCESS
	}

}
