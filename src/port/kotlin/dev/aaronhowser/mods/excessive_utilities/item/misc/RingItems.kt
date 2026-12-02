package dev.aaronhowser.mods.excessive_utilities.item.misc

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.ClientGridPower
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.GridPowerContribution
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.GridPowerHandler
import dev.aaronhowser.mods.excessive_utilities.handler.key_handler.KeyHandler
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import net.minecraftforge.common.ForgeMod
import top.theillusivec4.curios.api.CuriosApi
import top.theillusivec4.curios.api.SlotContext
import top.theillusivec4.curios.api.type.capability.ICurioItem

/** A ring's GP draw while it is carried or worn (ends when the exact stack is gone). */
abstract class HeldRingConsumer(stack: ItemStack, player: Player) : GridPowerContribution.HeldItem(stack, player) {

	private val displayStack = stack.copy()

	override fun isStillValid(): Boolean {
		if (!player.isAlive || player.isRemoved) return false
		val inventory = player.inventory
		for (list in listOf(inventory.items, inventory.armor, inventory.offhand)) for (stack in list) if (stack === gpStack) return true

		val curios = CuriosApi.getCuriosInventory(player).resolve().orElse(null) ?: return false
		val worn = curios.equippedCurios
		for (slot in 0 until worn.slots) if (worn.getStackInSlot(slot) === gpStack) return true
		return false
	}

	override fun getDisplayStack(): ItemStack = displayStack
	override fun getDisplayName(): Component = displayStack.hoverName
	override fun getDisplayText(): Component = Component.literal(getAmount().toString())

	companion object {
		fun isGridOverloaded(player: Player): Boolean {
			if (player.level().isClientSide) return ClientGridPower.isOverloaded
			val serverPlayer = player as? ServerPlayer ?: return false
			return GridPowerHandler.get(serverPlayer.serverLevel()).isOverloaded(player.uuid)
		}

		fun addConsumer(player: ServerPlayer, stack: ItemStack, factory: () -> HeldRingConsumer) {
			val grid = GridPowerHandler.get(player.serverLevel()).getPlayerGrid(player)
			val exists = grid.getConsumers().filterIsInstance<GridPowerContribution.HeldItem>().any { it.gpStack === stack }
			if (!exists) grid.addConsumer(factory())
		}

		fun isFalling(player: Player): Boolean = !player.onGround() && !player.isPassenger
	}

}

/** Charge-based rings (NBT: Charge): they drain while used and recharge otherwise. Work worn or carried. */
abstract class ChargedRingItem(properties: Item.Properties) : Item(properties), ICurioItem {

	protected abstract fun maxCharge(): Int
	protected abstract fun rechargeTicks(): Int
	protected abstract fun canUse(player: Player): Boolean
	protected abstract fun applyEffect(player: Player)
	protected abstract fun consumer(stack: ItemStack, player: ServerPlayer): HeldRingConsumer

	override fun shouldCauseReequipAnimation(oldStack: ItemStack, newStack: ItemStack, slotChanged: Boolean): Boolean = slotChanged

	override fun inventoryTick(stack: ItemStack, level: Level, entity: Entity, slotId: Int, isSelected: Boolean) = tick(entity, stack)

	override fun curioTick(slotContext: SlotContext, stack: ItemStack) = tick(slotContext.entity(), stack)

	override fun canEquipFromUse(slotContext: SlotContext, stack: ItemStack): Boolean = true

	private fun tick(entity: Entity, stack: ItemStack) {
		if (entity is ServerPlayer) HeldRingConsumer.addConsumer(entity, stack) { consumer(stack, entity) }

		if (entity is Player && canUse(entity) && !HeldRingConsumer.isGridOverloaded(entity)) {
			val charge = getCharge(stack)
			if (charge <= 0) return
			setCharge(stack, charge - 1)
			applyEffect(entity)
			entity.resetFallDistance()
		} else {
			val max = maxCharge()
			val charge = getCharge(stack)
			if (charge < max) setCharge(stack, (charge + max.toDouble() / rechargeTicks()).toInt().coerceIn(charge + 1, max))
		}
	}

	companion object {
		const val CHARGE_NBT = "Charge"
		fun getCharge(stack: ItemStack): Int = stack.tag?.getInt(CHARGE_NBT) ?: 0
		fun setCharge(stack: ItemStack, charge: Int) = stack.orCreateTag.putInt(CHARGE_NBT, charge)
	}

}

/** Hold jump while falling to glide down slowly (10 s, recharges in 5 s). */
class ChickenWingRingItem(properties: Item.Properties = Item.Properties().stacksTo(1)) : ChargedRingItem(properties) {

	override fun maxCharge(): Int = ServerConfig.CONFIG.chickenWingRingDurationTicks.get()
	override fun rechargeTicks(): Int = ServerConfig.CONFIG.chickenWingRingRechargeTicks.get()

	override fun canUse(player: Player): Boolean =
		KeyHandler.isHoldingSpace(player) && HeldRingConsumer.isFalling(player) && player.deltaMovement.y < 0

	override fun applyEffect(player: Player) {
		val movement = player.deltaMovement
		player.deltaMovement = Vec3(movement.x, maxOf(movement.y, -ServerConfig.CONFIG.chickenWingRingFallSpeed.get()), movement.z)
	}

	override fun consumer(stack: ItemStack, player: ServerPlayer): HeldRingConsumer = object : HeldRingConsumer(stack, player) {
		override fun getAmount(): Double =
			if (player.abilities.instabuild || !canUse(player)) 0.0 else ServerConfig.CONFIG.chickenWingRingGpCost.get()
	}

}

/** Hold jump in the air to fly upwards for a short while. */
class FlyingSquidRingItem(properties: Item.Properties = Item.Properties().stacksTo(1)) : ChargedRingItem(properties) {

	override fun maxCharge(): Int = ServerConfig.CONFIG.flyingSquidRingDurationTicks.get()
	override fun rechargeTicks(): Int = ServerConfig.CONFIG.flyingSquidRingRechargeTicks.get()

	override fun canUse(player: Player): Boolean =
		KeyHandler.isHoldingSpace(player) && HeldRingConsumer.isFalling(player) && !player.abilities.flying

	override fun applyEffect(player: Player) {
		val movement = player.deltaMovement
		val gravity = player.getAttributeValue(ForgeMod.ENTITY_GRAVITY.get())
		val dy = (movement.y + gravity * ServerConfig.CONFIG.flyingSquidRingThrustMultiplier.get())
			.coerceAtMost(ServerConfig.CONFIG.flyingSquidRingMaxUpwardSpeed.get())
		player.deltaMovement = Vec3(movement.x, dy, movement.z)
	}

	override fun consumer(stack: ItemStack, player: ServerPlayer): HeldRingConsumer = object : HeldRingConsumer(stack, player) {
		override fun getAmount(): Double =
			if (player.abilities.instabuild || !canUse(player)) 0.0 else ServerConfig.CONFIG.flyingSquidRingGpCost.get()
	}

}

/**
 * Creative flight while worn in a Curios ring slot and the Grid Power holds. NBT: RingType (the wing style; the wings
 * themselves are not drawn in this port, only the item texture changes).
 */
class AngelRingItem(properties: Item.Properties = Item.Properties().stacksTo(1)) : Item(properties), ICurioItem {

	enum class Type(val id: String) {
		INVISIBLE("invisible"), FEATHER("feather"), BUTTERFLY("butterfly"), DEMON("demon"), GOLD("gold"), BAT("bat");

		val langKey: String = "tooltip.excessive_utilities.angel_ring.type.$id"

		fun stack(): ItemStack {
			val stack = ItemStack(ModItems.ANGEL_RING.get())
			stack.orCreateTag.putString(TYPE_NBT, id)
			return stack
		}
	}

	override fun curioTick(slotContext: SlotContext, stack: ItemStack) {
		val player = slotContext.entity() as? ServerPlayer ?: return
		HeldRingConsumer.addConsumer(player, stack) { consumer(stack, player) }

		if (!HeldRingConsumer.isGridOverloaded(player)) grantFlight(player) else removeFlight(player)
	}

	override fun onUnequip(slotContext: SlotContext, newStack: ItemStack, stack: ItemStack) {
		val player = slotContext.entity() as? ServerPlayer ?: return
		if (newStack.item !is AngelRingItem) removeFlight(player)
	}

	override fun canEquipFromUse(slotContext: SlotContext, stack: ItemStack): Boolean = true

	override fun appendHoverText(stack: ItemStack, level: Level?, tooltip: MutableList<Component>, flag: TooltipFlag) {
		tooltip += Component.translatable(getType(stack).langKey)
	}

	private fun consumer(stack: ItemStack, player: ServerPlayer): HeldRingConsumer = object : HeldRingConsumer(stack, player) {
		override fun isStillValid(): Boolean {
			val curios = CuriosApi.getCuriosInventory(player).resolve().orElse(null)
			val worn = player.isAlive && !player.isRemoved && curios != null && curios.isEquipped(ModItems.ANGEL_RING.get())
			if (!worn) removeFlight(player)
			return worn
		}

		override fun getAmount(): Double =
			if (player.abilities.instabuild || !player.abilities.flying) 0.0 else ServerConfig.CONFIG.angelRingGpCost.get()
	}

	companion object {
		const val TYPE_NBT = "RingType"
		private const val GRANTED_NBT = "excessive_utilities:angel_ring_flight"
		val RING_TYPE: ResourceLocation = ExcessiveUtilities.modResource("ring_type")

		fun getType(stack: ItemStack): Type {
			val id = stack.tag?.getString(TYPE_NBT) ?: return Type.INVISIBLE
			return Type.entries.firstOrNull { it.id == id } ?: Type.INVISIBLE
		}

		fun typePredicate(stack: ItemStack, level: Level?, entity: LivingEntity?, seed: Int): Float = getType(stack).ordinal.toFloat()

		private fun grantFlight(player: ServerPlayer) {
			if (player.abilities.mayfly) return
			player.abilities.mayfly = true
			player.persistentData.putBoolean(GRANTED_NBT, true)
			player.onUpdateAbilities()
		}

		/** Only takes away flight this ring gave (not creative or spectator flight). */
		fun removeFlight(player: ServerPlayer) {
			if (!player.persistentData.getBoolean(GRANTED_NBT)) return
			player.persistentData.remove(GRANTED_NBT)
			if (player.isCreative || player.isSpectator) return
			player.abilities.mayfly = false
			player.abilities.flying = false
			player.onUpdateAbilities()
		}
	}

}
