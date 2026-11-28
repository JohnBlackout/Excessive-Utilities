package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block.BlackoutCurtainBlock
import dev.aaronhowser.mods.excessive_utilities.block.CompressedBlock
import dev.aaronhowser.mods.excessive_utilities.block.EnderCoreBlock
import dev.aaronhowser.mods.excessive_utilities.block.MagicalWoodBlock
import net.minecraft.core.BlockPos
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.Item
import net.minecraft.world.level.EmptyBlockGetter
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

// Part 1.1: only blocks that are plain `Block`s copying a vanilla block's properties.
// Blocks with their own class or a block entity are ported in later parts.
object ModBlocks {

	val BLOCK_REGISTRY: DeferredRegister<Block> =
		DeferredRegister.create(ForgeRegistries.BLOCKS, ExcessiveUtilities.MOD_ID)

	private fun <T : Block> registerBlock(name: String, withItem: Boolean = true, factory: () -> T): RegistryObject<T> {
		val block = BLOCK_REGISTRY.register(name) { factory() }
		if (withItem) {
			ModItems.ITEM_REGISTRY.register(name) { BlockItem(block.get(), Item.Properties()) }
		}
		return block
	}

	private fun registerCopied(name: String, toCopy: () -> Block, withItem: Boolean = true): RegistryObject<Block> =
		registerBlock(name, withItem) { Block(BlockBehaviour.Properties.copy(toCopy())) }

	// Functional blocks without a block entity

	val MAGICAL_WOOD = registerBlock("magical_wood") { MagicalWoodBlock() }
	val ENDER_CORE = registerBlock("ender_core") { EnderCoreBlock() }
	val BLACKOUT_CURTAIN = registerBlock("blackout_curtain") { BlackoutCurtainBlock() }

	// Metal and decorative blocks

	val MACHINE_BLOCK = registerCopied("machine_block", { Blocks.STONE })
	val BLOCK_OF_BEDROCKIUM = registerCopied("block_of_bedrockium", { Blocks.OBSIDIAN })
	val BLOCK_OF_UNSTABLE_INGOT = registerCopied("block_of_unstable_ingot", { Blocks.IRON_BLOCK })
	val BLOCK_OF_EVIL_INFUSED_IRON = registerCopied("block_of_evil_infused_iron", { Blocks.IRON_BLOCK })
	val BLOCK_OF_DEMON_METAL = registerCopied("block_of_demon_metal", { Blocks.IRON_BLOCK }, withItem = false)
	val BLOCK_OF_ENCHANTED_METAL = registerCopied("block_of_enchanted_metal", { Blocks.IRON_BLOCK })
	val ENDER_INFUSED_OBSIDIAN = registerCopied("ender_infused_obsidian", { Blocks.OBSIDIAN })
	val DIAMOND_ETCHED_COMPUTATIONAL_MATRIX =
		registerCopied("diamond_etched_computational_matrix", { Blocks.DIAMOND_BLOCK })
	val ENDER_SAND_ALLOY = registerCopied("ender_sand_alloy", { Blocks.SANDSTONE })
	val GRAVEL_BRICKS = registerCopied("gravel_bricks", { Blocks.GRAVEL })
	val GRAVEL_ROAD = registerCopied("gravel_road", { Blocks.GRAVEL })
	val QUARTZBURNT = registerCopied("quartzburnt", { Blocks.QUARTZ_BLOCK })
	val MAGICAL_PLANKS = registerCopied("magical_planks", { Blocks.OAK_PLANKS })
	val DIAGONAL_WOOD = registerCopied("diagonal_wood", { Blocks.OAK_PLANKS })

	// Compressed blocks: 16 levels each, hardness and blast resistance scale with the level

	private fun compressedBlocks(baseName: String, baseBlock: () -> Block): List<RegistryObject<CompressedBlock>> {
		return List(16) { i ->
			val level = i + 1

			registerBlock("compressed_${baseName}_$level") {
				val base = baseBlock()
				val baseDestroyTime = base.defaultBlockState().getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
				val baseExplosionResistance = base.explosionResistance

				CompressedBlock(
					level,
					BlockBehaviour.Properties.copy(base).strength(baseDestroyTime * level, baseExplosionResistance * level)
				)
			}
		}
	}

	val COMPRESSED_COBBLESTONES = compressedBlocks("cobblestone") { Blocks.COBBLESTONE }
	val COMPRESSED_COBBLED_DEEPSLATES = compressedBlocks("cobbled_deepslate") { Blocks.COBBLED_DEEPSLATE }
	val COMPRESSED_DIRTS = compressedBlocks("dirt") { Blocks.DIRT }
	val COMPRESSED_SANDS = compressedBlocks("sand") { Blocks.SAND }
	val COMPRESSED_GRAVELS = compressedBlocks("gravel") { Blocks.GRAVEL }

	// Colored blocks (only the families that are plain blocks; redstone block, redstone lamp
	// and soul sand variants have their own classes and come later)

	private fun colorFamily(name: String, toCopy: () -> Block): Map<DyeColor, RegistryObject<Block>> =
		DyeColor.entries.associateWith { color ->
			registerCopied("${name}_${color.serializedName}", toCopy)
		}

	val LAPIS_CAELESTI = colorFamily("lapis_caelestis") { Blocks.LAPIS_BLOCK }
	val COLORED_STONES = colorFamily("colored_stone") { Blocks.STONE }
	val COLORED_COBBLESTONES = colorFamily("colored_cobblestone") { Blocks.COBBLESTONE }
	val COLORED_STONE_BRICKS = colorFamily("colored_stone_bricks") { Blocks.STONE_BRICKS }
	val COLORED_BRICKS = colorFamily("colored_bricks") { Blocks.BRICKS }
	val COLORED_COAL_BLOCKS = colorFamily("colored_coal_block") { Blocks.COAL_BLOCK }
	val COLORED_LAPIS_BLOCKS = colorFamily("colored_lapis_block") { Blocks.LAPIS_BLOCK }
	val COLORED_PLANKS = colorFamily("colored_planks") { Blocks.OAK_PLANKS }
	val COLORED_OBSIDIANS = colorFamily("colored_obsidian") { Blocks.OBSIDIAN }
	val COLORED_QUARTZES = colorFamily("colored_quartz_block") { Blocks.QUARTZ_BLOCK }
	val COLORED_GLOWSTONES = colorFamily("colored_glowstone") { Blocks.GLOWSTONE }

}
