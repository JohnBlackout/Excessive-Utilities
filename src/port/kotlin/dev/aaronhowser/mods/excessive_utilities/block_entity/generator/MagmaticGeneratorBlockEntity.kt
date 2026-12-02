package dev.aaronhowser.mods.excessive_utilities.block_entity.generator

import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorType
import dev.aaronhowser.mods.excessive_utilities.menu.single_fluid_generator.SingleFluidGeneratorMenu
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel.MagmaticFuelRecipe
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.util.IntSyncedData
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ClientGamePacketListener
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.fluids.FluidStack
import net.minecraftforge.fluids.capability.IFluidHandler
import net.minecraftforge.fluids.capability.templates.FluidTank

class MagmaticGeneratorBlockEntity(
	pos: BlockPos,
	blockState: BlockState,
) : GeneratorBlockEntity(ModBlockEntityTypes.MAGMATIC_GENERATOR.get(), pos, blockState) {

	override val generatorType: GeneratorType = GeneratorType.MAGMATIC

	val tank: FluidTank =
		object : FluidTank(1_000_000) {
			override fun isFluidValid(stack: FluidStack): Boolean {
				val level = level ?: return false
				return MagmaticFuelRecipe.isValidFluid(level, stack)
			}

			override fun onContentsChanged() {
				setChanged()
				val level = level ?: return
				if (!level.isClientSide) {
					level.sendBlockUpdated(blockPos, blockState, blockState, Block.UPDATE_CLIENTS)
				}
			}
		}

	override fun getFluidHandler(direction: Direction?): IFluidHandler = tank

	override fun clearContent() {
		super.clearContent()
		tank.drain(Int.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE)
	}

	fun getRecipe(): MagmaticFuelRecipe? {
		val level = level ?: return null
		return MagmaticFuelRecipe.getRecipe(level, tank.fluid)
	}

	override fun tryStartBurning(level: ServerLevel): Boolean {
		if (burnTimeRemaining > 0) return false
		if (tank.fluid.isEmpty) return false

		val recipe = getRecipe() ?: return false

		fePerTick = recipe.fePerTick
		burnTimeRemaining = recipe.duration

		tank.drain(recipe.fluidIngredient.amount(), IFluidHandler.FluidAction.EXECUTE)
		setChanged()

		return true
	}

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		return SingleFluidGeneratorMenu(containerId, playerInventory, container, IntSyncedData.wrap(containerData), this)
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tank.writeToNBT(tag)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		tank.readFromNBT(tag)
	}

	// The tank is shown in the screen from the client copy of the block entity.
	override fun getUpdateTag(): CompoundTag = saveWithoutMetadata()
	override fun getUpdatePacket(): Packet<ClientGamePacketListener> = ClientboundBlockEntityDataPacket.create(this)

}
