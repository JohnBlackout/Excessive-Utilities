package dev.aaronhowser.mods.excessive_utilities.menu.base.components

import net.minecraft.client.gui.GuiGraphics

/**
 * A widget whose tooltip is drawn by the screen after the slots. In 1.20.1 the widgets are drawn before the
 * item icons, and a tooltip drawn at that point changes the render state the icons are drawn with
 * (they came out brighter).
 */
interface DeferredTooltip {
	fun renderDeferredTooltip(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int)
}
