package dev.aaronhowser.mods.excessive_utilities.client

import dev.aaronhowser.mods.excessive_utilities.client.render.MagicalBoomerangRenderer
import dev.aaronhowser.mods.excessive_utilities.handler.key_handler.ClientKeyHandler
import dev.aaronhowser.mods.excessive_utilities.item.misc.AngelRingItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.EntityLassoItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.MagicalBoomerangItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.WateringCanItem
import net.minecraftforge.event.TickEvent
import dev.aaronhowser.mods.excessive_utilities.item.misc.HeatingCoilItem
import dev.aaronhowser.mods.excessive_utilities.item.misc.UnstableIngotItem
import net.minecraftforge.event.entity.player.ItemTooltipEvent
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferUploader
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.Tesselator
import com.mojang.blaze3d.vertex.VertexFormat
import dev.aaronhowser.mods.excessive_utilities.item.PaintbrushItem
import dev.aaronhowser.mods.excessive_utilities.item.SunCrystalItem
import net.minecraft.client.renderer.GameRenderer
import net.minecraft.client.renderer.ItemBlockRenderTypes
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.item.ItemProperties
import net.minecraft.resources.ResourceLocation
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import net.minecraft.world.item.DyeColor
import net.minecraftforge.client.event.RegisterColorHandlersEvent
import net.minecraftforge.eventbus.api.IEventBus
import dev.aaronhowser.mods.excessive_utilities.block_entity.storage.DrumBlockEntity
import net.minecraftforge.fluids.FluidStack
import dev.aaronhowser.mods.excessive_utilities.client.render.GridPowerOverlay
import dev.aaronhowser.mods.excessive_utilities.client.render.ManualMillBER
import dev.aaronhowser.mods.excessive_utilities.client.render.ChestLidRenderer
import dev.aaronhowser.mods.excessive_utilities.client.render.CreativeHarvestRenderer
import dev.aaronhowser.mods.excessive_utilities.client.render.ResturbedMobSpawnerRenderer
import dev.aaronhowser.mods.excessive_utilities.client.render.FlatTransferNodeRenderer
import dev.aaronhowser.mods.excessive_utilities.registry.ModEntityTypes
import net.minecraftforge.client.event.ModelEvent
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraftforge.client.event.EntityRenderersEvent
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent

// Client-only. Registered from the entry point through runWhenOn(Dist.CLIENT).
object ClientEvents {

	fun register(modBus: IEventBus) {
		modBus.addListener { event: RegisterColorHandlersEvent.Block -> registerBlockColors(event) }
		modBus.addListener { event: RegisterColorHandlersEvent.Item -> registerItemColors(event) }
		modBus.addListener { event: FMLClientSetupEvent -> event.enqueueWork { clientSetup() } }
		modBus.addListener { event: FMLClientSetupEvent -> ModMenuTypes.registerScreens(event) }
		modBus.addListener { event: EntityRenderersEvent.RegisterRenderers ->
			event.registerBlockEntityRenderer(ModBlockEntityTypes.MANUAL_MILL.get()) { context -> ManualMillBER(context) }
			event.registerBlockEntityRenderer(ModBlockEntityTypes.TRASH_CAN.get()) { context -> ChestLidRenderer(context) }
			event.registerBlockEntityRenderer(ModBlockEntityTypes.PLAYER_CHEST.get()) { context -> ChestLidRenderer(context) }
			event.registerBlockEntityRenderer(ModBlockEntityTypes.CREATIVE_CHEST.get()) { context -> ChestLidRenderer(context) }
			event.registerBlockEntityRenderer(ModBlockEntityTypes.CREATIVE_HARVEST.get()) { context -> CreativeHarvestRenderer(context) }
			event.registerBlockEntityRenderer(ModBlockEntityTypes.RESTURBED_MOB_SPAWNER.get()) { context -> ResturbedMobSpawnerRenderer(context) }
			event.registerBlockEntityRenderer(ModBlockEntityTypes.RAINBOW_GENERATOR.get()) { context ->
				dev.aaronhowser.mods.excessive_utilities.block_entity.generator.RainbowGeneratorRenderer(context)
			}
			event.registerBlockEntityRenderer(ModBlockEntityTypes.MAGNUM_TORCH.get()) { context ->
				dev.aaronhowser.mods.excessive_utilities.client.render.SpawnBlockerRenderer(context)
			}
			event.registerBlockEntityRenderer(ModBlockEntityTypes.CHANDELIER.get()) { context ->
				dev.aaronhowser.mods.excessive_utilities.client.render.SpawnBlockerRenderer(context)
			}
			event.registerEntityRenderer(ModEntityTypes.MAGICAL_BOOMERANG.get()) { context -> MagicalBoomerangRenderer(context) }
			event.registerEntityRenderer(ModEntityTypes.FLAT_TRANSFER_NODE.get()) { context -> FlatTransferNodeRenderer(context) }
		}
		modBus.addListener { event: ModelEvent.RegisterAdditional ->
			ChestLidRenderer.LID_MODELS.forEach { event.register(it) }
		}
		modBus.addListener { event: RegisterGuiOverlaysEvent ->
			event.registerAboveAll(GridPowerOverlay.ID, GridPowerOverlay.OVERLAY)
		}
	}

	fun registerForgeBus(forgeBus: IEventBus) {
		forgeBus.addListener { event: RenderBlockScreenEffectEvent -> onBlockScreenEffect(event) }
		forgeBus.addListener { event: ItemTooltipEvent -> UnstableIngotItem.handleTooltip(event) }
		forgeBus.addListener { event: net.minecraftforge.client.event.sound.PlaySoundEvent ->
			dev.aaronhowser.mods.excessive_utilities.block.misc.SoundMufflerBlockEntity.onPlaySound(event)
		}
		forgeBus.addListener { event: TickEvent.ClientTickEvent -> if (event.phase == TickEvent.Phase.END) ClientKeyHandler.updateControls() }
	}

	// Inside Dark Ineffable Glass vanilla would paint the block texture opaque (a black screen).
	// Draw a translucent dark tint instead.
	private fun onBlockScreenEffect(event: RenderBlockScreenEffectEvent) {
		if (event.overlayType != RenderBlockScreenEffectEvent.OverlayType.BLOCK) return
		if (!event.blockState.`is`(ModBlocks.DARK_INEFFABLE_GLASS.get())) return

		event.isCanceled = true
		drawTint(event.poseStack, 0.55f)
	}

	private fun drawTint(poseStack: PoseStack, alpha: Float) {
		RenderSystem.setShader { GameRenderer.getPositionColorShader() }
		RenderSystem.enableBlend()
		RenderSystem.defaultBlendFunc()

		val builder = Tesselator.getInstance().builder
		builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR)
		val matrix = poseStack.last().pose()
		builder.vertex(matrix, -1f, -1f, -0.5f).color(0f, 0f, 0f, alpha).endVertex()
		builder.vertex(matrix, 1f, -1f, -0.5f).color(0f, 0f, 0f, alpha).endVertex()
		builder.vertex(matrix, 1f, 1f, -0.5f).color(0f, 0f, 0f, alpha).endVertex()
		builder.vertex(matrix, -1f, 1f, -0.5f).color(0f, 0f, 0f, alpha).endVertex()
		BufferUploader.drawWithShader(builder.end())

		RenderSystem.disableBlend()
	}

	private fun clientSetup() {
		// Glass: transparent texture pixels need the translucent layer (set explicitly, not only via the model's render_type)
		for (glass in listOf(
			ModBlocks.ETHEREAL_GLASS,
			ModBlocks.INVERTED_ETHEREAL_GLASS,
			ModBlocks.INEFFABLE_GLASS,
			ModBlocks.INVERTED_INEFFABLE_GLASS,
			ModBlocks.DARK_INEFFABLE_GLASS
		)) {
			ItemBlockRenderTypes.setRenderLayer(glass.get(), RenderType.translucent())
		}

		for (glass in ModBlocks.PLAIN_GLASSES) {
			ItemBlockRenderTypes.setRenderLayer(glass.get(), RenderType.translucent())
		}

		// In 1.20.1 only the vanilla bow comes with the "pull"/"pulling" model predicates
		val bow = ModItems.COMPOUND_BOW.get()
		ItemProperties.register(bow, ResourceLocation("pull")) { stack, _, entity, _ ->
			if (entity == null || entity.useItem != stack) 0f
			else (stack.useDuration - entity.useItemRemainingTicks) / 20f
		}
		ItemProperties.register(bow, ResourceLocation("pulling")) { stack, _, entity, _ ->
			if (entity != null && entity.isUsingItem && entity.useItem == stack) 1f else 0f
		}

		for (lasso in listOf(ModItems.GOLDEN_LASSO.get(), ModItems.CURSED_LASSO.get())) {
			ItemProperties.register(lasso, EntityLassoItem.HAS_ENTITY) { stack, _, _, _ ->
				if (stack.tag?.contains(EntityLassoItem.TYPE_NBT) == true) 1f else 0f
			}
		}
		ItemProperties.register(ModItems.ANGEL_RING.get(), AngelRingItem.RING_TYPE) { stack, level, entity, seed ->
			AngelRingItem.typePredicate(stack, level, entity, seed)
		}
		for (can in listOf(ModItems.WATERING_CAN.get(), ModItems.REINFORCED_WATERING_CAN.get())) {
			ItemProperties.register(can, WateringCanItem.IS_BROKEN_PREDICATE) { stack, _, _, _ -> if (WateringCanItem.isBroken(stack)) 1f else 0f }
		}
		ItemProperties.register(ModItems.MAGICAL_BOOMERANG.get(), MagicalBoomerangItem.THROWN_PREDICATE) { stack, _, _, _ ->
			if (MagicalBoomerangItem.isThrown(stack)) 1f else 0f
		}
	}

	// 1.21 DyeColor.textureDiffuseColor was an ARGB int; in 1.20.1 it is a float[3] of the same values.
	private fun diffuseRgb(color: DyeColor): Int {
		val rgb = color.textureDiffuseColors
		val r = (rgb[0] * 255f).toInt()
		val g = (rgb[1] * 255f).toInt()
		val b = (rgb[2] * 255f).toInt()
		return (r shl 16) or (g shl 8) or b
	}

	private fun registerBlockColors(event: RegisterColorHandlersEvent.Block) {
		// Drums: the middle band (tint index 1) takes the colour of the stored fluid.
		event.register({ _, level, pos, tintIndex ->
			if (tintIndex != 1 || level == null || pos == null) return@register -1
			val drum = level.getBlockEntity(pos) as? DrumBlockEntity ?: return@register -1
			val fluid = drum.tank.fluid
			if (fluid.isEmpty) -1 else FluidColors.get(fluid.fluid)
		}, *ModBlocks.DRUMS.map { it.get() }.toTypedArray())
		for (color in DyeColor.entries) {
			val rgb = diffuseRgb(color)
			event.register({ _, _, _, _ -> rgb }, ModBlocks.LAPIS_CAELESTI.getValue(color).get())
		}
	}

	private fun registerItemColors(event: RegisterColorHandlersEvent.Item) {
		event.register({ stack, tintIndex ->
			if (tintIndex != 1) return@register -1
			val tankTag = stack.getTagElement("BlockEntityTag")?.getCompound(DrumBlockEntity.TANK_NBT) ?: return@register -1
			val fluid = FluidStack.loadFluidStackFromNBT(tankTag)
			if (fluid.isEmpty) -1 else FluidColors.get(fluid.fluid)
		}, *ModBlocks.DRUMS.map { it.get() }.toTypedArray())
		event.register({ stack, tint -> SunCrystalItem.getItemColor(stack, tint) }, ModItems.SUN_CRYSTAL.get())
		event.register({ stack, tint -> HeatingCoilItem.getItemColor(stack, tint) }, ModItems.HEATING_COIL.get())
		event.register({ stack, tint -> UnstableIngotItem.getColor(stack, tint) }, ModItems.UNSTABLE_INGOT.get())
		event.register({ stack, tint -> PaintbrushItem.getItemColor(stack, tint) }, ModItems.PAINTBRUSH.get())
		for (color in DyeColor.entries) {
			val rgb = diffuseRgb(color)
			event.register({ _, _ -> rgb }, ModBlocks.LAPIS_CAELESTI.getValue(color).get())
		}
	}

}
