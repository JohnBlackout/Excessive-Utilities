package dev.aaronhowser.mods.excessive_utilities.item

import com.google.common.collect.ImmutableMultimap
import com.google.common.collect.Multimap
import dev.aaronhowser.mods.excessive_utilities.item.tier.UnstableTier
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.PickaxeItem
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.common.ForgeMod
import java.util.*

// The "no drops" part (1.21 BlockDropsEvent) lives in loot/ToolDropsModifier.
class DestructionPickaxeItem(properties: Properties) : PickaxeItem(UnstableTier, 1, -2.8f, properties) {

	override fun canBeDepleted(): Boolean = false

	override fun getDestroySpeed(stack: ItemStack, state: BlockState): Float {
		return if (state.`is`(ModBlockTags.DESTRUCTION_PICKAXE_TARGET)) 100f else 0f
	}

	override fun getAttributeModifiers(slot: EquipmentSlot, stack: ItemStack): Multimap<Attribute, AttributeModifier> {
		val base = super.getAttributeModifiers(slot, stack)
		if (slot != EquipmentSlot.MAINHAND) return base

		val builder = ImmutableMultimap.builder<Attribute, AttributeModifier>()
		builder.putAll(base)
		builder.put(
			ForgeMod.BLOCK_REACH.get(),
			AttributeModifier(REACH_UUID, "Destruction pickaxe block reach", 4.0, AttributeModifier.Operation.ADDITION)
		)
		return builder.build()
	}

	companion object {
		private val REACH_UUID: UUID = UUID.fromString("6c0b2a51-2f6d-4c3e-9d5a-1b1f7f0a1e04")

		fun properties(): Properties = Properties().stacksTo(1).setNoRepair()
	}

}
