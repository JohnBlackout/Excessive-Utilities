package dev.aaronhowser.mods.excessive_utilities.loot

import com.mojang.serialization.Codec
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import it.unimi.dsi.fastutil.objects.ObjectArrayList
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.storage.loot.LootContext
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition
import net.minecraftforge.common.loot.IGlobalLootModifier
import net.minecraftforge.common.loot.LootModifier

/**
 * Replaces the 1.21 BlockDropsEvent handlers (Forge 1.20.1 has no such event).
 *  - Trowel / Glass Cutter: drops as if mined with Silk Touch, on their mineable tags.
 *  - Destruction Pickaxe / Erosion Shovel: no drops on their target tags.
 *  - Angel Block: drops go straight to whoever broke it.
 *
 * The Silk Touch re-roll uses a plain netherite tool, so it does not re-trigger this modifier.
 */
class ToolDropsModifier : LootModifier(arrayOf<LootItemCondition>()) {

	override fun doApply(generatedLoot: ObjectArrayList<ItemStack>, context: LootContext): ObjectArrayList<ItemStack> {
		val state = context.getParamOrNull(LootContextParams.BLOCK_STATE) ?: return generatedLoot
		val tool = context.getParamOrNull(LootContextParams.TOOL)
		val breaker = context.getParamOrNull(LootContextParams.THIS_ENTITY)

		if (state.`is`(ModBlocks.ANGEL_BLOCK.get())) {
			if (breaker != null) giveTo(breaker, generatedLoot)
			return ObjectArrayList()
		}

		if (tool == null) return generatedLoot

		// Destruction Pickaxe / Erosion Shovel: the targeted blocks are destroyed without drops
		if (tool.`is`(ModItems.DESTRUCTION_PICKAXE.get()) && state.`is`(ModBlockTags.DESTRUCTION_PICKAXE_TARGET)) return ObjectArrayList()
		if (tool.`is`(ModItems.EROSION_SHOVEL.get()) && state.`is`(ModBlockTags.EROSION_SHOVEL_TARGET)) return ObjectArrayList()

		val fakeToolItem = when {
			tool.`is`(ModItems.TROWEL.get()) && state.`is`(ModBlockTags.TROWEL_MINEABLE) -> Items.NETHERITE_SHOVEL
			tool.`is`(ModItems.GLASS_CUTTER.get()) && state.`is`(ModBlockTags.GLASS_CUTTER_MINEABLE) -> Items.NETHERITE_PICKAXE
			else -> return generatedLoot
		}

		val origin = context.getParamOrNull(LootContextParams.ORIGIN) ?: return generatedLoot

		val fakeTool = fakeToolItem.defaultInstance
		fakeTool.enchant(Enchantments.SILK_TOUCH, 1)

		val params = LootParams.Builder(context.level)
			.withParameter(LootContextParams.ORIGIN, origin)
			.withParameter(LootContextParams.TOOL, fakeTool)
			.withParameter(LootContextParams.BLOCK_STATE, state)
			.withOptionalParameter(LootContextParams.THIS_ENTITY, breaker)
			.withOptionalParameter(LootContextParams.BLOCK_ENTITY, context.getParamOrNull(LootContextParams.BLOCK_ENTITY))

		return ObjectArrayList(state.getDrops(params))
	}

	private fun giveTo(entity: Entity, drops: List<ItemStack>) {
		for (stack in drops) {
			val remaining = stack.copy()

			if (entity is Player) {
				entity.inventory.add(remaining)
			}

			if (!remaining.isEmpty) {
				val itemEntity = ItemEntity(entity.level(), entity.x, entity.y, entity.z, remaining)
				itemEntity.setNoPickUpDelay()
				entity.level().addFreshEntity(itemEntity)
			}
		}
	}

	override fun codec(): Codec<out IGlobalLootModifier> = CODEC

	companion object {
		val CODEC: Codec<ToolDropsModifier> = Codec.unit { ToolDropsModifier() }
	}

}
