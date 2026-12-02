package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.core.BlockPos
import net.minecraft.tags.BlockTags
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.common.Tags
import net.minecraftforge.registries.ForgeRegistries

// The 1.21 "color" data component is stored as the dye id in the item's NBT ("color").
class PaintbrushItem(properties: Properties) : Item(properties) {

	override fun useOn(context: UseOnContext): InteractionResult {
		val player = context.player ?: return InteractionResult.PASS

		val level = context.level
		if (level.isClientSide || !level.mayInteract(player, context.clickedPos)) return InteractionResult.PASS

		val pos = context.clickedPos
		val stack = context.itemInHand

		if (player.isSecondaryUseActive) {
			if (setBrushColor(level.getBlockState(pos), stack)) {
				return InteractionResult.SUCCESS
			}
		} else {
			if (setBlockColor(level, pos, stack)) {
				return InteractionResult.SUCCESS
			}
		}

		return InteractionResult.PASS
	}

	companion object {
		const val COLOR_KEY = "color"

		fun properties(): Properties = Properties().stacksTo(1)

		fun getColor(stack: ItemStack): DyeColor {
			val tag = stack.tag ?: return DyeColor.WHITE
			if (!tag.contains(COLOR_KEY)) return DyeColor.WHITE
			return DyeColor.byId(tag.getInt(COLOR_KEY))
		}

		fun setColor(stack: ItemStack, color: DyeColor) {
			stack.orCreateTag.putInt(COLOR_KEY, color.id)
		}

		fun getItemColor(stack: ItemStack, tintIndex: Int): Int {
			if (tintIndex != 1) return 0xFFFFFFFF.toInt()
			val rgb = getColor(stack).textureDiffuseColors
			return 0xFF000000.toInt() or
					((rgb[0] * 255).toInt() shl 16) or ((rgb[1] * 255).toInt() shl 8) or (rgb[2] * 255).toInt()
		}

		// 1.21 used the c:dyed/<color> block tags; they do not exist on Forge 1.20.1, so the color is read from the block id
		// (wool, concrete, terracotta, stained glass, this mod's colored blocks...). Longest color name first (light_blue before blue).
		private fun colorOfBlock(block: Block): DyeColor? {
			val path = ForgeRegistries.BLOCKS.getKey(block)?.path ?: return null
			return DyeColor.entries
				.sortedByDescending { it.serializedName.length }
				.firstOrNull { Regex("(^|_)${it.serializedName}(_|$)").containsMatchIn(path) }
		}

		private fun setBrushColor(blockState: BlockState, brushStack: ItemStack): Boolean {
			val color = colorOfBlock(blockState.block) ?: return false
			setColor(brushStack, color)
			return true
		}

		private fun getReplacement(state: BlockState, color: DyeColor): Block? {
			return when {
				state.`is`(BlockTags.WOOL) -> woolOf(color)
				state.`is`(Tags.Blocks.STONE) -> ModBlocks.COLORED_STONES[color]?.get()
				state.`is`(Tags.Blocks.COBBLESTONE_NORMAL) -> ModBlocks.COLORED_COBBLESTONES[color]?.get()
				state.`is`(BlockTags.STONE_BRICKS) -> ModBlocks.COLORED_STONE_BRICKS[color]?.get()
				state.`is`(Blocks.BRICKS) -> ModBlocks.COLORED_BRICKS[color]?.get()
				state.`is`(Tags.Blocks.STORAGE_BLOCKS_COAL) -> ModBlocks.COLORED_COAL_BLOCKS[color]?.get()
				state.`is`(Tags.Blocks.STORAGE_BLOCKS_LAPIS) -> ModBlocks.COLORED_LAPIS_BLOCKS[color]?.get()
				state.`is`(BlockTags.PLANKS) -> ModBlocks.COLORED_PLANKS[color]?.get()
				state.`is`(Tags.Blocks.OBSIDIAN) -> ModBlocks.COLORED_OBSIDIANS[color]?.get()
				state.`is`(Tags.Blocks.STORAGE_BLOCKS_QUARTZ) -> ModBlocks.COLORED_QUARTZES[color]?.get()
				state.`is`(Blocks.GLOWSTONE) -> ModBlocks.COLORED_GLOWSTONES[color]?.get()
				state.`is`(Blocks.REDSTONE_BLOCK) || ModBlocks.COLORED_REDSTONE_BLOCKS.values.any { state.`is`(it.get()) } ->
					ModBlocks.COLORED_REDSTONE_BLOCKS[color]?.get()
				state.`is`(Blocks.REDSTONE_LAMP) || ModBlocks.COLORED_REDSTONE_LAMPS.values.any { state.`is`(it.get()) } ->
					ModBlocks.COLORED_REDSTONE_LAMPS[color]?.get()
				state.`is`(Blocks.SOUL_SAND) || ModBlocks.COLORED_SOUL_SANDS.values.any { state.`is`(it.get()) } ->
					ModBlocks.COLORED_SOUL_SANDS[color]?.get()
				ModBlocks.LAPIS_CAELESTI.values.any { state.`is`(it.get()) } -> ModBlocks.LAPIS_CAELESTI[color]?.get()
				else -> null
			}
		}

		private fun woolOf(color: DyeColor): Block = when (color) {
			DyeColor.WHITE -> Blocks.WHITE_WOOL
			DyeColor.ORANGE -> Blocks.ORANGE_WOOL
			DyeColor.MAGENTA -> Blocks.MAGENTA_WOOL
			DyeColor.LIGHT_BLUE -> Blocks.LIGHT_BLUE_WOOL
			DyeColor.YELLOW -> Blocks.YELLOW_WOOL
			DyeColor.LIME -> Blocks.LIME_WOOL
			DyeColor.PINK -> Blocks.PINK_WOOL
			DyeColor.GRAY -> Blocks.GRAY_WOOL
			DyeColor.LIGHT_GRAY -> Blocks.LIGHT_GRAY_WOOL
			DyeColor.CYAN -> Blocks.CYAN_WOOL
			DyeColor.PURPLE -> Blocks.PURPLE_WOOL
			DyeColor.BLUE -> Blocks.BLUE_WOOL
			DyeColor.BROWN -> Blocks.BROWN_WOOL
			DyeColor.GREEN -> Blocks.GREEN_WOOL
			DyeColor.RED -> Blocks.RED_WOOL
			DyeColor.BLACK -> Blocks.BLACK_WOOL
		}

		private fun setBlockColor(level: Level, pos: BlockPos, brushStack: ItemStack): Boolean {
			val blockState = level.getBlockState(pos)
			val replacement = getReplacement(blockState, getColor(brushStack)) ?: return false
			if (replacement == blockState.block) return false

			var newState = replacement.defaultBlockState()
			// A lit redstone lamp stays lit when repainted.
			val lit = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT
			if (blockState.hasProperty(lit) && newState.hasProperty(lit)) newState = newState.setValue(lit, blockState.getValue(lit))
			level.setBlockAndUpdate(pos, newState)
			return true
		}
	}

}
