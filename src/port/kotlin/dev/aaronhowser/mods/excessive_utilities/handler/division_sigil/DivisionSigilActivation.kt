package dev.aaronhowser.mods.excessive_utilities.handler.division_sigil

import dev.aaronhowser.mods.excessive_utilities.handler.curse.CursedEarthBlock
import dev.aaronhowser.mods.excessive_utilities.item.misc.DivisionSigilItem
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.BlockTags
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.LightLayer
import net.minecraft.world.level.block.Blocks
import net.minecraft.tags.BiomeTags
import net.minecraftforge.event.entity.living.LivingDeathEvent

sealed interface DivisionSigilSetupResult {
	val messages: List<Component>

	data class Ready(override val messages: List<Component>) : DivisionSigilSetupResult
	data class Invalid(override val messages: List<Component>) : DivisionSigilSetupResult
}

/**
 * Activation: an Enchanting Table in the Overworld, under the open sky, ringed by redstone, on a 11x11 layer of dirt, in
 * darkness, at midnight. Killing a mob near it recharges the sigil and curses the dirt below.
 */
object DivisionSigilActivation {

	private fun msg(key: String, vararg args: Any): Component = Component.translatable("message.excessive_utilities.division.$key", *args)

	fun handleEntityDeath(event: LivingDeathEvent) {
		val victim = event.entity
		val level = victim.level() as? ServerLevel ?: return
		val killer = event.source.entity as? Player ?: return

		val sigil = findLowestChargeSigil(killer) ?: return
		val tablePos = findValidEnchantingTable(level, victim.blockPosition()) ?: return

		DivisionSigilItem.setRemainingUses(sigil, DivisionSigilItem.USES_AFTER_ACTIVATION)

		val below = tablePos.below()
		if (level.getBlockState(below).`is`(ModBlockTags.CURSED_EARTH_REPLACEABLE)) CursedEarthBlock.placeAndSpread(level, below)
	}

	private fun findLowestChargeSigil(player: Player): ItemStack? {
		val inventory = player.inventory
		var lowest: ItemStack? = null
		var lowestCharges = Int.MAX_VALUE
		for (i in 0 until inventory.containerSize) {
			val stack = inventory.getItem(i)
			if (!stack.`is`(ModItems.DIVISION_SIGIL.get()) || DivisionSigilItem.isInverted(stack)) continue
			val charges = DivisionSigilItem.getRemainingUses(stack)
			if (charges < lowestCharges) {
				lowestCharges = charges
				lowest = stack
			}
		}
		return lowest
	}

	private fun findValidEnchantingTable(level: ServerLevel, entityPos: BlockPos): BlockPos? {
		for (pos in BlockPos.betweenClosed(entityPos.offset(-10, -3, -10), entityPos.offset(10, 3, 10))) {
			if (!level.getBlockState(pos).`is`(Blocks.ENCHANTING_TABLE)) continue
			if (isValidSetup(level, pos) is DivisionSigilSetupResult.Ready) return pos.immutable()
		}
		return null
	}

	fun isValidSetup(level: ServerLevel, tablePos: BlockPos): DivisionSigilSetupResult {
		if (!level.isLoaded(tablePos) || !level.getBlockState(tablePos).`is`(Blocks.ENCHANTING_TABLE)) {
			return DivisionSigilSetupResult.Invalid(emptyList())
		}

		val messages = mutableListOf<Component>()

		if (!level.getBiome(tablePos).`is`(BiomeTags.IS_OVERWORLD)) messages += msg("overworld_only")
		if (!level.canSeeSky(tablePos)) messages += msg("see_sky")
		if (messages.isNotEmpty()) return DivisionSigilSetupResult.Invalid(messages)

		for (dx in -1..1) for (dz in -1..1) {
			if (dx == 0 && dz == 0) continue
			val pos = tablePos.offset(dx, 0, dz)
			if (!level.getBlockState(pos).`is`(Blocks.REDSTONE_WIRE)) {
				messages += msg("redstone")
				messages += msg("redstone_at", pos.x, pos.y, pos.z)
				return DivisionSigilSetupResult.Invalid(messages)
			}
		}

		for (pos in BlockPos.betweenClosed(tablePos.offset(-5, -1, -5), tablePos.offset(5, -1, 5))) {
			if (!level.getBlockState(pos).`is`(BlockTags.DIRT)) {
				messages += msg("dirt")
				messages += msg("dirt_at", pos.x, pos.y, pos.z)
				return DivisionSigilSetupResult.Invalid(messages)
			}
		}

		if (level.dayTime % 24_000L !in 17_500L..18_500L) messages += msg("midnight")
		if (level.getBrightness(LightLayer.BLOCK, tablePos.above()) > 7) messages += msg("darkness")
		if (messages.isNotEmpty()) return DivisionSigilSetupResult.Invalid(messages)

		return DivisionSigilSetupResult.Ready(listOf(msg("ready_one"), msg("ready_two")))
	}

}
