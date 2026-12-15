package com.civilcraft.world.copies;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.world.copies.land.Ground;
import com.civilcraft.world.copies.land.Land;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.storage.LevelResource;
import xyz.nucleoid.fantasy.Fantasy;
import xyz.nucleoid.fantasy.RuntimeLevelConfig;
import xyz.nucleoid.fantasy.RuntimeLevelHandle;

/**
 * The copies as worlds people walk into. One is opened when somebody goes there and closed a couple of minutes after the last
 * person leaves, so only those in use are loaded. What people do in them is kept; see {@link Healing} for what is not.
 */
public final class CopyWorlds {
	private static final int SWEEP_TICKS = 100;
	private static final int IDLE_TICKS = 20 * 120;
	/** Chunks this near a player are stamped as visited now and then, which is what healing goes by. */
	private static final int STAMP_RADIUS = 4;
	private static final int STAMP_TICKS = 20 * 60;

	static final class Open {
		final RuntimeLevelHandle handle;
		final CopyGen generator;
		int idle;

		Open(RuntimeLevelHandle handle, CopyGen generator) {
			this.handle = handle;
			this.generator = generator;
		}
	}

	private static final Map<Copy, Open> OPEN = new HashMap<>();

	private CopyWorlds() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTING.register(CopyWorlds::clearOld);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Tasks.every(SWEEP_TICKS, CopyWorlds::sweep);
			Tasks.every(STAMP_TICKS, CopyWorlds::stamp);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> OPEN.clear());
	}

	/** The copies used to be made anew at every start. Their files mean nothing to the ones that took their place. */
	private static void clearOld(MinecraftServer server) {
		Path root = server.getWorldPath(LevelResource.ROOT).resolve("dimensions").resolve(CivilCraft.MOD_ID);
		Path marker = root.resolve("copies_rebuilt");
		if (Files.exists(marker)) {
			return;
		}
		try {
			if (Files.exists(root)) {
				try (Stream<Path> folders = Files.list(root)) {
					for (Path folder : folders.filter(path -> path.getFileName().toString().startsWith("copy_")).toList()) {
						try (Stream<Path> files = Files.walk(folder)) {
							for (Path path : files.sorted(Comparator.reverseOrder()).toList()) {
								Files.delete(path);
							}
						}
					}
				}
			}
			Files.createDirectories(root);
			Files.writeString(marker, "The copies of before this were cleared once.");
		} catch (IOException error) {
			CivilCraft.LOGGER.warn("Could not clear the old copies", error);
		}
	}

	public static boolean isOpen(Copy copy) {
		return OPEN.containsKey(copy);
	}

	/** The copies loaded right now, shallowest first. */
	public static List<Copy> loaded() {
		return OPEN.keySet().stream().sorted(Comparator.comparingInt(Copy::index)).toList();
	}

	/** The world of a copy, opened now if nobody is in it. */
	public static ServerLevel level(Copy copy) {
		return opened(copy).handle.asLevel();
	}

	/** Where its structures, its way in and its way down are. */
	public static CopySites sites(Copy copy) {
		return opened(copy).generator.sites();
	}

	private static Open opened(Copy copy) {
		Open open = OPEN.get(copy);
		if (open != null) {
			return open;
		}
		MinecraftServer server = Tasks.server();
		RegistryAccess access = server.registryAccess();
		// Copy 2 has to be the server world's own ground, so every copy starts from its seed.
		long worldSeed = server.overworld().getSeed();
		long seed = worldSeed ^ com.civilcraft.world.copies.land.Noise.mix(copy.number.hashCode() * 7919L);
		Holder<DimensionType> type = access.lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(ResourceKey.create(Registries.DIMENSION_TYPE, Ids.of("copies/" + copy.number)));
		var biomes = access.lookupOrThrow(Registries.BIOME);
		List<Holder<Biome>> own = new ArrayList<>();
		for (String name : copy.biomes()) {
			own.add(biomes.getOrThrow(ResourceKey.create(Registries.BIOME, Ids.of("copies/" + copy.number + "/" + name))));
		}
		MultiNoiseBiomeSource overworld = MultiNoiseBiomeSource.createFromPreset(
			access.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
		Holder<NoiseGeneratorSettings> settings = access.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
		NoiseBasedChunkGenerator plain = new NoiseBasedChunkGenerator(overworld, settings);
		RandomState random = RandomState.createForGenerator(access.lookupOrThrow(Registries.NOISE), worldSeed, plain,
			LevelHeightAccessor.create(plain.getMinY(), plain.getGenDepth()));
		Ground ground = CopyGen.ground(plain, random, copy.mirrored());
		Land land = copy.land(seed, ground);
		Map<Holder<Biome>, Holder<Biome>> twins = new HashMap<>();
		if (!copy.twins().isEmpty()) {
			for (Holder<Biome> biome : overworld.possibleBiomes()) {
				biome.unwrapKey().flatMap(key -> biomes.get(ResourceKey.create(Registries.BIOME, Ids.of(copy.twins() + "/" + key.identifier().getPath())))).ifPresent(twin -> twins.put(biome, twin));
			}
		}
		CopyBiomes source = new CopyBiomes(overworld, random, own, twins, land, copy.mirrored(), copy.biomePace());
		NoiseBiomeResolver resolver = source.createCachingResolver(random);
		CopySites sites = new CopySites(copy, land, seed, (x, z) -> {
			int biome = land.biome(x, z);
			return biome >= 0 ? biome : resolver.getNoiseBiome(x >> 2, land.surface(x, z) >> 2, z >> 2);
		});
		int minY = type.value().minY(), height = type.value().height();
		CopyGen generator = new CopyGen(copy, land, source, new NoiseBasedChunkGenerator(source, settings), random, minY, height, seed, sites);
		Healing.heal(server, copy, sites);
		RuntimeLevelConfig config = new RuntimeLevelConfig().setDimensionType(type).setGenerator(generator).setSeed(land.echo() ? worldSeed : seed).mirrorOverworldGameState();
		RuntimeLevelHandle handle = Fantasy.get(server).getOrOpenPersistentLevel(Ids.of(copy.path()), config);
		open = new Open(handle, generator);
		OPEN.put(copy, open);
		CivilCraft.LOGGER.info("Opened copy {} with its tunnel at {}", copy.number, sites.arrival().toShortString());
		Gates.opened(copy, handle.asLevel(), sites);
		return open;
	}

	private static void sweep() {
		for (Iterator<Map.Entry<Copy, Open>> it = OPEN.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<Copy, Open> entry = it.next();
			Open open = entry.getValue();
			if (!open.handle.asLevel().players().isEmpty()) {
				open.idle = 0;
				continue;
			}
			open.idle += SWEEP_TICKS;
			if (open.idle >= IDLE_TICKS) {
				Gates.closed(entry.getKey());
				open.handle.unload();
				it.remove();
				CivilCraft.LOGGER.info("Closed copy {}", entry.getKey().number);
			}
		}
	}

	/** Has the ground round each person saved again, so its file says somebody was there. */
	private static void stamp() {
		for (Open open : OPEN.values()) {
			ServerLevel level = open.handle.asLevel();
			for (ServerPlayer player : level.players()) {
				ChunkPos at = player.chunkPosition();
				for (int dx = -STAMP_RADIUS; dx <= STAMP_RADIUS; dx++) {
					for (int dz = -STAMP_RADIUS; dz <= STAMP_RADIUS; dz++) {
						var chunk = level.getChunkSource().getChunkNow(at.x() + dx, at.z() + dz);
						if (chunk != null) {
							chunk.markUnsaved();
						}
					}
				}
			}
		}
	}

	/** The ground a person would stand on at a spot of an open copy, or null when there is none. */
	static BlockPos stand(ServerLevel level, BlockPos near) {
		BlockPos found = Landing.around(level, near, 16, pos -> true);
		if (found != null) {
			return found;
		}
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				level.setBlock(near.offset(dx, -1, dz), Blk.of("stone"), 2);
				level.setBlock(near.offset(dx, 0, dz), Blk.of("air"), 2);
				level.setBlock(near.offset(dx, 1, dz), Blk.of("air"), 2);
			}
		}
		return near;
	}
}
