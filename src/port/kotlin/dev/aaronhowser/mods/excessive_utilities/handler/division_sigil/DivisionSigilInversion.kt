package dev.aaronhowser.mods.excessive_utilities.handler.division_sigil

import dev.aaronhowser.mods.excessive_utilities.item.misc.DivisionSigilItem
import dev.aaronhowser.mods.excessive_utilities.registry.ModEntityTypeTags
import dev.aaronhowser.mods.excessive_utilities.registry.ModItemTags
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import dev.aaronhowser.mods.excessive_utilities.util.Caps
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.Blocks
import net.minecraft.tags.BiomeTags
import net.minecraftforge.event.entity.living.LivingDeathEvent

/**
 * Inversion: a Beacon in the End with a redstone/string spiral around it and a chest 5 blocks away on each side, holding
 * 12 kinds of items of each element. Killing an Iron Golem there starts the ritual (InversionRitual).
 */
object DivisionSigilInversion {

	private const val CHEST_OFFSET = 5

	private fun msg(key: String, vararg args: Any): Component = Component.translatable("message.excessive_utilities.inversion.$key", *args)

	fun handleEntityDeath(event: LivingDeathEvent) {
		val victim = event.entity
		val level = victim.level() as? ServerLevel ?: return
		if (!victim.type.`is`(ModEntityTypeTags.INVERSION_RITUAL_SACRIFICE)) return
		val killer = event.source.entity as? Player ?: return

		if (findFirstUninvertedSigil(killer) == null) return
		val beaconPos = findValidBeacon(level, victim.blockPosition()) ?: return
		InversionRitual.start(level, killer, beaconPos)
	}

	fun invertSigil(player: Player) {
		val sigil = findFirstUninvertedSigil(player) ?: return
		DivisionSigilItem.invert(sigil)
	}

	private fun findFirstUninvertedSigil(player: Player): ItemStack? {
		val inventory = player.inventory
		for (i in 0 until inventory.containerSize) {
			val stack = inventory.getItem(i)
			if (stack.`is`(ModItems.DIVISION_SIGIL.get()) && !DivisionSigilItem.isInverted(stack)) return stack
		}
		return null
	}

	private fun findValidBeacon(level: ServerLevel, entityPos: BlockPos): BlockPos? {
		for (pos in BlockPos.betweenClosed(entityPos.offset(-10, -3, -10), entityPos.offset(10, 3, 10))) {
			if (!level.getBlockState(pos).`is`(Blocks.BEACON)) continue
			if (isValidSetup(level, pos) is DivisionSigilSetupResult.Ready) return pos.immutable()
		}
		return null
	}

	fun isValidSetup(level: ServerLevel, beaconPos: BlockPos): DivisionSigilSetupResult {
		if (!level.isLoaded(beaconPos) || !level.getBlockState(beaconPos).`is`(Blocks.BEACON)) {
			return DivisionSigilSetupResult.Invalid(emptyList())
		}

		val messages = mutableListOf<Component>()

		if (!level.getBiome(beaconPos).`is`(BiomeTags.IS_END)) {
			return DivisionSigilSetupResult.Invalid(listOf(msg("end_only")))
		}

		for (direction in Direction.Plane.HORIZONTAL) {
			val pos = beaconPos.relative(direction, CHEST_OFFSET)
			if (Caps.items(level, pos, direction.opposite) == null) messages += msg("missing_chest", direction.getName())
		}
		if (messages.isNotEmpty()) return DivisionSigilSetupResult.Invalid(messages)

		checkPattern(level, beaconPos)?.let { return DivisionSigilSetupResult.Invalid(listOf(it)) }

		val requirements = mapOf(
			Direction.NORTH to ModItemTags.CHILDREN_OF_FIRE,
			Direction.SOUTH to ModItemTags.GIFTS_OF_EARTH,
			Direction.EAST to ModItemTags.DESCENDANTS_OF_WATER,
			Direction.WEST to ModItemTags.SPICES_OF_AIR
		)
		for ((direction, tag) in requirements) {
			val handler = Caps.items(level, beaconPos.relative(direction, CHEST_OFFSET), direction.opposite) ?: continue
			val stacks = (0 until handler.slots).map { handler.getStackInSlot(it) }.filter { it.`is`(tag) }
			// Potions are all one item, so for water the stacks are counted instead
			val count = if (tag == ModItemTags.DESCENDANTS_OF_WATER) stacks.sumOf { it.count } else stacks.map { it.item }.toSet().size
			if (count < REQUIRED_COUNT) {
				messages += msg("missing_items", REQUIRED_COUNT, tag.location.toString(), direction.getName(), count)
			}
		}
		if (messages.isNotEmpty()) return DivisionSigilSetupResult.Invalid(messages)

		return DivisionSigilSetupResult.Ready(listOf(msg("ready_one"), msg("ready_two")))
	}

	private const val REQUIRED_COUNT = 12

	/** ◼ = redstone wire, ◻ = string (tripwire), B = the beacon. Row 0 is 4 blocks south, column 0 is 4 blocks east. */
	private val PATTERN = listOf(
		"◼◻◻◻◻◻◻◻◻",
		"◼◻◼◼◼◼◼◼◼",
		"◼◻◼◻◻◻◻◻◼",
		"◼◻◼◻◼◼◼◻◼",
		"◼◻◼◻B◻◼◻◼",
		"◼◻◼◼◼◻◼◻◼",
		"◼◻◻◻◻◻◼◻◼",
		"◼◼◼◼◼◼◼◻◼",
		"◻◻◻◻◻◻◻◻◼",
	)

	private fun checkPattern(level: ServerLevel, beaconPos: BlockPos): Component? {
		for ((row, line) in PATTERN.withIndex()) {
			for ((column, char) in line.withIndex()) {
				val pos = beaconPos.north(row - 4).west(column - 4)
				val state = level.getBlockState(pos)
				if (char == '◼' && !state.`is`(Blocks.REDSTONE_WIRE)) return msg("missing_redstone", pos.x, pos.y, pos.z)
				if (char == '◻' && !state.`is`(Blocks.TRIPWIRE)) return msg("missing_string", pos.x, pos.y, pos.z)
			}
		}
		return null
	}


}
