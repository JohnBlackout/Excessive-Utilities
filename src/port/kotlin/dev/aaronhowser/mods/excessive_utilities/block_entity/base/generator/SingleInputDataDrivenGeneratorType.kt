package dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator

import dev.aaronhowser.mods.excessive_utilities.recipe.machine.generator_fuel.SingleItemFuelRecipe

enum class SingleInputDataDrivenGeneratorType(
	val baseGeneratorType: GeneratorType,
	val fuelRecipeType: SingleItemFuelRecipe.GeneratorType
) {
	ENDER(GeneratorType.ENDER, SingleItemFuelRecipe.GeneratorType.ENDER),
	EXPLOSIVE(GeneratorType.EXPLOSIVE, SingleItemFuelRecipe.GeneratorType.EXPLOSIVE),
	PINK(GeneratorType.PINK, SingleItemFuelRecipe.GeneratorType.PINK),
	NETHER_STAR(GeneratorType.NETHER_STAR, SingleItemFuelRecipe.GeneratorType.NETHER_STAR),
	FROSTY(GeneratorType.FROSTY, SingleItemFuelRecipe.GeneratorType.FROSTY),
	HALITOSIS(GeneratorType.HALITOSIS, SingleItemFuelRecipe.GeneratorType.HALITOSIS),
	DEATH(GeneratorType.DEATH, SingleItemFuelRecipe.GeneratorType.DEATH)
}
