package dev.aaronhowser.mods.excessive_utilities.handler.wireless_fe

import dev.aaronhowser.mods.excessive_utilities.block_entity.wireless.WirelessFeBatteryBlockEntity
import net.minecraft.server.MinecraftServer
import net.minecraftforge.energy.IEnergyStorage
import java.util.UUID
import java.util.WeakHashMap

/** All the loaded Wireless FE Batteries of one player, seen as one energy store by their transmitters. */
class WirelessFeNetwork {

	private val batteries: MutableSet<WirelessFeBatteryBlockEntity> = linkedSetOf()

	fun addBattery(battery: WirelessFeBatteryBlockEntity) = batteries.add(battery)
	fun removeBattery(battery: WirelessFeBatteryBlockEntity) = batteries.remove(battery)

	val energyStorage: IEnergyStorage =
		object : IEnergyStorage {
			override fun receiveEnergy(maxReceive: Int, simulate: Boolean): Int = 0
			override fun canReceive(): Boolean = false

			override fun getEnergyStored(): Int = batteries.sumOf { it.energyStorage.energyStored.toLong() }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
			override fun getMaxEnergyStored(): Int = batteries.sumOf { it.energyStorage.maxEnergyStored.toLong() }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
			override fun canExtract(): Boolean = batteries.any { it.energyStorage.canExtract() }

			override fun extractEnergy(maxExtract: Int, simulate: Boolean): Int {
				var extracted = 0
				for (battery in batteries.toList()) {
					if (extracted >= maxExtract) break
					extracted += battery.energyStorage.extractEnergy(maxExtract - extracted, simulate)
				}
				return extracted
			}
		}

	companion object {
		private val NETWORKS = WeakHashMap<MinecraftServer, MutableMap<UUID, WirelessFeNetwork>>()

		fun get(server: MinecraftServer, owner: UUID): WirelessFeNetwork =
			NETWORKS.getOrPut(server) { mutableMapOf() }.getOrPut(owner) { WirelessFeNetwork() }
	}

}
