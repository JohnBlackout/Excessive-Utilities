package dev.aaronhowser.mods.excessive_utilities.block_entity.wireless

import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.handler.wireless_fe.WirelessFeNetwork
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.loadEnergy
import dev.aaronhowser.mods.excessive_utilities.util.BlockEntityShim.saveEnergy
import dev.aaronhowser.mods.excessive_utilities.util.Caps
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.capabilities.ForgeCapabilities
import net.minecraftforge.common.util.LazyOptional
import net.minecraftforge.energy.EnergyStorage
import net.minecraftforge.energy.IEnergyStorage
import java.util.UUID

/** Stores 15k FE for its owner's wireless network. Accepts energy from any side. */
class WirelessFeBatteryBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : BlockEntity(ModBlockEntityTypes.WIRELESS_FE_BATTERY.get(), pos, blockState) {

	val energyStorage: EnergyStorage =
		object : EnergyStorage(15_000) {
			override fun receiveEnergy(maxReceive: Int, simulate: Boolean): Int =
				super.receiveEnergy(maxReceive, simulate).also { if (it > 0 && !simulate) setChanged() }

			override fun extractEnergy(maxExtract: Int, simulate: Boolean): Int =
				super.extractEnergy(maxExtract, simulate).also { if (it > 0 && !simulate) setChanged() }
		}

	var ownerUuid: UUID? = null
		set(value) {
			unregister()
			field = value
			register()
			setChanged()
		}

	private var registered: WirelessFeNetwork? = null

	private fun register() {
		val level = level as? ServerLevel ?: return
		val owner = ownerUuid ?: return
		if (isRemoved) return
		val network = WirelessFeNetwork.get(level.server, owner)
		network.addBattery(this)
		registered = network
	}

	private fun unregister() {
		registered?.removeBattery(this)
		registered = null
	}

	override fun onLoad() {
		super.onLoad()
		register()
	}

	override fun setRemoved() {
		super.setRemoved()
		unregister()
	}

	override fun onChunkUnloaded() {
		super.onChunkUnloaded()
		unregister()
	}

	private val energyLazy: LazyOptional<IEnergyStorage> = LazyOptional.of { energyStorage }

	override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
		if (!isRemoved && cap == ForgeCapabilities.ENERGY) return energyLazy.cast()
		return super.getCapability(cap, side)
	}

	override fun invalidateCaps() {
		super.invalidateCaps()
		energyLazy.invalidate()
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		ownerUuid?.let { tag.putUUID(OWNER_UUID_NBT, it) }
		tag.saveEnergy(STORED_ENERGY_NBT, energyStorage)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		if (tag.hasUUID(OWNER_UUID_NBT)) ownerUuid = tag.getUUID(OWNER_UUID_NBT)
		tag.loadEnergy(STORED_ENERGY_NBT, energyStorage)
	}

	companion object {
		const val OWNER_UUID_NBT = "OwnerUUID"
		const val STORED_ENERGY_NBT = "StoredEnergy"
	}

}

/**
 * Sends its owner's wireless energy to every energy receiver within range (default 4 blocks), up to a rate per
 * receiver per tick, for some GP per receiver powered.
 */
class WirelessFeTransmitterBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : GpDrainBlockEntity(ModBlockEntityTypes.WIRELESS_FE_TRANSMITTER.get(), pos, blockState) {

	private val destinations: MutableList<Pair<BlockPos, Direction?>> = mutableListOf()
	private var destinationsUsedLastTick = 0

	override fun getGpUsage(): Double =
		ServerConfig.CONFIG.wirelessFeTransmitterGpCostPerConnection.get() * destinationsUsedLastTick

	override fun serverTick(level: ServerLevel) {
		super.serverTick(level)

		if (level.gameTime % 20 == 0L) recalculateDestinations(level)

		val owner = ownerUuid ?: return
		val networkEnergy = WirelessFeNetwork.get(level.server, owner).energyStorage

		destinationsUsedLastTick = 0
		if (isOverloaded()) return

		val rate = ServerConfig.CONFIG.wirelessFeTransmitterRate.get()
		for ((pos, side) in destinations) {
			val available = networkEnergy.extractEnergy(rate, true)
			if (available <= 0) break

			val destination = Caps.energy(level, pos, side) ?: continue
			val accepted = destination.receiveEnergy(available, true)
			if (accepted <= 0) continue

			val extracted = networkEnergy.extractEnergy(accepted, false)
			destination.receiveEnergy(extracted, false)
			destinationsUsedLastTick++
		}
	}

	// Cables can also pull the network's energy out of the transmitter.
	private val energyLazy: LazyOptional<IEnergyStorage> = LazyOptional.of {
		val level = level as? ServerLevel
		val owner = ownerUuid
		if (level != null && owner != null) WirelessFeNetwork.get(level.server, owner).energyStorage else EmptyEnergy
	}

	override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
		if (!isRemoved && cap == ForgeCapabilities.ENERGY && level is ServerLevel && ownerUuid != null) return energyLazy.cast()
		return super.getCapability(cap, side)
	}

	override fun invalidateCaps() {
		super.invalidateCaps()
		energyLazy.invalidate()
	}

	private object EmptyEnergy : IEnergyStorage {
		override fun receiveEnergy(maxReceive: Int, simulate: Boolean): Int = 0
		override fun extractEnergy(maxExtract: Int, simulate: Boolean): Int = 0
		override fun getEnergyStored(): Int = 0
		override fun getMaxEnergyStored(): Int = 0
		override fun canExtract(): Boolean = false
		override fun canReceive(): Boolean = false
	}

	// Positions (not handlers) are cached, so a broken machine is never fed through a stale handler.
	private fun recalculateDestinations(level: ServerLevel) {
		destinations.clear()
		val radius = ServerConfig.CONFIG.wirelessFeTransmitterRange.get()
		val sides = listOf<Direction?>(null) + Direction.values()

		for (pos in BlockPos.betweenClosed(blockPos.offset(-radius, -radius, -radius), blockPos.offset(radius, radius, radius))) {
			if (!level.isLoaded(pos)) continue
			if (level.getBlockState(pos).`is`(ModBlockTags.FE_TRANSMITTER_BLACKLIST)) continue
			if (level.getBlockEntity(pos) == null) continue

			for (side in sides) {
				val handler = Caps.energy(level, pos, side)
				if (handler != null && handler.canReceive()) {
					destinations.add(pos.immutable() to side)
					break
				}
			}
		}
	}

}
