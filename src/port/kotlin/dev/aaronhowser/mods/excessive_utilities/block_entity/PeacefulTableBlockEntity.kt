package dev.aaronhowser.mods.excessive_utilities.block_entity

import com.mojang.authlib.GameProfile
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Difficulty
import net.minecraft.world.DifficultyInstance
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.Mob
import net.minecraft.world.entity.MobCategory
import net.minecraft.world.entity.MobSpawnType
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.ItemTags
import net.minecraft.tags.TagKey
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.SwordItem
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.minecraft.world.phys.Vec3
import net.minecraftforge.common.ForgeHooks
import net.minecraftforge.common.capabilities.ForgeCapabilities
import net.minecraftforge.common.util.FakePlayer
import net.minecraftforge.common.util.FakePlayerFactory
import net.minecraftforge.event.ForgeEventFactory
import net.minecraftforge.items.IItemHandler
import net.minecraftforge.items.ItemHandlerHelper
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

/**
 * Every so often (only in Peaceful by default) "kills" a random monster of the biome with a sword from an
 * adjacent inventory, puts its loot in the adjacent inventories and wears the sword down by the hits it took.
 */
class PeacefulTableBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : BlockEntity(ModBlockEntityTypes.PEACEFUL_TABLE.get(), pos, blockState) {

	private var uuid: UUID? = null

	private fun getFakePlayer(level: ServerLevel): FakePlayer {
		val id = uuid ?: UUID.randomUUID().also {
			uuid = it
			setChanged()
		}
		val fakePlayer = FakePlayerFactory.get(level, GameProfile(id, "EU_PeacefulTable"))
		fakePlayer.isSilent = true
		fakePlayer.setOnGround(true)
		fakePlayer.setPos(Vec3.atCenterOf(blockPos))
		return fakePlayer
	}

	private class Neighbour(val handler: IItemHandler, val blockEntity: BlockEntity)

	private fun serverTick(level: ServerLevel) {
		if (ServerConfig.CONFIG.peacefulTableOnlyInPeaceful.get() && level.difficulty != Difficulty.PEACEFUL) return
		if (level.random.nextDouble() >= ServerConfig.CONFIG.peacefulTableChancePerTick.get()) return

		val neighbours = Direction.values().mapNotNull { direction ->
			val blockEntity = level.getBlockEntity(blockPos.relative(direction)) ?: return@mapNotNull null
			val handler = blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, direction.opposite).resolve().orElse(null)
			handler?.let { Neighbour(it, blockEntity) }
		}

		var swordSource: Neighbour? = null
		var sword: ItemStack? = null
		search@ for (neighbour in neighbours) {
			for (slot in 0 until neighbour.handler.slots) {
				val stack = neighbour.handler.getStackInSlot(slot)
				if (isSword(stack)) {
					swordSource = neighbour
					sword = stack
					break@search
				}
			}
		}
		if (sword == null || swordSource == null) return

		val fakePlayer = getFakePlayer(level)
		fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, sword)

		try {
			val mob = getMobToSpawn(level) ?: return

			var dropsInserted = false
			for (drop in getDrops(level, mob, fakePlayer)) {
				var remaining = drop
				for (neighbour in neighbours) {
					if (remaining.isEmpty) break
					remaining = ItemHandlerHelper.insertItemStacked(neighbour.handler, remaining, false)
				}
				if (remaining.count < drop.count) dropsInserted = true
			}

			if (dropsInserted) {
				damageSword(sword, fakePlayer, mob)
				swordSource.blockEntity.setChanged()
			}
		} finally {
			fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY)
		}
	}

	private fun getMobToSpawn(level: ServerLevel): Mob? {
		val spawnerData = level.getBiome(blockPos).value().mobSettings
			.getMobs(MobCategory.MONSTER)
			.getRandom(level.random)
			.orElse(null)
			?: return null

		val mob = spawnerData.type.create(level) as? Mob ?: return null
		val center = Vec3.atBottomCenterOf(blockPos)
		mob.moveTo(center.x, center.y, center.z, 0f, 0f)

		val difficulty = DifficultyInstance(
			Difficulty.HARD,
			level.dayTime,
			level.getChunkAt(blockPos).inhabitedTime,
			level.moonBrightness
		)
		ForgeEventFactory.onFinalizeSpawn(mob, level, difficulty, MobSpawnType.SPAWNER, null, null)

		// A spider jockey's skeleton, a chicken jockey's chicken: never added to the world, just dropped.
		val vehicle = mob.vehicle
		if (vehicle != null) {
			mob.stopRiding()
			vehicle.discard()
		}
		for (passenger in mob.passengers.toList()) {
			passenger.stopRiding()
			passenger.discard()
		}

		return mob
	}

	companion object {
		const val UUID_NBT = "UUID"

		// Forge 1.20.1's Tags.Items has no swords tag; this is the common tag mods use.
		private val FORGE_SWORDS: TagKey<Item> = ItemTags.create(ResourceLocation("forge", "tools/swords"))

		fun tick(level: Level, blockPos: BlockPos, blockState: BlockState, blockEntity: PeacefulTableBlockEntity) {
			if (level is ServerLevel) blockEntity.serverTick(level)
		}

		/** Vanilla and modded swords (SwordItem, or tagged forge:tools/swords like the Tinkers' ones). */
		fun isSword(stack: ItemStack): Boolean =
			!stack.isEmpty && (stack.item is SwordItem || stack.`is`(FORGE_SWORDS))

		/** The attack damage the sword gives a player: base 1, plus the sword's main hand modifiers. */
		private fun getAttackDamage(sword: ItemStack): Double {
			var base = 1.0
			var multiplyBase = 0.0
			var multiplyTotal = 1.0

			for (modifier in sword.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
				when (modifier.operation) {
					AttributeModifier.Operation.ADDITION -> base += modifier.amount
					AttributeModifier.Operation.MULTIPLY_BASE -> multiplyBase += modifier.amount
					AttributeModifier.Operation.MULTIPLY_TOTAL -> multiplyTotal *= 1.0 + modifier.amount
					else -> {}
				}
			}

			return base * (1.0 + multiplyBase) * multiplyTotal
		}

		/** Wears the sword down by one point per hit it would take to kill the mob (Unbreaking applies). */
		private fun damageSword(sword: ItemStack, fakePlayer: FakePlayer, mob: Mob) {
			val damage = getAttackDamage(sword)
			if (damage <= 0.0) return

			val armor = mob.getAttributeValue(Attributes.ARMOR)
			val toughness = mob.getAttributeValue(Attributes.ARMOR_TOUGHNESS)

			val damageReduction = min(
				20.0,
				max(armor / 5.0, armor - (4.0 * damage) / (toughness + 8.0))
			) / 25.0

			val effectiveDamage = damage * (1.0 - damageReduction)
			val hitsToKill = if (effectiveDamage <= 0.0) 1 else kotlin.math.ceil(mob.health / effectiveDamage).toInt().coerceAtLeast(1)

			for (i in 0 until hitsToKill) {
				if (sword.isEmpty) break

				// Like ItemStack#hurtAndBreak, without the player stats and advancements of the fake player.
				// damageItem lets modded tools (Tinkers) handle their own durability.
				val amount = sword.item.damageItem(sword, 1, fakePlayer) {}
				if (amount > 0 && sword.hurt(amount, fakePlayer.random, null)) {
					sword.shrink(1)
					sword.damageValue = 0
				}
			}
		}

		private fun getDrops(level: ServerLevel, mob: Mob, fakePlayer: FakePlayer): List<ItemStack> {
			val damageSource = level.damageSources().playerAttack(fakePlayer)

			val lootTable = level.server.lootData.getLootTable(mob.lootTable)
			val lootParams = LootParams.Builder(level)
				.withParameter(LootContextParams.THIS_ENTITY, mob)
				.withParameter(LootContextParams.ORIGIN, mob.position())
				.withParameter(LootContextParams.DAMAGE_SOURCE, damageSource)
				.withOptionalParameter(LootContextParams.KILLER_ENTITY, damageSource.entity)
				.withOptionalParameter(LootContextParams.DIRECT_KILLER_ENTITY, damageSource.directEntity)
				.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, fakePlayer)
				.withLuck(fakePlayer.luck)
				.create(LootContextParamSets.ENTITY)

			val drops = ArrayList<ItemEntity>()
			lootTable.getRandomItems(lootParams) { stack ->
				if (!stack.isEmpty) drops.add(ItemEntity(level, mob.x, mob.y, mob.z, stack))
			}

			// Lets other mods add or remove drops, as for a real kill.
			val looting = EnchantmentHelper.getMobLooting(fakePlayer)
			if (ForgeHooks.onLivingDrops(mob, damageSource, drops, looting, true)) return emptyList()

			// Merges equal stacks so they are inserted together.
			val merged = ArrayList<ItemStack>()
			for (entity in drops) {
				val stack = entity.item.copy()
				for (existing in merged) {
					if (stack.isEmpty) break
					if (!ItemStack.isSameItemSameTags(existing, stack)) continue
					val moved = min(stack.count, existing.maxStackSize - existing.count)
					existing.grow(moved)
					stack.shrink(moved)
				}
				if (!stack.isEmpty) merged.add(stack)
			}
			return merged
		}
	}

	override fun saveAdditional(tag: CompoundTag) {
		super.saveAdditional(tag)
		uuid?.let { tag.putUUID(UUID_NBT, it) }
	}

	override fun load(tag: CompoundTag) {
		super.load(tag)
		uuid = if (tag.hasUUID(UUID_NBT)) tag.getUUID(UUID_NBT) else null
	}

}
