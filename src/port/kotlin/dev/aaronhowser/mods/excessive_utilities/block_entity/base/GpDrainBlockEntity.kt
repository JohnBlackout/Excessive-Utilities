package dev.aaronhowser.mods.excessive_utilities.block_entity.base

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.getDefaultInstance
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.getUuidOrNull
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.putUuidIfNotNull
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.GridPowerContribution
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.GridPowerHandler
import dev.aaronhowser.mods.excessive_utilities.util.AaronShim.toComponent
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import java.util.*

abstract class GpDrainBlockEntity(
	type: BlockEntityType<*>,
	pos: BlockPos,
	blockState: BlockState
) : BlockEntity(type, pos, blockState) {

	var ownerUuid: UUID? = null
		set(value) {
			field = value
			setChanged()
		}

	protected open val gpUsage: GridPowerContribution =
		object : GridPowerContribution {
			override fun getAmount(): Double = getGpUsage()
			override fun isStillValid(): Boolean = !this@GpDrainBlockEntity.isRemoved

			override fun getDisplayStack(): ItemStack = blockState.block.getDefaultInstance()
			override fun getDisplayName(): Component = blockState.block.name
			override fun getDisplayText(): Component {
				val amount = getAmount()
				val formattedAmount = "%.2f".format(amount)
				return ModMenuLang.GP_AT_POS.toComponent(formattedAmount, blockPos.x, blockPos.y, blockPos.z)
			}
		}

	abstract fun getGpUsage(): Double

	protected fun isOverloaded(): Boolean {
		val level = level as? ServerLevel ?: return false
		val owner = ownerUuid ?: return false

		return GridPowerHandler.get(level).isOverloaded(owner)
	}

	protected open fun serverTick(level: ServerLevel) {
		val owner = ownerUuid ?: return

		if (gpUsage.isStillValid() && gpUsage.getAmount() > 0) {
			val grid = GridPowerHandler.get(level).getPlayerGrid(owner)
			grid.addConsumer(gpUsage)
		}
	}

	protected open fun clientTick(level: Level) {}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		tag.putUuidIfNotNull(OWNER_UUID_NBT, ownerUuid)
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		ownerUuid = tag.getUuidOrNull(OWNER_UUID_NBT)
	}

	companion object {
		const val OWNER_UUID_NBT = "OwnerUUID"

		fun tick(
			level: Level,
			blockPos: BlockPos,
			blockState: BlockState,
			blockEntity: GpDrainBlockEntity
		) {
			if (level is ServerLevel) {
				blockEntity.serverTick(level)
			} else {
				blockEntity.clientTick(level)
			}
		}
	}

}
