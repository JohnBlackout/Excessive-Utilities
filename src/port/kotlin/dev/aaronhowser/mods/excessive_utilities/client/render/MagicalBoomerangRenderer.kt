package dev.aaronhowser.mods.excessive_utilities.client.render

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import dev.aaronhowser.mods.excessive_utilities.entity.MagicalBoomerangEntity
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.client.renderer.texture.TextureAtlas
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack

/** The boomerang item, lying flat and spinning. */
class MagicalBoomerangRenderer(context: EntityRendererProvider.Context) : EntityRenderer<MagicalBoomerangEntity>(context) {

	private val itemRenderer = context.itemRenderer
	private val stack by lazy { ItemStack(ModItems.MAGICAL_BOOMERANG.get()) }

	override fun render(entity: MagicalBoomerangEntity, entityYaw: Float, partialTick: Float, poseStack: PoseStack, buffer: MultiBufferSource, packedLight: Int) {
		super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight)
		poseStack.pushPose()
		poseStack.mulPose(Axis.YP.rotationDegrees(Mth.wrapDegrees((entity.tickCount + partialTick) * 20f)))
		poseStack.mulPose(Axis.XP.rotationDegrees(90f))
		itemRenderer.renderStatic(stack, ItemDisplayContext.GROUND, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, entity.level(), entity.id)
		poseStack.popPose()
	}

	@Suppress("DEPRECATION")
	override fun getTextureLocation(entity: MagicalBoomerangEntity): ResourceLocation = TextureAtlas.LOCATION_BLOCKS

}
