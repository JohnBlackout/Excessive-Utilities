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

/** A Grid Power producer (mills and panels). Adds its generation to its owner's grid every tick. */
abstract class GpSourceBlockEntity(
	type: BlockEntityType<*>,
	pos: BlockPos,
	blockState: BlockState
) : BlockEntity(type, pos, blockState) {

	var ownerUuid: UUID? = null
		set(value) {
			field = value
			setChanged()
		}

	protected open val gpGeneration: GridPowerContribution =
		object : GridPowerContribution {
			override fun getAmount(): Double = getGpGeneration()
			override fun isStillValid(): Boolean = !this@GpSourceBlockEntity.isRemoved

			override fun getDisplayStack(): ItemStack = blockState.block.getDefaultInstance()
			override fun getDisplayName(): Component = blockState.block.name
			override fun getDisplayText(): Component {
				val formattedAmount = "%.2f".format(getAmount())
				return ModMenuLang.GP_AT_POS.toComponent(formattedAmount, blockPos.x, blockPos.y, blockPos.z)
			}
		}

	abstract fun getGpGeneration(): Double

	protected open fun serverTick(level: ServerLevel) {
		val owner = ownerUuid ?: return

		if (gpGeneration.isStillValid() && gpGeneration.getAmount() > 0) {
			val grid = GridPowerHandler.get(level).getPlayerGrid(owner)
			grid.addProducer(gpGeneration)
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

		fun tick(level: Level, blockPos: BlockPos, blockState: BlockState, blockEntity: GpSourceBlockEntity) {
			if (level is ServerLevel) {
				blockEntity.serverTick(level)
			} else {
				blockEntity.clientTick(level)
			}
		}
	}

}
