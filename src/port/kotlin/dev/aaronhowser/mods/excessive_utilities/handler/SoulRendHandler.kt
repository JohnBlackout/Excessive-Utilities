package dev.aaronhowser.mods.excessive_utilities.handler

import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraftforge.event.entity.living.LivingEvent
import net.minecraftforge.event.entity.living.LivingHurtEvent
import java.util.UUID
import java.util.WeakHashMap

/**
 * Kikoku rends souls: each hit lowers the victim's max health by 2 (at most once a second); it grows back by 1 every
 * 3 seconds. The 1.21 version uses a "soul rending" attribute on the weapon; here it is tied to the Kikoku itself.
 */
object SoulRendHandler {

	private const val KIKOKU_SOUL_RENDING = 2.0
	private val SOUL_RENT_HEALTH: UUID = UUID.fromString("5f2a6c1e-8a43-4b8e-a5a1-1c9e5d0b7a02")
	private const val SOUL_REND_COOLDOWN_TICKS = 20L
	private val lastSoulRentTicks = WeakHashMap<LivingEntity, Long>()

	private fun soulRending(attacker: LivingEntity): Double =
		if (attacker.mainHandItem.`is`(ModItems.KIKOKU.get())) KIKOKU_SOUL_RENDING else 0.0

	fun onLivingHurt(event: LivingHurtEvent) {
		val victim = event.entity
		if (victim.level().isClientSide) return

		val attacker = event.source.entity as? LivingEntity ?: return
		if (attacker == victim) return

		val rending = soulRending(attacker)
		if (rending <= 0.0 || !canBeSoulRent(victim)) return

		val maxHealth = victim.getAttribute(Attributes.MAX_HEALTH) ?: return
		val current = maxHealth.getModifier(SOUL_RENT_HEALTH)?.amount ?: 0.0
		maxHealth.removeModifier(SOUL_RENT_HEALTH)
		maxHealth.addPermanentModifier(AttributeModifier(SOUL_RENT_HEALTH, "Soul rent", current - rending, AttributeModifier.Operation.ADDITION))

		if (victim.getAttributeValue(Attributes.MAX_HEALTH) <= 0.0) victim.kill()
		else if (victim.health > victim.maxHealth) victim.health = victim.maxHealth

		val level = victim.level() as? ServerLevel ?: return
		val bb = victim.boundingBox
		level.sendParticles(
			ParticleTypes.SCULK_SOUL,
			victim.x, victim.y + victim.bbHeight * 0.5, victim.z,
			8, bb.xsize * 0.5, victim.bbHeight * 0.35, bb.zsize * 0.5, 0.02
		)
	}

	private fun canBeSoulRent(victim: LivingEntity): Boolean {
		val now = victim.level().gameTime
		val last = lastSoulRentTicks[victim]
		if (last != null && now - last < SOUL_REND_COOLDOWN_TICKS) return false
		lastSoulRentTicks[victim] = now
		return true
	}

	fun onLivingTick(event: LivingEvent.LivingTickEvent) {
		val entity = event.entity
		if (entity.level().isClientSide || entity.level().gameTime % 60 != 0L) return

		val maxHealth = entity.getAttribute(Attributes.MAX_HEALTH) ?: return
		val modifier = maxHealth.getModifier(SOUL_RENT_HEALTH) ?: return
		val next = modifier.amount + 1
		maxHealth.removeModifier(SOUL_RENT_HEALTH)
		if (next < 0.0) {
			maxHealth.addPermanentModifier(AttributeModifier(SOUL_RENT_HEALTH, "Soul rent", next, AttributeModifier.Operation.ADDITION))
		}
	}

}
