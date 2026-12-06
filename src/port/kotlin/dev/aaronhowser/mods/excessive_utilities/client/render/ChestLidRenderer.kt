package dev.aaronhowser.mods.excessive_utilities.client.render

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block.storage.CreativeChestBlock
import dev.aaronhowser.mods.excessive_utilities.block.storage.PlayerChestBlock
import dev.aaronhowser.mods.excessive_utilities.block.storage.TrashCanBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.LidBlockEntity
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.Sheets
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraftforge.client.model.data.ModelData

/**
 * Draws the lid of the Trash Chest and Player Chest, opening around its back edge. Their block models
 * (blockstates under src/port/resources/assets) only have the body; the item models keep the whole chest.
 */
class ChestLidRenderer<T>(
	@Suppress("UNUSED_PARAMETER") context: BlockEntityRendererProvider.Context
) : BlockEntityRenderer<T> where T : BlockEntity, T : LidBlockEntity {

	override fun render(
		blockEntity: T,
		partialTick: Float,
		poseStack: PoseStack,
		bufferSource: MultiBufferSource,
		packedLight: Int,
		packedOverlay: Int
	) {
		val state = blockEntity.blockState
		val block = state.block
		val lidModelLocation = when {
			block is PlayerChestBlock -> PLAYER_CHEST_LID
			block is TrashCanBlock && block.type == TrashCanBlock.Type.CHEST -> TRASH_CHEST_LID
			block is CreativeChestBlock -> CREATIVE_CHEST_LID
			else -> return
		}

		val facing = state.getValue(PlayerChestBlock.FACING)
		val openness = blockEntity.lid.getOpenness(partialTick)
		val eased = 1f - (1f - openness) * (1f - openness) * (1f - openness)

		val minecraft = Minecraft.getInstance()
		val model = minecraft.modelManager.getModel(lidModelLocation)

		poseStack.pushPose()

		// The models face north; turn them like the blockstate does.
		poseStack.translate(0.5, 0.0, 0.5)
		poseStack.mulPose(Axis.YP.rotationDegrees(180f - facing.toYRot()))
		poseStack.translate(-0.5, 0.0, -0.5)

		// Hinge on the back top edge of the body.
		poseStack.translate(0.0, HINGE_Y, HINGE_Z)
		poseStack.mulPose(Axis.XP.rotationDegrees(eased * 90f))
		poseStack.translate(0.0, -HINGE_Y, -HINGE_Z)

		minecraft.blockRenderer.modelRenderer.renderModel(
			poseStack.last(),
			bufferSource.getBuffer(Sheets.cutoutBlockSheet()),
			state,
			model,
			1f, 1f, 1f,
			packedLight,
			packedOverlay,
			ModelData.EMPTY,
			RenderType.cutout()
		)

		poseStack.popPose()
	}

	companion object {
		private const val HINGE_Y = 9.0 / 16.0
		private const val HINGE_Z = 15.0 / 16.0

		val TRASH_CHEST_LID: ResourceLocation = ExcessiveUtilities.modResource("block/trash_can_chest_lid")
		val PLAYER_CHEST_LID: ResourceLocation = ExcessiveUtilities.modResource("block/player_chest_lid")
		val CREATIVE_CHEST_LID: ResourceLocation = ExcessiveUtilities.modResource("block/creative_chest_lid")
		val LID_MODELS: List<ResourceLocation> = listOf(TRASH_CHEST_LID, PLAYER_CHEST_LID, CREATIVE_CHEST_LID)
	}

}
