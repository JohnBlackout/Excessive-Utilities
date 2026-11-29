package dev.aaronhowser.mods.excessive_utilities.item

import com.google.common.collect.ImmutableMultimap
import com.google.common.collect.Multimap
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.item.tier.UnstableTier
import net.minecraft.tags.EntityTypeTags
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.AxeItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraftforge.common.ForgeMod
import java.util.*

class HealingAxeItem(properties: Properties) : AxeItem(UnstableTier, 5f, -3f, properties) {

	override fun canBeDepleted(): Boolean = false

	// 1.21 used ENTITY_INTERACTION_RANGE / BLOCK_INTERACTION_RANGE; Forge 1.20.1 has the ForgeMod reach attributes.
	override fun getAttributeModifiers(slot: EquipmentSlot, stack: ItemStack): Multimap<Attribute, AttributeModifier> {
		val base = super.getAttributeModifiers(slot, stack)
		if (slot != EquipmentSlot.MAINHAND) return base

		val builder = ImmutableMultimap.builder<Attribute, AttributeModifier>()
		builder.putAll(base)
		builder.put(
			ForgeMod.ENTITY_REACH.get(),
			AttributeModifier(ENTITY_REACH_UUID, "Healing axe entity reach", 4.0, AttributeModifier.Operation.ADDITION)
		)
		builder.put(
			ForgeMod.BLOCK_REACH.get(),
			AttributeModifier(BLOCK_REACH_UUID, "Healing axe block reach", 4.0, AttributeModifier.Operation.ADDITION)
		)
		return builder.build()
	}

	override fun inventoryTick(stack: ItemStack, level: Level, entity: Entity, slotId: Int, isSelected: Boolean) {
		if (level.isClientSide || entity !is Player) return
		if (!isSelected && slotId != Inventory.SLOT_OFFHAND) return

		val chance = ServerConfig.CONFIG.healingAxeChancePerTick.get()
		if (level.random.nextDouble() >= chance) return

		entity.foodData.eat(
			ServerConfig.CONFIG.healingAxeFoodAmount.get(),
			ServerConfig.CONFIG.healingAxeSaturationAmount.get().toFloat()
		)
	}

	override fun onLeftClickEntity(stack: ItemStack, player: Player, entity: Entity): Boolean {
		if (entity.level().isClientSide || entity !is LivingEntity) return false

		val isUndead = entity.type.`is`(EntityTypeTags.UNDEAD)
		val selfHurtDamage = ServerConfig.CONFIG.healingAxeHealthTransferAmount.get().toFloat()

		if (isUndead) {
			entity.hurt(player.damageSources().playerAttack(player), selfHurtDamage * 4f)
		} else {
			entity.heal(selfHurtDamage)
		}

		player.hurt(player.damageSources().playerAttack(player), selfHurtDamage)

		return true
	}

	companion object {
		private val ENTITY_REACH_UUID: UUID = UUID.fromString("6c0b2a51-2f6d-4c3e-9d5a-1b1f7f0a1e01")
		private val BLOCK_REACH_UUID: UUID = UUID.fromString("6c0b2a51-2f6d-4c3e-9d5a-1b1f7f0a1e02")

		fun properties(): Properties = Properties().stacksTo(1).setNoRepair()
	}

}
