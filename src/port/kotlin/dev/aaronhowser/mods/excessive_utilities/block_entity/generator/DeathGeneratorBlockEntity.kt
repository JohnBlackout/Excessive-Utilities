package dev.aaronhowser.mods.excessive_utilities.block_entity.generator

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block.GeneratorBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.SingleInputDataDrivenGeneratorType
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.effect.DoomEffect
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModMobEffects
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.Registries
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.TagKey
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.AABB

class DeathGeneratorBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : SingleInputDataDrivenGeneratorBlockEntity(
	ModBlockEntityTypes.DEATH_GENERATOR.get(),
	SingleInputDataDrivenGeneratorType.DEATH,
	pos,
	blockState
) {

	override fun effectOnSuccess(level: ServerLevel) {
		if (level.gameTime % 20 != 0L) return

		val radius = ServerConfig.CONFIG.deathGeneratorEffectRadius.get()
		val aabb = AABB(blockPos).inflate(radius)
		val doom = ModMobEffects.DOOM.get()

		for (entity in level.getEntitiesOfClass(LivingEntity::class.java, aabb)) {
			if (DoomEffect.hasInfiniteMaterials(entity)
				|| entity.type.`is`(DOOM_BLACKLIST)
				|| entity.hasEffect(doom)
			) continue

			entity.addEffect(MobEffectInstance(doom, 20 * 60))
		}
	}

	override fun clientTick(level: Level) {
		if (!blockState.getValue(GeneratorBlock.LIT)) return
		val radius = ServerConfig.CONFIG.deathGeneratorEffectRadius.get()
		GeneratorParticles.spawnAreaParticles(level, blockPos, radius, 0x660000)
	}

	companion object {
		val DOOM_BLACKLIST: TagKey<EntityType<*>> =
			TagKey.create(Registries.ENTITY_TYPE, ExcessiveUtilities.modResource("death_generator_doom_blacklist"))
	}

}
