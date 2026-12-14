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
 * poured into still shows. More of each with depth.
 */
final class CopyBiomes extends BiomeSource {
	/** A swapped patch is this many quarts (four blocks each) on a side. */
	private static final int PATCH = 16;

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
		return resolver.getNoiseBiome(x + dx, y, z + dz);
	}
}
