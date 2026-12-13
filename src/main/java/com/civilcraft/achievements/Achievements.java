package com.civilcraft.achievements;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.gather.Fishing;
import com.civilcraft.gather.GatherBlocks;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.Crafted;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Sfx;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Sidequests and Milestones that grant permanent passive stat buffs (e.g. mine 100 ores for +5 Mining Speed
 * permanently, slay 100 mobs for +15 Health permanently, etc.). Tracked automatically across gathering, combat,
 * fishing, crafting and daily quests.
 */
public final class Achievements {
	public enum Category {
		MINING("Mining", Items.IRON_PICKAXE),
		COMBAT("Combat", Items.IRON_SWORD),
		FARMING("Farming", Items.WHEAT),
		FORAGING("Foraging", Items.OAK_LOG),
		FISHING("Fishing", Items.FISHING_ROD),
		CRAFTING("Crafting & Quests", Items.CRAFTING_TABLE);

		public final String label;
		public final Item icon;

		Category(String label, Item icon) {
			this.label = label;
			this.icon = icon;
		}
	}

	public record Milestone(String id, Category category, String title, String metric, long target, Stat stat, double amount, String desc) {
	}

	public static final class Data {
		public Map<String, Long> counters = new HashMap<>();
		public Set<String> completed = new LinkedHashSet<>();
	}

	private static final ProfileKey<Data> KEY = ProfileKey.of("achievements", Data.class, Data::new);

	public static final List<Milestone> ALL = List.of(
		// Mining (starts right with the classic Mine 100 ores -> +5 Mining Speed permanently!)
		new Milestone("ores_100", Category.MINING, "First Vein", "ores_mined", 100, Stat.MINING_SPEED, 5, "Mine 100 ores"),
		new Milestone("ores_500", Category.MINING, "Steady Pick", "ores_mined", 500, Stat.MINING_SPEED, 10, "Mine 500 ores"),
		new Milestone("ores_2000", Category.MINING, "Deep Prospector", "ores_mined", 2_000, Stat.MINING_FORTUNE, 12, "Mine 2,000 ores"),
		new Milestone("ores_5000", Category.MINING, "Master Delver", "ores_mined", 5_000, Stat.MINING_SPEED, 20, "Mine 5,000 ores"),
		new Milestone("stone_500", Category.MINING, "Quarry Hand", "mining_blocks", 500, Stat.DEFENSE, 8, "Mine 500 stone or ore blocks"),
		new Milestone("stone_2500", Category.MINING, "Bedrock Breaker", "mining_blocks", 2_500, Stat.MINING_FORTUNE, 10, "Mine 2,500 stone or ore blocks"),

		// Combat
		new Milestone("kills_50", Category.COMBAT, "Field Proven", "mobs_killed", 50, Stat.HEALTH, 15, "Defeat 50 mobs"),
		new Milestone("kills_250", Category.COMBAT, "Battle Hardened", "mobs_killed", 250, Stat.STRENGTH, 8, "Defeat 250 mobs"),
		new Milestone("kills_1000", Category.COMBAT, "Ring Veteran", "mobs_killed", 1_000, Stat.DEFENSE, 15, "Defeat 1,000 mobs"),
		new Milestone("kills_3000", Category.COMBAT, "Apex Slayer", "mobs_killed", 3_000, Stat.CRIT_DAMAGE, 18, "Defeat 3,000 mobs"),
		new Milestone("tiered_10", Category.COMBAT, "Tier Hunter", "tiered_killed", 10, Stat.DEFENSE, 8, "Defeat 10 tiered mobs"),
		new Milestone("tiered_50", Category.COMBAT, "Elite Breaker", "tiered_killed", 50, Stat.STRENGTH, 12, "Defeat 50 tiered mobs"),
		new Milestone("tiered_200", Category.COMBAT, "Mythic Stalker", "tiered_killed", 200, Stat.MAGIC_FIND, 8, "Defeat 200 tiered mobs"),
		new Milestone("tiered_500", Category.COMBAT, "Ring Warden", "tiered_killed", 500, Stat.FEROCITY, 8, "Defeat 500 tiered mobs"),

		// Farming
		new Milestone("crops_100", Category.FARMING, "Green Thumb", "crops_harvested", 100, Stat.FARMING_FORTUNE, 6, "Harvest 100 mature crops"),
		new Milestone("crops_500", Category.FARMING, "Field Steward", "crops_harvested", 500, Stat.HEALTH, 20, "Harvest 500 mature crops"),
		new Milestone("crops_2000", Category.FARMING, "Harvest Master", "crops_harvested", 2_000, Stat.FARMING_FORTUNE, 14, "Harvest 2,000 mature crops"),
		new Milestone("crops_5000", Category.FARMING, "Golden Granary", "crops_harvested", 5_000, Stat.HEALTH_REGEN, 10, "Harvest 5,000 mature crops"),

		// Foraging
		new Milestone("logs_100", Category.FORAGING, "Timber Runner", "logs_chopped", 100, Stat.FORAGING_FORTUNE, 6, "Chop 100 natural logs"),
		new Milestone("logs_500", Category.FORAGING, "Canopy Cutter", "logs_chopped", 500, Stat.SPEED, 6, "Chop 500 natural logs"),
		new Milestone("logs_2000", Category.FORAGING, "Old Growth", "logs_chopped", 2_000, Stat.FORAGING_FORTUNE, 14, "Chop 2,000 natural logs"),
		new Milestone("logs_5000", Category.FORAGING, "Forest Stride", "logs_chopped", 5_000, Stat.STRENGTH, 12, "Chop 5,000 natural logs"),

		// Fishing
		new Milestone("fish_25", Category.FISHING, "First Line", "fish_caught", 25, Stat.FISHING_SPEED, 8, "Land 25 catches"),
		new Milestone("fish_150", Category.FISHING, "Deep Angler", "fish_caught", 150, Stat.FISHING_SPEED, 14, "Land 150 catches"),
		new Milestone("fish_500", Category.FISHING, "Tide Watcher", "fish_caught", 500, Stat.SEA_CREATURE_CHANCE, 3, "Land 500 catches"),
		new Milestone("fish_1200", Category.FISHING, "Abyssal Caster", "fish_caught", 1_200, Stat.MAGIC_FIND, 6, "Land 1,200 catches"),

		// Crafting & Daily Quests
		new Milestone("craft_15", Category.CRAFTING, "Bench Hand", "items_crafted", 15, Stat.INTELLIGENCE, 15, "Craft 15 custom items"),
		new Milestone("craft_75", Category.CRAFTING, "Site Artisan", "items_crafted", 75, Stat.HEALTH_REGEN, 6, "Craft 75 custom items"),
		new Milestone("craft_250", Category.CRAFTING, "Master Wright", "items_crafted", 250, Stat.INTELLIGENCE, 35, "Craft 250 custom items"),
		new Milestone("daily_3", Category.CRAFTING, "Reliable Hand", "daily_quests", 3, Stat.HEALTH, 25, "Complete 3 Daily Quests"),
		new Milestone("daily_15", Category.CRAFTING, "Contract Regular", "daily_quests", 15, Stat.SPEED, 8, "Complete 15 Daily Quests"),
		new Milestone("daily_50", Category.CRAFTING, "Capitol Pillar", "daily_quests", 50, Stat.MAGIC_FIND, 10, "Complete 50 Daily Quests")
	);

	private Achievements() {
	}

	public static void init() {
		PlayerStats.addSource((player, out) -> out.addAll(bonusesFor(Profiles.of(player).get(KEY))));

		Gathering.HARVEST.register(harvest -> {
			ServerPlayer p = harvest.player();
			if (harvest.kind() == Gathering.Kind.MINING) {
				add(p, "mining_blocks", 1);
				if (GatherBlocks.isOre(harvest.state())) {
					add(p, "ores_mined", 1);
				}
			} else if (harvest.kind() == Gathering.Kind.FARMING) {
				add(p, "crops_harvested", 1);
			} else if (harvest.kind() == Gathering.Kind.FORAGING) {
				add(p, "logs_chopped", 1);
			}
		});
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (killer == null) {
				return;
			}
			add(killer, "mobs_killed", 1);
			if (mob instanceof Enemy && profile.tier() > 0) {
				add(killer, "tiered_killed", 1);
			}
		});
		Fishing.CATCH.register(fish -> add(fish.player(), "fish_caught", 1));
		Crafted.EVENT.register((player, itemId, count) -> add(player, "items_crafted", Math.max(1, count)));

		MainMenu.add(21, Icon.of(Items.NETHER_STAR).name("&6Sidequests & Buffs &7(/sidequests)")
			.lore("&7Permanent stat upgrades for hitting", "&7mining, combat and gathering goals!"), Achievements::openMenu);
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
			for (String cmd : new String[] {"achievements", "sidequests", "milestones"}) {
				dispatcher.register(Commands.literal(cmd).executes(ctx -> {
					openMenu(ctx.getSource().getPlayerOrException());
					return 1;
				}));
			}
		});
	}

	public static void onDailyQuestCompleted(ServerPlayer player) {
		add(player, "daily_quests", 1);
	}

	public static void add(ServerPlayer player, String metric, long delta) {
		if (delta <= 0) {
			return;
		}
		Data data = Profiles.of(player).get(KEY);
		long total = data.counters.merge(metric, delta, Long::sum);
		boolean unlockedAny = false;
		for (Milestone m : ALL) {
			if (m.metric().equals(metric) && total >= m.target() && data.completed.add(m.id())) {
				unlockedAny = true;
				Txt.send(player, "&6&lMILESTONE UNLOCKED! &f" + m.title() + " &8- &aPermanent +"
					+ m.stat().format(m.amount()) + " " + m.stat().symbol() + " " + m.stat().displayName() + "!");
				Sfx.play(player.level(), player.position(), SoundEvents.PLAYER_LEVELUP, 0.7f, 1.4f);
			}
		}
		Profiles.of(player).markDirty();
		if (unlockedAny) {
			PlayerStats.invalidate(player);
		}
	}

	public static StatMap bonusesFor(Data data) {
		StatMap out = new StatMap();
		for (Milestone m : ALL) {
			if (data.completed.contains(m.id())) {
				out.add(m.stat(), m.amount());
			}
		}
		return out;
	}

	public static void openMenu(ServerPlayer player) {
		new AchievementMenu(player).open();
	}

	private static final class AchievementMenu extends PagedMenu<Milestone> {
		AchievementMenu(ServerPlayer player) {
			super(player, "&8Sidequests & Permanent Stat Buffs");
		}

		@Override
		protected List<Milestone> entries() {
			return ALL;
		}

		@Override
		protected List<Tab<Milestone>> tabs() {
			List<Tab<Milestone>> tabs = new ArrayList<>();
			tabs.add(new Tab<>(Icon.of(Items.NETHER_STAR).name("&6All Sidequests"), m -> true));
			for (Category c : Category.values()) {
				tabs.add(new Tab<>(Icon.of(c.icon).name("&e" + c.label), m -> m.category() == c));
			}
			return tabs;
		}

		@Override
		protected int tabSlots() {
			return 1;
		}

		@Override
		protected Icon icon(Milestone m) {
			Data data = Profiles.of(player).get(KEY);
			long have = Math.min(m.target(), data.counters.getOrDefault(m.metric(), 0L));
			boolean done = data.completed.contains(m.id());
			int pct = (int) Math.min(100, Math.round(have * 100.0 / Math.max(1, m.target())));
			int fill = pct / 5;
			String bar = "&a" + "|".repeat(fill) + "&8" + "|".repeat(20 - fill);
			Icon icon = Icon.of(done ? Items.EMERALD : m.category().icon)
				.name((done ? "&a✔ " : "&e") + m.title())
				.lore(
					"&7Goal: &f" + m.desc(),
					"&7Progress: &f" + Txt.num(have) + "&7/&f" + Txt.num(m.target()) + " &8(" + pct + "%)",
					bar,
					"",
					"&7Permanent Reward:",
					" &a+" + m.stat().format(m.amount()) + " " + m.stat().symbol() + " " + m.stat().displayName(),
					"",
					done ? "&aActive permanently!" : "&7Keep going to unlock");
			return done ? icon.glint() : icon;
		}

		@Override
		protected void clicked(Milestone entry, ClickType click) {
		}

		@Override
		protected void draw() {
			super.draw();
			Data data = Profiles.of(player).get(KEY);
			StatMap totals = bonusesFor(data);
			List<String> summary = new ArrayList<>();
			summary.add("&7Completed: &a" + data.completed.size() + "&7/&f" + ALL.size());
			summary.add("");
			if (totals.isEmpty()) {
				summary.add("&8Complete milestones to earn");
				summary.add("&8permanent stat bonuses!");
			} else {
				summary.add("&7Total Permanent Bonuses:");
				totals.forEach((stat, val) -> summary.add(" &a+" + stat.format(val) + " " + stat.symbol() + " " + stat.displayName()));
			}
			set(4, Icon.of(Items.BOOK).name("&6Your Permanent Buffs").lore(summary));
		}
	}
}
