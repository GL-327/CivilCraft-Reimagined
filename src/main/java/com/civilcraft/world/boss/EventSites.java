package com.civilcraft.world.boss;

import com.civilcraft.mobs.Danger;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.settlement.scan.Claim;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where public events happen. A spot is picked as bare coordinates from the biome noise and the claim list, which
 * never touch a chunk; the exact standing place is looked up with {@link #ground} only once a player's presence has
 * loaded the area.
 */
public final class EventSites {
	/** A ring of the world: distances from world spawn. */
	public record Band(double min, double max) {
		public static final Band RING_I = ring(1);
		public static final Band RING_II = ring(2);
		public static final Band RING_II_III = new Band(RING_II.min, ring(3).max);
		public static final Band RING_III = ring(3);
		public static final Band RING_IV = new Band(Danger.RINGS.get(4).from(), Danger.RINGS.get(4).from() + 3_000);

		private static Band ring(int index) {
			return new Band(Danger.RINGS.get(index).from(), Danger.RINGS.get(index + 1).from());
		}
	}

	public record Spot(int x, int z) {
	}

	private static final int SEARCH_ATTEMPTS = 60;
	private static final int DRY_SEARCH_RADIUS = 24;
	private static final int DRY_SEARCH_STEP = 3;
	private static final String[] COMPASS = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};

	private EventSites() {
	}

	/**
	 * A random spot at a distance within {@code band} of ({@code spawnX}, {@code spawnZ}), uniform over the area,
	 * that {@code accept} takes; null when {@code attempts} tries all fail.
	 */
	public static @Nullable Spot pick(RandomGenerator random, int spawnX, int spawnZ, Band band, int attempts, Predicate<Spot> accept) {
		for (int i = 0; i < attempts; i++) {
			double distance = Math.sqrt(random.nextDouble() * (band.max * band.max - band.min * band.min) + band.min * band.min);
			double angle = random.nextDouble() * Math.PI * 2;
			Spot spot = new Spot((int) Math.round(spawnX + Math.cos(angle) * distance), (int) Math.round(spawnZ + Math.sin(angle) * distance));
			if (accept.test(spot)) {
				return spot;
			}
		}
		return null;
	}

	/** True when the spot is at least {@code minDistance} blocks outside every claim. */
	public static boolean clearOfClaims(Spot spot, Collection<Claim> claims, double minDistance) {
		for (Claim claim : claims) {
			if (Math.hypot(spot.x() - claim.x(), spot.z() - claim.z()) - claim.radius() < minDistance) {
				return false;
			}
		}
		return true;
	}

	/**
	 * A public overworld spot in {@code band}: dry land by the biome noise, inside the world border and clear of
	 * every settlement. With {@code high} it first looks for hills and mountains.
	 */
	public static @Nullable Spot choose(ServerLevel level, RandomGenerator random, Band band, boolean high, double minClaimDistance) {
		BlockPos spawn = level.getRespawnData().globalPos().pos();
		List<Claim> claims = new ArrayList<>();
		for (Settlement settlement : Settlements.all()) {
			if (settlement.dimension.equals(Level.OVERWORLD)) {
				claims.add(settlement.claim());
			}
		}
		Predicate<Spot> land = spot -> level.getWorldBorder().isWithinBounds(spot.x(), spot.z())
			&& clearOfClaims(spot, claims, minClaimDistance) && dry(level, spot);
		if (high) {
			Spot spot = pick(random, spawn.getX(), spawn.getZ(), band, SEARCH_ATTEMPTS, land.and(s -> hilly(level, s)));
			if (spot != null) {
				return spot;
			}
		}
		return pick(random, spawn.getX(), spawn.getZ(), band, SEARCH_ATTEMPTS, land);
	}

	private static boolean dry(ServerLevel level, Spot spot) {
		Holder<Biome> biome = biomeAt(level, spot);
		return !biome.is(BiomeTags.IS_OCEAN) && !biome.is(BiomeTags.IS_RIVER) && !biome.is(BiomeTags.IS_BEACH);
	}

	private static boolean hilly(ServerLevel level, Spot spot) {
		Holder<Biome> biome = biomeAt(level, spot);
		return biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(BiomeTags.IS_HILL);
	}

	/** The biome noise at the surface, straight from the generator: no chunk is loaded to answer. */
	private static Holder<Biome> biomeAt(ServerLevel level, Spot spot) {
		return level.getUncachedNoiseBiome(spot.x() >> 2, level.getSeaLevel() >> 2, spot.z() >> 2);
	}

	/**
	 * The standing place for an event at ({@code x}, {@code z}): the top of the ground, or the nearest dry ground
	 * within a few blocks if that is water. Null while the chunk is not loaded.
	 */
	public static @Nullable Vec3 ground(ServerLevel level, int x, int z) {
		if (!level.hasChunkAt(x, z)) {
			return null;
		}
		Vec3 here = surface(level, x, z);
		if (here != null && !wet(level, x, z)) {
			return here;
		}
		for (int radius = DRY_SEARCH_STEP; radius <= DRY_SEARCH_RADIUS; radius += DRY_SEARCH_STEP) {
			for (int i = 0; i < 8; i++) {
				double angle = Math.PI / 4 * i;
				int px = (int) Math.round(x + Math.cos(angle) * radius), pz = (int) Math.round(z + Math.sin(angle) * radius);
				if (level.hasChunkAt(px, pz) && !wet(level, px, pz)) {
					return surface(level, px, pz);
				}
			}
		}
		return here;
	}

	private static @Nullable Vec3 surface(ServerLevel level, int x, int z) {
		int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		if (top <= level.getMinY()) {
			return null;
		}
		// Step below tree trunks and canopy so rifts and arenas anchor on solid ground, never perched in trees.
		double ground = com.civilcraft.vfx.Terrain.surface(level, x + 0.5, z + 0.5, top, 2, 32, new BlockPos.MutableBlockPos());
		return Double.isNaN(ground) ? new Vec3(x + 0.5, top, z + 0.5) : new Vec3(x + 0.5, ground, z + 0.5);
	}

	private static boolean wet(ServerLevel level, int x, int z) {
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		return !level.getFluidState(new BlockPos(x, y - 1, z)).isEmpty();
	}

	/** "north-east" for an offset in blocks (north is -z). */
	public static String compass(double dx, double dz) {
		double degrees = Math.toDegrees(Math.atan2(dx, -dz));
		int index = (int) Math.round(((degrees % 360) + 360) % 360 / 45) % 8;
		return COMPASS[index];
	}
}
