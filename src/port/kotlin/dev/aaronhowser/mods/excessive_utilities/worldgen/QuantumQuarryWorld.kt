package dev.aaronhowser.mods.excessive_utilities.worldgen

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import net.minecraft.core.Holder
import net.minecraft.core.HolderSet
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.tags.BiomeTags
import net.minecraft.tags.TagKey
import net.minecraft.util.StringRepresentable
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.Level
import net.minecraft.world.level.biome.Biome
import net.minecraft.world.level.biome.BiomeSource
import net.minecraft.world.level.biome.Climate
import java.util.EnumMap
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.stream.Stream

/** The three hidden dimensions the Quantum Quarry mines in (data/excessive_utilities/dimension/quantum_quarry*.json). */
enum class QuantumQuarryDimension(
	private val id: String,
	levelName: String,
	val biomeTag: TagKey<Biome>
) : StringRepresentable {
	OVERWORLD("overworld", "quantum_quarry", BiomeTags.IS_OVERWORLD),
	NETHER("nether", "quantum_quarry_nether", BiomeTags.IS_NETHER),
	END("end", "quantum_quarry_end", BiomeTags.IS_END);

	val levelKey: ResourceKey<Level> = ResourceKey.create(Registries.DIMENSION, ExcessiveUtilities.modResource(levelName))

	override fun getSerializedName(): String = id

	companion object {
		val CODEC: Codec<QuantumQuarryDimension> = StringRepresentable.fromEnum { values() }
		fun fromSerializedName(name: String): QuantumQuarryDimension? = values().firstOrNull { it.id == name }
	}
}

/**
 * Each chunk a Quantum Quarry claims generates as the biome it asked for; every other chunk is the fallback biome.
 * The claims live in memory: a quarry claims its chunk again when it starts after a restart.
 */
class QuantumQuarryBiomeSource(
	val dimension: QuantumQuarryDimension,
	private val allowedBiomes: HolderSet<Biome>,
	private val fallbackBiome: Holder<Biome>
) : BiomeSource() {

	override fun codec(): Codec<out BiomeSource> = CODEC

	override fun collectPossibleBiomes(): Stream<Holder<Biome>> = Stream.concat(allowedBiomes.stream(), Stream.of(fallbackBiome))

	override fun getNoiseBiome(x: Int, y: Int, z: Int, sampler: Climate.Sampler): Holder<Biome> {
		// Noise coordinates are quarter blocks: >> 2 gives the chunk
		val assignment = assignments.getValue(dimension)[ChunkPos.asLong(x shr 2, z shr 2)]
		return assignment?.biome ?: fallbackBiome
	}

	private data class Assignment(val owner: UUID, val biome: Holder<Biome>)

	companion object {
		val CODEC: Codec<QuantumQuarryBiomeSource> =
			RecordCodecBuilder.create { instance ->
				instance.group(
					QuantumQuarryDimension.CODEC.fieldOf("dimension").forGetter(QuantumQuarryBiomeSource::dimension),
					Biome.LIST_CODEC.fieldOf("biomes").forGetter(QuantumQuarryBiomeSource::allowedBiomes),
					Biome.CODEC.fieldOf("fallback_biome").forGetter(QuantumQuarryBiomeSource::fallbackBiome)
				).apply(instance) { dimension, biomes, fallback -> QuantumQuarryBiomeSource(dimension, biomes, fallback) }
			}

		private val assignments: EnumMap<QuantumQuarryDimension, ConcurrentHashMap<Long, Assignment>> =
			EnumMap<QuantumQuarryDimension, ConcurrentHashMap<Long, Assignment>>(QuantumQuarryDimension::class.java).also {
				for (dimension in QuantumQuarryDimension.values()) it[dimension] = ConcurrentHashMap()
			}

		fun claim(dimension: QuantumQuarryDimension, chunkPos: ChunkPos, owner: UUID, biome: Holder<Biome>): Boolean {
			val map = assignments.getValue(dimension)
			val assignment = Assignment(owner, biome)
			val existing = map.putIfAbsent(chunkPos.toLong(), assignment) ?: return true
			if (existing.owner != owner) return false
			map[chunkPos.toLong()] = assignment
			return true
		}

		fun release(dimension: QuantumQuarryDimension, chunkPos: ChunkPos, owner: UUID) {
			val map = assignments.getValue(dimension)
			val existing = map[chunkPos.toLong()] ?: return
			if (existing.owner == owner) map.remove(chunkPos.toLong(), existing)
		}
	}

}
