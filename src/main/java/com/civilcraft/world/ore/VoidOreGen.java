package com.civilcraft.world.ore;

import com.civilcraft.core.Ids;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * Puts the ore feature into the biomes of the overworld and into the drift biomes, so it runs wherever the vanilla ores do: in the
 * server world and in every copy, which use the overworld's own biomes. The feature and its placement are data
 * ({@code data/civilcraft/worldgen}); only the Java feature type and the biome hook are code.
 */
final class VoidOreGen {
	static final ResourceKey<PlacedFeature> PLACED = ResourceKey.create(Registries.PLACED_FEATURE, Ids.of("void_ores"));

	private VoidOreGen() {
	}

	static void init() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, Ids.of("void_ores"), VoidOreFeature.CODEC);
		BiomeModifications.addFeature(
			BiomeSelectors.foundInOverworld().or(context -> context.getBiomeKey().identifier().getPath().startsWith("drift/")),
			GenerationStep.Decoration.UNDERGROUND_ORES, PLACED);
	}
}
