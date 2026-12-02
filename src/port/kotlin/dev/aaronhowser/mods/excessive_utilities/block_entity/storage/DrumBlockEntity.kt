package dev.aaronhowser.mods.excessive_utilities.block_entity.storage

import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.Connection
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ClientGamePacketListener
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.world.Clearable
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.capabilities.ForgeCapabilities
import net.minecraftforge.common.util.LazyOptional
import net.minecraftforge.fluids.capability.IFluidHandler
import java.util.function.IntSupplier

/**
 * A big single-fluid tank. The fluid stays in the item when broken: the loot table copies the "Tank" tag into
 * BlockEntityTag (1.21 used a data component), and placing the item loads it back.
 */
class DrumBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : BlockEntity(ModBlockEntityTypes.DRUM.get(), pos, blockState), Clearable {

	private val capacityGetter: IntSupplier =
		when (blockState.block) {
			ModBlocks.STONE_DRUM.get() -> IntSupplier { ServerConfig.CONFIG.stoneDrumCapacity.get() }
			ModBlocks.IRON_DRUM.get() -> IntSupplier { ServerConfig.CONFIG.ironDrumCapacity.get() }
			ModBlocks.REINFORCED_LARGE_DRUM.get() -> IntSupplier { ServerConfig.CONFIG.reinforcedLargeDrumCapacity.get() }
			ModBlocks.DEMONICALLY_GARGANTUAN_DRUM.get() -> IntSupplier { ServerConfig.CONFIG.demonicallyGargantuanDrumCapacity.get() }
			ModBlocks.BEDROCKIUM_DRUM.get() -> IntSupplier { ServerConfig.CONFIG.bedrockDrumCapacity.get() }
			ModBlocks.CREATIVE_DRUM.get() -> IntSupplier { Int.MAX_VALUE }
			else -> IntSupplier { 0 }
		}

	val tank: ConfigurableFluidTank =
		object : ConfigurableFluidTank(capacityGetter) {
			override fun onContentsChanged() {
				setChanged()
				// The fluid colours the drum, so clients are told at once.
				val level = level ?: return
				if (!level.isClientSide) level.sendBlockUpdated(blockPos, blockState, blockState, Block.UPDATE_CLIENTS)
			}
		}

	private val fluidLazy: LazyOptional<IFluidHandler> = LazyOptional.of { tank }

	override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
		if (!isRemoved && cap == ForgeCapabilities.FLUID_HANDLER) return fluidLazy.cast()
		return super.getCapability(cap, side)
	}

	override fun invalidateCaps() {
		super.invalidateCaps()
		fluidLazy.invalidate()
	}

	override fun clearContent() {
		tank.drain(Int.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE)
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.put(TANK_NBT, tank.writeToNBT(CompoundTag()))
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		tank.readFromNBT(tag.getCompound(TANK_NBT))
	}

	override fun getUpdateTag(): CompoundTag = saveWithoutMetadata()
	override fun getUpdatePacket(): Packet<ClientGamePacketListener> = ClientboundBlockEntityDataPacket.create(this)

	// On the client: redraw the block so its colour follows the new fluid.
	override fun onDataPacket(net: Connection, pkt: ClientboundBlockEntityDataPacket) {
		super.onDataPacket(net, pkt)
		val level = level ?: return
		level.sendBlockUpdated(blockPos, blockState, blockState, Block.UPDATE_IMMEDIATE)
	}

	companion object {
		const val TANK_NBT = "Tank"
	}

}
