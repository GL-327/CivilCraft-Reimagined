package com.civilcraft.stats;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.hud.TabMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.level.PlayerLevels;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.stats.damage.CombatMath;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

/** Every stat a player has, what it does and where each point of it comes from. {@code /stats}, or from the hub. */
public final class StatsMenu extends Menu {
	private record Row(Stat stat, Item icon, String what) {
	}

	private static final List<Row> COMBAT = List.of(
		new Row(Stat.HEALTH, Items.GOLDEN_APPLE, "How much you can take before you go down."),
		new Row(Stat.DEFENSE, Items.IRON_CHESTPLATE, "Cuts the damage of every hit. 100 Defense halves it."),
		new Row(Stat.DAMAGE, Items.IRON_SWORD, "What your weapon brings to a hit before anything else."),
		new Row(Stat.STRENGTH, Items.BLAZE_POWDER, "Each point adds 1% to melee and bow hits."),
		new Row(Stat.CRIT_CHANCE, Items.SPYGLASS, "The chance a hit lands as a critical one."),
		new Row(Stat.CRIT_DAMAGE, Items.FLINT, "How much harder a critical hit lands."),
		new Row(Stat.FEROCITY, Items.SHEARS, "Every 100 is one more strike on each hit. The rest is a chance of one."));
	private static final List<Row> UTILITY = List.of(
		new Row(Stat.INTELLIGENCE, Items.LAPIS_LAZULI, "Raises your mana pool and the power of abilities that scale with it."),
		new Row(Stat.ABILITY_DAMAGE, Items.ENCHANTED_BOOK, "A flat percentage on top of every ability's damage."),
		new Row(Stat.HEALTH_REGEN, Items.GLISTERING_MELON_SLICE, "Healing on top of the usual. Every 100 doubles it."),
		new Row(Stat.ATTACK_SPEED, Items.CLOCK, "Shortens the wait between full strength swings."),
		new Row(Stat.SPEED, Items.SUGAR, "How fast you walk. 100 is the usual pace."),
		new Row(Stat.MAGIC_FIND, Items.AMETHYST_SHARD, "Better odds on rare drops."),
		new Row(Stat.SKILL_WISDOM, Items.EXPERIENCE_BOTTLE, "Each point adds 1% to the XP every skill gains."));
	private static final List<Row> GATHERING = List.of(
		new Row(Stat.MINING_SPEED, Items.IRON_PICKAXE, "How fast you break blocks."),
		new Row(Stat.MINING_FORTUNE, Items.RAW_GOLD, "Each 100 is one more drop from ore. The rest is a chance of one."),
		new Row(Stat.FARMING_FORTUNE, Items.WHEAT, "Extra drops from crops, the same way."),
		new Row(Stat.FORAGING_FORTUNE, Items.OAK_LOG, "Extra drops from logs, the same way."),
		new Row(Stat.FISHING_SPEED, Items.FISHING_ROD, "Shortens the wait for a bite."),
		new Row(Stat.SEA_CREATURE_CHANCE, Items.PRISMARINE_CRYSTALS, "The chance a catch is a creature instead of a fish."));

	/** Readable names for the classes that register stat sources. Anything not here shows its class name. */
	private static final Map<String, String> SOURCES = Map.ofEntries(
		Map.entry("Equipment", "Gear"), Map.entry("Damage", "Vanilla armour"), Map.entry("Skills", "Skills"),
		Map.entry("SkillStats", "Skills"), Map.entry("Pets", "Pet"), Map.entry("Relics", "Relics"),
		Map.entry("Bestiary", "Bestiary"), Map.entry("ChipBuffs", "Chip upgrades"), Map.entry("Buffs", "Active buffs"),
		Map.entry("ArmorEnchants", "Armour enchants"), Map.entry("VanillaEnchants", "Enchants"),
		Map.entry("Perks", "Settlement"), Map.entry("Politics", "Laws in force"), Map.entry("WorldEffects", "World crisis"),
		Map.entry("Seasons", "Season"), Map.entry("StarterAbilities", "Starter kit"), Map.entry("LivingStone", "Living Stone"),
		Map.entry("Wings", "Wings"), Map.entry("PiglinGear", "Bounty gear"));

	private StatsMenu(ServerPlayer player) {
		super(player, "&8Your stats", 6);
	}

	/** A stat with its sign, its name and what the player has of it. */
	private static String cell(ServerPlayer player, Stat stat) {
		return stat.code() + stat.symbol() + " " + stat.displayName() + " &f" + stat.format(PlayerStats.get(player, stat));
	}

	public static void init() {
		Sidebar.addGap(18);
		Sidebar.addLine(23, player -> Txt.of(Stat.HEALTH.code() + Stat.HEALTH.symbol() + " Health &f" + Txt.compact(Math.ceil(Vitals.hp(player))) + "&7/&f"
			+ Txt.compact(Vitals.maxHp(player)) + "  " + cell(player, Stat.DEFENSE)));
		Sidebar.addLine(24, player -> Txt.of(cell(player, Stat.DAMAGE) + "  " + cell(player, Stat.STRENGTH)));
		Sidebar.addDetail(25, player -> Txt.of(cell(player, Stat.CRIT_CHANCE) + "  " + cell(player, Stat.CRIT_DAMAGE)));
		Sidebar.addDetail(26, player -> Txt.of(cell(player, Stat.SPEED) + "  " + cell(player, Stat.INTELLIGENCE)));
		Sidebar.addDetail(27, player -> {
			double levels = 0;
			for (Skill skill : Skill.values()) {
				levels += Skills.level(player, skill);
			}
			return Txt.of("&7Skill average &f" + String.format(Locale.ROOT, "%.1f", levels / Skill.values().length));
		});
		TabMenu.addHeader(10, player -> {
			List<String> cells = new ArrayList<>();
			for (Stat stat : Stat.values()) {
				cells.add(cell(player, stat));
			}
			List<String> lines = new ArrayList<>();
			lines.add("&6Your stats");
			lines.addAll(TabMenu.columns(cells, 3));
			return lines;
		});
		TabMenu.addHeader(20, player -> {
			List<String> cells = new ArrayList<>();
			for (Skill skill : Skill.values()) {
				cells.add("&7" + skill.displayName + " &f" + Skills.level(player, skill));
			}
			List<String> lines = new ArrayList<>();
			lines.add("&6Your skills");
			lines.addAll(TabMenu.columns(cells, 4));
			return lines;
		});
		MainMenu.add(5, Icon.of(Items.PAPER).name("&6Your stats").lore("&7Every stat you have", "&7and where it comes from"), StatsMenu::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
			dispatcher.register(Commands.literal("stats").executes(context -> {
				open(context.getSource().getPlayerOrException());
				return 1;
			})));
	}

	public static void open(ServerPlayer player) {
		new StatsMenu(player).open();
	}

	@Override
	protected void draw() {
		autoRefresh(20);
		StatMap total = PlayerStats.of(player);
		Map<String, StatMap> from = PlayerStats.breakdown(player);
		set(4, summary(total));
		lay(10, COMBAT, total, from);
		lay(19, UTILITY, total, from);
		lay(28, GATHERING, total, from);
		set(37, Icon.of(Items.BOOK).name("&eHow a hit is worked out").lore(
			"&7(5 + &cDamage&7) x (1 + &cStrength&7 / 100)",
			"&7x (1 + &9Crit Damage&7 / 100) on a crit",
			"&7then cut by the target's &aDefense&7.",
			"",
			"&7Abilities use their own base damage",
			"&7x (1 + &bIntelligence&7 / 100 x scaling)",
			"&7x (1 + &dAbility Damage&7 / 100)."));
	}

	private void lay(int first, List<Row> rows, StatMap total, Map<String, StatMap> from) {
		for (int i = 0; i < rows.size(); i++) {
			set(first + i, icon(rows.get(i), total, from));
		}
	}

	private Icon summary(StatMap total) {
		ItemStack head = new ItemStack(Items.PLAYER_HEAD);
		head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
		double hp = total.get(Stat.HEALTH);
		double defense = total.get(Stat.DEFENSE);
		// What it takes to bring you down from full, with your Defense counted.
		double effective = hp * (100 + Math.max(0, defense)) / 100;
		double hit = CombatMath.melee(total.get(Stat.DAMAGE), total.get(Stat.STRENGTH), false, 0);
		double crit = CombatMath.melee(total.get(Stat.DAMAGE), total.get(Stat.STRENGTH), true, total.get(Stat.CRIT_DAMAGE));
		return Icon.of(head).name("&f" + player.getName().getString() + " &8| &eFile level " + PlayerLevels.level(player)).lore(
			line(Stat.HEALTH, total), line(Stat.DEFENSE, total), line(Stat.INTELLIGENCE, total),
			"",
			"&7Effective health: " + Stat.HEALTH.code() + Txt.num(Math.round(effective)),
			"&7A plain hit: &c" + Txt.num(Math.round(hit)) + " &8| &7a crit: &9" + Txt.num(Math.round(crit)),
			"&7Mana: &b" + Txt.num(Math.floor(Mana.current(player))) + "&7/&b" + Txt.num(Mana.max(player)));
	}

	private static String line(Stat stat, StatMap total) {
		return stat.code() + stat.symbol() + " " + stat.displayName() + " &f" + value(stat, total.get(stat));
	}

	private static String value(Stat stat, double amount) {
		return Txt.num(Math.round(amount * 10) / 10.0) + (stat.percent() ? "%" : "");
	}

	private static Icon icon(Row row, StatMap total, Map<String, StatMap> from) {
		Stat stat = row.stat;
		List<String> lore = new ArrayList<>();
		lore.add("&7" + row.what);
		lore.add("");
		if (stat.base() != 0) {
			lore.add("&8Everyone starts with " + value(stat, stat.base()));
		}
		boolean any = false;
		for (Map.Entry<String, StatMap> entry : from.entrySet()) {
			double amount = entry.getValue().get(stat);
			if (Math.abs(amount) < 0.05) {
				continue;
			}
			if (!any) {
				lore.add("&7Where it comes from:");
				any = true;
			}
			lore.add((amount > 0 ? "&a+" : "&c") + value(stat, amount) + " &7" + SOURCES.getOrDefault(entry.getKey(), entry.getKey()));
		}
		if (!any) {
			lore.add("&8Nothing adds to it yet.");
		}
		return Icon.of(row.icon).name(stat.code() + stat.symbol() + " " + stat.displayName() + " &f" + value(stat, total.get(stat))).lore(lore);
	}
}
