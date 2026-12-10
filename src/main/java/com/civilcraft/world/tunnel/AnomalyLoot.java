package com.civilcraft.world.tunnel;

import com.civilcraft.items.content.Curios;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * The numbers behind thin spots and the gifts of copy 101, kept apart from the game so they can be tested: how hard a thin
 * spot fights, what its cache holds at each depth, which way to point someone and what falls in copy 101.
 *
 * <p>A cache holds pay, Feral Essence from what came up through it, some of the void's own matter and the trophy material of
 * that depth when the depth has one. Now and then it holds a miscopied curio, stranger the deeper the copy.
 */
public final class AnomalyLoot {
	/** One kind of thing in a cache or a gift. {@code rare} ones are announced. */
	public record Find(String item, int count, boolean rare) {
	}

	/** One entry of a weighted table. */
	record Entry(String item, int min, int max, int weight) {
	}

	/** What the void under a shallow, middle and deep copy gives up. */
	static final List<List<Entry>> MATTER = List.of(
		List.of(new Entry("minecraft:iron_ingot", 3, 6, 4), new Entry("minecraft:gold_ingot", 2, 4, 3), new Entry("minecraft:lapis_lazuli", 4, 8, 3),
			new Entry("minecraft:amethyst_shard", 3, 6, 2)),
		List.of(new Entry("minecraft:diamond", 1, 2, 3), new Entry("minecraft:emerald", 2, 4, 3), new Entry("minecraft:amethyst_shard", 6, 10, 2),
			new Entry("minecraft:gold_ingot", 4, 8, 2)),
		List.of(new Entry("minecraft:diamond", 2, 4, 4), new Entry("minecraft:echo_shard", 1, 2, 2), new Entry("minecraft:netherite_scrap", 1, 1, 1),
			new Entry("minecraft:emerald", 4, 8, 2)));

	/** What drifts down in copy 101: flowers that grow nowhere else here, and ore from its richer ground. */
	static final List<Entry> GIFTS = List.of(
		new Entry("minecraft:torchflower", 1, 2, 8), new Entry("minecraft:pitcher_plant", 1, 1, 6), new Entry("minecraft:spore_blossom", 1, 1, 5),
		new Entry("minecraft:blue_orchid", 2, 4, 10), new Entry("minecraft:lily_of_the_valley", 2, 4, 10), new Entry("minecraft:allium", 2, 4, 8),
		new Entry("minecraft:pink_petals", 3, 6, 10), new Entry("minecraft:cornflower", 2, 4, 6),
		new Entry("minecraft:raw_gold", 2, 5, 8), new Entry("minecraft:emerald", 1, 3, 6), new Entry("minecraft:diamond", 1, 2, 4),
		new Entry("minecraft:lapis_lazuli", 4, 9, 6), new Entry("minecraft:amethyst_shard", 3, 7, 8),
		new Entry("minecraft:emerald_ore", 1, 1, 3), new Entry("minecraft:diamond_ore", 1, 1, 2));

	private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

	private AnomalyLoot() {
	}

	/** Waves in a thin spot: two down to copy 39, three to 79 and four below that. */
	public static int waves(int copy) {
		return 2 + Math.clamp(copy, 1, Depth.LAST_OPEN) / 40;
	}

	/** Creatures in each wave: three in copy 1, seven in copy 100, and one more for each extra person up to three. */
	public static int perWave(int copy, int people) {
		return 3 + Math.clamp(copy, 1, Depth.LAST_OPEN) / 25 + Math.clamp(people - 1, 0, 3);
	}

	/** Pay from a cache: 290 in copy 1, about 2,750 in copy 50 and 6,250 in copy 100. */
	public static long coins(int copy) {
		int c = Math.clamp(copy, 1, Depth.LAST_OPEN);
		return Math.round(250 + 40.0 * c + 0.2 * c * c);
	}

	/** The chance of a curio in a cache: about 4% in copy 1 rising to 16% in copy 100. */
	public static double rareChance(int copy) {
		return 0.04 + 0.12 * Math.clamp(copy, 1, Depth.LAST_OPEN) / Depth.LAST_OPEN;
	}

	/** How far down the curio list a cache can reach: the plainest three in copy 1, the whole list in copy 100. */
	public static int curioReach(int copy) {
		int reach = 3 + (int) Math.round((Curios.IDS.size() - 3) * Math.clamp(copy, 1, Depth.LAST_OPEN) / (double) Depth.LAST_OPEN);
		return Math.clamp(reach, 1, Curios.IDS.size());
	}

	/** The trophy materials of this depth. The keeper's lattice is left out: it comes from the keeper only. */
	public static List<CopyDrops.Band> bands(int copy) {
		List<CopyDrops.Band> out = new ArrayList<>();
		for (CopyDrops.Band band : CopyDrops.ALL) {
			if (band.covers(copy) && band.need() != CopyDrops.Need.RUN_BOSS) {
				out.add(band);
			}
		}
		return out;
	}

	/** Everything one person takes from a cache in {@code copy}, apart from the coins. */
	public static List<Find> cache(int copy, RandomGenerator random) {
		int c = Math.clamp(copy, 1, Depth.LAST_OPEN);
		List<Find> finds = new ArrayList<>();
		finds.add(new Find("feral_essence", 1 + c / 15, false));
		Entry matter = pick(MATTER.get(c <= 33 ? 0 : c <= 66 ? 1 : 2), random);
		finds.add(new Find(matter.item(), roll(matter, random), false));
		List<CopyDrops.Band> bands = bands(c);
		if (!bands.isEmpty()) {
			CopyDrops.Band band = bands.get(random.nextInt(bands.size()));
			double into = band.to() == band.from() ? 1 : (c - band.from()) / (double) (band.to() - band.from());
			finds.add(new Find(band.item(), 1 + (random.nextDouble() < 0.5 * into ? 1 : 0), band.announced()));
			if (bands.size() > 1 && random.nextDouble() < 0.25) {
				CopyDrops.Band second = bands.get(random.nextInt(bands.size()));
				finds.add(new Find(second.item(), 1, second.announced()));
			}
		}
		if (random.nextDouble() < rareChance(c)) {
			finds.add(new Find(Curios.IDS.get(random.nextInt(curioReach(c))), 1, true));
		}
		return finds;
	}

	/** One gift for copy 101. */
	public static Find gift(RandomGenerator random) {
		Entry entry = pick(GIFTS, random);
		return new Find(entry.item(), roll(entry, random), false);
	}

	/**
	 * An arrow pointing from someone facing {@code yaw} towards something {@code dx} and {@code dz} away. Yaw follows the game:
	 * 0 faces south (+z) and it grows turning right.
	 */
	public static String arrow(double dx, double dz, float yaw) {
		if (dx == 0 && dz == 0) {
			return "•";
		}
		double towards = Math.toDegrees(Math.atan2(-dx, dz));
		double turn = towards - yaw;
		turn = ((turn % 360) + 540) % 360 - 180;
		int index = Math.floorMod((int) Math.round(turn / 45), 8);
		return ARROWS[index];
	}

	static Entry pick(List<Entry> table, RandomGenerator random) {
		int total = 0;
		for (Entry entry : table) {
			total += entry.weight();
		}
		int roll = random.nextInt(total);
		for (Entry entry : table) {
			roll -= entry.weight();
			if (roll < 0) {
				return entry;
			}
		}
		return table.get(table.size() - 1);
	}

	private static int roll(Entry entry, RandomGenerator random) {
		return entry.min() + (entry.max() > entry.min() ? random.nextInt(entry.max() - entry.min() + 1) : 0);
	}
}
