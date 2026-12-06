package dev.aaronhowser.mods.excessive_utilities.client.render

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import dev.aaronhowser.mods.excessive_utilities.block.misc.ResturbedMobSpawnerBlockEntity
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.client.renderer.entity.EntityRenderDispatcher
import net.minecraft.util.Mth

/** The spinning mob inside, like vanilla's SpawnerRenderer (which only takes the vanilla block entity). */
class ResturbedMobSpawnerRenderer(context: BlockEntityRendererProvider.Context) : BlockEntityRenderer<ResturbedMobSpawnerBlockEntity> {

	private val entityRenderer: EntityRenderDispatcher = context.entityRenderer

	override fun render(
		blockEntity: ResturbedMobSpawnerBlockEntity,
		partialTick: Float,
		poseStack: PoseStack,
		bufferSource: MultiBufferSource,
		packedLight: Int,
		packedOverlay: Int
	) {
		val level = blockEntity.level ?: return
		val spawner = blockEntity.spawner
		val entity = spawner.getOrCreateDisplayEntity(level, level.random, blockEntity.blockPos) ?: return

		poseStack.pushPose()
		var scale = 0.53125f
		val size = maxOf(entity.bbWidth, entity.bbHeight)
		if (size > 1f) scale /= size
		poseStack.translate(0.5, 0.4, 0.5)
		// Switched off by redstone the spawner stops ticking, so the last two spin values stay apart: don't blend them
		val powered = level.hasNeighborSignal(blockEntity.blockPos)
		val spin = if (powered) spawner.spin else Mth.lerp(partialTick.toDouble(), spawner.getoSpin(), spawner.spin)
		poseStack.mulPose(Axis.YP.rotationDegrees(spin.toFloat() * 10f))
		poseStack.translate(0.0, -0.2, 0.0)
		poseStack.mulPose(Axis.XP.rotationDegrees(-30f))
		poseStack.scale(scale, scale, scale)
		entityRenderer.render(entity, 0.0, 0.0, 0.0, 0f, if (powered) 0f else partialTick, poseStack, bufferSource, packedLight)
		poseStack.popPose()
	}

}
