package dev.aaronhowser.mods.excessive_utilities.block_entity.generator

import dev.aaronhowser.mods.excessive_utilities.block.GeneratorBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.SingleInputDataDrivenGeneratorType
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.effect.DoomEffect
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.AABB

class NetherStarGeneratorBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : SingleInputDataDrivenGeneratorBlockEntity(
	ModBlockEntityTypes.NETHER_STAR_GENERATOR.get(),
	SingleInputDataDrivenGeneratorType.NETHER_STAR,
	pos,
	blockState
) {

	override fun effectOnSuccess(level: ServerLevel) {
		if (level.gameTime % 20 != 0L) return

		val radius = ServerConfig.CONFIG.netherStarGeneratorEffectRadius.get()
		val aabb = AABB(blockPos).inflate(radius)

		for (entity in level.getEntitiesOfClass(LivingEntity::class.java, aabb)) {
			if (DoomEffect.hasInfiniteMaterials(entity)) continue
			entity.addEffect(MobEffectInstance(MobEffects.WITHER, 20 * 5, 1))
		}
	}

	override fun clientTick(level: Level) {
		if (!blockState.getValue(GeneratorBlock.LIT)) return
		val radius = ServerConfig.CONFIG.netherStarGeneratorEffectRadius.get()
		GeneratorParticles.spawnAreaParticles(level, blockPos, radius, 0x736156)
	}

}
