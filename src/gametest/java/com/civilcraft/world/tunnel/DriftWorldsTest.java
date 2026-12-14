package com.civilcraft.world.tunnel;

import com.civilcraft.core.Ids;
import com.civilcraft.world.drift.DriftBiomes;
import com.civilcraft.world.drift.DriftChunk;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import xyz.nucleoid.fantasy.Fantasy;
import xyz.nucleoid.fantasy.RuntimeLevelConfig;
import xyz.nucleoid.fantasy.RuntimeLevelHandle;

/** The fault model on real ground: full fidelity is the original world block for block in height, low fidelity is not. */
public class DriftWorldsTest {
	private static final ResourceKey<DimensionType> TYPE = ResourceKey.create(Registries.DIMENSION_TYPE, Ids.of("copy"));
	/** Chunks checked, well away from the origin, three by three. */
	private static final int FROM_X = 40, FROM_Z = -25, SIZE = 3;

	@GameTest(maxTicks = 2400)
	public void fullFidelityMatchesTheOriginalAndLowFidelityDoesNot(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		long seed = server.overworld().getSeed();
		MultiNoiseBiomeSource biomes = overworld(server.registryAccess());
		Holder<NoiseGeneratorSettings> settings = server.registryAccess().lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
		Wear wear = new Wear(1, seed, 0, 0);
		RuntimeLevelHandle original = open(server, new NoiseBasedChunkGenerator(biomes, settings), seed);
		RuntimeLevelHandle full = open(server, new CopyGenerator(biomes, settings, wear, true, (x, z) -> 100), seed);
		RuntimeLevelHandle low = open(server, new CopyGenerator(biomes, settings, wear, true, (x, z) -> 20), seed);
		try {
			int columns = 0, sameAtFull = 0, sameAtLow = 0;
			for (int cx = FROM_X; cx < FROM_X + SIZE; cx++) {
				for (int cz = FROM_Z; cz < FROM_Z + SIZE; cz++) {
					int[] a = surfaces(original.asLevel(), cx, cz), b = surfaces(full.asLevel(), cx, cz), c = surfaces(low.asLevel(), cx, cz);
					for (int i = 0; i < 256; i++) {
						columns++;
						sameAtFull += a[i] == b[i] ? 1 : 0;
						sameAtLow += a[i] == c[i] ? 1 : 0;
					}
				}
			}
			helper.assertTrue(sameAtFull == columns, (columns - sameAtFull) + " of " + columns + " columns moved at fidelity 100");
			helper.assertTrue(sameAtLow < columns / 2, "only " + (columns - sameAtLow) + " of " + columns + " columns moved at fidelity 20");
		} finally {
			original.delete();
			full.delete();
			low.delete();
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 400)
	public void aDeepCopyHasDriftBiomes(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		List<Holder<Biome>> drifts = DriftBiomes.holders();
		helper.assertTrue(drifts.size() == DriftBiomes.NAMES.size(), "only " + drifts.size() + " drift biomes loaded");
		long seed = server.overworld().getSeed();
		MultiNoiseBiomeSource overworld = overworld(server.registryAccess());
		Holder<NoiseGeneratorSettings> settings = server.registryAccess().lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
		Wear wear = new Wear(100, seed, 0, 0);
		CopyGenerator generator = new CopyGenerator(new CopyBiomes(overworld, List.of(), wear), settings, wear, true);
		// Sorting every biome's features into one order throws if the drift biomes' lists disagree with the vanilla ones.
		generator.validate();
		RuntimeLevelHandle handle = open(server, generator, seed);
		try {
			ServerLevel level = handle.asLevel();
			NoiseBiomeResolver resolver = generator.getBiomeSource().createResolver(level.getChunkSource().randomState().createClimateSampler(SamplerContext.EMPTY_UNCACHED));
			Set<Holder<Biome>> found = new HashSet<>();
			for (int qx = -600; qx < 600; qx += 6) {
				for (int qz = -600; qz < 600; qz += 6) {
					Holder<Biome> biome = resolver.getNoiseBiome(qx, 20, qz);
					if (drifts.contains(biome)) {
						found.add(biome);
					}
				}
			}
			helper.assertTrue(!found.isEmpty(), "no drift biome anywhere in copy 100");
			helper.assertTrue(level.findClosestBiome3d(drifts::contains, new net.minecraft.core.BlockPos(0, 100, 0), 3200, 32, 64) != null, "/locate finds no drift biome in copy 100");
			helper.assertTrue(generator.getBiomeSource().possibleBiomes().containsAll(drifts), "copy 100 does not list the drift biomes");
			ChunkGenerator main = server.overworld().getChunkSource().getGenerator();
			if (main.getBiomeSource() instanceof MultiNoiseBiomeSource source && source.stable(MultiNoiseBiomeSourceParameterLists.OVERWORLD)) {
				helper.assertTrue(source.possibleBiomes().containsAll(drifts), "the server world does not list the drift biomes");
			}
		} finally {
			handle.delete();
		}
		helper.succeed();
	}

	private static MultiNoiseBiomeSource overworld(RegistryAccess access) {
		return MultiNoiseBiomeSource.createFromPreset(
			access.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
	}

	private static RuntimeLevelHandle open(MinecraftServer server, ChunkGenerator generator, long seed) {
		return Fantasy.get(server).openTemporaryLevel(new RuntimeLevelConfig().setDimensionType(TYPE).setGenerator(generator).setSeed(seed));
	}

	/** The highest solid block of each column once the ground is built, before anything grows on it. */
	private static int[] surfaces(ServerLevel level, int cx, int cz) {
		ChunkAccess chunk = level.getChunk(cx, cz, ChunkStatus.TERRAIN, true);
		int[] tops = new int[256];
		for (int lz = 0; lz < 16; lz++) {
			for (int lx = 0; lx < 16; lx++) {
				int y = chunk.getMaxY();
				while (y > chunk.getMinY() && !DriftChunk.KINDS.solid(chunk.getBlockState(new net.minecraft.core.BlockPos(chunk.getPos().getBlockX(lx), y, chunk.getPos().getBlockZ(lz))))) {
					y--;
				}
				tops[lz * 16 + lx] = y;
			}
		}
		return tops;
	}
}
