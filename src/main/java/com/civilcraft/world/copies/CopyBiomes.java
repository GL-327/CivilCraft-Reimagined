package com.civilcraft.world.copies;

import com.civilcraft.world.copies.land.Land;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * The biomes of a copy: its land says which of its own a spot is in, or that the original world's biome there came through.
 *
 * <p>The game gives a world whose generator is not its own a climate that is the same everywhere, so asking the original for a
 * biome with that climate gives one biome for the whole world. The climate handed to {@link #createResolver} is for that reason
 * never used: the server world's is carried along instead.
 */
final class CopyBiomes extends BiomeSource {
	private final BiomeSource original;
	private final List<Holder<Biome>> own;
	private final Land land;
	/** -1 in a mirrored copy, so the original is read the wrong way round. */
	private final int flip;
	/** How much faster than the original the copy runs through its biomes. */
	private final int pace;
	private final RandomState climate;

	private final Map<Holder<Biome>, Holder<Biome>> twins;

	/** {@code twins} gives what stands in for a biome of the original. One it does not name is kept. */
	CopyBiomes(BiomeSource original, RandomState climate, List<Holder<Biome>> own, Map<Holder<Biome>, Holder<Biome>> twins, Land land, boolean mirrored, int pace) {
		this.twins = twins;
		this.climate = climate;
		this.original = original;
		this.own = own;
		this.land = land;
		this.flip = mirrored ? -1 : 1;
		this.pace = pace;
	}

	@Override
	protected MapCodec<? extends BiomeSource> codec() {
		// The generator that holds this is never saved, so neither is this.
		return MultiNoiseBiomeSource.CODEC;
	}

	@Override
	protected Stream<Holder<Biome>> collectPossibleBiomes() {
		return land.original() ? Stream.concat(own.stream(), original.possibleBiomes().stream().map(biome -> twins.getOrDefault(biome, biome))) : own.stream();
	}

	@Override
	public NoiseBiomeResolver createResolver(Climate.Sampler sampler) {
		NoiseBiomeResolver resolver = original.createUncachedResolver(climate);
		return (x, y, z) -> {
			int biome = land.biome(x << 2, z << 2);
			if (biome >= 0) {
				return own.get(biome);
			}
			Holder<Biome> there = resolver.getNoiseBiome(x * flip * pace, y, z * pace);
			return twins.getOrDefault(there, there);
		};
	}
}
