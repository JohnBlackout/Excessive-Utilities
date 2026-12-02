package dev.aaronhowser.mods.excessive_utilities.client.render.bewlr

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import dev.aaronhowser.mods.excessive_utilities.item.misc.OpiniumCoreItem
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.util.Mth
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraftforge.client.extensions.common.IClientItemExtensions

/** The core's tier items spinning: the center one, with four small outer ones orbiting it. */
class OpiniumCoreBEWLR : BlockEntityWithoutLevelRenderer(
	Minecraft.getInstance().blockEntityRenderDispatcher,
	Minecraft.getInstance().entityModels
) {

	override fun renderByItem(
		stack: ItemStack,
		displayContext: ItemDisplayContext,
		poseStack: PoseStack,
		buffer: MultiBufferSource,
		packedLight: Int,
		packedOverlay: Int
	) {
		val tier = OpiniumCoreItem.getTier(stack)
		val minecraft = Minecraft.getInstance()
		val time = (minecraft.level?.gameTime ?: 0L) + minecraft.frameTime
		val itemRenderer = minecraft.itemRenderer

		poseStack.pushPose()
		poseStack.translate(0.5, 0.5, 0.5)
		poseStack.mulPose(Axis.YP.rotationDegrees(Mth.wrapDegrees(time * 4f)))
		poseStack.mulPose(Axis.XP.rotationDegrees(Mth.wrapDegrees(time * 2f)))
		poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.wrapDegrees(time * 1f)))
		poseStack.scale(0.5f, 0.5f, 0.5f)
		itemRenderer.renderStatic(tier.center(), displayContext, packedLight, packedOverlay, poseStack, buffer, null, 0)
		poseStack.popPose()

		val outer = tier.outer()
		poseStack.pushPose()
		poseStack.translate(0.5, 0.5, 0.5)
		poseStack.mulPose(Axis.YP.rotationDegrees(Mth.wrapDegrees(time * 2f)))
		poseStack.mulPose(Axis.XP.rotationDegrees(Mth.wrapDegrees(time * 2f)))
		poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.wrapDegrees(time * 1f)))
		for ((dx, dz) in listOf(0.3 to 0.0, -0.3 to 0.0, 0.0 to 0.3, 0.0 to -0.3)) {
			poseStack.pushPose()
			poseStack.translate(dx, 0.0, dz)
			poseStack.scale(0.25f, 0.25f, 0.25f)
			itemRenderer.renderStatic(outer, displayContext, packedLight, packedOverlay, poseStack, buffer, null, 0)
			poseStack.popPose()
		}
		poseStack.popPose()
	}

	object ClientItemExtensions : IClientItemExtensions {
		private val renderer by lazy { OpiniumCoreBEWLR() }
		override fun getCustomRenderer(): BlockEntityWithoutLevelRenderer = renderer
	}

}
