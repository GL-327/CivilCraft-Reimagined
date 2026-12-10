package com.civilcraft.world.tunnel;

import com.mojang.serialization.MapCodec;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;

/**
 * The biomes of the original world, read a little wrong: borders smeared sideways, square patches that came out as some
 * other biome and, deep down, patches where the void it was poured into still shows. More of each with depth.
 */
final class CopyBiomes extends BiomeSource {
	/** A swapped patch is this many quarts (four blocks each) on a side. */
	private static final int PATCH = 16;

	private final BiomeSource original;
	private final List<Holder<Biome>> biomes;
	private final List<Holder<Biome>> voids;
	private final Wear wear;

	CopyBiomes(BiomeSource original, List<Holder<Biome>> voids, Wear wear) {
		this.original = original;
		this.voids = List.copyOf(voids);
		this.wear = wear;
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
		return Stream.concat(original.possibleBiomes().stream(), voids.stream());
	}

	@Override
	public BiomeResolver createResolver(Climate.Sampler sampler) {
		BiomeResolver resolver = original.createResolver(sampler);
		return (x, y, z) -> pick(resolver, x, y, z);
	}

	private Holder<Biome> pick(BiomeResolver resolver, int x, int y, int z) {
		Depth.Faults faults = Depth.Faults.at(wear.at(x << 2, z << 2));
		long patch = Depth.hash(wear.seed(), Math.floorDiv(x, PATCH), Math.floorDiv(z, PATCH), 11);
		if (!voids.isEmpty() && Depth.unit(patch) < faults.voidChance()) {
			return voids.get(Math.min(voids.size() - 1, (int) (wear.copyWear() * voids.size())));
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
