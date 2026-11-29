package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import net.minecraft.core.BlockPos
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.DiggerItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Tier
import net.minecraft.world.item.Tiers
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState

class SickleItem(private val tier: Tier, properties: Properties) :
	DiggerItem(0f, -3f, tier, ModBlockTags.SICKLE_MINEABLE, properties) {

	private val radius: Int = when (tier) {
		Tiers.WOOD -> 1
		Tiers.STONE -> 2
		Tiers.GOLD -> 1
		Tiers.IRON -> 3
		Tiers.DIAMOND -> 4
		Tiers.NETHERITE -> 5
		else -> 1
	}

	override fun mineBlock(
		stack: ItemStack,
		level: Level,
		state: BlockState,
		pos: BlockPos,
		miningEntity: LivingEntity
	): Boolean {
		if (!isCorrectToolForDrops(stack, state)) return false

		if (!level.isClientSide) {
			val blocks = BlockPos.betweenClosed(
				pos.offset(-radius, -radius, -radius),
				pos.offset(radius, radius, radius)
			)

			for (block in blocks) {
				val stateThere = level.getBlockState(block)
				if (isCorrectToolForDrops(stack, stateThere)) {
					level.destroyBlock(block.immutable(), true, miningEntity)

					stack.hurtAndBreak(1, miningEntity) { it.broadcastBreakEvent(EquipmentSlot.MAINHAND) }

					if (stack.isEmpty) {
						return true
					}
				}
			}
		}

		return true
	}

	companion object {
		fun properties(tier: Tier): Properties {
			// Same durabilities as the original; DiggerItem keeps this value instead of the tier's.
			return Properties().durability(
				when (tier) {
					Tiers.WOOD -> 531
					Tiers.STONE -> 1179
					Tiers.GOLD -> 288
					Tiers.IRON -> 2250
					Tiers.DIAMOND -> 14049
					Tiers.NETHERITE -> 30074
					else -> tier.uses
				}
			)
		}
	}

}
