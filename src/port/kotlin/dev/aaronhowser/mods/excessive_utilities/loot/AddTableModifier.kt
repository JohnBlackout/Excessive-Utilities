package dev.aaronhowser.mods.excessive_utilities.loot

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import it.unimi.dsi.fastutil.objects.ObjectArrayList
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.storage.loot.LootContext
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition
import net.minecraftforge.common.loot.IGlobalLootModifier
import net.minecraftforge.common.loot.LootModifier

/** Rolls another loot table into the drops when the conditions match (NeoForge's neoforge:add_table). */
class AddTableModifier(
	private val conditionList: Array<LootItemCondition>,
	val table: ResourceLocation
) : LootModifier(conditionList) {

	override fun doApply(generatedLoot: ObjectArrayList<ItemStack>, context: LootContext): ObjectArrayList<ItemStack> {
		val lootTable = context.level.server.lootData.getLootTable(table)
		lootTable.getRandomItemsRaw(context) { generatedLoot.add(it) }
		return generatedLoot
	}

	override fun codec(): Codec<out IGlobalLootModifier> = CODEC

	companion object {
		val CODEC: Codec<AddTableModifier> = RecordCodecBuilder.create { instance ->
			instance.group(
				IGlobalLootModifier.LOOT_CONDITIONS_CODEC.fieldOf("conditions").forGetter { it.conditionList },
				ResourceLocation.CODEC.fieldOf("table").forGetter { it.table }
			).apply(instance, ::AddTableModifier)
		}
	}

}
