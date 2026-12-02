package dev.aaronhowser.mods.excessive_utilities.block_entity.generator

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block.GeneratorBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorContainer
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorType
import dev.aaronhowser.mods.excessive_utilities.config.ClientConfig
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.Mth
import net.minecraft.util.RandomSource
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.alchemy.Potion
import net.minecraft.world.item.alchemy.PotionBrewing
import net.minecraft.world.item.alchemy.PotionUtils
import net.minecraft.world.item.alchemy.Potions
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.saveddata.SavedData
import net.minecraftforge.energy.EnergyStorage
import net.minecraftforge.items.IItemHandlerModifiable
import org.joml.Vector3f
import java.awt.Color
import java.util.UUID
import kotlin.math.pow

/**
 * Burns potions: the more brewing steps a potion takes from water, the more FE (100 * 4^steps over 10 seconds).
 * Water bottles give a token 1 FE/t for 10 ticks.
 */
class PotionGeneratorBlockEntity(pos: BlockPos, blockState: BlockState) :
	GeneratorBlockEntity(ModBlockEntityTypes.POTION_GENERATOR.get(), pos, blockState) {

	override val generatorType: GeneratorType = GeneratorType.POTION

	override fun isValidInput(itemStack: ItemStack): Boolean = PotionUtils.getPotion(itemStack) != Potions.EMPTY

	override fun tryStartBurning(level: ServerLevel): Boolean {
		if (burnTimeRemaining > 0) return false
		val input = container.getItem(GeneratorContainer.INPUT_SLOT)
		if (input.isEmpty) return false

		val potion = PotionUtils.getPotion(input)
		if (potion == Potions.EMPTY) return false

		if (potion == Potions.WATER) {
			burnTimeRemaining = 10
			fePerTick = 1
		} else {
			val power = getPowerFromSteps(brewingSteps(potion))
			val duration = 200
			fePerTick = Mth.ceil(power / duration.toDouble())
			burnTimeRemaining = duration
		}

		consumeInputItem(level, input)
		setChanged()
		return true
	}

	companion object {
		fun getPowerFromSteps(steps: Int): Int = 100 * Mth.ceil(4.0.pow(steps))

		/** Mixes of vanilla brewing as (from, to) pairs, read once by reflection (the list is private in 1.20.1). */
		private val mixes: List<Pair<Potion, Potion>> by lazy {
			try {
				PotionBrewing::class.java.declaredFields
					.filter { java.lang.reflect.Modifier.isStatic(it.modifiers) && List::class.java.isAssignableFrom(it.type) }
					.map { field ->
						field.isAccessible = true
						(field.get(null) as List<*>).mapNotNull { mix -> mixPotions(mix) }
					}
					.firstOrNull { it.isNotEmpty() }
					?: emptyList()
			} catch (e: Exception) {
				ExcessiveUtilities.LOGGER.warn("Potion Generator could not read the brewing recipes", e)
				emptyList()
			}
		}

		/** The (from, to) potions of one brewing mix, whatever the field names are. */
		private fun mixPotions(mix: Any?): Pair<Potion, Potion>? {
			if (mix == null) return null
			val potions = mix.javaClass.declaredFields
				.filter { !java.lang.reflect.Modifier.isStatic(it.modifiers) }
				.mapNotNull { field ->
					field.isAccessible = true
					when (val value = field.get(mix)) {
						is Potion -> value
						is net.minecraft.core.Holder<*> -> value.value() as? Potion
						else -> null
					}
				}
			return if (potions.size >= 2) potions.first() to potions.last() else null
		}

		fun brewingSteps(potion: Potion): Int {
			var current = potion
			var steps = 0
			while (steps < 100) {
				val from = mixes.firstOrNull { it.second == current }?.first ?: break
				current = from
				steps++
			}
			return steps
		}
	}

}

/** All Rainbow Generators of a player know which of their generator types produced FE in the last 10 ticks. */
class RainbowGeneratorHandler : SavedData() {

	class PlayerGeneratorNetwork {
		private val generators: MutableSet<GeneratorBlockEntity> = mutableSetOf()
		var rainbowGeneratedThisTick = false

		fun getActiveGeneratorTypes(): Set<GeneratorType> =
			generators.filter { it.isContributingToRainbowGen() }.map { it.generatorType }.toSet()

		fun allTypesActive(): Boolean = getActiveGeneratorTypes().containsAll(GeneratorType.NON_RAINBOW)
		fun addGenerator(generator: GeneratorBlockEntity) = generators.add(generator)
		fun isEmpty(): Boolean = generators.isEmpty()

		fun tick() {
			generators.removeIf { it.isRemoved }
			rainbowGeneratedThisTick = false
		}
	}

	private val networks: MutableMap<UUID, PlayerGeneratorNetwork> = mutableMapOf()

	fun getGeneratorNetwork(uuid: UUID): PlayerGeneratorNetwork = networks.getOrPut(uuid) { PlayerGeneratorNetwork() }

	fun tick() {
		networks.values.forEach { it.tick() }
		networks.entries.removeIf { it.value.isEmpty() }
	}

	override fun save(tag: CompoundTag): CompoundTag = tag

	companion object {
		fun get(level: ServerLevel): RainbowGeneratorHandler =
			level.server.overworld().dataStorage.computeIfAbsent({ RainbowGeneratorHandler() }, ::RainbowGeneratorHandler, "eu_rainbow_generator_handler")
	}

}

/** Produces a huge amount of FE while every other kind of generator of its owner is running. */
class RainbowGeneratorBlockEntity(pos: BlockPos, blockState: BlockState) :
	GeneratorBlockEntity(ModBlockEntityTypes.RAINBOW_GENERATOR.get(), pos, blockState) {

	override val generatorType: GeneratorType = GeneratorType.RAINBOW
	override val energyStorage: EnergyStorage = EnergyStorage(1_000_000_000)

	override fun getItemHandler(direction: Direction?): IItemHandlerModifiable? = null
	override fun isValidInput(itemStack: ItemStack): Boolean = false
	override fun isValidUpgrade(itemStack: ItemStack): Boolean = false

	override fun tryStartBurning(level: ServerLevel): Boolean {
		val owner = ownerUuid ?: return false
		val network = RainbowGeneratorHandler.get(level).getGeneratorNetwork(owner)
		if (network.rainbowGeneratedThisTick || !network.allTypesActive()) return false

		fePerTick = ServerConfig.CONFIG.rainbowGeneratorFePerTick.get()
		burnTimeRemaining = 1
		network.rainbowGeneratedThisTick = true
		setChanged()
		return true
	}

}

/** Rainbow rays like the dying Ender Dragon's, while the generator runs. */
class RainbowGeneratorRenderer(@Suppress("UNUSED_PARAMETER") context: BlockEntityRendererProvider.Context) :
	BlockEntityRenderer<RainbowGeneratorBlockEntity> {

	override fun render(
		blockEntity: RainbowGeneratorBlockEntity,
		partialTick: Float,
		poseStack: PoseStack,
		bufferSource: MultiBufferSource,
		packedLight: Int,
		packedOverlay: Int
	) {
		if (!blockEntity.blockState.getValue(GeneratorBlock.LIT)) return
		val width = ClientConfig.CONFIG.rainbowGeneratorRayWidth.get().toFloat()
		val length = ClientConfig.CONFIG.rainbowGeneratorRayLength.get().toFloat()
		if (width <= 0 || length <= 0) return

		val time = ((blockEntity.level?.gameTime ?: 0L) + partialTick) * ClientConfig.CONFIG.rainbowGeneratorTimeFactor.get().toFloat()
		val center = Color.HSBtoRGB(time % 1f, 1f, 1f)

		poseStack.pushPose()
		poseStack.translate(0.5f, 0.5f, 0.5f)
		renderRays(poseStack, bufferSource, time, center, length, width)
		poseStack.popPose()
	}

	override fun shouldRenderOffScreen(blockEntity: RainbowGeneratorBlockEntity): Boolean = true

	/** Same shape as vanilla's EnderDragonRenderer death rays. */
	private fun renderRays(poseStack: PoseStack, buffers: MultiBufferSource, time: Float, color: Int, length: Float, width: Float) {
		val random = RandomSource.create(432L)
		val consumer = buffers.getBuffer(RenderType.lightning())
		val r = (color shr 16) and 0xFF
		val g = (color shr 8) and 0xFF
		val b = color and 0xFF
		val rays = 30

		poseStack.pushPose()
		for (i in 0 until rays) {
			poseStack.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360f))
			poseStack.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360f))
			poseStack.mulPose(Axis.ZP.rotationDegrees(random.nextFloat() * 360f))
			poseStack.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360f))
			poseStack.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360f))
			poseStack.mulPose(Axis.ZP.rotationDegrees(random.nextFloat() * 360f + time * 90f))
			val rayLength = (random.nextFloat() * 20f + 5f) / 25f * length
			val rayWidth = (random.nextFloat() * 2f + 1f) / 3f * width
			val matrix = poseStack.last().pose()
			val p1 = Vector3f(-HALF_SQRT_3 * rayWidth, rayLength, -0.5f * rayWidth)
			val p2 = Vector3f(HALF_SQRT_3 * rayWidth, rayLength, -0.5f * rayWidth)
			val p3 = Vector3f(0f, rayLength, rayWidth)
			for ((a, c) in listOf(p1 to p2, p2 to p3, p3 to p1)) {
				consumer.vertex(matrix, 0f, 0f, 0f).color(r, g, b, 255).endVertex()
				consumer.vertex(matrix, a.x, a.y, a.z).color(r, g, b, 0).endVertex()
				consumer.vertex(matrix, c.x, c.y, c.z).color(r, g, b, 0).endVertex()
				consumer.vertex(matrix, 0f, 0f, 0f).color(r, g, b, 255).endVertex()
			}
		}
		poseStack.popPose()
	}

	companion object {
		private val HALF_SQRT_3 = (Math.sqrt(3.0) / 2.0).toFloat()
	}

}
