package dev.aaronhowser.mods.excessive_utilities.handler.curse

import dev.aaronhowser.mods.excessive_utilities.block.misc.ResturbedMobSpawnerBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraftforge.event.PlayLevelSoundEvent
import net.minecraftforge.event.entity.living.LivingEvent
import net.minecraftforge.event.entity.living.MobSpawnEvent
import java.util.UUID

/**
 * Cursed mobs (from Cursed Earth, the Resturbed Mob Spawner and the inversion ritual) are stronger and faster, smoke and
 * sound deeper. The flag is kept in the entity's persistent NBT (1.21: a data attachment). The 1.21 version also darkens
 * the mob's model through a mixin; here they only smoke.
 */
object CurseHandler {

	private const val NBT_KEY = "excessive_utilities:cursed"
	private val ATTACK_MODIFIER: UUID = UUID.fromString("7c3b8ad6-2f1d-4b5e-9a39-3d1c55e4b001")
	private val SPEED_MODIFIER: UUID = UUID.fromString("7c3b8ad6-2f1d-4b5e-9a39-3d1c55e4b002")

	fun isCursed(entity: Entity): Boolean = entity.persistentData.getBoolean(NBT_KEY)

	fun setCursed(entity: LivingEntity, value: Boolean) {
		if (isCursed(entity) == value) return
		if (value) entity.persistentData.putBoolean(NBT_KEY, true) else entity.persistentData.remove(NBT_KEY)

		val attack = entity.getAttribute(Attributes.ATTACK_DAMAGE)
		val speed = entity.getAttribute(Attributes.MOVEMENT_SPEED)

		if (value) {
			if (attack != null && attack.getModifier(ATTACK_MODIFIER) == null) {
				attack.addPermanentModifier(
					AttributeModifier(ATTACK_MODIFIER, "Cursed attack", ServerConfig.CONFIG.cursedEarthBonusStrength.get(), AttributeModifier.Operation.MULTIPLY_BASE)
				)
			}
			if (speed != null && speed.getModifier(SPEED_MODIFIER) == null) {
				speed.addPermanentModifier(
					AttributeModifier(SPEED_MODIFIER, "Cursed speed", ServerConfig.CONFIG.cursedEarthBonusSpeed.get(), AttributeModifier.Operation.MULTIPLY_BASE)
				)
			}
		} else {
			attack?.removeModifier(ATTACK_MODIFIER)
			speed?.removeModifier(SPEED_MODIFIER)
		}
	}

	/** Server-side smoke (the flag is not synced to clients). */
	fun onLivingTick(event: LivingEvent.LivingTickEvent) {
		val entity = event.entity
		val level = entity.level() as? ServerLevel ?: return
		if (entity.tickCount % 5 != 0 || !isCursed(entity)) return

		val bb = entity.boundingBox
		level.sendParticles(
			ParticleTypes.SMOKE,
			entity.x, entity.y + entity.bbHeight * 0.5, entity.z,
			2,
			bb.xsize * 0.4, entity.bbHeight * 0.4, bb.zsize * 0.4,
			0.0
		)
	}

	fun onPlaySound(event: PlayLevelSoundEvent.AtEntity) {
		val entity = event.entity ?: return
		if (entity.level().isClientSide || !isCursed(entity)) return
		event.newPitch = event.newPitch - ServerConfig.CONFIG.cursedMobSoundPitchReduction.get().toFloat()
	}

	fun onFinalizeSpawn(event: MobSpawnEvent.FinalizeSpawn) {
		if (event.spawner?.spawnerBlockEntity is ResturbedMobSpawnerBlockEntity) {
			setCursed(event.entity, true)
		}
	}

}
