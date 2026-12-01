package dev.aaronhowser.mods.excessive_utilities.effect

import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMessageLang
import dev.aaronhowser.mods.excessive_utilities.registry.ModDamageTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModMobEffects
import dev.aaronhowser.mods.excessive_utilities.util.AaronShim.toComponent
import net.minecraft.world.effect.MobEffect
import net.minecraft.world.effect.MobEffectCategory
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player

class DoomEffect : MobEffect(
	MobEffectCategory.HARMFUL,
	0x000000
) {

	override fun isDurationEffectTick(duration: Int, amplifier: Int): Boolean = true

	override fun applyEffectTick(livingEntity: LivingEntity, amplifier: Int) {
		if (livingEntity.level().isClientSide || livingEntity.isDeadOrDying) return

		if (hasInfiniteMaterials(livingEntity)) {
			livingEntity.removeEffect(ModMobEffects.DOOM.get())
			return
		}

		val remainingDuration = livingEntity.getEffect(ModMobEffects.DOOM.get())?.duration ?: return

		if (remainingDuration % 20 == 0 && livingEntity is Player) {
			val seconds = remainingDuration / 20
			if (seconds % 10 == 0 || seconds <= 10) {
				livingEntity.sendSystemMessage(ModMessageLang.DOOM_EFFECT_TIME.toComponent(seconds))
			}
		}

		if (remainingDuration <= 1) {
			livingEntity.hurt(ModDamageTypes.source(livingEntity.level(), ModDamageTypes.DOOM), Float.MAX_VALUE)
		}
	}

	companion object {
		/** 1.21's LivingEntity.hasInfiniteMaterials(): true for players in creative mode. */
		fun hasInfiniteMaterials(entity: LivingEntity): Boolean {
			return entity is Player && entity.abilities.instabuild
		}
	}

}
