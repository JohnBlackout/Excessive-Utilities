package dev.aaronhowser.mods.excessive_utilities.block_entity.generator

import dev.aaronhowser.mods.excessive_utilities.config.ClientConfig
import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.util.Mth
import net.minecraft.world.level.Level

/** The area particles of the Nether Star and Death generators. */
object GeneratorParticles {

	/**
	 * 1.21 uses a ColorParticleOption. In 1.20.1 the entity effect particle is plain, and its colour is
	 * passed in the three speed arguments.
	 */
	fun spawnAreaParticles(level: Level, blockPos: BlockPos, radius: Double, color: Int) {
		var particleCount = Mth.ceil(Math.PI * radius * radius) / 4
		particleCount = Mth.ceil(particleCount * ClientConfig.CONFIG.generatorParticleDensity.get())

		val r = (color shr 16 and 0xFF) / 255.0
		val g = (color shr 8 and 0xFF) / 255.0
		val b = (color and 0xFF) / 255.0

		for (i in 0 until particleCount) {
			val dx = (level.random.nextDouble() * 2 - 1) * radius
			val dy = (level.random.nextDouble() * 2 - 1) * radius
			val dz = (level.random.nextDouble() * 2 - 1) * radius

			level.addAlwaysVisibleParticle(
				ParticleTypes.ENTITY_EFFECT,
				blockPos.x + 0.5 + dx,
				blockPos.y + 1.0 + dy,
				blockPos.z + 0.5 + dz,
				r, g, b
			)
		}
	}

}
