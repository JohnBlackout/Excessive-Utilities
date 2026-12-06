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

/**
 * A kind of biome the Magical Snow Globe must visit. A biome counts if it is in any of the kind's tags (vanilla,
 * Forge and the "c" common tags other mods use), or, for biome mods that tag nothing, if its id contains one of the
 * keywords. Snowy and sandy also go by temperature and rain.
 */
enum class SnowGlobeBiomeType(val id: String, val langKey: String, tags: List<String>, val keywords: List<String>) {
	FOREST("forest", "biome.minecraft.is_forest", listOf("minecraft:is_forest", "forge:is_forest", "c:is_forest", "c:forest"), listOf("forest", "woods", "grove", "woodland")),
	HILL("hill", "biome.minecraft.is_hill", listOf("minecraft:is_hill", "forge:is_hill", "c:is_hill", "c:hill"), listOf("hill", "highland", "plateau", "upland")),
	JUNGLE("jungle", "biome.minecraft.is_jungle", listOf("minecraft:is_jungle", "forge:is_jungle", "c:is_jungle", "c:jungle"), listOf("jungle", "rainforest", "tropic")),
	MAGICAL("magical", "biome.c.is_magical", listOf("forge:is_magical", "c:is_magical", "c:magical", "forge:is_mushroom", "c:is_mushroom"), listOf("magic", "mystic", "enchanted", "fairy", "mushroom", "fungal", "arcane")),
	MOUNTAIN("mountain", "biome.minecraft.is_mountain", listOf("minecraft:is_mountain", "forge:is_mountain", "forge:is_peak", "forge:is_slope", "c:is_mountain", "c:mountain"), listOf("mountain", "peak", "alp", "summit", "crag", "cliff", "slope")),
	OCEAN("ocean", "biome.minecraft.is_ocean", listOf("minecraft:is_ocean", "minecraft:is_deep_ocean", "forge:is_ocean", "c:is_ocean", "c:ocean"), listOf("ocean", "sea", "reef", "lagoon")),
	PLAINS("plains", "biome.c.is_plains", listOf("forge:is_plains", "c:is_plains", "c:plains", "minecraft:is_savanna", "forge:is_savanna"), listOf("plain", "meadow", "prairie", "field", "grassland", "steppe", "savanna")),
	SANDY("sandy", "biome.c.is_sandy", listOf("forge:is_sandy", "forge:is_desert", "c:is_sandy", "c:is_desert", "c:desert", "minecraft:is_badlands", "minecraft:is_beach"), listOf("desert", "dune", "sand", "badlands", "mesa", "beach", "outback")),
	SNOWY("snowy", "biome.c.is_snowy", listOf("forge:is_snowy", "c:is_snowy", "c:snowy", "c:is_icy", "c:icy"), listOf("snow", "frozen", "ice", "icy", "tundra", "glacier", "frost", "arctic")),
	SWAMP("swamp", "biome.c.is_swamp", listOf("forge:is_swamp", "c:is_swamp", "c:swamp", "forge:is_wet/overworld"), listOf("swamp", "marsh", "bog", "bayou", "mangrove", "fen", "wetland", "mire")),
	END("end", "biome.minecraft.is_end", listOf("minecraft:is_end", "forge:is_end", "c:is_end", "c:in_the_end"), emptyList()),
	NETHER("nether", "biome.minecraft.is_nether", listOf("minecraft:is_nether", "forge:is_nether", "c:is_nether", "c:in_nether"), emptyList());

	val tagKeys: List<TagKey<Biome>> = tags.mapNotNull { ResourceLocation.tryParse(it) }.map { TagKey.create(Registries.BIOME, it) }

	fun matches(biome: Holder<Biome>): Boolean {
		if (tagKeys.any { biome.`is`(it) }) return true

		val climate = biome.value()
		when (this) {
			SNOWY -> if (climate.coldEnoughToSnow(net.minecraft.core.BlockPos.ZERO.atY(64))) return true
			SANDY -> if (!climate.hasPrecipitation() && climate.baseTemperature >= 1.5f) return true
			else -> {}
		}

		val path = biome.unwrapKey().map { it.location().path }.orElse("")
		return keywords.any { path.contains(it) }
	}

	companion object {
		/** Also reads the 1.21-style keys ("minecraft:is_forest") older globes were saved with. */
		fun fromKey(key: String): SnowGlobeBiomeType? {
			val name = key.substringAfter(':').removePrefix("is_")
			return entries.firstOrNull { it.id == name }
		}
	}
}

/**
 * Which kinds of biome a Magical Snow Globe has visited. Kept in the item's BlockEntityTag.Progress, so placing and
 * breaking it keeps the progress (1.21: a data component).
 */
data class SnowGlobeProgress(val biomes: Map<SnowGlobeBiomeType, Boolean>, val amountRequired: Int) {

	val isComplete: Boolean get() = biomes.values.count { it } >= amountRequired

	fun withVisited(biome: Holder<Biome>): SnowGlobeProgress? {
		var found = false
		val newMap = biomes.mapValues { (type, done) ->
			if (!done && type.matches(biome)) {
				found = true
				true
			} else done
		}
		return if (found) SnowGlobeProgress(newMap, amountRequired) else null
	}

	fun save(): CompoundTag {
		val tag = CompoundTag()
		val biomesTag = CompoundTag()
		for ((type, done) in biomes) biomesTag.putBoolean(type.id, done)
		tag.put("Biomes", biomesTag)
		tag.putInt("Required", amountRequired)
		return tag
	}

	companion object {
		val DEFAULT = SnowGlobeProgress(SnowGlobeBiomeType.entries.associateWith { false }, 7)

		fun load(tag: CompoundTag): SnowGlobeProgress {
			if (!tag.contains("Biomes")) return DEFAULT
			val biomesTag = tag.getCompound("Biomes")
			val map = linkedMapOf<SnowGlobeBiomeType, Boolean>()
			for (type in SnowGlobeBiomeType.entries) map[type] = false
			for (key in biomesTag.allKeys) {
				val type = SnowGlobeBiomeType.fromKey(key) ?: continue
				if (biomesTag.getBoolean(key)) map[type] = true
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

		fun typeName(type: SnowGlobeBiomeType): Component = Component.translatableWithFallback(type.langKey, type.id)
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
		for ((type, found) in progress.biomes) {
			val name = SnowGlobeProgress.typeName(type).copy()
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
