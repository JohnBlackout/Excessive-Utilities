package dev.aaronhowser.mods.excessive_utilities.client.render

import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.ClientGridPower
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import dev.aaronhowser.mods.excessive_utilities.registry.ModItemTags
import dev.aaronhowser.mods.excessive_utilities.util.AaronShim.toComponent
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import net.minecraftforge.client.gui.overlay.IGuiOverlay

/**
 * Shows "usage / capacity GP" next to the crosshair while holding a GP item (mills, speed upgrades,
 * Power Manager...) or looking at a GP block.
 */
object GridPowerOverlay {

	const val ID = "grid_power"

	val OVERLAY = IGuiOverlay { _, guiGraphics, _, screenWidth, screenHeight ->
		render(guiGraphics, screenWidth, screenHeight)
	}

	private fun render(guiGraphics: GuiGraphics, screenWidth: Int, screenHeight: Int) {
		val minecraft = Minecraft.getInstance()
		val player = minecraft.player ?: return
		if (minecraft.options.hideGui) return

		if (!player.isHolding { it.`is`(ModItemTags.RENDER_GP_WHILE_HOLDING) }) {
			val hit = minecraft.hitResult
			if (hit == null || hit.type != HitResult.Type.BLOCK) return
			val state = player.level().getBlockState((hit as BlockHitResult).blockPos)
			if (!state.`is`(ModBlockTags.RENDER_GP_WHILE_LOOKING_AT)) return
		}

		val usage = ClientGridPower.format(ClientGridPower.usage)
		val capacity = ClientGridPower.format(ClientGridPower.capacity)

		val component = ModMenuLang.GP_WITH_CAPACITY.toComponent(usage, capacity)
		if (ClientGridPower.isOverloaded) {
			component.withStyle(ChatFormatting.RED)
		}

		guiGraphics.drawString(minecraft.font, component, screenWidth / 2 + 5, screenHeight / 2 + 5, 0xFFFFFF)
	}

}
