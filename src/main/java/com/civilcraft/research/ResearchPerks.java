package com.civilcraft.research;

import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.shop.ItemDiscovery;
import com.civilcraft.research.ResearchPerk.Effect;
import com.civilcraft.research.ResearchPerk.Section;
import com.civilcraft.research.ResearchPerk.ShopUnlock;
import com.civilcraft.research.ResearchPerk.SkillXp;
import com.civilcraft.research.ResearchPerk.StatBonus;
import com.civilcraft.skills.Skill;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import com.civilcraft.vfx.Sfx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The two side sections of the research tree. Supply Lines open resources in the shop: hand in sixteen diamonds once and
 * the Shopkeepers sell diamonds from then on. Conditioning trades resources for small bonuses that never go away.
 * Mining, combat, farming and enchanting each have a tree in both, and every tree forks after its root by what the
 * research is for: combat conditioning into movement and defense, mining into speed and yield.
 */
public final class ResearchPerks {
	/** The disciplines that have side trees, in the order of their tabs. */
	public static final List<ResearchBranch> BRANCHES = List.of(ResearchBranch.MINING, ResearchBranch.COMBAT, ResearchBranch.FARMING, ResearchBranch.ARCANA,
		ResearchBranch.FISHING, ResearchBranch.EXPLORATION);
	/** Menu slots: the root in the middle of the first row, then each fork going down a column. */
	static final int ROOT_SLOT = 13;
	static final int[] LEFT_SLOTS = {20, 29, 38};
	static final int[] RIGHT_SLOTS = {24, 33, 42};

	private record Node(String name, Item icon, String item, int count, Effect effect) {
	}

	private static final Map<String, ResearchPerk> PERKS = new LinkedHashMap<>();

	static {
		tree(Section.BUFFS, ResearchBranch.MINING, stat("Worn Grip", Items.COBBLESTONE, "cobblestone", 64, Stat.MINING_SPEED, 5),
			"Speed", new Node[] {
				stat("Quick Hands I", Items.COAL, "coal", 64, Stat.MINING_SPEED, 5),
				stat("Quick Hands II", Items.IRON_INGOT, "iron_ingot", 32, Stat.MINING_SPEED, 8),
				stat("Quick Hands III", Items.DIAMOND, "diamond", 16, Stat.MINING_SPEED, 12)},
			"Yield", new Node[] {
				stat("Keen Eye I", Items.RAW_COPPER, "raw_copper", 64, Stat.MINING_FORTUNE, 4),
				stat("Keen Eye II", Items.GOLD_INGOT, "gold_ingot", 32, Stat.MINING_FORTUNE, 6),
				stat("Keen Eye III", Items.EMERALD, "emerald", 16, Stat.MINING_FORTUNE, 10)});
		tree(Section.BUFFS, ResearchBranch.COMBAT, stat("Sparring", Items.ROTTEN_FLESH, "rotten_flesh", 32, Stat.STRENGTH, 2),
			"Movement", new Node[] {
				stat("Footwork I", Items.SUGAR, "sugar", 32, Stat.SPEED, 2),
				stat("Footwork II", Items.FEATHER, "feather", 32, Stat.SPEED, 3),
				stat("Footwork III", Items.ENDER_PEARL, "ender_pearl", 16, Stat.SPEED, 5)},
			"Defense", new Node[] {
				stat("Guard I", Items.LEATHER, "leather", 32, Stat.DEFENSE, 5),
				stat("Guard II", Items.IRON_INGOT, "iron_ingot", 32, Stat.DEFENSE, 8),
				stat("Guard III", Items.OBSIDIAN, "obsidian", 32, Stat.DEFENSE, 12)});
		tree(Section.BUFFS, ResearchBranch.FARMING, stat("Green Thumb", Items.WHEAT, "wheat", 64, Stat.FARMING_FORTUNE, 5),
			"Fields", new Node[] {
				stat("Furrows I", Items.CARROT, "carrot", 64, Stat.FARMING_FORTUNE, 5),
				stat("Furrows II", Items.POTATO, "potato", 64, Stat.FARMING_FORTUNE, 7),
				stat("Furrows III", Items.MELON, "melon", 32, Stat.FARMING_FORTUNE, 10)},
			"Forestry", new Node[] {
				stat("Woodcraft I", Items.OAK_LOG, "oak_log", 64, Stat.FORAGING_FORTUNE, 5),
				stat("Woodcraft II", Items.SPRUCE_LOG, "spruce_log", 64, Stat.FORAGING_FORTUNE, 7),
				stat("Woodcraft III", Items.APPLE, "apple", 16, Stat.FORAGING_FORTUNE, 10)});
		tree(Section.BUFFS, ResearchBranch.ARCANA,
			new Node("Charged Dust", Items.REDSTONE, "minecraft:redstone", 64, new SkillXp(Skill.ENCHANTING, 5)),
			"Study", new Node[] {
				new Node("Marginalia I", Items.LAPIS_LAZULI, "minecraft:lapis_lazuli", 32, new SkillXp(Skill.ENCHANTING, 5)),
				stat("Marginalia II", Items.BOOK, "book", 32, Stat.SKILL_WISDOM, 2),
				stat("Marginalia III", Items.BOOKSHELF, "bookshelf", 16, Stat.SKILL_WISDOM, 4)},
			"Mana", new Node[] {
				stat("Wellspring I", Items.GLOWSTONE_DUST, "glowstone_dust", 32, Stat.INTELLIGENCE, 10),
				stat("Wellspring II", Items.AMETHYST_SHARD, "amethyst_shard", 32, Stat.INTELLIGENCE, 15),
				stat("Wellspring III", Items.BLAZE_POWDER, "blaze_powder", 16, Stat.INTELLIGENCE, 25)});

		tree(Section.BUFFS, ResearchBranch.FISHING, stat("Patient Hands", Items.COD, "cod", 32, Stat.FISHING_SPEED, 5),
			"Speed", new Node[] {
				stat("Quick Cast I", Items.SALMON, "salmon", 32, Stat.FISHING_SPEED, 5),
				stat("Quick Cast II", Items.KELP, "kelp", 64, Stat.FISHING_SPEED, 8),
				stat("Quick Cast III", Items.PRISMARINE_SHARD, "prismarine_shard", 32, Stat.FISHING_SPEED, 12)},
			"Depths", new Node[] {
				stat("Deep Line I", Items.INK_SAC, "ink_sac", 16, Stat.SEA_CREATURE_CHANCE, 1),
				stat("Deep Line II", Items.PUFFERFISH, "pufferfish", 8, Stat.SEA_CREATURE_CHANCE, 1),
				stat("Deep Line III", Items.NAUTILUS_SHELL, "nautilus_shell", 2, Stat.SEA_CREATURE_CHANCE, 2)});
		tree(Section.BUFFS, ResearchBranch.EXPLORATION, stat("Trail Legs", Items.LEATHER, "leather", 16, Stat.SPEED, 2),
			"Fortune", new Node[] {
				stat("Sharp Eyes I", Items.GOLD_INGOT, "gold_ingot", 32, Stat.MAGIC_FIND, 2),
				stat("Sharp Eyes II", Items.EMERALD, "emerald", 16, Stat.MAGIC_FIND, 3),
				stat("Sharp Eyes III", Items.DIAMOND, "diamond", 16, Stat.MAGIC_FIND, 4)},
			"Hardiness", new Node[] {
				stat("Road Rations I", Items.BREAD, "bread", 32, Stat.HEALTH, 10),
				stat("Road Rations II", Items.COOKED_BEEF, "cooked_beef", 32, Stat.HEALTH, 15),
				stat("Road Rations III", Items.GOLDEN_APPLE, "golden_apple", 4, Stat.HEALTH, 25)});

		tree(Section.SUPPLY, ResearchBranch.FISHING, shop(Items.COD, "cod", 32),
			"Catch", new Node[] {shop(Items.SALMON, "salmon", 32), shop(Items.PUFFERFISH, "pufferfish", 8), shop(Items.TROPICAL_FISH, "tropical_fish", 8)},
			"Depths", new Node[] {shop(Items.INK_SAC, "ink_sac", 16), shop(Items.PRISMARINE_SHARD, "prismarine_shard", 32), shop(Items.NAUTILUS_SHELL, "nautilus_shell", 2)});
		tree(Section.SUPPLY, ResearchBranch.EXPLORATION, shop(Items.CLAY_BALL, "clay_ball", 32),
			"Stone", new Node[] {shop(Items.COBBLED_DEEPSLATE, "cobbled_deepslate", 64), shop(Items.OBSIDIAN, "obsidian", 16), shop(Items.END_STONE, "end_stone", 32)},
			"Ground", new Node[] {shop(Items.RED_SAND, "red_sand", 64), shop(Items.SOUL_SAND, "soul_sand", 32), shop(Items.BRICK, "brick", 32)});
		tree(Section.SUPPLY, ResearchBranch.MINING, shop(Items.FLINT, "flint", 16),
			"Metals", new Node[] {shop(Items.RAW_IRON, "raw_iron", 32), shop(Items.RAW_GOLD, "raw_gold", 32), shop(Items.NETHERITE_SCRAP, "netherite_scrap", 4)},
			"Gems", new Node[] {shop(Items.QUARTZ, "quartz", 32), shop(Items.DIAMOND, "diamond", 16), shop(Items.EMERALD, "emerald", 16)});
		tree(Section.SUPPLY, ResearchBranch.COMBAT, shop(Items.ROTTEN_FLESH, "rotten_flesh", 32),
			"Overworld", new Node[] {shop(Items.SPIDER_EYE, "spider_eye", 16), shop(Items.SLIME_BALL, "slime_ball", 16), shop(Items.ENDER_PEARL, "ender_pearl", 8)},
			"Nether", new Node[] {shop(Items.BLAZE_ROD, "blaze_rod", 8), shop(Items.MAGMA_CREAM, "magma_cream", 8), shop(Items.GHAST_TEAR, "ghast_tear", 4)});
		tree(Section.SUPPLY, ResearchBranch.FARMING, shop(Items.SUGAR, "sugar", 32),
			"Fields", new Node[] {shop(Items.PUMPKIN, "pumpkin", 32), shop(Items.CACTUS, "cactus", 32), shop(Items.GOLDEN_CARROT, "golden_carrot", 16)},
			"Forestry", new Node[] {shop(Items.STICK, "stick", 64), shop(Items.CHARCOAL, "charcoal", 32), shop(Items.PALE_OAK_LOG, "pale_oak_log", 32)});
		tree(Section.SUPPLY, ResearchBranch.ARCANA, shop(Items.PAPER, "paper", 32),
			"Reagents", new Node[] {shop(Items.GLOWSTONE_DUST, "glowstone_dust", 32), shop(Items.AMETHYST_SHARD, "amethyst_shard", 32),
				shop(Items.PRISMARINE_CRYSTALS, "prismarine_crystals", 16)},
			"Brewing", new Node[] {shop(Items.BLAZE_POWDER, "blaze_powder", 16), shop(Items.FERMENTED_SPIDER_EYE, "fermented_spider_eye", 8),
				shop(Items.PHANTOM_MEMBRANE, "phantom_membrane", 8)});
	}

	private ResearchPerks() {
	}

	private static Node stat(String name, Item icon, String vanilla, int count, Stat stat, double amount) {
		return new Node(name, icon, "minecraft:" + vanilla, count, new StatBonus(stat, amount));
	}

	/** A supply node costs the resource it opens: you have to have found some yourself before the shop will stock it. */
	private static Node shop(Item icon, String vanilla, int count) {
		StringBuilder name = new StringBuilder();
		for (String word : vanilla.split("_")) {
			name.append(name.isEmpty() ? "" : " ").append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
		}
		return new Node(name + " Supply", icon, "minecraft:" + vanilla, count, new ShopUnlock("minecraft:" + vanilla));
	}

	private static void tree(Section section, ResearchBranch branch, Node root, String leftName, Node[] left, String rightName, Node[] right) {
		String prefix = section.id + "_" + branch.id + "_";
		String rootId = prefix + "root";
		add(new ResearchPerk(rootId, section, branch, root.name, root.icon, ROOT_SLOT, null, null, root.item, root.count, root.effect));
		fork(section, branch, prefix + "a", rootId, leftName, left, LEFT_SLOTS);
		fork(section, branch, prefix + "b", rootId, rightName, right, RIGHT_SLOTS);
	}

	private static void fork(Section section, ResearchBranch branch, String prefix, String rootId, String name, Node[] nodes, int[] slots) {
		String parent = rootId;
		for (int i = 0; i < nodes.length; i++) {
			Node node = nodes[i];
			String id = prefix + (i + 1);
			add(new ResearchPerk(id, section, branch, node.name, node.icon, slots[i], name, parent, node.item, node.count, node.effect));
			parent = id;
		}
	}

	private static void add(ResearchPerk perk) {
		PERKS.put(perk.id(), perk);
	}

	public static Collection<ResearchPerk> all() {
		return Collections.unmodifiableCollection(PERKS.values());
	}

	public static @Nullable ResearchPerk get(String id) {
		return PERKS.get(id);
	}

	public static List<ResearchPerk> of(Section section, ResearchBranch branch) {
		List<ResearchPerk> out = new ArrayList<>();
		for (ResearchPerk perk : PERKS.values()) {
			if (perk.section() == section && perk.branch() == branch) {
				out.add(perk);
			}
		}
		return out;
	}

	/** The Supply Lines node that opens this item in the shop, or null when no research does. */
	public static @Nullable ResearchPerk supplyFor(String itemId) {
		for (ResearchPerk perk : PERKS.values()) {
			if (perk.effect() instanceof ShopUnlock unlock && unlock.itemId().equals(itemId)) {
				return perk;
			}
		}
		return null;
	}

	/** Opens the tree a node belongs to. */
	public static void open(ServerPlayer player, ResearchPerk perk) {
		new PerkMenu(player, perk.section(), perk.branch()).open();
	}

	public static void open(ServerPlayer player, Section section) {
		PerkMenu.open(player, section);
	}

	/** Makes sure the shop sells a player everything their Supply Lines say it does, for nodes they were given while away. */
	public static void syncShop(ServerPlayer player) {
		Set<String> have = Research.data(player).perks;
		for (ResearchPerk perk : PERKS.values()) {
			if (perk.effect() instanceof ShopUnlock unlock && have.contains(perk.id())) {
				ItemDiscovery.grant(player, unlock.itemId());
			}
		}
	}

	public static boolean owned(ServerPlayer player, ResearchPerk perk) {
		return Research.data(player).perks.contains(perk.id());
	}

	/** Whether the node before it is done, so this one can be researched. */
	public static boolean reachable(ServerPlayer player, ResearchPerk perk) {
		return perk.parent() == null || Research.data(player).perks.contains(perk.parent());
	}

	/** How many of its resource a node costs this player: more for each other member of their team. */
	public static int cost(ServerPlayer player, ResearchPerk perk) {
		return (int) Math.ceil(perk.costCount() * Research.costFactor(player));
	}

	public static boolean affordable(ServerPlayer player, ResearchPerk perk) {
		return Research.countItem(player, perk.costItem()) >= cost(player, perk);
	}

	/** Takes the cost and gives the node. Says why not on the action bar and returns false when it cannot. */
	public static boolean research(ServerPlayer player, ResearchPerk perk) {
		if (owned(player, perk)) {
			Txt.actionBar(player, "&7Already researched " + perk.name() + ".");
			return false;
		}
		if (!reachable(player, perk)) {
			ResearchPerk parent = PERKS.get(perk.parent());
			Txt.actionBar(player, "&cResearch " + (parent == null ? "the node before it" : parent.name()) + " first!");
			return false;
		}
		if (!affordable(player, perk)) {
			Txt.actionBar(player, "&cYou need " + cost(player, perk) + " " + Research.displayItem(perk.costItem()) + "!");
			return false;
		}
		Research.consumeItems(player, perk.costItem(), cost(player, perk));
		Research.data(player).perks.add(perk.id());
		Profiles.of(player).markDirty();
		if (perk.effect() instanceof ShopUnlock unlock) {
			ItemDiscovery.grant(player, unlock.itemId());
		}
		PlayerStats.invalidate(player);
		Research.share(player);
		Sfx.playTo(player, SoundEvents.PLAYER_LEVELUP, 0.7f, 1.4f);
		Txt.send(player, perk.section().color + "&l" + perk.section().title.toUpperCase(Locale.ROOT) + " &f" + perk.name() + " &7researched: &a" + perk.effect().describe() + "&7.");
		return true;
	}

	/** The stats of every Conditioning node the player has. */
	public static StatMap stats(ServerPlayer player) {
		StatMap out = new StatMap();
		Set<String> have = Research.data(player).perks;
		for (ResearchPerk perk : PERKS.values()) {
			if (perk.effect() instanceof StatBonus bonus && have.contains(perk.id())) {
				out.add(bonus.stat(), bonus.amount());
			}
		}
		return out;
	}

	/** What the XP of {@code skill} is multiplied by: 1.05 for each +5% node, one after the other. */
	public static double xpFactor(ServerPlayer player, Skill skill) {
		double factor = 1;
		Set<String> have = Research.data(player).perks;
		if (have.isEmpty()) {
			return factor;
		}
		for (ResearchPerk perk : PERKS.values()) {
			if (perk.effect() instanceof SkillXp xp && xp.skill() == skill && have.contains(perk.id())) {
				factor *= 1 + xp.percent() / 100;
			}
		}
		return factor;
	}
}
