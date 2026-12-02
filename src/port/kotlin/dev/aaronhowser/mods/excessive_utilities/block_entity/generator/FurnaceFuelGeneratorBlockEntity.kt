package dev.aaronhowser.mods.excessive_utilities.block_entity.generator

import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.FurnaceFuelGeneratorType
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorContainer
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorType
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.Mth
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.common.ForgeHooks

class FurnaceFuelGeneratorBlockEntity(
	type: BlockEntityType<*>,
	val furnaceFuelGeneratorType: FurnaceFuelGeneratorType,
	pos: BlockPos,
	blockState: BlockState,
) : GeneratorBlockEntity(type, pos, blockState) {

	override val generatorType: GeneratorType = furnaceFuelGeneratorType.baseGeneratorType

	override fun isValidInput(itemStack: ItemStack): Boolean {
		return ForgeHooks.getBurnTime(itemStack, RecipeType.SMELTING) > 0
	}

	override fun tryStartBurning(level: ServerLevel): Boolean {
		if (burnTimeRemaining > 0) return false

		val inputStack = container.getItem(GeneratorContainer.INPUT_SLOT)
		if (inputStack.isEmpty) return false

		val burnTime = ForgeHooks.getBurnTime(inputStack, RecipeType.SMELTING)
		if (burnTime <= 0) return false

		if (furnaceFuelGeneratorType == FurnaceFuelGeneratorType.OVERCLOCKED) {
			fePerTick = furnaceFuelGeneratorType.fePerTick * burnTime
			burnTimeRemaining = 1
		} else {
			fePerTick = furnaceFuelGeneratorType.fePerTick
			burnTimeRemaining = Mth.ceil(burnTime * furnaceFuelGeneratorType.burnTimeMultiplier)
		}

		// The Heating Coil special case comes back together with the Heating Coil item.
		consumeInputItem(level, inputStack)

		setChanged()

		return true
	}

	companion object {
		fun furnace(pos: BlockPos, state: BlockState): FurnaceFuelGeneratorBlockEntity = FurnaceFuelGeneratorBlockEntity(
			ModBlockEntityTypes.FURNACE_GENERATOR.get(),
			FurnaceFuelGeneratorType.FURNACE,
			pos,
			state
		)

		fun survival(pos: BlockPos, state: BlockState): FurnaceFuelGeneratorBlockEntity = FurnaceFuelGeneratorBlockEntity(
			ModBlockEntityTypes.SURVIVALIST_GENERATOR.get(),
			FurnaceFuelGeneratorType.SURVIVAL,
			pos,
			state
		)

		fun overclocked(pos: BlockPos, state: BlockState): FurnaceFuelGeneratorBlockEntity = FurnaceFuelGeneratorBlockEntity(
			ModBlockEntityTypes.OVERCLOCKED_GENERATOR.get(),
			FurnaceFuelGeneratorType.OVERCLOCKED,
			pos,
			state
		)
	}

}
