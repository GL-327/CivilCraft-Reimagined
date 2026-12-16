package com.civilcraft.world.copies;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.world.copies.land.Ground;
import com.civilcraft.world.copies.land.Land;
import com.civilcraft.world.copies.land.Noise;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * The part of opening a copy that is a pure function of the world's seed: its land, the search for its tunnel and its boss's
 * place and the generator. Opening the level has to be done on the server thread, and this took seconds of it. So it is done
 * on a thread of its own, a little after the server has started and one copy at a time, and a visit finds it done. A visit
 * that comes sooner than that has it done at once on a second thread, and waits for it without holding anything up.
 */
final class CopyPrep {
	/** Everything {@link CopyWorlds} needs to open a copy. */
	record Prepared(Copy copy, long seed, long worldSeed, Holder<DimensionType> type, CopyGen generator, CopySites sites, long millis) {
	}

	/** What every copy shares: the server world's own noise and what is read from it. */
	private record Shared(RegistryAccess access, long worldSeed, MultiNoiseBiomeSource overworld, Holder<NoiseGeneratorSettings> settings,
		NoiseBasedChunkGenerator plain, RandomState random) {
	}

	private static final class Slot {
		final CompletableFuture<Prepared> future = new CompletableFuture<>();
		final AtomicBoolean started = new AtomicBoolean();
	}

	/** How long after the server has started the background work begins. */
	private static final int START_TICKS = 20 * 5;

	private static final Map<Copy, Slot> SLOTS = new ConcurrentHashMap<>();
	private static Shared shared;
	private static volatile ExecutorService quiet;
	private static volatile ExecutorService urgent;

	private CopyPrep() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			reset();
			RegistryAccess access = server.registryAccess();
			long worldSeed = server.overworld().getSeed();
			quiet = Executors.newSingleThreadExecutor(runnable -> thread(runnable, "copy-prep", Thread.MIN_PRIORITY));
			urgent = Executors.newCachedThreadPool(runnable -> thread(runnable, "copy-prep-now", Thread.NORM_PRIORITY));
			ExecutorService background = quiet;
			Tasks.later(START_TICKS, () -> background.execute(() -> {
				for (Copy copy : Copies.all()) {
					if (background.isShutdown()) {
						return;
					}
					run(copy, access, worldSeed);
				}
				CivilCraft.LOGGER.info("All {} copies are prepared", Copies.ALL.size());
			}));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> reset());
	}

	private static Thread thread(Runnable runnable, String name, int priority) {
		Thread thread = new Thread(runnable, name);
		thread.setDaemon(true);
		thread.setPriority(priority);
		return thread;
	}

	private static void reset() {
		for (ExecutorService pool : new ExecutorService[] {quiet, urgent}) {
			if (pool != null) {
				pool.shutdownNow();
			}
		}
		quiet = null;
		urgent = null;
		clearShared();
		SLOTS.clear();
	}

	private static synchronized void clearShared() {
		shared = null;
	}

	static boolean isReady(Copy copy) {
		Slot slot = SLOTS.get(copy);
		return slot != null && slot.future.isDone() && !slot.future.isCompletedExceptionally();
	}

	/** The copy's work, started now on a thread of its own if it is not done or under way. Completes on that thread. */
	static CompletableFuture<Prepared> future(Copy copy) {
		MinecraftServer server = Tasks.server();
		Slot slot = SLOTS.computeIfAbsent(copy, key -> new Slot());
		if (!slot.future.isDone() && !slot.started.get()) {
			RegistryAccess access = server.registryAccess();
			long worldSeed = server.overworld().getSeed();
			ExecutorService pool = urgent;
			if (pool == null) {
				pool = urgent = Executors.newCachedThreadPool(runnable -> thread(runnable, "copy-prep-now", Thread.NORM_PRIORITY));
			}
			pool.execute(() -> run(copy, access, worldSeed));
		}
		return slot.future;
	}

	/** The copy's work, done on the calling thread if nobody has started it. Only for the callers that cannot wait. */
	static Prepared now(Copy copy) {
		MinecraftServer server = Tasks.server();
		Slot slot = SLOTS.computeIfAbsent(copy, key -> new Slot());
		if (slot.future.isDone() && !slot.future.isCompletedExceptionally()) {
			return slot.future.join();
		}
		CivilCraft.LOGGER.warn("Copy {} was asked for before it was prepared, so the server thread prepares it", copy.number);
		Prepared made = prepare(copy, server.registryAccess(), server.overworld().getSeed());
		slot.future.complete(made);
		return slot.future.join();
	}

	private static void run(Copy copy, RegistryAccess access, long worldSeed) {
		Slot slot = SLOTS.computeIfAbsent(copy, key -> new Slot());
		if (slot.future.isDone() || !slot.started.compareAndSet(false, true)) {
			return;
		}
		try {
			slot.future.complete(prepare(copy, access, worldSeed));
		} catch (RuntimeException | Error error) {
			CivilCraft.LOGGER.error("Could not prepare copy {}", copy.number, error);
			slot.future.completeExceptionally(error);
			// The next visit tries again.
			SLOTS.remove(copy, slot);
		}
	}

	private static synchronized Shared shared(RegistryAccess access, long worldSeed) {
		if (shared == null || shared.access() != access || shared.worldSeed() != worldSeed) {
			shared = share(access, worldSeed);
		}
		return shared;
	}

	private static Shared share(RegistryAccess access, long worldSeed) {
		MultiNoiseBiomeSource overworld = MultiNoiseBiomeSource.createFromPreset(
			access.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
		Holder<NoiseGeneratorSettings> settings = access.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
		NoiseBasedChunkGenerator plain = new NoiseBasedChunkGenerator(overworld, settings);
		RandomState random = RandomState.createForGenerator(access.lookupOrThrow(Registries.NOISE), worldSeed, plain,
			LevelHeightAccessor.create(plain.getMinY(), plain.getGenDepth()));
		return new Shared(access, worldSeed, overworld, settings, plain, random);
	}

	static Prepared prepare(Copy copy, RegistryAccess access, long worldSeed) {
		long began = System.nanoTime();
		Shared base = shared(access, worldSeed);
		// Copy 2 has to be the server world's own ground, so every copy starts from its seed.
		long seed = worldSeed ^ Noise.mix(copy.number.hashCode() * 7919L);
		Holder<DimensionType> type = access.lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(ResourceKey.create(Registries.DIMENSION_TYPE, Ids.of("copies/" + copy.number)));
		var biomes = access.lookupOrThrow(Registries.BIOME);
		List<Holder<Biome>> own = new ArrayList<>();
		for (String name : copy.biomes()) {
			own.add(biomes.getOrThrow(ResourceKey.create(Registries.BIOME, Ids.of("copies/" + copy.number + "/" + name))));
		}
		Ground ground = CopyGen.ground(base.plain(), base.random(), copy.mirrored());
		Land land = copy.land(seed, ground);
		Map<Holder<Biome>, Holder<Biome>> twins = new HashMap<>();
		if (!copy.twins().isEmpty()) {
			for (Holder<Biome> biome : base.overworld().possibleBiomes()) {
				biome.unwrapKey().flatMap(key -> biomes.get(ResourceKey.create(Registries.BIOME, Ids.of(copy.twins() + "/" + key.identifier().getPath())))).ifPresent(twin -> twins.put(biome, twin));
			}
		}
		CopyBiomes source = new CopyBiomes(base.overworld(), base.random(), own, twins, land, copy.mirrored(), copy.biomePace());
		NoiseBiomeResolver resolver = source.createCachingResolver(base.random());
		CopySites sites = new CopySites(copy, land, seed, (x, z) -> {
			int biome = land.biome(x, z);
			return biome >= 0 ? biome : resolver.getNoiseBiome(x >> 2, land.surface(x, z) >> 2, z >> 2);
		});
		int minY = type.value().minY(), height = type.value().height();
		CopyGen generator = new CopyGen(copy, land, source, new NoiseBasedChunkGenerator(source, base.settings()), base.random(), minY, height, seed, sites);
		long millis = (System.nanoTime() - began) / 1_000_000;
		CivilCraft.LOGGER.info("Prepared copy {} in {} ms off the server thread", copy.number, millis);
		return new Prepared(copy, seed, worldSeed, type, generator, sites, millis);
	}
}
