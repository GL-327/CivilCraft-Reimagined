package com.civilcraft.world.copies;

import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;

import com.civilcraft.items.Ability;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.content.Costs;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.look.MobLook;
import com.civilcraft.stats.Stat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Registers what one copy holds and what can be made of it. Numbers are written once, at the strength of gear from the middle of
 * the game, and {@link Copy#power} scales them, so a file says what a thing is good at and the depth says how good. Costs come
 * from the copy's own ores: the first two for plain things, the rarer two for the better ones and the boss's part for one weapon.
 */
public final class Kit {
	/** A charm's effect, run every {@link #CHARM_PERIOD} ticks for each person carrying it. */
	public record Charm(String id, Consumer<ServerPlayer> effect) {
	}

	static final int CHARM_PERIOD = 10;
	static final List<Charm> CHARMS = new ArrayList<>();
	private static final List<String> CREATURES = new ArrayList<>();
	/** Every item made in a copy, by the copy's number, for research and the Bazaar. */
	private static final List<Entry> ENTRIES = new ArrayList<>();

	public record Entry(Copy copy, String id, boolean ore) {
	}

	private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
	private static final ItemKind[] PIECE_KINDS = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	/** Health and Defense of each piece at middle strength, and the pure ore it takes. */
	private static final int[][] PIECE_BASE = {{130, 90}, {205, 145}, {170, 120}, {110, 78}};
	private static final int[] PIECE_COST = {5, 8, 7, 4};

	private final Copy copy;
	private final Acts acts;
	private final List<String> made = new ArrayList<>();
	private @Nullable String part;
	private int charms;

	Kit(Copy copy) {
		this.copy = copy;
		this.acts = new Acts(copy);
	}

	/** The verbs this copy's abilities are written in. */
	public Acts acts() {
		return acts;
	}

	static void reset() {
		CHARMS.clear();
		ENTRIES.clear();
		CREATURES.forEach(MobType::forget);
		CREATURES.clear();
	}

	public static List<Entry> entries() {
		return ENTRIES;
	}

	private Rarity rarity(int up) {
		int at = Math.clamp((int) Math.round(copy.depth() * 3) + 1 + up, 0, Rarity.MYTHIC.ordinal());
		return Rarity.values()[at];
	}

	private long price(double worth) {
		return Math.max(5, Math.round(worth * 1_000 * Math.pow(60, copy.depth())));
	}

	private void note(String id, boolean ore) {
		made.add(id);
		ENTRIES.add(new Entry(copy, id, ore));
	}

	/** Damage, strength, health and the like grow with depth. Chances and speeds are written as they are. */
	private Object[] scaled(Object... stats) {
		return scaled(copy, stats);
	}

	static Object[] scaled(Copy copy, Object... stats) {
		Object[] out = stats.clone();
		for (int i = 0; i < out.length; i += 2) {
			Stat stat = (Stat) out[i];
			double value = ((Number) out[i + 1]).doubleValue();
			boolean grows = switch (stat) {
				case DAMAGE, HEALTH, DEFENSE, STRENGTH, INTELLIGENCE, MINING_SPEED, HEALTH_REGEN -> true;
				default -> false;
			};
			double soft = switch (stat) {
				case CRIT_DAMAGE, ABILITY_DAMAGE, MINING_FORTUNE, FARMING_FORTUNE, FORAGING_FORTUNE, FEROCITY -> Math.sqrt(copy.power());
				default -> 1;
			};
			out[i + 1] = (int) Math.max(1, Math.round(value * (grows ? copy.power() : soft)));
		}
		return out;
	}

	/** A block of this copy's own ground. {@code light} from 0 to 15. The block can be carried off and placed again. */
	public void block(String id, String name, double hardness, int light, String lore) {
		CopyBlocks.ground(id, (float) hardness, light, id);
		CustomItem.of(id, name, ItemKind.MATERIAL, Rarity.COMMON).look(Look.of(Items.PAPER).model("flat/" + id))
			.lore("&7" + lore, "&8Click a block to place it.").source(Source.EVENT).sell(2).register();
		note(id, false);
	}

	/**
	 * One of the copy's ores, with what is cut from it and what is left when that is refined. {@code rank} 0 is the common one
	 * and 3 the rarest. {@code host} is a word for the records.
	 */
	public void ore(String id, String name, int rank, int minY, int maxY, int light, Item base, String lore) {
		double veins = new double[] {7, 5, 3, 1.6}[rank];
		int size = new int[] {7, 6, 5, 4}[rank];
		Copy.Ore ore = new Copy.Ore(id, name, minY, maxY, veins, size, Math.min(3, (int) Math.round(copy.depth() * 2 + rank * 0.5)));
		copy.ore(ore);
		CopyBlocks.ore(ore, light);
		CustomItem.of(ore.rawId(), "Raw " + name, ItemKind.MATERIAL, rarity(rank / 2 - 1)).look(Look.of(flat(base)).model("flat/" + ore.rawId()))
			.lore("&7" + lore, "&8Found in copy " + copy.number + " and nowhere else.", "&8A tunnel will take you back there for one.")
			.source(Source.EVENT).sell(price(0.02 * (rank + 1) * (rank + 1))).register();
		CustomItem.of(ore.pureId(), "Pure " + name, ItemKind.MATERIAL, rarity(rank / 2)).look(Look.of(flat(base)).model("flat/" + ore.pureId()))
			.lore("&7" + name + " with everything else driven out of it.").source(Source.CRAFTED).sell(price(0.1 * (rank + 1) * (rank + 1))).register();
		Recipe.shapeless(ore.pureId(), 1).with(ore.rawId(), 1, 4).register();
		note(ore.rawId(), true);
		note(ore.pureId(), true);
	}

	/** What the boss leaves. The best weapons and the odd thing ask for it. */
	public void part(String id, String name, Item base, String lore) {
		part = id;
		copy.part(id);
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity(1)).look(Look.of(flat(base)).model("flat/" + id)).lore("&7" + lore)
			.source(Source.BOSS).sell(price(6)).register();
		note(id, false);
	}

	public @Nullable String part() {
		return part;
	}

	/**
	 * How much of the copy's first three pure ores a piece takes, 0 the helmet to 3 the boots. Deeper copies ask for more of each,
	 * and from halfway down every piece takes a little of the third.
	 */
	static int[] armourCost(int piece, double depth) {
		int first = (int) Math.round(PIECE_COST[piece] * (0.5 + 0.2 * depth));
		int second = 1 + (int) Math.round(depth * 2);
		int third = piece == 1 ? 1 + (int) Math.round(depth) : depth >= 0.5 ? 1 : 0;
		return new int[] {first, second, third};
	}

	private String pure(int rank) {
		return copy.ores().get(rank).pureId();
	}

	/**
	 * The copy's armour. {@code names} are the four pieces' own names. {@code lean} is what the set is good at past health and
	 * defense, written for the chestplate; the other pieces get their share. {@code toughness} shifts health and defense.
	 */
	public SetMaker armour(String set, String name, String[] names, int colour, double toughness, String lore, Object... lean) {
		return new SetMaker(set, name, names, colour, toughness, lore, lean);
	}

	/** Builds the set's pieces and its two bonuses. */
	public final class SetMaker {
		private final String set;
		private final String name;
		private final String[] names;
		private final int colour;
		private final double toughness;
		private final String lore;
		private final Object[] lean;
		private final ArmorSet bonuses;
		private final List<Ability>[] abilities;
		private boolean winged;

		@SuppressWarnings("unchecked")
		private SetMaker(String set, String name, String[] names, int colour, double toughness, String lore, Object[] lean) {
			this.set = set;
			this.name = name;
			this.names = names;
			this.colour = colour;
			this.toughness = toughness;
			this.lore = lore;
			this.lean = lean;
			this.bonuses = ArmorSet.of(set, name);
			this.abilities = new List[] {new ArrayList<Ability>(), new ArrayList<Ability>(), new ArrayList<Ability>(), new ArrayList<Ability>()};
		}

		public SetMaker two(String text, Object... stats) {
			bonuses.bonus(2, text, scaled(stats));
			return this;
		}

		public SetMaker four(String text, Object... stats) {
			bonuses.bonus(4, text, scaled(stats));
			return this;
		}

		/** Runs every tick the set's passives run, while all four pieces are worn. */
		public SetMaker always(Consumer<ServerPlayer> hook) {
			bonuses.passive(4, hook);
			return this;
		}

		/** An ability on one piece, 0 the helmet to 3 the boots. */
		public SetMaker on(int piece, Ability ability) {
			abilities[piece].add(ability);
			return this;
		}

		/** The chestplate has a cape or wings drawn for it. */
		public SetMaker winged() {
			winged = true;
			return this;
		}

		public void make() {
			double[] share = {0.65, 1, 0.82, 0.55};
			for (int i = 0; i < 4; i++) {
				String id = set + "_" + PIECES[i];
				List<Object> stats = new ArrayList<>();
				stats.add(HEALTH);
				stats.add(PIECE_BASE[i][0] * toughness);
				stats.add(DEFENSE);
				stats.add(PIECE_BASE[i][1] * toughness);
				for (int s = 0; s < lean.length; s += 2) {
					stats.add(lean[s]);
					stats.add(((Number) lean[s + 1]).doubleValue() * share[i]);
				}
				Look look = Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, colour).worn(set).model(id);
				CustomItem item = CustomItem.of(id, names[i], PIECE_KINDS[i], rarity(0)).look(i == 1 && winged ? look.wings() : look)
					.stats(scaled(stats.toArray())).set(set).lore("&7" + lore).tier(copy.tier()).source(Source.CRAFTED).sell(price(4));
				abilities[i].forEach(item::ability);
				item.register();
				// Armour is only ever made, never found, so it asks for about half what it once did and nothing from the boss.
				int[] cost = armourCost(i, copy.depth());
				Recipe recipe = Costs.of(Recipe.shapeless(id, 1), pure(0), cost[0], pure(1), cost[1]);
				if (cost[2] > 0) {
					Costs.of(recipe, pure(2), cost[2]);
				}
				recipe.register();
				note(id, false);
			}
			bonuses.register();
		}
	}

	private CustomItem gear(String id, String name, ItemKind kind, int up, Item base, String lore, Object... stats) {
		note(id, false);
		return CustomItem.of(id, name, kind, rarity(up)).look(Look.of(flat(base)).model(id)).stats(scaled(stats)).lore("&7" + lore)
			.tier(copy.tier()).source(Source.CRAFTED);
	}

	// The ways an ability is set off, so a copy's file can say one in a line.

	public static Ability click(String name, int mana, double cooldown, String text, Consumer<ServerPlayer> act) {
		return Ability.of(name, Trigger.RIGHT_CLICK, text, Acts.go(act)).mana(mana).cooldown(cooldown);
	}

	/** For a bow, whose right click draws it. */
	public static Ability swing(String name, int mana, double cooldown, String text, Consumer<ServerPlayer> act) {
		return Ability.of(name, Trigger.LEFT_CLICK, text, Acts.go(act)).mana(mana).cooldown(cooldown);
	}

	public static Ability sneak(String name, int mana, double cooldown, String text, Consumer<ServerPlayer> act) {
		return Ability.of(name, Trigger.SNEAK_RIGHT_CLICK, text, Acts.go(act)).mana(mana).cooldown(cooldown);
	}

	public static Ability onHit(String name, double cooldown, String text, java.util.function.BiConsumer<ServerPlayer, net.minecraft.world.entity.LivingEntity> act) {
		return Ability.of(name, Trigger.ON_HIT, text, Acts.onto(act)).cooldown(cooldown);
	}

	/** What was killed is handed over, though it is past being hurt. */
	public static Ability onKill(String name, double cooldown, String text, java.util.function.BiConsumer<ServerPlayer, net.minecraft.world.entity.LivingEntity> act) {
		return Ability.of(name, Trigger.ON_KILL, text, use -> {
			if (use.context().target() == null) {
				return false;
			}
			act.accept(use.player(), use.context().target());
			return true;
		}).cooldown(cooldown);
	}

	public static Ability onHurt(String name, double cooldown, String text, java.util.function.BiConsumer<ServerPlayer, net.minecraft.world.entity.LivingEntity> act) {
		return Ability.of(name, Trigger.ON_DAMAGED, text, Acts.onto(act)).cooldown(cooldown);
	}

	/** A tool with the plain strength of its kind. {@code extra} are stats on top and {@code ability} may be null. */
	public void tool(ItemKind kind, String id, String name, String lore, @Nullable Ability ability, Object... extra) {
		Object[] plain = switch (kind) {
			case PICKAXE -> new Object[] {DAMAGE, 60, Stat.MINING_SPEED, 160, Stat.MINING_FORTUNE, 28};
			case SHOVEL -> new Object[] {DAMAGE, 50, Stat.MINING_SPEED, 190};
			case TOOL_AXE -> new Object[] {DAMAGE, 80, Stat.FORAGING_FORTUNE, 45};
			case HOE -> new Object[] {DAMAGE, 40, Stat.FARMING_FORTUNE, 48};
			default -> new Object[] {DAMAGE, 30, Stat.FISHING_SPEED, 34, Stat.SEA_CREATURE_CHANCE, 2};
		};
		Object[] all = java.util.Arrays.copyOf(plain, plain.length + extra.length);
		System.arraycopy(extra, 0, all, plain.length, extra.length);
		gear(id, name, kind, false, lore, ability == null ? List.of() : List.of(ability), all);
	}

	/** A weapon or tool. {@code best} ones take the rarest ore and the boss's part. Base {@code DAMAGE} of a sword is about 190. */
	public void gear(String id, String name, ItemKind kind, boolean best, String lore, List<Ability> abilities, Object... stats) {
		CustomItem item = gear(id, name, kind, best ? 1 : 0, base(kind), lore, stats).sell(price(best ? 14 : 5));
		abilities.forEach(item::ability);
		item.register();
		Recipe recipe = Recipe.shapeless(id, 1);
		boolean tool = switch (kind) {
			case PICKAXE, TOOL_AXE, HOE, SHOVEL, FISHING_ROD -> true;
			default -> false;
		};
		if (best && part != null) {
			Costs.of(recipe, pure(1), 6, pure(2), 5, pure(3), 4, part, 2);
		} else if (tool) {
			Costs.of(recipe, pure(0), 5, pure(1), 2, "minecraft:stick", 2);
		} else {
			Costs.of(recipe, pure(0), 4, pure(1), 4, pure(2), 2, "minecraft:stick", 2);
		}
		recipe.register();
	}

	/** Something carried in the relic bag. {@code effect} is told on the item and {@code act} is what it does. */
	public void charm(String id, String name, Item base, String lore, String effect, Consumer<ServerPlayer> act, Object... stats) {
		CustomItem item = gear(id, name, ItemKind.RELIC, 0, base, lore, stats).lore("&a" + effect).sell(price(5));
		item.register();
		// Two charms of one copy must not ask for the same things, or the bench could only ever make one of them.
		Costs.of(Recipe.shapeless(id, 1), pure(charms == 0 ? 2 : 1), 3 + charms, pure(3), 2).register();
		charms++;
		CHARMS.add(new Charm(id, act));
	}

	/** Something to eat or drink. {@code cost} is what it is made of besides one of the copy's common ore. */
	public void food(String id, String name, Item base, String lore, String verb, String text, double cooldown, Consumer<ServerPlayer> use, Object... cost) {
		CustomItem.of(id, name, ItemKind.CONSUMABLE, rarity(-1)).look(Look.of(flat(base)).model("flat/" + id))
			.ability(Ability.of(verb, Trigger.RIGHT_CLICK, text + " Uses one.", eat(use)).cooldown(cooldown)).lore("&7" + lore)
			.source(Source.CRAFTED).sell(price(0.05)).register();
		Costs.of(Recipe.shapeless(id, 2), cost).with(copy.ores().getFirst().rawId(), 1).register();
		note(id, false);
	}

	/** The one thing in the copy that does what nothing else does. Used with a click and kept. */
	public void odd(String id, String name, Item base, String lore, Ability ability) {
		CustomItem.of(id, name, ItemKind.CONSUMABLE, rarity(1)).look(Look.of(flat(base)).model(id)).ability(ability).lore("&7" + lore).tier(copy.tier()).stack(1)
			.source(Source.CRAFTED).sell(price(12)).register();
		Costs.of(Recipe.shapeless(id, 1), pure(1), 4, pure(3), 4, part == null ? pure(2) : part, 1).register();
		note(id, false);
	}

	/** One of the copy's own creatures and what it wears, or null when its body is made of something else. */
	public MobType creature(MobType type, com.civilcraft.mobs.look.@Nullable Look look) {
		CREATURES.add(type.id());
		if (look != null) {
			MobLook.add(type.id(), look);
		} else {
			MobLook.keep(type.id(), "Its body is built out of blocks, or it passes for an ordinary one until it moves.");
		}
		return type;
	}

	/** What a structure's chests hold on top of the copy's ore and food, which every one of them has. */
	public void loot(String site, com.civilcraft.mobs.Loot.Drop... drops) {
		List<com.civilcraft.mobs.Loot.Drop> all = new ArrayList<>(List.of(drops));
		List<Copy.Ore> ores = copy.ores();
		all.add(com.civilcraft.mobs.Loot.drop(ores.get(0).rawId(), 3, 9, 0.8));
		all.add(com.civilcraft.mobs.Loot.drop(ores.get(1).rawId(), 2, 6, 0.6));
		all.add(com.civilcraft.mobs.Loot.drop(ores.get(2).rawId(), 1, 4, 0.4));
		all.add(com.civilcraft.mobs.Loot.drop(ores.get(3).rawId(), 1, 2, 0.2));
		all.add(com.civilcraft.mobs.Loot.drop(ores.get(1).pureId(), 1, 2, 0.15));
		com.civilcraft.world.structure.SiteLoot.add(site, all.toArray(com.civilcraft.mobs.Loot.Drop[]::new));
	}

	private static Predicate<AbilityUse> eat(Consumer<ServerPlayer> use) {
		return ctx -> {
			use.accept(ctx.player());
			if (!ctx.player().isCreative()) {
				ctx.stack().shrink(1);
			}
			return true;
		};
	}

	/** Files everything registered so far in the records. Called once the copy has said what it holds. */
	void file() {
		ItemTags.file("Copy " + copy.number + " | " + copy.name, made.toArray(String[]::new));
	}

	static void tickCharms(ServerPlayer player) {
		for (Charm charm : CHARMS) {
			if (Relics.has(player, charm.id())) {
				charm.effect().accept(player);
			}
		}
	}

	/** A picture can only be put on an item that is not a block, so a block stands in as paper for people without the pack. */
	private static Item flat(Item base) {
		return base instanceof net.minecraft.world.item.BlockItem ? Items.PAPER : base;
	}

	/** What somebody without the pack sees. */
	private static Item base(ItemKind kind) {
		return switch (kind) {
			case SWORD -> Items.IRON_SWORD;
			case DAGGER -> Items.STONE_SWORD;
			case SPEAR -> Items.IRON_SPEAR;
			case AXE -> Items.NETHERITE_AXE;
			case MACE -> Items.MACE;
			case BOW -> Items.BOW;
			case STAFF -> Items.BLAZE_ROD;
			case PICKAXE -> Items.DIAMOND_PICKAXE;
			case TOOL_AXE -> Items.DIAMOND_AXE;
			case HOE -> Items.DIAMOND_HOE;
			case SHOVEL -> Items.DIAMOND_SHOVEL;
			case FISHING_ROD -> Items.FISHING_ROD;
			default -> Items.STICK;
		};
	}
}
