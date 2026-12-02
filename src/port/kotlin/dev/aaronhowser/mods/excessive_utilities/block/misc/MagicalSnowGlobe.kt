package dev.aaronhowser.mods.excessive_utilities.block.misc

import com.google.gson.JsonObject
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeSerializers
import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.core.Holder
import net.minecraft.core.RegistryAccess
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.resources.ResourceLocation
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.tags.BiomeTags
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.Entity
import net.minecraft.world.inventory.CraftingContainer
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.ShapedRecipe
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.biome.Biome
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraftforge.common.Tags

/**
 * Which biome types a Magical Snow Globe has visited. Kept in the item's BlockEntityTag.Progress, so placing and breaking
 * it keeps the progress (1.21: a data component).
 */
data class SnowGlobeProgress(val biomes: Map<TagKey<Biome>, Boolean>, val amountRequired: Int) {

	val isComplete: Boolean get() = biomes.values.count { it } >= amountRequired

	fun withVisited(biome: Holder<Biome>): SnowGlobeProgress? {
		var found = false
		val newMap = biomes.mapValues { (tag, done) ->
			if (!done && biome.`is`(tag)) {
				found = true
				true
			} else done
		}
		return if (found) SnowGlobeProgress(newMap, amountRequired) else null
	}

	fun save(): CompoundTag {
		val tag = CompoundTag()
		val biomesTag = CompoundTag()
		for ((biomeTag, done) in biomes) biomesTag.putBoolean(biomeTag.location.toString(), done)
		tag.put("Biomes", biomesTag)
		tag.putInt("Required", amountRequired)
		return tag
	}

	companion object {
		val DEFAULT = SnowGlobeProgress(
			linkedMapOf(
				BiomeTags.IS_FOREST to false,
				BiomeTags.IS_HILL to false,
				BiomeTags.IS_JUNGLE to false,
				Tags.Biomes.IS_MAGICAL to false,
				BiomeTags.IS_MOUNTAIN to false,
				BiomeTags.IS_OCEAN to false,
				Tags.Biomes.IS_PLAINS to false,
				Tags.Biomes.IS_SANDY to false,
				Tags.Biomes.IS_SNOWY to false,
				Tags.Biomes.IS_SWAMP to false,
				BiomeTags.IS_END to false,
				BiomeTags.IS_NETHER to false
			),
			7
		)

		fun load(tag: CompoundTag): SnowGlobeProgress {
			if (!tag.contains("Biomes")) return DEFAULT
			val biomesTag = tag.getCompound("Biomes")
			val map = linkedMapOf<TagKey<Biome>, Boolean>()
			for (key in biomesTag.allKeys) {
				val location = ResourceLocation.tryParse(key) ?: continue
				map[TagKey.create(Registries.BIOME, location)] = biomesTag.getBoolean(key)
			}
			return SnowGlobeProgress(map, tag.getInt("Required").takeIf { it > 0 } ?: 7)
		}

		fun get(stack: ItemStack): SnowGlobeProgress {
			val blockEntityTag = stack.getTagElement("BlockEntityTag") ?: return DEFAULT
			return if (blockEntityTag.contains("Progress")) load(blockEntityTag.getCompound("Progress")) else DEFAULT
		}

		fun set(stack: ItemStack, progress: SnowGlobeProgress) {
			stack.getOrCreateTagElement("BlockEntityTag").put("Progress", progress.save())
		}

		/** The lang file has the 1.21 common tag names (biome.c.is_snowy); Forge's are forge:is_snowy. */
		fun tagName(tag: TagKey<Biome>): Component {
			val namespace = if (tag.location.namespace == "forge") "c" else tag.location.namespace
			return Component.translatableWithFallback("biome.$namespace.${tag.location.path}", tag.location.path)
		}
	}

}

class MagicalSnowGlobeBlock : Block(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion()), EntityBlock {

	@Deprecated("Deprecated in Java")
	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape = SHAPE

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = MagicalSnowGlobeBlockEntity(pos, state)

	companion object {
		val SHAPE: VoxelShape = box(4.0, 0.0, 4.0, 12.0, 8.0, 12.0)
	}

}

class MagicalSnowGlobeBlockEntity(pos: BlockPos, state: BlockState) :
	BlockEntity(ModBlockEntityTypes.MAGICAL_SNOW_GLOBE.get(), pos, state) {

	var progress: SnowGlobeProgress = SnowGlobeProgress.DEFAULT
		private set

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.put("Progress", progress.save())
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		progress = if (tag.contains("Progress")) SnowGlobeProgress.load(tag.getCompound("Progress")) else SnowGlobeProgress.DEFAULT
	}

}

/** Carried around, it checks off the biome types it is taken to (every 10 seconds). */
class MagicalSnowGlobeBlockItem(properties: Item.Properties) : BlockItem(ModBlocks.MAGICAL_SNOW_GLOBE.get(), properties) {

	override fun inventoryTick(stack: ItemStack, level: Level, entity: Entity, slotId: Int, isSelected: Boolean) {
		if (level.isClientSide || level.gameTime % 200 != 0L) return

		val newProgress = SnowGlobeProgress.get(stack).withVisited(level.getBiome(entity.blockPosition())) ?: return
		SnowGlobeProgress.set(stack, newProgress)
		level.playSound(null, entity.blockPosition(), SoundEvents.ARROW_HIT_PLAYER, SoundSource.AMBIENT, 1f, 1f)
	}

	override fun appendHoverText(stack: ItemStack, level: Level?, tooltip: MutableList<Component>, flag: TooltipFlag) {
		val progress = SnowGlobeProgress.get(stack)

		tooltip += Component.translatable(ModMenuLang.SNOW_GLOBE_TOOLTIP_1).withStyle(ChatFormatting.AQUA)
		tooltip += Component.translatable(ModMenuLang.SNOW_GLOBE_TOOLTIP_2).withStyle(ChatFormatting.AQUA)

		if (progress.isComplete) {
			tooltip += Component.translatable(ModMenuLang.SNOW_GLOBE_READY).withStyle(ChatFormatting.GRAY)
			return
		}

		tooltip += Component.translatable(ModMenuLang.SNOW_GLOBE_INSTRUCTIONS, progress.amountRequired).withStyle(ChatFormatting.GRAY)
		for ((biomeTag, found) in progress.biomes) {
			val name = SnowGlobeProgress.tagName(biomeTag).copy()
			name.withStyle(
				if (found) Style.EMPTY.withColor(ChatFormatting.DARK_BLUE).withStrikethrough(true)
				else Style.EMPTY.withColor(ChatFormatting.BLUE)
			)
			tooltip += Component.literal("- ").append(name)
		}
	}

}

/** A shaped recipe that only takes Magical Snow Globes that have seen enough biomes. */
class SnowGlobeRecipe(base: ShapedRecipe) : ShapedRecipe(
	base.id,
	base.group,
	base.category(),
	base.width,
	base.height,
	base.ingredients,
	base.getResultItem(RegistryAccess.EMPTY)
) {

	override fun matches(container: CraftingContainer, level: Level): Boolean {
		for (i in 0 until container.containerSize) {
			val stack = container.getItem(i)
			if (!stack.`is`(ModItems.MAGICAL_SNOW_GLOBE.get())) continue
			if (!SnowGlobeProgress.get(stack).isComplete) return false
		}
		return super.matches(container, level)
	}

	override fun getSerializer(): RecipeSerializer<*> = ModRecipeSerializers.SNOW_GLOBE.get()

	class Serializer : RecipeSerializer<SnowGlobeRecipe> {
		override fun fromJson(id: ResourceLocation, json: JsonObject): SnowGlobeRecipe =
			SnowGlobeRecipe(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json))

		override fun fromNetwork(id: ResourceLocation, buf: FriendlyByteBuf): SnowGlobeRecipe =
			SnowGlobeRecipe(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf)!!)

		override fun toNetwork(buf: FriendlyByteBuf, recipe: SnowGlobeRecipe) =
			RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe)
	}

}
