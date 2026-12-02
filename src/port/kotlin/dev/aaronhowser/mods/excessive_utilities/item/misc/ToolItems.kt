package dev.aaronhowser.mods.excessive_utilities.item.misc

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block.EnderLilyBlock
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.FluidTags
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.Mob
import net.minecraft.world.entity.OwnableEntity
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.monster.Enemy
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.UseAnim
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.HitResult
import net.minecraftforge.common.Tags
import net.minecraftforge.common.util.FakePlayer

/**
 * Hold right-click to water (random-tick) the blocks around where you look. Fill it by right-clicking water.
 * A non-reinforced can used by a fake player breaks. NBT: Water (mB), Broken.
 */
class WateringCanItem(val isReinforced: Boolean, properties: Item.Properties = Item.Properties().stacksTo(1)) : Item(properties) {

	override fun getUseDuration(stack: ItemStack): Int = Int.MAX_VALUE
	override fun getUseAnimation(stack: ItemStack): UseAnim = UseAnim.BOW

	override fun shouldCauseReequipAnimation(oldStack: ItemStack, newStack: ItemStack, slotChanged: Boolean): Boolean =
		oldStack.item != newStack.item

	private fun breaksFor(player: Player): Boolean =
		!isReinforced && player is FakePlayer && ServerConfig.CONFIG.isWateringCanBreakable.get()

	override fun use(level: Level, player: Player, usedHand: InteractionHand): InteractionResultHolder<ItemStack> {
		val stack = player.getItemInHand(usedHand)
		if (breaksFor(player)) setBroken(stack)
		if (isBroken(stack)) return InteractionResultHolder.fail(stack)

		if (tryCollectWater(player, stack)) return InteractionResultHolder.consume(stack)
		if (!player.abilities.instabuild && needsToBeFilled(stack)) return InteractionResultHolder.fail(stack)

		player.startUsingItem(usedHand)
		return InteractionResultHolder.consume(stack)
	}

	override fun onUseTick(level: Level, entity: LivingEntity, stack: ItemStack, remainingUseDuration: Int) {
		if (level !is ServerLevel || entity !is Player) return
		if (breaksFor(entity)) {
			setBroken(stack)
			return
		}
		if (isBroken(stack)) return
		if (!entity.abilities.instabuild && needsToBeFilled(stack)) {
			entity.stopUsingItem()
			return
		}

		val lookingAt = getPlayerPOVHitResult(level, entity, ClipContext.Fluid.NONE)
		if (lookingAt.type != HitResult.Type.BLOCK) return

		val radius = if (isReinforced) ServerConfig.CONFIG.reinforcedWateringCanRadius.get() else ServerConfig.CONFIG.wateringCanRadius.get()
		val chance = if (isReinforced) ServerConfig.CONFIG.reinforcedWateringCanTickChance.get() else ServerConfig.CONFIG.wateringCanTickChance.get()

		for (pos in BlockPos.betweenClosed(lookingAt.blockPos.offset(-radius, -radius, -radius), lookingAt.blockPos.offset(radius, radius, radius))) {
			if (level.random.nextDouble() >= chance) continue
			if (!level.mayInteract(entity, pos)) continue

			val state = level.getBlockState(pos)
			if (state.isRandomlyTicking) state.randomTick(level, pos, level.random)

			if (state.`is`(Blocks.FIRE)) {
				level.removeBlock(pos, false)
			} else if (!isReinforced && state.`is`(ModBlocks.ENDER_LILY.get()) && ServerConfig.CONFIG.funnyEnderLilyTeleporting.get()) {
				EnderLilyBlock.teleportAway(level, pos.immutable(), state)
			}
			spawnParticles(level, pos)
		}

		if (!entity.abilities.instabuild) setWater(stack, (getWater(stack) - waterPerTick()).coerceAtLeast(0))
	}

	private fun waterPerTick(): Int =
		if (isReinforced) ServerConfig.CONFIG.reinforcedWateringCanWaterUsagePerTick.get() else ServerConfig.CONFIG.wateringCanWaterUsagePerTick.get()

	private fun usesWater(): Boolean = waterPerTick() > 0
	private fun needsToBeFilled(stack: ItemStack): Boolean = usesWater() && getWater(stack) <= waterPerTick()
	private fun isFull(stack: ItemStack): Boolean = !usesWater() || getWater(stack) >= MAX_WATER

	private fun tryCollectWater(player: Player, stack: ItemStack): Boolean {
		if (isFull(stack)) return false
		val level = player.level()
		val hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY)
		if (hit.type != HitResult.Type.BLOCK) return false
		val pos = hit.blockPos
		if (!level.mayInteract(player, pos) || !level.getFluidState(pos).`is`(FluidTags.WATER)) return false

		setWater(stack, (getWater(stack) + 1000).coerceAtMost(MAX_WATER))
		return true
	}

	override fun appendHoverText(stack: ItemStack, level: Level?, tooltip: MutableList<Component>, flag: TooltipFlag) {
		if (isBroken(stack)) {
			tooltip += Component.translatable("tooltip.excessive_utilities.broken").withStyle(ChatFormatting.RED)
			return
		}
		if (!usesWater()) return
		tooltip += Component.translatable("tooltip.excessive_utilities.held_water", "%,d".format(getWater(stack)), "%,d".format(MAX_WATER))
	}

	override fun isBarVisible(stack: ItemStack): Boolean = usesWater() && !isBroken(stack)
	override fun getBarWidth(stack: ItemStack): Int = 13 * getWater(stack) / MAX_WATER
	override fun getBarColor(stack: ItemStack): Int = 0x3F76E4

	companion object {
		const val MAX_WATER = 10_000
		const val WATER_NBT = "Water"
		const val BROKEN_NBT = "Broken"
		val IS_BROKEN_PREDICATE: ResourceLocation = ExcessiveUtilities.modResource("is_broken")

		fun getWater(stack: ItemStack): Int = stack.tag?.getInt(WATER_NBT) ?: 0
		fun setWater(stack: ItemStack, amount: Int) = stack.orCreateTag.putInt(WATER_NBT, amount)
		fun isBroken(stack: ItemStack): Boolean = stack.tag?.getBoolean(BROKEN_NBT) == true
		fun setBroken(stack: ItemStack) = stack.orCreateTag.putBoolean(BROKEN_NBT, true)

		private fun spawnParticles(level: ServerLevel, pos: BlockPos) {
			if (level.isEmptyBlock(pos)) return
			val above = pos.above()
			if (level.getBlockState(above).isCollisionShapeFullBlock(level, above)) return
			val y = pos.y + 0.1 + if (level.getBlockState(pos).isCollisionShapeFullBlock(level, pos)) 1 else 0
			repeat(3) {
				level.sendParticles(ParticleTypes.SPLASH, pos.x + level.random.nextDouble(), y, pos.z + level.random.nextDouble(), 1, 0.0, 0.0, 0.0, 0.0)
			}
		}
	}

}

/**
 * Right-click a mob to carry it, right-click a block to let it out. Golden: passive mobs; Cursed: hostile mobs at half
 * health or less. NBT: Entity (the mob), EntityType (its id; the recipes check it).
 */
class EntityLassoItem(val canHoldHostileMobs: Boolean, properties: Item.Properties = Item.Properties().stacksTo(1)) : Item(properties) {

	override fun interactLivingEntity(stack: ItemStack, player: Player, target: LivingEntity, usedHand: InteractionHand): InteractionResult {
		if (player.level().isClientSide || hasEntity(stack) || target !is Mob) return InteractionResult.PASS

		fun fail(key: String): InteractionResult {
			player.displayClientMessage(Component.translatable("message.excessive_utilities.$key"), true)
			return InteractionResult.FAIL
		}

		if (target.type.`is`(Tags.EntityTypes.BOSSES)) return fail("lasso_fail_blacklist")
		if (canHoldHostileMobs && target !is Enemy) return fail("lasso_fail_hostile_only")
		if (!canHoldHostileMobs && target is Enemy) return fail("lasso_fail_passive_only")
		if (target is OwnableEntity) {
			val owner = target.owner
			if (owner != null && owner != player) return fail("lasso_fail_ownership")
		}
		if (canHoldHostileMobs && target.health > target.maxHealth / 2f) return InteractionResult.FAIL

		val typeId = BuiltInRegistries.ENTITY_TYPE.getKey(target.type).toString()
		val entityNbt = CompoundTag()
		target.saveWithoutId(entityNbt)
		entityNbt.putString("id", typeId)

		// The held stack is changed in place: a copy would not reach the player's hand
		val tag = stack.orCreateTag
		tag.put(ENTITY_NBT, entityNbt)
		tag.putString(TYPE_NBT, typeId)

		target.remove(Entity.RemovalReason.DISCARDED)
		return InteractionResult.SUCCESS
	}

	override fun useOn(context: UseOnContext): InteractionResult {
		val stack = context.itemInHand
		if (!hasEntity(stack)) return InteractionResult.PASS
		val level = context.level
		if (level.isClientSide) return InteractionResult.SUCCESS

		val clickedPos = context.clickedPos
		val spawnPos = if (level.getBlockState(clickedPos).isSuffocating(level, clickedPos)) {
			val relative = clickedPos.relative(context.clickedFace)
			if (level.getBlockState(relative).isSuffocating(level, relative)) return InteractionResult.FAIL
			relative
		} else {
			clickedPos
		}

		if (spawnEntityFromStack(stack, level, spawnPos) == null) return InteractionResult.FAIL
		stack.tag?.remove(ENTITY_NBT)
		stack.tag?.remove(TYPE_NBT)
		return InteractionResult.SUCCESS
	}

	override fun appendHoverText(stack: ItemStack, level: Level?, tooltip: MutableList<Component>, flag: TooltipFlag) {
		val typeId = stack.tag?.getString(TYPE_NBT)?.takeIf { it.isNotEmpty() } ?: return
		val type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.tryParse(typeId)).orElse(null) ?: return
		val typeName = type.description

		val customName = stack.tag?.getCompound(ENTITY_NBT)?.getString("CustomName")
		if (!customName.isNullOrEmpty()) {
			val name = runCatching { Component.Serializer.fromJson(customName) }.getOrNull()
			if (name != null) {
				tooltip += Component.translatable("tooltip.excessive_utilities.lasso.entity_with_name", name, typeName).withStyle(ChatFormatting.GRAY)
				return
			}
		}
		tooltip += typeName.copy().withStyle(ChatFormatting.GRAY)
	}

	override fun onDestroyed(itemEntity: ItemEntity) {
		spawnEntityFromStack(itemEntity.item, itemEntity.level(), itemEntity.blockPosition())
	}

	companion object {
		const val ENTITY_NBT = "Entity"
		const val TYPE_NBT = "EntityType"
		val HAS_ENTITY: ResourceLocation = ExcessiveUtilities.modResource("has_entity")

		fun hasEntity(stack: ItemStack): Boolean = stack.tag?.contains(ENTITY_NBT) == true

		private fun spawnEntityFromStack(stack: ItemStack, level: Level, pos: BlockPos): Entity? {
			if (level.isClientSide) return null
			val data = stack.tag?.getCompound(ENTITY_NBT)?.takeIf { !it.isEmpty } ?: return null
			val type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.tryParse(data.getString("id"))).orElse(null) ?: return null
			val entity = type.create(level) ?: return null
			entity.load(data)
			entity.setPos(pos.x + 0.5, pos.y.toDouble(), pos.z + 0.5)
			level.addFreshEntity(entity)
			return entity
		}
	}

}
