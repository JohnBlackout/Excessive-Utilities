package dev.aaronhowser.mods.excessive_utilities.attachment

import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Player
import net.minecraftforge.event.entity.player.PlayerEvent
import java.util.UUID

/**
 * Soul Fragments taken from (Etheric Sword) or given to (Soul Fragment) a player change their max health.
 * The count lives in the player's persisted NBT so it survives death (1.21: a data attachment).
 */
object SoulDebt {

	enum class OnDeathConfig { KEEP, RESET, REMOVE_NEGATIVE }

	private const val NBT_KEY = "excessive_utilities:soul_fragments"
	val ATTRIBUTE_MODIFIER_UUID: UUID = UUID.fromString("5f2a6c1e-8a43-4b8e-a5a1-1c9e5d0b7a01")

	private fun persisted(player: Player): CompoundTag {
		val data = player.persistentData
		if (!data.contains(Player.PERSISTED_NBT_TAG)) data.put(Player.PERSISTED_NBT_TAG, CompoundTag())
		return data.getCompound(Player.PERSISTED_NBT_TAG)
	}

	fun getNetSoulFragments(player: Player): Int = persisted(player).getInt(NBT_KEY)

	private fun setNetSoulFragments(player: Player, amount: Int) = persisted(player).putInt(NBT_KEY, amount)

	fun absorbSoulFragment(player: Player, amount: Int) {
		changeSoulFragmentAmount(player, amount)
	}

	fun removeSoulFragment(player: Player, amount: Int): Boolean = changeSoulFragmentAmount(player, -amount)

	fun changeSoulFragmentAmount(player: Player, amount: Int): Boolean {
		val healthMod = amount * ServerConfig.CONFIG.healthPerSoulFragment.get()
		if (player.getAttributeValue(Attributes.MAX_HEALTH) + healthMod <= 0) return false

		setNetSoulFragments(player, getNetSoulFragments(player) + amount)
		updateSoulDebt(player)
		return true
	}

	fun updateSoulDebt(player: Player) {
		val maxHealth = player.getAttribute(Attributes.MAX_HEALTH) ?: return
		maxHealth.removeModifier(ATTRIBUTE_MODIFIER_UUID)

		val net = getNetSoulFragments(player)
		if (net != 0) {
			maxHealth.addPermanentModifier(
				AttributeModifier(
					ATTRIBUTE_MODIFIER_UUID,
					"Soul debt",
					net * ServerConfig.CONFIG.healthPerSoulFragment.get(),
					AttributeModifier.Operation.ADDITION
				)
			)
		}
		if (player.health > player.maxHealth) player.health = player.maxHealth
	}

	fun onRespawn(event: PlayerEvent.PlayerRespawnEvent) {
		val player = event.entity
		if (!event.isEndConquered) {
			when (ServerConfig.CONFIG.soulFragmentResetOnDeath.get()) {
				OnDeathConfig.KEEP -> {}
				OnDeathConfig.RESET -> setNetSoulFragments(player, 0)
				OnDeathConfig.REMOVE_NEGATIVE -> if (getNetSoulFragments(player) < 0) setNetSoulFragments(player, 0)
			}
		}
		// The respawned player is a new entity, so the modifier has to be put back
		updateSoulDebt(player)
	}

	fun onLogin(event: PlayerEvent.PlayerLoggedInEvent) = updateSoulDebt(event.entity)

}
