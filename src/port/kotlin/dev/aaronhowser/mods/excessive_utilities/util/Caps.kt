package dev.aaronhowser.mods.excessive_utilities.util

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.Level
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.capabilities.ForgeCapabilities
import net.minecraftforge.energy.IEnergyStorage
import net.minecraftforge.fluids.capability.IFluidHandler
import net.minecraftforge.items.IItemHandler

/** 1.21's level.getCapability(Capabilities.X.BLOCK, pos, side), for 1.20.1 block entity capabilities. */
object Caps {

	fun <T> get(level: Level, pos: BlockPos, side: Direction?, capability: Capability<T>): T? {
		if (!level.isLoaded(pos)) return null
		val blockEntity = level.getBlockEntity(pos) ?: return null
		return blockEntity.getCapability(capability, side).resolve().orElse(null)
	}

	fun items(level: Level, pos: BlockPos, side: Direction?): IItemHandler? = get(level, pos, side, ForgeCapabilities.ITEM_HANDLER)
	fun fluids(level: Level, pos: BlockPos, side: Direction?): IFluidHandler? = get(level, pos, side, ForgeCapabilities.FLUID_HANDLER)
	fun energy(level: Level, pos: BlockPos, side: Direction?): IEnergyStorage? = get(level, pos, side, ForgeCapabilities.ENERGY)

}
