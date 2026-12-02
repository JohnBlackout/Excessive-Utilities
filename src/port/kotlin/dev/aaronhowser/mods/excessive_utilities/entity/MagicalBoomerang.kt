package dev.aaronhowser.mods.excessive_utilities.entity

import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import dev.aaronhowser.mods.excessive_utilities.registry.ModEnchantments
import dev.aaronhowser.mods.excessive_utilities.registry.ModEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.ExperienceOrb
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.ThrowableProjectile
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.level.Level
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.EntityHitResult
import net.minecraft.world.phys.Vec3

/**
 * Flies out and comes back to its thrower, hurting what it hits and dragging items and XP back.
 * Enchantments: Zoomerang (speed), Bladerang (damage), Burnerang (fire), Kaboomerang (explodes), Boomereaperang (cuts plants).
 */
class MagicalBoomerangEntity(entityType: EntityType<MagicalBoomerangEntity>, level: Level) : ThrowableProjectile(entityType, level) {

	constructor(level: Level, thrower: LivingEntity, boomerangStack: ItemStack) : this(ModEntityTypes.MAGICAL_BOOMERANG.get(), level) {
		owner = thrower
		enchantments = EnchantmentHelper.getEnchantments(boomerangStack)
		setPos(thrower.x, thrower.eyeY - 0.1, thrower.z)
	}

	private var enchantments: Map<Enchantment, Int> = emptyMap()
	private var isReturning = false

	private fun level(enchantment: Enchantment): Int = enchantments[enchantment] ?: 0

	private fun speed(): Double = 1.5 * (1.0 + level(ModEnchantments.ZOOMERANG.get()) * 0.3)
	private fun damage(): Float = 4f + level(ModEnchantments.BLADERANG.get()) * 4f

	override fun onHitBlock(result: BlockHitResult) {
		super.onHitBlock(result)
		if (!isReturning) explode()
		isReturning = true
	}

	private fun explode() {
		val kaboom = level(ModEnchantments.KABOOMERANG.get())
		if (kaboom <= 0 || level().isClientSide) return
		level().explode(owner, x, y, z, kaboom.toFloat(), Level.ExplosionInteraction.NONE)
	}

	override fun onHitEntity(result: EntityHitResult) {
		super.onHitEntity(result)
		val hit = result.entity
		val wasReturning = isReturning
		if (hit != owner) isReturning = true

		if (hit == owner && hit is Player) {
			discard()
		} else if (hit is LivingEntity && !level().isClientSide) {
			hit.hurt(damageSources().thrown(this, owner), damage())
			val burn = level(ModEnchantments.BURNERANG.get())
			if (burn > 0) hit.setSecondsOnFire(5 * burn)
		}

		if (!wasReturning && hit != owner) explode()
	}

	override fun tick() {
		super.tick()
		if (!isReturning && tickCount >= ServerConfig.CONFIG.boomerangFlightDurationSeconds.get() * 20) isReturning = true
		returnToOwner()
		if (!level().isClientSide) {
			breakPlants()
			carryItems()
		}
	}

	private fun breakPlants() {
		if (level(ModEnchantments.BOOMEREAPERANG.get()) <= 0) return
		val box = boundingBox.inflate(ServerConfig.CONFIG.boomereaperangRadius.get())
		val owner = owner
		for (pos in BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
			if (owner is Player && !level().mayInteract(owner, pos)) continue
			if (level().getBlockState(pos).`is`(ModBlockTags.COLLECTABLE_BY_BOOMEREAPERANG)) level().destroyBlock(pos.immutable(), true, owner)
		}
	}

	private fun returnToOwner() {
		if (!isReturning) return
		val owner = owner
		if (owner == null) {
			// Thrower gone (logged out, or the boomerang was reloaded without it)
			if (!level().isClientSide) discard()
			return
		}
		val target = Vec3(owner.x, owner.eyeY - 0.4, owner.z)
		val toTarget = position().vectorTo(target)
		if (toTarget.lengthSqr() < 0.1) {
			discard()
			return
		}
		deltaMovement = toTarget.normalize().scale(speed().coerceAtMost(toTarget.length()))
	}

	private fun carryItems() {
		val box = boundingBox.inflate(ServerConfig.CONFIG.boomerangItemPickupRadius.get())
		for (entity in level().getEntities(this, box) { it is ItemEntity || it is ExperienceOrb }) {
			if (entity.isAlive) entity.setPos(position())
		}
	}

	override fun defineSynchedData() {}
	override fun getGravity(): Float = 0f
	override fun isNoGravity(): Boolean = true
	override fun canChangeDimensions(): Boolean = false
	override fun isInvulnerableTo(source: DamageSource): Boolean = true

	override fun addAdditionalSaveData(tag: CompoundTag) {
		super.addAdditionalSaveData(tag)
		tag.putBoolean("Returning", isReturning)
	}

	override fun readAdditionalSaveData(tag: CompoundTag) {
		super.readAdditionalSaveData(tag)
		isReturning = tag.getBoolean("Returning")
	}

}
