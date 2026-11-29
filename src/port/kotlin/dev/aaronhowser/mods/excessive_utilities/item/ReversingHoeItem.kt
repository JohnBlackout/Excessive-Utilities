package dev.aaronhowser.mods.excessive_utilities.item

import com.google.common.collect.ImmutableMultimap
import com.google.common.collect.Multimap
import dev.aaronhowser.mods.excessive_utilities.item.tier.UnstableTier
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.tags.BlockTags
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.item.HoeItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.IntegerProperty
import net.minecraftforge.common.ForgeMod
import net.minecraftforge.common.Tags
import java.util.*

class ReversingHoeItem(properties: Properties) : HoeItem(UnstableTier, -3, 0f, properties) {

	override fun canBeDepleted(): Boolean = false

	override fun getAttributeModifiers(slot: EquipmentSlot, stack: ItemStack): Multimap<Attribute, AttributeModifier> {
		val base = super.getAttributeModifiers(slot, stack)
		if (slot != EquipmentSlot.MAINHAND) return base

		val builder = ImmutableMultimap.builder<Attribute, AttributeModifier>()
		builder.putAll(base)
		builder.put(
			ForgeMod.BLOCK_REACH.get(),
			AttributeModifier(BLOCK_REACH_UUID, "Reversing hoe block reach", 4.0, AttributeModifier.Operation.ADDITION)
		)
		return builder.build()
	}

	override fun useOn(context: UseOnContext): InteractionResult {
		val level = context.level
		val pos = context.clickedPos
		val state = level.getBlockState(pos)

		val ageProperty = state.properties.find { it.name == "age" }
		if (ageProperty is IntegerProperty) {
			val currentAge = state.getValue(ageProperty)
			val newAge = currentAge - 1
			if (newAge in ageProperty.possibleValues) {
				level.setBlockAndUpdate(pos, state.setValue(ageProperty, newAge))
				return InteractionResult.sidedSuccess(level.isClientSide)
			}
		}

		if (state.hasProperty(BlockStateProperties.STAGE)) {
			if (state.getValue(BlockStateProperties.STAGE) == 1) {
				level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.STAGE, 0))
				return InteractionResult.sidedSuccess(level.isClientSide)
			}
		}

		val convertedState = getConversion(state)
		if (convertedState != null) {
			level.setBlockAndUpdate(pos, convertedState)
			return InteractionResult.sidedSuccess(level.isClientSide)
		}

		return InteractionResult.PASS
	}

	companion object {
		private val BLOCK_REACH_UUID: UUID = UUID.fromString("6c0b2a51-2f6d-4c3e-9d5a-1b1f7f0a1e03")

		fun properties(): Properties = Properties().stacksTo(1).setNoRepair()

		// The 1.21 mod reads these from a NeoForge data map (reversing_hoe_conversion). Forge 1.20.1 has no data maps yet,
		// so the default entries of the original are hardcoded here.
		private fun getConversion(state: BlockState): BlockState? {
			return when {
				state.`is`(Tags.Blocks.COBBLESTONE) -> Blocks.STONE.defaultBlockState()
				state.`is`(Tags.Blocks.GRAVEL) -> Blocks.COBBLESTONE.defaultBlockState()
				state.`is`(BlockTags.SAND) -> Blocks.GRAVEL.defaultBlockState()
				state.`is`(BlockTags.TERRACOTTA) -> Blocks.CLAY.defaultBlockState()
				state.`is`(Blocks.DEAD_BUSH) -> Blocks.OAK_SAPLING.defaultBlockState().setValue(BlockStateProperties.STAGE, 0)
				state.`is`(Blocks.DIRT) -> Blocks.GRASS_BLOCK.defaultBlockState()
				state.`is`(Blocks.FARMLAND) -> Blocks.DIRT.defaultBlockState()
				state.`is`(Blocks.MAGMA_BLOCK) || state.`is`(Blocks.OBSIDIAN) -> Blocks.LAVA.defaultBlockState()
				else -> null
			}
		}
	}

}
