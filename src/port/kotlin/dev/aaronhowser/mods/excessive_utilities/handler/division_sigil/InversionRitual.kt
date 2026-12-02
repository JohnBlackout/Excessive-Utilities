package dev.aaronhowser.mods.excessive_utilities.handler.division_sigil

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.handler.curse.CurseHandler
import dev.aaronhowser.mods.excessive_utilities.registry.ModEntityTypeTags
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Mth
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.FlyingMob
import net.minecraft.world.entity.Mob
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.NeutralMob
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.phys.AABB
import net.minecraftforge.event.ForgeEventFactory
import net.minecraftforge.event.TickEvent
import net.minecraftforge.event.entity.living.LivingDeathEvent
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

/**
 * The inversion ritual: waves of cursed monsters around the beacon until enough are killed; then every player in the area
 * gets their sigil inverted. Leaving the area or dying fails it. Kept in memory only, like the 1.21 level actor.
 */
class InversionRitual private constructor(
	val level: ServerLevel,
	private val playerUuid: UUID,
	center: BlockPos
) {

	private val area: AABB = AABB(center).inflate(1024.0)
	private var age = 0
	private var monstersKilled = 0
	private var ended = false

	private fun player(): Player? = level.server.playerList.getPlayer(playerUuid)

	private fun playersInArea(): List<Player> = level.getEntitiesOfClass(Player::class.java, area)

	private fun setup() {
		val removed = level.getEntitiesOfClass(Mob::class.java, area).filter { it.type.`is`(ModEntityTypeTags.INVERSION_RITUAL_DESPAWN_ON_START) }
		removed.forEach { it.discard() }
		for (player in playersInArea()) player.playNotifySound(SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 1f, 1f)
		ExcessiveUtilities.LOGGER.info("Inversion ritual discarded ${removed.size} entities")
	}

	private fun tick() {
		age++
		if (age % ServerConfig.CONFIG.inversionRitualInterval.get() != 0) return

		val player = player()
		if (player == null) {
			end(false)
			return
		}
		if (player.level() != level || player.isDeadOrDying || !area.contains(player.position())) {
			player.displayClientMessage(Component.translatable("message.excessive_utilities.inversion.ritual.too_far"), false)
			end(false)
			return
		}

		val space = ServerConfig.CONFIG.inversionRitualMaxSpawnedMonsters.get() - currentMonsterCount()
		if (space <= 0) return
		repeat(min(ServerConfig.CONFIG.inversionRitualSpawnsPer.get(), space)) { spawnMonster(player) }
	}

	private fun end(success: Boolean) {
		ended = true
		level.getEntitiesOfClass(Mob::class.java, area).filter(CurseHandler::isCursed).forEach { it.discard() }
		if (success) playersInArea().forEach { DivisionSigilInversion.invertSigil(it) }
	}

	private fun currentMonsterCount(): Int = level.getEntitiesOfClass(Mob::class.java, area).count(CurseHandler::isCursed)

	private fun spawnMonster(player: Player) {
		val type = randomEnemy(player) ?: return
		val mob = type.create(level) as? Mob ?: return
		val pos = findSpawnPos(player, mob is FlyingMob) ?: return

		mob.moveTo(pos.x + 0.5, pos.y.toDouble(), pos.z + 0.5, player.random.nextFloat() * 360f, 0f)
		if (!mob.checkSpawnObstruction(level)) return

		ForgeEventFactory.onFinalizeSpawn(mob, level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null)
		mob.target = playersInArea().minByOrNull { it.distanceToSqr(mob) } ?: player
		CurseHandler.setCursed(mob, true)
		if (mob is NeutralMob) {
			mob.persistentAngerTarget = player.uuid
			mob.startPersistentAngerTimer()
		}
		level.addFreshEntity(mob)
	}

	private fun findSpawnPos(player: Player, flying: Boolean): BlockPos? {
		val random = player.random
		repeat(50) {
			val box = AABB(player.blockPosition()).inflate(48.0).intersect(area)
			val x = Mth.floor(Mth.nextDouble(random, box.minX, box.maxX))
			val z = Mth.floor(Mth.nextDouble(random, box.minZ, box.maxZ))

			if (flying) {
				val minY = max(level.minBuildHeight + 1, player.blockY + 12)
				val maxY = min(level.maxBuildHeight - 2, player.blockY + 32)
				if (minY > maxY) return null
				val pos = BlockPos(x, Mth.nextInt(random, minY, maxY), z)
				if (level.isLoaded(pos) && level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above())) return pos
			} else {
				val pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos(x, 0, z)).mutable()
				while (pos.y > level.minBuildHeight && canStand(pos)) pos.move(Direction.DOWN)
				pos.move(Direction.UP)
				if (canStand(pos)) return pos.immutable()
			}
		}
		return null
	}

	private fun canStand(pos: BlockPos): Boolean {
		if (!area.contains(pos.center) || !level.isLoaded(pos)) return false
		if (!level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above()) || !level.isEmptyBlock(pos.above(2))) return false
		val below = pos.below()
		return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
	}

	private fun onKill(victim: Mob) {
		if (!area.contains(victim.position())) return
		monstersKilled++

		val required = ServerConfig.CONFIG.inversionRitualKillsRequired.get()
		val percent = monstersKilled.toFloat() / required
		for (player in playersInArea()) {
			player.displayClientMessage(Component.literal("$monstersKilled/$required"), true)
			if (percent >= 1f) player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1f)
			else player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1f, Mth.lerp(percent, 0.5f, 1.5f))
		}
		if (monstersKilled >= required) end(true)
	}

	companion object {
		private val rituals = mutableListOf<InversionRitual>()

		/** Weights of the 1.21 data map (bogged left out: not in 1.20.1). */
		private val ENEMIES: List<Pair<EntityType<*>, Double>> = listOf(
			EntityType.ENDERMAN to 6.0, EntityType.HUSK to 10.0, EntityType.PHANTOM to 5.0, EntityType.SKELETON to 10.0,
			EntityType.STRAY to 10.0, EntityType.WITHER_SKELETON to 3.0, EntityType.ZOMBIE to 10.0, EntityType.ZOMBIE_VILLAGER to 10.0
		)

		private fun randomEnemy(player: Player): EntityType<*>? {
			var roll = player.random.nextDouble() * ENEMIES.sumOf { it.second }
			for ((type, weight) in ENEMIES) {
				roll -= weight
				if (roll < 0) return type
			}
			return null
		}

		fun start(level: ServerLevel, player: Player, center: BlockPos) {
			if (rituals.any { it.level == level && it.area.contains(center.center) }) return
			val ritual = InversionRitual(level, player.uuid, center)
			rituals += ritual
			ritual.setup()
		}

		fun onLevelTick(event: TickEvent.LevelTickEvent) {
			if (event.phase != TickEvent.Phase.END || event.level.isClientSide) return
			for (ritual in rituals.filter { it.level == event.level }) ritual.tick()
			rituals.removeIf { it.ended }
		}

		fun onDeath(event: LivingDeathEvent) {
			val victim = event.entity as? Mob ?: return
			if (event.source.entity !is Player || !CurseHandler.isCursed(victim)) return
			for (ritual in rituals.filter { it.level == victim.level() && !it.ended }) ritual.onKill(victim)
		}

		fun onServerStopped() = rituals.clear()
	}

}
