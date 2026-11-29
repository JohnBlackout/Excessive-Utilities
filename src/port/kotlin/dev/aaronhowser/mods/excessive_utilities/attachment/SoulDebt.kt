package dev.aaronhowser.mods.excessive_utilities.attachment

// Only the config enum is ported so far; the soul debt attachment itself comes with the capability/attachment stage.
object SoulDebt {
	enum class OnDeathConfig { KEEP, RESET, REMOVE_NEGATIVE }
}
