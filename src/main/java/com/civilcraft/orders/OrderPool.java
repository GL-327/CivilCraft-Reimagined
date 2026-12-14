package com.civilcraft.orders;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Every order the site can post and how one is fitted to a player. Ores and mobs open up with the file level. Sea
 * creatures and treasure open up with the fishing level. Clearing in the copies only goes down to the deepest copy the
 * player has walked. Free of Minecraft types: the game side passes in a {@link Progress}.
 */
public final class OrderPool {
	public static final int PER_DAY = 3;
	/** The deepest copy the system opens. Tunnel orders never ask past it. */
	public static final int LAST_OPEN = 100;

	/** A custom item the player can make at the grid from plain materials. */
	public record Craftable(String id, String name, int count, int materials) {
	}

	/** What the pool needs to know about a player. {@code weakestSkill} takes the XP of orders with no skill of their own. */
	public record Progress(int fileLevel, int deepestCopy, int fishingLevel, String weakestSkill, List<Craftable> craftables) {
		public Progress {
			craftables = List.copyOf(craftables);
		}
	}

	record Gather(String key, String name, String verb, String skill, int fileLevel, int min, int max, double weight) {
	}

	record Clear(String family, String name, int fileLevel, int fishingLevel, int min, int max, double weight, boolean inCopies) {
	}

	record Fish(String key, String name, String noun, int fishingLevel, int min, int max, double weight) {
	}

	static final List<Gather> GATHER = List.of(
		new Gather("logs", "Logs", "Chop", "foraging", 1, 48, 160, 1.0),
		new Gather("stone", "Stone", "Mine", "mining", 1, 128, 384, 0.9),
		new Gather("coal", "Coal Ore", "Mine", "mining", 1, 16, 48, 1.0),
		new Gather("copper", "Copper Ore", "Mine", "mining", 2, 16, 48, 1.0),
		new Gather("iron", "Iron Ore", "Mine", "mining", 3, 12, 36, 1.2),
		new Gather("redstone", "Redstone Ore", "Mine", "mining", 5, 8, 24, 1.2),
		new Gather("lapis", "Lapis Ore", "Mine", "mining", 6, 6, 18, 1.3),
		new Gather("gold", "Gold Ore", "Mine", "mining", 6, 8, 24, 1.3),
		new Gather("quartz", "Quartz Ore", "Mine", "mining", 8, 24, 64, 1.2),
		new Gather("diamond", "Diamond Ore", "Mine", "mining", 10, 3, 9, 1.6),
		new Gather("elements", "Void Ore", "Mine", "mining", 12, 4, 12, 1.5),
		new Gather("wheat", "Wheat", "Harvest", "farming", 1, 48, 160, 1.0),
		new Gather("carrots", "Carrots", "Harvest", "farming", 1, 48, 160, 1.0),
		new Gather("potatoes", "Potatoes", "Harvest", "farming", 1, 48, 160, 1.0),
		new Gather("beetroots", "Beetroots", "Harvest", "farming", 2, 32, 128, 1.0),
		new Gather("sugar_cane", "Sugar Cane", "Cut", "farming", 2, 48, 160, 1.0),
		new Gather("pumpkin", "Pumpkins", "Harvest", "farming", 3, 16, 64, 1.1),
		new Gather("melon", "Melons", "Harvest", "farming", 3, 16, 64, 1.1),
		new Gather("cocoa", "Cocoa Pods", "Pick", "farming", 4, 24, 64, 1.1),
		new Gather("nether_wart", "Nether Wart", "Harvest", "farming", 8, 32, 96, 1.3));

	/** Families are the bestiary's. Only the ones from the overworld are asked for in the copies. */
	static final List<Clear> CLEAR = List.of(
		new Clear("undead", "Undead", 1, 0, 15, 40, 1.0, true),
		new Clear("skeletal", "Skeletons", 1, 0, 15, 40, 1.0, true),
		new Clear("arachnid", "Arachnids", 1, 0, 12, 32, 1.0, true),
		new Clear("creeper", "Creepers", 2, 0, 8, 24, 1.1, true),
		new Clear("ooze", "Ooze", 4, 0, 10, 30, 1.1, false),
		new Clear("drifters", "Drifters", 4, 0, 6, 16, 1.2, false),
		new Clear("ender", "Ender mobs", 6, 0, 8, 24, 1.4, false),
		new Clear("illager", "Illagers", 6, 0, 8, 24, 1.4, false),
		new Clear("piglin", "Piglins", 8, 0, 12, 32, 1.3, false),
		new Clear("blazeborn", "Blazeborn", 10, 0, 8, 24, 1.5, false),
		new Clear("sea_creatures", "Sea Creatures", 1, 5, 4, 12, 1.4, false));

	static final List<Fish> FISH = List.of(
		new Fish("any", "Catches", "catches", 0, 8, 24, 1.0),
		new Fish("treasure", "Treasure", "treasure catches", 8, 2, 5, 1.4));

	static final int SELL_MIN = 64;
	static final int SELL_MAX = 320;

	private static final Map<OrderKind, Integer> KIND_WEIGHT = new EnumMap<>(Map.of(
		OrderKind.GATHER, 3, OrderKind.KILL, 3, OrderKind.FISH, 2, OrderKind.SELL, 1, OrderKind.DEPTH, 1, OrderKind.CRAFT, 1));

	private OrderPool() {
	}

	/** A day's orders, each of a different kind. */
	public static List<Order> draw(Progress progress, Random random) {
		List<Order> orders = new ArrayList<>();
		List<OrderKind> open = available(progress);
		for (int i = 0; i < PER_DAY && !open.isEmpty(); i++) {
			OrderKind kind = pickKind(open, random);
			open.remove(kind);
			orders.add(make(kind, progress, random));
		}
		return orders;
	}

	/**
	 * A different order to take the place of {@code orders[index]}: of a kind none of the others are, and not the kind
	 * it replaces when there is any other choice. Failing that, the same kind with a different target.
	 */
	public static Order replace(List<Order> orders, int index, Progress progress, Random random) {
		Order old = orders.get(index);
		List<OrderKind> open = available(progress);
		for (int i = 0; i < orders.size(); i++) {
			if (i != index) {
				open.remove(orders.get(i).kind);
			}
		}
		if (open.size() > 1 || open.size() == 1 && open.get(0) != old.kind) {
			open.remove(old.kind);
		}
		OrderKind kind = open.isEmpty() ? old.kind : pickKind(open, random);
		Order fresh = make(kind, progress, random);
		for (int tries = 0; tries < 16 && sameJob(fresh, old); tries++) {
			fresh = make(kind, progress, random);
		}
		return fresh;
	}

	/** Every kind the player can be given now. */
	static List<OrderKind> available(Progress progress) {
		List<OrderKind> kinds = new ArrayList<>(List.of(OrderKind.GATHER, OrderKind.KILL, OrderKind.FISH, OrderKind.SELL));
		if (progress.deepestCopy() < LAST_OPEN) {
			kinds.add(OrderKind.DEPTH);
		}
		if (!progress.craftables().isEmpty()) {
			kinds.add(OrderKind.CRAFT);
		}
		return kinds;
	}

	static Order make(OrderKind kind, Progress progress, Random random) {
		int level = Math.max(1, progress.fileLevel());
		return switch (kind) {
			case GATHER -> gather(pick(GATHER.stream().filter(g -> g.fileLevel <= level).toList(), random), level, random);
			case KILL -> clear(pick(CLEAR.stream().filter(c -> c.fileLevel <= level && c.fishingLevel <= progress.fishingLevel()).toList(), random),
				progress, random);
			case FISH -> fish(pick(FISH.stream().filter(f -> f.fishingLevel <= progress.fishingLevel()).toList(), random), progress, random);
			case SELL -> sell(progress, random);
			case DEPTH -> depth(progress, random);
			case CRAFT -> craft(pick(progress.craftables(), random), progress);
		};
	}

	private static Order gather(Gather g, int level, Random random) {
		int need = need(g.min, g.max, level, random);
		double weight = g.weight * effort(need, g.min, g.max);
		return new Order(OrderKind.GATHER, g.key, g.verb + " " + need + " " + g.name, g.name, need, 0,
			OrderMath.coins(level, weight), g.skill, OrderMath.xp(level, weight));
	}

	private static Order clear(Clear c, Progress progress, Random random) {
		int level = Math.max(1, progress.fileLevel());
		int need = need(c.min, c.max, level, random);
		double weight = c.weight * effort(need, c.min, c.max);
		int deepest = Math.min(progress.deepestCopy(), LAST_OPEN);
		int minCopy = 0;
		if (c.inCopies && deepest >= 1 && random.nextDouble() < 0.45) {
			minCopy = Math.clamp(Math.round(deepest * (0.5 + 0.5 * random.nextDouble())), 1, deepest);
			weight *= 1 + minCopy / 40.0;
		}
		String title = "Clear " + need + " " + c.name + (minCopy > 0 ? " in copy " + minCopy + " or deeper" : "");
		return new Order(OrderKind.KILL, c.family, title, c.name, need, minCopy,
			OrderMath.coins(level, weight), "combat", OrderMath.xp(level, weight));
	}

	private static Order fish(Fish f, Progress progress, Random random) {
		int level = Math.max(1, progress.fileLevel());
		int need = need(f.min, f.max, Math.max(level, progress.fishingLevel()), random);
		double weight = f.weight * effort(need, f.min, f.max);
		return new Order(OrderKind.FISH, f.key, "Land " + need + " " + f.noun, f.name, need, 0,
			OrderMath.coins(level, weight), "fishing", OrderMath.xp(level, weight));
	}

	private static Order sell(Progress progress, Random random) {
		int level = Math.max(1, progress.fileLevel());
		int need = need(SELL_MIN, SELL_MAX, level, random);
		double weight = 0.9 * effort(need, SELL_MIN, SELL_MAX);
		return new Order(OrderKind.SELL, "goods", "Sell " + need + " goods to the site stores", "Goods sold", need, 0,
			OrderMath.coins(level, weight), progress.weakestSkill(), OrderMath.xp(level, weight));
	}

	private static Order depth(Progress progress, Random random) {
		int level = Math.max(1, progress.fileLevel());
		int copy = Math.min(LAST_OPEN, Math.max(0, progress.deepestCopy()) + 1 + random.nextInt(3));
		double weight = 1 + copy / 50.0;
		return new Order(OrderKind.DEPTH, "copy", "Walk into copy " + copy, "Copy " + copy, copy, 0,
			OrderMath.coins(level, weight), "combat", OrderMath.xp(level, weight));
	}

	private static Order craft(Craftable item, Progress progress) {
		int level = Math.max(1, progress.fileLevel());
		double weight = 0.9 + 0.8 * Math.min(1, item.materials() / 192.0);
		return new Order(OrderKind.CRAFT, item.id(), "Craft " + item.count() + " " + item.name(), item.name(), item.count(), 0,
			OrderMath.coins(level, weight), progress.weakestSkill(), OrderMath.xp(level, weight));
	}

	/**
	 * How many to ask for: somewhere from {@code min} up, reaching further toward {@code max} as the file grows. Larger
	 * counts come out as round numbers.
	 */
	static int need(int min, int max, int level, Random random) {
		double reach = Math.clamp(0.35 + level / 40.0, 0.35, 1.0);
		double raw = min + random.nextDouble() * (max - min) * reach;
		int step = raw >= 100 ? 16 : raw >= 30 ? 4 : 1;
		return Math.clamp(Math.round(raw / step) * step, min, max);
	}

	/** 0.75 for the smallest count a template asks for, up to 1.25 for the largest. */
	static double effort(int need, int min, int max) {
		return 0.75 + 0.5 * Math.clamp((need - min) / (double) Math.max(1, max - min), 0, 1);
	}

	private static boolean sameJob(Order a, Order b) {
		return a.kind == b.kind && a.target.equals(b.target) && a.minCopy == b.minCopy;
	}

	private static OrderKind pickKind(List<OrderKind> kinds, Random random) {
		int total = 0;
		for (OrderKind kind : kinds) {
			total += KIND_WEIGHT.get(kind);
		}
		int roll = random.nextInt(total);
		for (OrderKind kind : kinds) {
			roll -= KIND_WEIGHT.get(kind);
			if (roll < 0) {
				return kind;
			}
		}
		return kinds.get(kinds.size() - 1);
	}

	private static <T> T pick(List<T> options, Random random) {
		return options.get(random.nextInt(options.size()));
	}

	/** The same player on the same day always draws the same orders, so a restart cannot change them. */
	public static Random random(UUID player, long day, int salt) {
		long seed = player.getMostSignificantBits() * 31 + player.getLeastSignificantBits();
		return new Random(seed ^ day * 0x9E3779B97F4A7C15L ^ salt * 0xC2B2AE3D27D4EB4FL);
	}

	/** The bestiary families the pool asks for, so the game side can check they all exist. */
	static Set<String> families() {
		Set<String> ids = new HashSet<>();
		CLEAR.forEach(c -> ids.add(c.family));
		return ids;
	}
}
