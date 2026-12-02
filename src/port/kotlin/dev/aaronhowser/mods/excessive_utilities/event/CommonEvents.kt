package dev.aaronhowser.mods.excessive_utilities.event

import dev.aaronhowser.mods.excessive_utilities.attachment.SoulDebt
import dev.aaronhowser.mods.excessive_utilities.handler.SoulRendHandler
import dev.aaronhowser.mods.excessive_utilities.handler.curse.CurseHandler
import dev.aaronhowser.mods.excessive_utilities.handler.division_sigil.DivisionSigilActivation
import dev.aaronhowser.mods.excessive_utilities.handler.division_sigil.DivisionSigilInversion
import dev.aaronhowser.mods.excessive_utilities.handler.division_sigil.InversionRitual
import dev.aaronhowser.mods.excessive_utilities.item.misc.UnstableIngotItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.WardensWakeItem
import net.minecraftforge.event.PlayLevelSoundEvent
import net.minecraftforge.event.entity.EntityLeaveLevelEvent
import net.minecraftforge.event.entity.living.LivingDeathEvent
import net.minecraftforge.event.entity.living.LivingEvent
import net.minecraftforge.event.entity.living.LivingHurtEvent
import net.minecraftforge.event.entity.player.PlayerEvent
import net.minecraftforge.event.server.ServerStoppedEvent
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.GridPowerHandler
import dev.aaronhowser.mods.excessive_utilities.item.CompoundBowItem
import dev.aaronhowser.mods.excessive_utilities.item.DestructionWandItem
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.projectile.AbstractArrow
import net.minecraftforge.event.TickEvent
import net.minecraftforge.event.entity.EntityJoinLevelEvent
import net.minecraftforge.event.level.BlockEvent
import net.minecraftforge.eventbus.api.IEventBus
import net.minecraftforge.eventbus.api.EventPriority
import dev.aaronhowser.mods.excessive_utilities.util.ItemCatcher
import dev.aaronhowser.mods.excessive_utilities.entity.FlatTransferNodeEntity
import net.minecraftforge.event.entity.player.PlayerInteractEvent
import net.minecraftforge.event.TagsUpdatedEvent
import net.minecraftforge.event.entity.living.MobSpawnEvent
import dev.aaronhowser.mods.excessive_utilities.block.SpawnBlockerRegistry
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.CrusherRecipe
import net.minecraftforge.fml.event.config.ModConfigEvent

/** Replaces the NeoForge `@EventBusSubscriber` object; registered by hand from the mod entry point. */
object CommonEvents {

	fun registerModBus(modBus: IEventBus) {
		modBus.addListener(::onConfigLoading)
		modBus.addListener(::onConfigReloading)
	}

	fun registerForgeBus(forgeBus: IEventBus) {
		forgeBus.addListener(::onEntityJoinLevel)
		forgeBus.addListener(EventPriority.HIGHEST, false, EntityJoinLevelEvent::class.java) { ItemCatcher.onEntityJoin(it) }
		forgeBus.addListener(EventPriority.NORMAL, false, PlayerInteractEvent.RightClickBlock::class.java) { FlatTransferNodeEntity.handleRightClickBlock(it) }
		forgeBus.addListener(EventPriority.NORMAL, false, PlayerInteractEvent.LeftClickBlock::class.java) { FlatTransferNodeEntity.handleLeftClickBlock(it) }
		forgeBus.addListener(::afterServerTick)
		forgeBus.addListener { _: TagsUpdatedEvent -> CrusherRecipe.clearOreCache() }
		forgeBus.addListener { event: MobSpawnEvent.SpawnPlacementCheck -> SpawnBlockerRegistry.handleSpawnEvent(event) }
		forgeBus.addListener { event: BlockEvent.BreakEvent -> DestructionWandItem.handleBreakBlockEvent(event) }

		// Stage 2.9
		forgeBus.addListener { event: PlayerEvent.PlayerRespawnEvent -> SoulDebt.onRespawn(event) }
		forgeBus.addListener { event: PlayerEvent.PlayerLoggedInEvent -> SoulDebt.onLogin(event) }
		forgeBus.addListener { event: PlayerEvent.ItemCraftedEvent -> UnstableIngotItem.handleCraftEvent(event) }
		forgeBus.addListener { event: LivingHurtEvent -> SoulRendHandler.onLivingHurt(event) }
		forgeBus.addListener { event: LivingEvent.LivingTickEvent ->
			SoulRendHandler.onLivingTick(event)
			CurseHandler.onLivingTick(event)
		}
		forgeBus.addListener { event: PlayLevelSoundEvent.AtEntity -> CurseHandler.onPlaySound(event) }
		forgeBus.addListener { event: MobSpawnEvent.FinalizeSpawn -> CurseHandler.onFinalizeSpawn(event) }
		forgeBus.addListener { event: LivingDeathEvent ->
			if (!event.isCanceled) {
				DivisionSigilActivation.handleEntityDeath(event)
				DivisionSigilInversion.handleEntityDeath(event)
				InversionRitual.onDeath(event)
			}
		}
		forgeBus.addListener { event: TickEvent.LevelTickEvent -> InversionRitual.onLevelTick(event) }
		forgeBus.addListener { _: ServerStoppedEvent -> InversionRitual.onServerStopped() }
		forgeBus.addListener { event: EntityLeaveLevelEvent -> WardensWakeItem.onEntityLeave(event) }
		forgeBus.addListener { event: TickEvent.PlayerTickEvent -> dev.aaronhowser.mods.excessive_utilities.handler.dimension.DepthsHandler.onPlayerTick(event) }
		forgeBus.addListener { event: net.minecraftforge.event.VanillaGameEvent ->
			dev.aaronhowser.mods.excessive_utilities.block.misc.SoundMufflerBlockEntity.onVanillaGameEvent(event)
		}
	}

	private fun afterServerTick(event: TickEvent.ServerTickEvent) {
		if (event.phase != TickEvent.Phase.END) return

		val overworld = event.server.overworld()
		GridPowerHandler.get(overworld).tick(overworld)
		dev.aaronhowser.mods.excessive_utilities.block_entity.generator.RainbowGeneratorHandler.get(overworld).tick()
	}

	private fun onConfigLoading(event: ModConfigEvent.Loading) {
		ServerConfig.updateCachedValues(event.config)
	}

	private fun onConfigReloading(event: ModConfigEvent.Reloading) {
		ServerConfig.updateCachedValues(event.config)
	}

	// 1.21's BowItem.createProjectile does not exist in 1.20.1. Arrows shot with the Compound Bow are
	// tagged here instead: while the bow's releaseUsing runs, the shooter's use item is still the bow.
	private fun onEntityJoinLevel(event: EntityJoinLevelEvent) {
		if (event.level.isClientSide) return

		val arrow = event.entity as? AbstractArrow ?: return
		val owner = arrow.owner as? LivingEntity ?: return

		if (owner.useItem.item is CompoundBowItem) {
			arrow.isNoGravity = true
		}
	}

}
