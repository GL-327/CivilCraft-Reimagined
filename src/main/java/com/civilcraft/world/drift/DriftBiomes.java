package com.civilcraft.world.drift;

import com.civilcraft.core.Ids;
import com.google.common.base.Suppliers;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Places a bad copy would make on its own. They come up as patches where fidelity is low, more often and stranger the lower
 * it is. The list runs mildest first and a patch can only be one of the first few until fidelity falls far enough.
 */
public final class DriftBiomes {
	public static final List<String> NAMES = List.of("off_tone_meadow", "overexposed_taiga", "misfiled_savanna", "repeat_rain_fen",
		"substituted_forest", "placeholder_plain", "underexposed_ground");
	/** Fidelity at and above which no patch appears. */
	static final double FIRST = 85;
	/** Share of patch cells taken at fidelity 0. */
	static final double MOST = 0.5;
	/** A patch is about this many blocks across, with its edges pushed about by noise. */
	static final int PATCH = 96;
	static final double EDGE = 40;
	/** Below this height the original biome stays, so caves keep their own. */
	public static final int LOWEST = 47;
	/** How deep under the surface the one material of the Placeholder Plain goes. */
	static final int PLACEHOLDER_DEPTH = 40;

	private static volatile List<Holder<Biome>> holders = List.of();
	private static final Supplier<BlockState> PLACEHOLDER = Suppliers.memoize(
		() -> BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("light_gray_terracotta")).defaultBlockState());

	private DriftBiomes() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			var registry = server.registryAccess().lookupOrThrow(Registries.BIOME);
			List<Holder<Biome>> found = new ArrayList<>();
			for (String name : NAMES) {
				registry.get(ResourceKey.create(Registries.BIOME, Ids.of("drift/" + name))).ifPresent(found::add);
			}
			holders = found.size() == NAMES.size() ? List.copyOf(found) : List.of();
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> holders = List.of());
	}

	/** The custom biomes in {@link #NAMES} order, or an empty list before the server has started or if any failed to load. */
	public static List<Holder<Biome>> holders() {
		return holders;
	}

	/** The share of patch cells that come out as a custom biome at this fidelity. */
	public static double chance(double fidelity) {
		return fidelity >= FIRST ? 0 : MOST * Math.pow(Math.min(1, (FIRST - fidelity) / FIRST), 1.5);
	}

	/** How many of the list a patch may pick from at this fidelity: the first one at {@link #FIRST}, all of them at 0. */
	public static int reach(double fidelity) {
		double wear = Math.clamp((FIRST - fidelity) / FIRST, 0, 1);
		return Math.min(NAMES.size(), 1 + (int) (wear * NAMES.size()));
	}

	/** Which custom biome a block column belongs to, as an index into {@link #NAMES}, or -1 for none. */
	public static int pick(long seed, int x, int z, Drift.Field field) {
		double jx = x + (Drift.noise(seed ^ 31, x, z, 32) - 0.5) * EDGE;
		double jz = z + (Drift.noise(seed ^ 32, x, z, 32) - 0.5) * EDGE;
		long cx = Math.floorDiv((long) Math.floor(jx), PATCH), cz = Math.floorDiv((long) Math.floor(jz), PATCH);
		double fidelity = field.at((int) (cx * PATCH + PATCH / 2), (int) (cz * PATCH + PATCH / 2));
		long h = Drift.hash(seed, cx, cz, 30);
		if (Drift.unit(h) >= chance(fidelity)) {
			return -1;
		}
		return (int) (Drift.unit(Drift.mix(h)) * reach(fidelity));
	}

	/** The one block the ground is made of in this biome, or null where the ground is left as it is. */
	public static BlockState ground(Holder<Biome> biome) {
		List<Holder<Biome>> all = holders;
		return all.size() > 5 && biome == all.get(5) ? PLACEHOLDER.get() : null;
	}

	/**
	 * Paints patches into a freshly made chunk of the server world. Only biomes the world's generator knows about are used,
	 * so every patch gets its trees and grass; if they are missing from it nothing is painted.
	 */
	static void paint(ChunkAccess chunk, long seed, Drift.Field field, Set<Holder<Biome>> known) {
		List<Holder<Biome>> all = holders;
		if (all.isEmpty() || !known.containsAll(all)) {
			return;
		}
		int minX = chunk.getPos().getMinBlockX(), minZ = chunk.getPos().getMinBlockZ();
		int[] picks = new int[256];
		boolean any = false;
		for (int lz = 0; lz < 16; lz++) {
			for (int lx = 0; lx < 16; lx++) {
				picks[lz * 16 + lx] = pick(seed, minX + lx, minZ + lz, field);
				any |= picks[lz * 16 + lx] >= 0;
			}
		}
		if (!any) {
			return;
		}
		chunk.fillBiomes((x, y, z) -> {
			int picked = picks[(z - minZ) * 16 + (x - minX)];
			return picked < 0 || y < LOWEST ? chunk.getBiome(x, y, z) : all.get(picked);
		});
	}
}
