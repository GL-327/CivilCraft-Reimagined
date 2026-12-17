package com.civilcraft.mobs;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/**
 * Danger rings by distance from world spawn. The ring sets a wild mob's level range and how often, and how high,
 * it rolls a tier. Other systems (incursions, gathering, slayer charge) read {@link #ring} too.
 */
public final class Danger {
	/** {@code from} is where the ring starts; levels rise linearly across it. */
	public record Ring(int index, String name, double from, int minLevel, int maxLevel, double tierChance, int maxTier) {
	}

	public static final List<Ring> RINGS = List.of(
		new Ring(0, "Capitol Lands", 0, 1, 1, 0, 0),
		new Ring(1, "Ring I", 400, 1, 10, 0.04, 2),
		new Ring(2, "Ring II", 1_500, 10, 25, 0.08, 4),
		new Ring(3, "Ring III", 3_000, 25, 45, 0.12, 7),
		new Ring(4, "Frontier", 6_000, 45, 60, 0.18, MobTiers.MAX));

	/** The frontier keeps climbing until this far past its start. */
	private static final double FRONTIER_DEPTH = 4_000;
	/** Chance that a tiered mob climbs one more tier, checked again at each step. */
	private static final double CLIMB = 0.45;
	private static final int LEVEL_JITTER = 2;
	/** How the level climbs across a ring: above 1 keeps the low levels longer. */
	static final double LEVEL_EASE = 1.4;
	private static final List<DoubleSupplier> TIER_BONUSES = new ArrayList<>();

	/** Extra chance (0 to 1) added to every ring's tier chance; the Great Hunt raises it by 0.1. Rings that allow no tier stay calm. */
	private static double tierBonus;

	private Danger() {
	}

	/** Seasons and crises add to every ring's chance of a tiered spawn (0.05 is five points). */
	public static void addTierBonus(DoubleSupplier bonus) {
		TIER_BONUSES.add(bonus);
	}

	public static void setTierBonus(double bonus) {
		tierBonus = bonus;
	}

	public static double tierBonus() {
		return tierBonus;
	}

	public static Ring ring(double distance) {
		Ring found = RINGS.getFirst();
		for (Ring ring : RINGS) {
			if (distance >= ring.from()) {
				found = ring;
			}
		}
		return found;
	}

	/** Distance in blocks and fidelity percent at each knot; fidelity is linear between them and stays at the last value beyond. */
	private static final double[][] FIDELITY = {{0, 100}, {400, 96}, {1_500, 88}, {3_000, 74}, {6_000, 52}, {12_000, 43}, {25_000, 30},
		{40_000, 18}, {60_000, 8}};

	/** How close to the original this ground is, in percent: 100 at the tunnel site, falling with distance. */
	public static int fidelity(double distance) {
		if (distance >= FIDELITY[FIDELITY.length - 1][0]) {
			return (int) FIDELITY[FIDELITY.length - 1][1];
		}
		for (int i = 1; i < FIDELITY.length; i++) {
			if (distance < FIDELITY[i][0]) {
				double t = (Math.max(distance, 0) - FIDELITY[i - 1][0]) / (FIDELITY[i][0] - FIDELITY[i - 1][0]);
				return (int) Math.round(FIDELITY[i - 1][1] + t * (FIDELITY[i][1] - FIDELITY[i - 1][1]));
			}
		}
		return (int) FIDELITY[FIDELITY.length - 1][1];
	}

	/** A world border further out than this is the vanilla one nobody set, and fidelity keeps to its fixed distances. */
	static final double UNSET_BORDER = 1_000_000;

	/**
	 * Fidelity when the world has a border: it falls the same way, stretched or squeezed so that it reaches its lowest at
	 * the border however far out that is. Inside the Capitol Lands it is the same as without one.
	 */
	public static int fidelity(double distance, double borderRadius) {
		double inner = RINGS.get(1).from();
		double reach = FIDELITY[FIDELITY.length - 1][0];
		if (borderRadius >= UNSET_BORDER || borderRadius <= inner || distance <= inner) {
			return fidelity(distance);
		}
		double part = Math.min(1, (distance - inner) / (borderRadius - inner));
		return fidelity(inner + part * (reach - inner));
	}

	/** Half the width of the overworld's border, which is what the other dimensions answer to as well. */
	public static double borderRadius(ServerLevel level) {
		return level.getServer().overworld().getWorldBorder().getSize() / 2;
	}

	/** Horizontal distance to world spawn, in overworld blocks (the Nether counts eight to one). */
	public static double distance(ServerLevel level, BlockPos pos) {
		BlockPos spawn = level.getRespawnData().globalPos().pos();
		double scale = level.dimensionType().coordinateScale();
		double dx = pos.getX() * scale - spawn.getX(), dz = pos.getZ() * scale - spawn.getZ();
		return Math.sqrt(dx * dx + dz * dz);
	}

	public static int level(double distance, RandomSource random) {
		Ring ring = ring(distance);
		int level = (int) Math.round(baseLevel(distance));
		level += random.nextInt(LEVEL_JITTER * 2 + 1) - LEVEL_JITTER;
		return Math.clamp(level, ring.minLevel(), ring.maxLevel());
	}

	/** The level the ground alone gives, before any spread: it rises linearly across the ring. */
	public static double baseLevel(double distance) {
		Ring ring = ring(distance);
		double end = ring.index() + 1 < RINGS.size() ? RINGS.get(ring.index() + 1).from() : ring.from() + FRONTIER_DEPTH;
		double t = Math.clamp((distance - ring.from()) / (end - ring.from()), 0, 1);
		// Eased: a ring's top levels only come near its far edge, so most of a ring is at its lower levels.
		return ring.minLevel() + Math.pow(t, LEVEL_EASE) * (ring.maxLevel() - ring.minLevel());
	}

	/** 0 for an ordinary mob. {@code cap} lowers the ring's ceiling, e.g. 1 for spawner and raid mobs. */
	public static int tier(double distance, int cap, RandomSource random) {
		return tier(distance, cap, (int) Math.round(baseLevel(distance)), random);
	}

	/**
	 * As {@link #tier(double, int, RandomSource)} for a mob of a known level. Higher levels roll a tier more often and never
	 * spawn below {@link MobTiers#floorTier}, within the ring's ceiling.
	 */
	public static int tier(double distance, int cap, int level, RandomSource random) {
		Ring ring = ring(distance);
		int ceiling = Math.min(ring.maxTier(), cap);
		if (ceiling <= 0) {
			return 0;
		}
		int floor = Math.min(ceiling, MobTiers.floorTier(level));
		if (floor == 0 && random.nextDouble() >= ring.tierChance() + totalBonus() + MobTiers.levelTierChance(level)) {
			return 0;
		}
		int tier = Math.max(1, floor);
		while (tier < ceiling && random.nextDouble() < CLIMB) {
			tier++;
		}
		return tier;
	}

	private static double totalBonus() {
		double total = tierBonus;
		for (DoubleSupplier bonus : TIER_BONUSES) {
			total += bonus.getAsDouble();
		}
		return total;
	}
}
