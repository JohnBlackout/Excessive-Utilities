package dev.aaronhowser.mods.excessive_utilities.client.render

import com.mojang.blaze3d.vertex.PoseStack
import dev.aaronhowser.mods.excessive_utilities.block.SpawnBlockerBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.LevelRenderer
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider

/** While holding a Magnum Torch or Chandelier, shows the area each placed one protects. */
class SpawnBlockerRenderer(@Suppress("UNUSED_PARAMETER") context: BlockEntityRendererProvider.Context) :
	BlockEntityRenderer<SpawnBlockerBlockEntity> {

	override fun render(
		blockEntity: SpawnBlockerBlockEntity,
		partialTick: Float,
		poseStack: PoseStack,
		bufferSource: MultiBufferSource,
		packedLight: Int,
		packedOverlay: Int
	) {
		val player = Minecraft.getInstance().player ?: return
		val block = blockEntity.blockState.block
		if (!player.isHolding(block.asItem())) return

		val isTorch = block == ModBlocks.MAGNUM_TORCH.get()
		val radius = if (isTorch) ServerConfig.CONFIG.magnumTorchRadius.get().toDouble() else ServerConfig.CONFIG.chandelierRadius.get().toDouble()
		val lines = bufferSource.getBuffer(RenderType.lines())

		LevelRenderer.renderLineBox(poseStack, lines, -radius, -radius, -radius, radius + 1, radius + 1, radius + 1, 1f, 1f, 1f, 0.4f)
		LevelRenderer.renderLineBox(poseStack, lines, 0.0, 0.0, 0.0, 1.0, 1.0, 1.0, 0.76f, 0.55f, 0.35f, 1f)
	}

	override fun shouldRenderOffScreen(blockEntity: SpawnBlockerBlockEntity): Boolean = true
	override fun getViewDistance(): Int = 256

}
