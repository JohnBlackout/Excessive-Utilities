package dev.aaronhowser.mods.excessive_utilities.block

import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.block.Block
import java.util.*
import kotlin.math.pow

class CompressedBlock(
	compressionLevel: Int,
	properties: Properties
) : Block(properties) {

	val amount: Long = 9.0.pow(compressionLevel.toDouble()).toLong()
	private val formattedString = "%,d".format(Locale.US, amount)

	// 1.20.1 signature: Block.appendHoverText takes a nullable BlockGetter instead of a TooltipContext.
	override fun appendHoverText(
		stack: ItemStack,
		level: BlockGetter?,
		tooltipComponents: MutableList<Component>,
		tooltipFlag: TooltipFlag
	) {
		tooltipComponents += Component.literal(formattedString).withStyle(ChatFormatting.GRAY)
	}

}
