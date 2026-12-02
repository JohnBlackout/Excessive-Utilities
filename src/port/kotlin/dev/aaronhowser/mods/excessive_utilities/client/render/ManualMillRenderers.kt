package dev.aaronhowser.mods.excessive_utilities.client.render

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import dev.aaronhowser.mods.excessive_utilities.block_entity.mill.ManualMillBlockEntity
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.util.Mth
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level

/** Draws the redstone gear lying on top of the Manual Mill, turned by [degrees]. */
private fun renderGear(poseStack: PoseStack, buffer: MultiBufferSource, light: Int, overlay: Int, degrees: Float, level: Level?) {
	poseStack.pushPose()
	poseStack.translate(0.5, 0.4, 0.5)
	poseStack.mulPose(Axis.YP.rotationDegrees(degrees))
	poseStack.mulPose(Axis.XP.rotationDegrees(90f))

	Minecraft.getInstance().itemRenderer.renderStatic(
		ItemStack(ModItems.REDSTONE_GEAR.get()),
		ItemDisplayContext.NONE,
		light,
		overlay,
		poseStack,
		buffer,
		level,
		0
	)
	poseStack.popPose()
}

class ManualMillBER(
	@Suppress("unused") val context: BlockEntityRendererProvider.Context
) : BlockEntityRenderer<ManualMillBlockEntity> {

	override fun render(
		blockEntity: ManualMillBlockEntity,
		partialTick: Float,
		poseStack: PoseStack,
		bufferSource: MultiBufferSource,
		packedLight: Int,
		packedOverlay: Int
	) {
		val turnDegrees = Mth.rotLerp(partialTick, blockEntity.prevTurnDegrees, blockEntity.turnDegrees)
		renderGear(poseStack, bufferSource, packedLight, packedOverlay, turnDegrees, blockEntity.level)
	}
}

/** Item form: the block model plus a slowly turning gear. */
class ManualMillItemRenderer : BlockEntityWithoutLevelRenderer(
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
		val minecraft = Minecraft.getInstance()
		val time = (minecraft.level?.gameTime ?: 0L) + minecraft.frameTime
		val turnDegrees = Mth.wrapDegrees(time * 0.8f)

		minecraft.blockRenderer.renderSingleBlock(
			ModBlocks.MANUAL_MILL.get().defaultBlockState(),
			poseStack,
			buffer,
			packedLight,
			packedOverlay
		)

		renderGear(poseStack, buffer, packedLight, packedOverlay, turnDegrees, null)
	}

	companion object {
		val INSTANCE: ManualMillItemRenderer by lazy { ManualMillItemRenderer() }
	}
}
