package dev.aaronhowser.mods.excessive_utilities.block_entity.quarry

import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Container
import net.minecraft.world.entity.Entity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.minecraft.world.phys.Vec3
import net.minecraftforge.items.IItemHandler
import net.minecraftforge.items.ItemHandlerHelper
import net.minecraftforge.items.wrapper.InvWrapper

/** Shared by the Ender and Quantum Quarries. */
object QuarryUtil {

	/** A netherite pickaxe, or the shovel or axe when the block needs one of those. */
	fun createTool(level: ServerLevel, pos: BlockPos): ItemStack {
		val state = level.getBlockState(pos)
		if (state.requiresCorrectToolForDrops()) {
			val shovel = ItemStack(Items.NETHERITE_SHOVEL)
			if (shovel.isCorrectToolForDrops(state)) return shovel
			val axe = ItemStack(Items.NETHERITE_AXE)
			if (axe.isCorrectToolForDrops(state)) return axe
		}
		return ItemStack(Items.NETHERITE_PICKAXE)
	}

	fun getDrops(level: ServerLevel, pos: BlockPos, tool: ItemStack, entity: Entity?): List<ItemStack> {
		val state = level.getBlockState(pos)
		val params = LootParams.Builder(level)
			.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
			.withParameter(LootContextParams.TOOL, tool)
			.withOptionalParameter(LootContextParams.THIS_ENTITY, entity)
			.withOptionalParameter(LootContextParams.BLOCK_ENTITY, level.getBlockEntity(pos))
		return state.getDrops(params)
	}

	/** Pipes may only take items out of a quarry's buffer. */
	class ExtractOnlyInvWrapper(container: Container) : InvWrapper(container) {
		override fun insertItem(slot: Int, stack: ItemStack, simulate: Boolean): ItemStack = stack
	}

	/** Pushes the buffer into the given inventories. */
	fun pushOutItems(buffer: Container, bufferHandler: IItemHandler, targets: Collection<IItemHandler>) {
		if (buffer.isEmpty) return
		for (target in targets) {
			if (buffer.isEmpty) break
			for (slot in 0 until bufferHandler.slots) {
				val stack = bufferHandler.getStackInSlot(slot)
				if (stack.isEmpty) continue

				val remainder = ItemHandlerHelper.insertItemStacked(target, stack.copy(), true)
				val accepted = stack.count - remainder.count
				if (accepted <= 0) continue

				val extracted = bufferHandler.extractItem(slot, accepted, false)
				ItemHandlerHelper.insertItemStacked(target, extracted, false)
			}
		}
	}

}
