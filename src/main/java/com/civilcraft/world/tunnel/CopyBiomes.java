package com.civilcraft.world.tunnel;

import com.civilcraft.world.drift.Drift;
import com.civilcraft.world.drift.DriftBiomes;
import com.mojang.serialization.MapCodec;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.NoiseBiomeResolver;

/**
 * The biomes of the original world, read a little wrong: borders smeared sideways, square patches that came out as some
 * other biome, patches of places only a bad copy makes ({@link DriftBiomes}) and, deep down, patches where the void it was
 * poured into still shows. More of each with depth. A deep copy also runs through the original's biomes faster than the
 * original does, so the same walk crosses several of them.
 */
final class CopyBiomes extends BiomeSource {
	/** A swapped patch is this many quarts (four blocks each) on a side. */
	private static final int PATCH = 16;
	/** How much faster than the original the last copy runs through its biomes, on top of once. */
	private static final double MOST_PACE = 3;

	private final BiomeSource original;
	private final List<Holder<Biome>> biomes;
	private final List<Holder<Biome>> voids;
	private final List<Holder<Biome>> drifts;
	private final Wear wear;
	private final Drift.Field field;

	CopyBiomes(BiomeSource original, List<Holder<Biome>> voids, Wear wear) {
		this.original = original;
		this.voids = List.copyOf(voids);
		this.wear = wear;
		this.drifts = DriftBiomes.holders();
		this.field = (x, z) -> 99 - 97 * wear.at(x, z);
		this.biomes = original.possibleBiomes().stream()
			.sorted(Comparator.comparing(holder -> holder.unwrapKey().map(key -> key.identifier().toString()).orElse(""))).toList();
	}

	@Override
	protected MapCodec<? extends BiomeSource> codec() {
		// The generator that holds this is never saved, so neither is this.
		return MultiNoiseBiomeSource.CODEC;
	}

	@Override
	protected Stream<Holder<Biome>> collectPossibleBiomes() {
		return Stream.concat(Stream.concat(original.possibleBiomes().stream(), voids.stream()), drifts.stream());
	}

	@Override
	public NoiseBiomeResolver createResolver(Climate.Sampler sampler) {
		NoiseBiomeResolver resolver = original.createResolver(sampler);
		return (x, y, z) -> pick(resolver, x, y, z);
	}

	private Holder<Biome> pick(NoiseBiomeResolver resolver, int x, int y, int z) {
		Depth.Faults faults = Depth.Faults.at(wear.at(x << 2, z << 2));
		long patch = Depth.hash(wear.seed(), Math.floorDiv(x, PATCH), Math.floorDiv(z, PATCH), 11);
		if (!voids.isEmpty() && Depth.unit(patch) < faults.voidChance()) {
			return voids.get(Math.min(voids.size() - 1, (int) (wear.copyWear() * voids.size())));
		}
		if (!drifts.isEmpty() && y << 2 >= DriftBiomes.LOWEST) {
			int drift = DriftBiomes.pick(wear.seed(), x << 2, z << 2, field);
			if (drift >= 0) {
				return drifts.get(drift);
			}
		}
		if (Depth.unit(Depth.mix(patch)) < faults.biomeSwapChance()) {
			return biomes.get((int) Math.floorMod(patch, (long) biomes.size()));
		}
		double smear = faults.biomeSmear();
		int dx = (int) Math.round((Depth.noise(wear.seed() ^ 12, x, z, 6) - 0.5) * 2 * smear);
		int dz = (int) Math.round((Depth.noise(wear.seed() ^ 13, x, z, 6) - 0.5) * 2 * smear);
		// A worn copy stops agreeing with the original about what grows where. Its map of biomes is the original's read
		// at up to four times the pace, so where the original has one plain a deep copy has a plain, a forest, a desert
		// and a frozen peak. Near the point of entry the wear is low and the map is still the original's.
		double pace = 1 + MOST_PACE * wear.at(x << 2, z << 2);
		return resolver.getNoiseBiome((int) Math.round(x * pace) + dx, y, (int) Math.round(z * pace) + dz);
	}
}
