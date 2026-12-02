package dev.aaronhowser.mods.excessive_utilities.handler.curse

import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.registry.ModEntityTypeTags
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.BlockTags
import net.minecraft.util.Mth
import net.minecraft.util.RandomSource
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.Mob
import net.minecraft.world.entity.MobCategory
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.SpawnPlacements
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.IntegerProperty
import net.minecraft.world.phys.AABB
import net.minecraftforge.event.ForgeEventFactory

/** Spreads over dirt in the dark and spawns cursed monsters. Fire burns it away. */
class CursedEarthBlock : Block(BlockBehaviour.Properties.copy(Blocks.GRASS_BLOCK).randomTicks()) {

	init {
		registerDefaultState(stateDefinition.any().setValue(DECAY, 0))
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(DECAY)
	}

	@Deprecated("Deprecated in Java")
	override fun randomTick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
		if (ServerConfig.CONFIG.cursedEarthBurnInDay.get()
			&& level.isDay
			&& level.canSeeSky(pos.above())
			&& level.getBlockState(pos.above()).canBeReplaced()
		) {
			level.setBlockAndUpdate(pos.above(), Blocks.SOUL_FIRE.defaultBlockState())
		}
		actuallyTick(level, pos, random, fastSpreading = false)
	}

	/** Scheduled right after it is created, to spread quickly at first. */
	@Deprecated("Deprecated in Java")
	override fun tick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
		actuallyTick(level, pos, random, fastSpreading = true)
	}

	override fun isFireSource(state: BlockState, level: LevelReader, pos: BlockPos, direction: Direction): Boolean =
		direction == Direction.UP

	override fun animateTick(state: BlockState, level: Level, pos: BlockPos, random: RandomSource) {
		if (level.getMaxLocalRawBrightness(pos.above()) > MAX_BRIGHTNESS) return
		level.addParticle(ParticleTypes.SMOKE, pos.x + random.nextDouble(), pos.y + 1.01, pos.z + random.nextDouble(), 0.0, 0.0, 0.0)
	}

	private fun actuallyTick(level: ServerLevel, pos: BlockPos, random: RandomSource, fastSpreading: Boolean) {
		if (handleFire(level, pos, random)) return

		if (fastSpreading) {
			for (candidate in BlockPos.betweenClosed(pos.offset(-1, -2, -1), pos.offset(1, 2, 1))) {
				trySpread(level, candidate.immutable(), random, fastSpreading = true)
			}
			return
		}

		if (level.getMaxLocalRawBrightness(pos.above()) > MAX_BRIGHTNESS) return

		var spreadAny = false
		for (candidate in BlockPos.randomInCube(random, 4, pos, 2)) {
			if (trySpread(level, candidate.immutable(), random, fastSpreading = false)) spreadAny = true
		}
		if (spreadAny) return

		trySpawnMonster(level, pos, random)
	}

	private fun trySpawnMonster(level: ServerLevel, pos: BlockPos, random: RandomSource) {
		val searchArea = AABB(pos).inflate(ServerConfig.CONFIG.cursedEarthCheckRadius.get())
		val nearbyMonsters = level.getEntitiesOfClass(LivingEntity::class.java, searchArea)
			.count { it.type.category == MobCategory.MONSTER }
		if (nearbyMonsters >= ServerConfig.CONFIG.cursedEarthMaxSpawnedMobs.get()) return

		val mob = getMob(level, pos, random) ?: return
		mob.setPos(pos.x + 0.5, pos.y + 1.1, pos.z + 0.5)
		if (mob.checkSpawnObstruction(level)) {
			level.addFreshEntity(mob)
			CurseHandler.setCursed(mob, true)
		}
	}

	// https://github.com/Tfarcenim/CursedEarth/blob/master/src/main/java/com/tfar/cursedearth/CursedEarthBlock.java#L136
	private fun getMob(level: ServerLevel, pos: BlockPos, random: RandomSource): Mob? {
		val spawnData = level.chunkSource.generator
			.getMobsAt(level.getBiome(pos), level.structureManager(), MobCategory.MONSTER, pos)
			.getRandom(random)
			.orElse(null)
			?: return null

		val type = spawnData.type
		if (type.`is`(ModEntityTypeTags.CURSED_EARTH_BLACKLIST)) return null
		if (!SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.NATURAL, pos.above(), random)) return null

		val mob = type.create(level) as? Mob ?: return null
		ForgeEventFactory.onFinalizeSpawn(mob, level, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, null, null)
		return mob
	}

	private fun trySpread(level: ServerLevel, targetPos: BlockPos, random: RandomSource, fastSpreading: Boolean): Boolean {
		if (!level.isLoaded(targetPos)) return false
		val targetState = level.getBlockState(targetPos)
		if (targetState.`is`(this) || !targetState.`is`(ModBlockTags.CURSED_EARTH_REPLACEABLE)) return false

		val posAbove = targetPos.above()
		if (level.getBlockState(posAbove).getLightBlock(level, posAbove) > 2) return false

		val decay = getDecayForPos(level, targetPos, random)
		if (decay > MAX_DECAY) return false

		level.setBlockAndUpdate(targetPos, defaultBlockState().setValue(DECAY, decay))
		if (fastSpreading) level.scheduleTick(targetPos, this, Mth.nextInt(random, 2, 10))
		return true
	}

	/** 0 at the source, higher the farther out; nothing is placed past the maximum. */
	private fun getDecayForPos(level: Level, pos: BlockPos, random: RandomSource): Int {
		var lowestDecay = MAX_DECAY
		for (neighbor in BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
			val state = level.getBlockState(neighbor)
			if (!state.`is`(this)) continue
			val decay = state.getValue(DECAY)
			if (decay < lowestDecay) lowestDecay = decay
		}
		return lowestDecay + 1 + random.nextInt(2)
	}

	private fun handleFire(level: ServerLevel, pos: BlockPos, random: RandomSource): Boolean {
		val isFireAbove = level.getBlockState(pos.above()).`is`(BlockTags.FIRE)
		if (isFireAbove && random.nextInt(5) == 0) {
			level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState())
			return true
		}

		val fireNearby = isFireAbove || BlockPos.randomInCube(random, 10, pos, 4).any { level.getBlockState(it).`is`(BlockTags.FIRE) }
		if (!fireNearby) return false

		if (!isFireAbove) level.setBlockAndUpdate(pos.above(), Blocks.SOUL_FIRE.defaultBlockState())

		for (targetPos in BlockPos.randomInCube(random, 40, pos, 4)) {
			if (!level.getBlockState(targetPos).`is`(this)) continue
			val above = targetPos.above()
			if (level.getBlockState(above).isAir) {
				level.setBlockAndUpdate(above.immutable(), Blocks.SOUL_FIRE.defaultBlockState())
			} else {
				level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState())
			}
		}
		return true
	}

	companion object {
		const val MAX_BRIGHTNESS = 4
		const val MAX_DECAY = 15
		val DECAY: IntegerProperty = IntegerProperty.create("decay", 0, MAX_DECAY)

		fun placeAndSpread(level: ServerLevel, pos: BlockPos) {
			val block = ModBlocks.CURSED_EARTH.get()
			level.setBlockAndUpdate(pos, block.defaultBlockState())
			level.scheduleTick(pos, block, 1)
		}
	}

}
