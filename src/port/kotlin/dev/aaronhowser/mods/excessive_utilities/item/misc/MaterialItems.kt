package dev.aaronhowser.mods.excessive_utilities.item.misc

import dev.aaronhowser.mods.excessive_utilities.attachment.SoulDebt
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMessageLang
import dev.aaronhowser.mods.excessive_utilities.handler.curse.CursedEarthBlock
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.GridPowerContribution
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.GridPowerHandler
import dev.aaronhowser.mods.excessive_utilities.item.tier.OpiniumTier
import dev.aaronhowser.mods.excessive_utilities.item.tier.UnstableTier
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockTags
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.Mth
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.SwordItem
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.SpawnerBlockEntity
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.capabilities.ForgeCapabilities
import net.minecraftforge.common.capabilities.ICapabilityProvider
import net.minecraftforge.common.util.LazyOptional
import net.minecraftforge.energy.IEnergyStorage
import net.minecraftforge.fml.loading.FMLEnvironment
import net.minecraftforge.server.ServerLifecycleHooks
import java.util.UUID

/** Furnace fuel that burns 8x longer while its owner's Grid Power can spare 4 GP. */
class RedCoalItem(properties: Item.Properties = Item.Properties()) : Item(properties) {

	override fun inventoryTick(stack: ItemStack, level: Level, entity: Entity, slotId: Int, isSelected: Boolean) {
		if (!level.isClientSide && stack.tag?.hasUUID(OWNER_NBT) != true) stack.orCreateTag.putUUID(OWNER_NBT, entity.uuid)
	}

	/**
	 * Furnaces ask with their recipe type when they burn the fuel, and with none when they only check that it is fuel
	 * (1.21 uses a mixin on the furnace instead).
	 */
	override fun getBurnTime(stack: ItemStack, recipeType: RecipeType<*>?): Int {
		if (recipeType == null) return COAL_TIME
		val owner = if (stack.tag?.hasUUID(OWNER_NBT) == true) stack.tag!!.getUUID(OWNER_NBT) else return COAL_TIME
		val server = ServerLifecycleHooks.getCurrentServer() ?: return COAL_TIME
		if (!server.isSameThread) return COAL_TIME
		val level = server.overworld()

		val handler = GridPowerHandler.get(level)
		val power = handler.getGridPower(owner)
		val requirement = ServerConfig.CONFIG.redCoalGpCost.get()
		if (power.capacity - power.usage < requirement) return COAL_TIME

		val boostedTime = Mth.ceil(COAL_TIME * ServerConfig.CONFIG.redCoalBurnTimeMultiplier.get())
		val lastTick = level.gameTime + boostedTime
		val displayStack = stack.copyWithCount(1)
		handler.getPlayerGrid(owner).addConsumer(object : GridPowerContribution {
			override fun getAmount(): Double = requirement
			override fun isStillValid(): Boolean = level.gameTime < lastTick
			override fun getDisplayStack(): ItemStack = displayStack
			override fun getDisplayName(): Component = displayStack.hoverName
			override fun getDisplayText(): Component = displayStack.hoverName
		})
		return boostedTime
	}

	companion object {
		const val COAL_TIME = 1600
		const val OWNER_NBT = "Owner"
	}

}

/** Right-click to take in a soul fragment: more max health. */
class SoulFragmentItem(properties: Item.Properties = Item.Properties()) : Item(properties) {

	override fun use(level: Level, player: Player, usedHand: InteractionHand): InteractionResultHolder<ItemStack> {
		val stack = player.getItemInHand(usedHand)
		if (!level.isClientSide && player !is net.minecraftforge.common.util.FakePlayer) {
			SoulDebt.absorbSoulFragment(player, 1)
			stack.shrink(1)
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide)
	}

	override fun isFoil(stack: ItemStack): Boolean = true

	override fun appendHoverText(stack: ItemStack, level: Level?, tooltip: MutableList<Component>, flag: TooltipFlag) {
		if (!FMLEnvironment.dist.isClient) return
		val player = Minecraft.getInstance().player ?: return
		val modifier = player.getAttribute(Attributes.MAX_HEALTH)?.getModifier(SoulDebt.ATTRIBUTE_MODIFIER_UUID) ?: return
		val amount = modifier.amount
		if (amount == 0.0) return
		val perFragment = runCatching { ServerConfig.CONFIG.healthPerSoulFragment.get() }.getOrDefault(1.0)
		val net = if (perFragment > 0) Math.round(amount / perFragment).toInt() else 0
		tooltip += if (net < 0) {
			Component.translatable(ModMenuLang.SOUL_DEBT, -net).withStyle(ChatFormatting.RED)
		} else {
			Component.translatable(ModMenuLang.SOUL_SURPLUS, net).withStyle(ChatFormatting.LIGHT_PURPLE)
		}
		tooltip += Component.translatable(ModMenuLang.SOUL_HEALTH_MODIFIER, if (amount > 0) "+$amount" else "$amount").withStyle(ChatFormatting.GRAY)
	}

}

/** Turns dirt into Cursed Earth, and a vanilla spawner into a Resturbed Mob Spawner item. */
class DropOfEvilItem(properties: Item.Properties = Item.Properties()) : Item(properties) {

	override fun useOn(context: UseOnContext): InteractionResult {
		val level = context.level as? ServerLevel ?: return InteractionResult.SUCCESS
		val pos = context.clickedPos
		val state = level.getBlockState(pos)

		if (state.`is`(ModBlockTags.CURSED_EARTH_REPLACEABLE) && !state.`is`(ModBlocks.CURSED_EARTH.get())) {
			CursedEarthBlock.placeAndSpread(level, pos)
			return InteractionResult.SUCCESS
		}

		if (state.`is`(Blocks.SPAWNER)) {
			val spawner = level.getBlockEntity(pos) as? SpawnerBlockEntity ?: return InteractionResult.PASS
			val stack = ItemStack(ModBlocks.RESTURBED_MOB_SPAWNER.get())
			val data = spawner.saveWithoutMetadata()
			stack.orCreateTag.put("BlockEntityTag", data)
			level.removeBlock(pos, false)
			level.addFreshEntity(ItemEntity(level, pos.x + 0.5, pos.y + 0.5, pos.z + 0.5, stack))
			return InteractionResult.SUCCESS
		}

		return InteractionResult.PASS
	}

}

/** Each Opinium Core tier is crafted from the one before; the Kikoku needs the last. NBT: OpiniumTier. */
class OpiniumCoreItem(properties: Item.Properties = Item.Properties()) : Item(properties) {

	enum class Tier(val id: String, val center: () -> ItemStack, val outer: () -> ItemStack) {
		PATHETIC("pathetic", { ItemStack(Items.IRON_BLOCK) }, { ItemStack(ModItems.RED_COAL.get()) }),
		MEDIOCRE("mediocre", { ItemStack(Items.GOLD_BLOCK) }, { ItemStack(Items.IRON_BLOCK) }),
		PASSABLE("passable", { ItemStack(Items.DIAMOND_BLOCK) }, { ItemStack(Items.GOLD_BLOCK) }),
		DECENT("decent", { ItemStack(Items.EMERALD_BLOCK) }, { ItemStack(Items.DIAMOND_BLOCK) }),
		GOOD("good", { ItemStack(Items.CHORUS_FLOWER) }, { ItemStack(Items.EMERALD_BLOCK) }),
		DAMN_GOOD("damn_good", { ItemStack(Items.EXPERIENCE_BOTTLE) }, { ItemStack(Items.CHORUS_FLOWER) }),
		AMAZING("amazing", { ItemStack(Items.ELYTRA) }, { ItemStack(Items.EXPERIENCE_BOTTLE) }),
		INSPIRING("inspiring", { ItemStack(Items.NETHER_STAR) }, { ItemStack(Items.ELYTRA) }),
		PERFECTED("perfected", { ItemStack(Items.IRON_INGOT) }, { ItemStack(Items.NETHER_STAR) });

		fun stack(): ItemStack {
			val stack = ItemStack(ModItems.OPINIUM_CORE.get())
			stack.orCreateTag.putString(NBT_KEY, id)
			return stack
		}
	}

	override fun getName(stack: ItemStack): Component =
		Component.translatable("item.excessive_utilities.opinium_core.${getTier(stack).id}")

	override fun getDefaultInstance(): ItemStack = Tier.PATHETIC.stack()

	override fun initializeClient(consumer: java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions>) {
		consumer.accept(dev.aaronhowser.mods.excessive_utilities.client.render.bewlr.OpiniumCoreBEWLR.ClientItemExtensions)
	}

	companion object {
		const val NBT_KEY = "OpiniumTier"

		fun getTier(stack: ItemStack): Tier {
			val id = stack.tag?.getString(NBT_KEY) ?: return Tier.PATHETIC
			return Tier.entries.firstOrNull { it.id == id } ?: Tier.PATHETIC
		}
	}

}

/** Right-click to tear a soul fragment out of yourself (lowers your max health). */
class EthericSwordItem(properties: Item.Properties = Item.Properties().stacksTo(1).setNoRepair()) :
	SwordItem(UnstableTier, 3, -2.4f, properties) {

	override fun use(level: Level, player: Player, usedHand: InteractionHand): InteractionResultHolder<ItemStack> {
		val stack = player.getItemInHand(usedHand)
		if (level.isClientSide || player is net.minecraftforge.common.util.FakePlayer) return InteractionResultHolder.pass(stack)

		return if (SoulDebt.removeSoulFragment(player, 1)) {
			val fragment = ItemStack(ModItems.SOUL_FRAGMENT.get())
			if (!player.inventory.add(fragment)) player.drop(fragment, false)
			InteractionResultHolder.success(stack)
		} else {
			player.displayClientMessage(Component.translatable(ModMessageLang.NO_REMOVE_SOUL_FRAGMENT), false)
			InteractionResultHolder.fail(stack)
		}
	}

}

/** Rends the souls of what it hits (see SoulRendHandler). */
class KikokuItem(properties: Item.Properties = Item.Properties().stacksTo(1).setNoRepair()) :
	SwordItem(OpiniumTier, -1, -2.4f, properties)

/** Dropped by a Warden when it digs back down. */
class WardensWakeItem(properties: Item.Properties = Item.Properties()) : Item(properties) {
	override fun appendHoverText(stack: ItemStack, level: Level?, tooltip: MutableList<Component>, flag: TooltipFlag) {
		tooltip += Component.translatable("tooltip.excessive_utilities.wardens_wake").withStyle { it.withColor(0x00D7D8) }
	}

	companion object {
		/** A Warden that leaves while digging drops one (1.21: a mixin on the dig behaviour). */
		fun onEntityLeave(event: net.minecraftforge.event.entity.EntityLeaveLevelEvent) {
			val warden = event.entity as? net.minecraft.world.entity.monster.warden.Warden ?: return
			val level = event.level as? ServerLevel ?: return
			if (!warden.hasPose(net.minecraft.world.entity.Pose.DIGGING)) return
			if (warden.removalReason != Entity.RemovalReason.DISCARDED) return
			val eye = warden.eyePosition
			level.addFreshEntity(ItemEntity(level, eye.x, eye.y, eye.z, ItemStack(ModItems.WARDENS_WAKE.get())))
		}
	}
}

/**
 * Furnace fuel powered by FE: each burn costs heatingCoilBurnCost FE instead of the item. The furnace keeps the coil as
 * its "remaining item" (1.21 uses a mixin on the furnace).
 */
class HeatingCoilItem(properties: Item.Properties = Item.Properties().stacksTo(1)) : Item(properties) {

	override fun getBurnTime(stack: ItemStack, recipeType: RecipeType<*>?): Int {
		if (recipeType != null && recipeType != RecipeType.SMELTING) return 0
		return if (getEnergy(stack) >= ServerConfig.CONFIG.heatingCoilBurnCost.get()) ServerConfig.CONFIG.heatingCoilBurnTime.get() else 0
	}

	override fun hasCraftingRemainingItem(stack: ItemStack): Boolean = true

	override fun getCraftingRemainingItem(stack: ItemStack): ItemStack {
		val copy = stack.copyWithCount(1)
		setEnergy(copy, (getEnergy(copy) - ServerConfig.CONFIG.heatingCoilBurnCost.get()).coerceAtLeast(0))
		return copy
	}

	override fun isBarVisible(stack: ItemStack): Boolean = true
	override fun getBarWidth(stack: ItemStack): Int = Math.round(13f * getEnergy(stack) / maxEnergy().coerceAtLeast(1))
	override fun getBarColor(stack: ItemStack): Int = 0xD51E1E

	override fun appendHoverText(stack: ItemStack, level: Level?, tooltip: MutableList<Component>, flag: TooltipFlag) {
		tooltip += Component.translatable(ModMenuLang.FE_WITH_CAPACITY, "%,d".format(getEnergy(stack)), "%,d".format(maxEnergy()))
	}

	override fun initCapabilities(stack: ItemStack, nbt: CompoundTag?): ICapabilityProvider = EnergyProvider(stack)

	private class EnergyProvider(val stack: ItemStack) : ICapabilityProvider {
		private val storage = LazyOptional.of<IEnergyStorage> {
			object : IEnergyStorage {
				override fun receiveEnergy(maxReceive: Int, simulate: Boolean): Int {
					val energy = getEnergy(stack)
					val received = minOf(maxReceive, MAX_RECEIVE, maxEnergy() - energy).coerceAtLeast(0)
					if (!simulate && received > 0) setEnergy(stack, energy + received)
					return received
				}

				override fun extractEnergy(maxExtract: Int, simulate: Boolean): Int = 0
				override fun getEnergyStored(): Int = getEnergy(stack)
				override fun getMaxEnergyStored(): Int = maxEnergy()
				override fun canExtract(): Boolean = false
				override fun canReceive(): Boolean = true
			}
		}

		override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> =
			if (cap == ForgeCapabilities.ENERGY) storage.cast() else LazyOptional.empty()
	}

	companion object {
		const val ENERGY_NBT = "Energy"
		const val MAX_RECEIVE = 100_000

		fun maxEnergy(): Int = runCatching { ServerConfig.CONFIG.heatingCoilMaxEnergy.get() }.getOrDefault(1_500_000)
		fun getEnergy(stack: ItemStack): Int = stack.tag?.getInt(ENERGY_NBT) ?: 0
		fun setEnergy(stack: ItemStack, energy: Int) = stack.orCreateTag.putInt(ENERGY_NBT, energy)

		fun getItemColor(stack: ItemStack, tintIndex: Int): Int {
			if (tintIndex != 1) return -1
			val percent = getEnergy(stack).toFloat() / maxEnergy()
			val r = (0x1E + (0xD5 - 0x1E) * percent).toInt().coerceIn(0, 255)
			return (0xFF shl 24) or (r shl 16) or (0x1E shl 8) or 0x1E
		}
	}

}
