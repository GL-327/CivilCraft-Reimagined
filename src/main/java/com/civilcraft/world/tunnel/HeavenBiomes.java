package com.civilcraft.world.tunnel;

import com.civilcraft.core.Ids;
import com.mojang.serialization.MapCodec;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.NoiseBiomeResolver;

/**
 * Copy 101's biomes: the original world's layout, each biome swapped for its twin under {@code civilcraft:heaven/} (written by
 * {@code tools/heaven.py}). Same places, its own colours, richer ground and nothing hostile.
 */
final class HeavenBiomes extends BiomeSource {
	private final BiomeSource original;
	private final Map<ResourceKey<Biome>, Holder<Biome>> twins = new HashMap<>();

	HeavenBiomes(BiomeSource original, HolderGetter<Biome> biomes) {
		this.original = original;
		for (Holder<Biome> holder : original.possibleBiomes()) {
			holder.unwrapKey().ifPresent(key -> biomes.get(ResourceKey.create(Registries.BIOME, Ids.of("heaven/" + key.identifier().getPath())))
				.ifPresent(twin -> twins.put(key, twin)));
		}
	}

	@Override
	protected MapCodec<? extends BiomeSource> codec() {
		// The generator that holds this is never saved, so neither is this.
		return MultiNoiseBiomeSource.CODEC;
	}

	@Override
	protected Stream<Holder<Biome>> collectPossibleBiomes() {
		return original.possibleBiomes().stream().map(this::twin);
	}

	@Override
	public NoiseBiomeResolver createResolver(Climate.Sampler sampler) {
		NoiseBiomeResolver resolver = original.createResolver(sampler);
		return (x, y, z) -> twin(resolver.getNoiseBiome(x, y, z));
	}

	private Holder<Biome> twin(Holder<Biome> biome) {
		Holder<Biome> twin = biome.unwrapKey().map(twins::get).orElse(null);
		return twin != null ? twin : biome;
	}

	int twinCount() {
		return twins.size();
	}
}
