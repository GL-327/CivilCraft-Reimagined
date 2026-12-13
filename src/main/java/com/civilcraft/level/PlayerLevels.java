package com.civilcraft.level;

import com.civilcraft.bestiary.Bestiary;
import com.civilcraft.bestiary.BestiaryFamily;
import com.civilcraft.collections.Collecting;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Family;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.Vitals;
import com.civilcraft.vfx.Sfx;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.FixedFormat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

/**
 * Each player's file level: one number from their skills, collections, bestiary and slayer levels. It is saved with
 * the profile, shown beside their name in the player list and read by mobs as they spawn near them.
 */
public final class PlayerLevels {
	public static class Data {
		/** 0 until the first count, so a file that already had work in it is not announced as a level up. */
		public int level;
		public int points;
	}

	static final String COLOUR = "&#8fb3c9";
	private static final ProfileKey<Data> DATA = ProfileKey.of("file_level", Data.class, Data::new);
	private static final int PERIOD = 40;
	private static final String OBJECTIVE = "cc_file_level";
	private static final String PLATE = "cc_plate";
	private static final int PLATE_PERIOD = 5;
	/** What each player's plate last said, so the scoreboard is only touched when it changes. */
	private static final Map<UUID, String> PLATES = new HashMap<>();

	private PlayerLevels() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			PLATES.clear();
			Tasks.every(PERIOD, PlayerLevels::tick);
			Tasks.every(PLATE_PERIOD, PlayerLevels::plates);
		});
		MainMenu.add(11, Icon.of(Items.WRITTEN_BOOK).name(COLOUR + "File level").lore("&7Your level and what", "&7it is made of"),
			LevelMenu::open);
		MainMenu.addSummary(player -> "&7File level " + COLOUR + level(player));
		Sidebar.addLine(19, player -> Txt.of("&7File level " + COLOUR + level(player)));
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
			dispatcher.register(Commands.literal("level").executes(context -> {
				LevelMenu.open(context.getSource().getPlayerOrException());
				return 1;
			})));
	}

	/** The saved file level; 1 until it has been counted. */
	public static int level(ServerPlayer player) {
		return Math.max(1, Profiles.of(player).get(DATA).level);
	}

	/** Counts the points afresh from the player's skills, collections, bestiary and slayer levels. */
	public static LevelMath.Breakdown breakdown(ServerPlayer player) {
		int skills = 0;
		for (Skill skill : Skill.values()) {
			skills += Skills.level(player, skill) - 1;
		}
		int bestiary = 0;
		for (BestiaryFamily family : BestiaryFamily.values()) {
			bestiary += Bestiary.tier(player, family);
		}
		int slayer = 0;
		for (Family family : Family.values()) {
			slayer += Slayers.level(player.getUUID(), family);
		}
		return LevelMath.breakdown(skills, Collecting.totalTiers(player), bestiary, slayer);
	}

	private static void tick() {
		Scoreboard board = Tasks.server().getScoreboard();
		Objective objective = objective(board);
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			int level = update(player);
			ScoreAccess score = board.getOrCreatePlayerScore(player, objective);
			if (score.get() != level) {
				score.set(level);
				score.numberFormatOverride(new FixedFormat(Txt.of("&7Lv " + COLOUR + level)));
			}
		}
	}

	/**
	 * A player's plate, as a mob has one: {@code [Lv 12] ❤ 240/300} under their name for whoever stands near. A player's name
	 * cannot be rewritten the way a mob's is, so the line goes in the slot below it, which is only taken when nothing else is there.
	 */
	private static void plates() {
		Scoreboard board = Tasks.server().getScoreboard();
		Objective objective = board.getObjective(PLATE);
		if (objective == null) {
			objective = board.addObjective(PLATE, ObjectiveCriteria.DUMMY, Component.empty(), ObjectiveCriteria.RenderType.INTEGER, false, null);
		}
		if (board.getDisplayObjective(DisplaySlot.BELOW_NAME) == null) {
			board.setDisplayObjective(DisplaySlot.BELOW_NAME, objective);
		}
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			double hp = player.isAlive() ? Math.ceil(Vitals.hp(player)) : 0;
			String text = "&8[&7Lv " + level(player) + "&8] " + Stat.HEALTH.code() + Stat.HEALTH.symbol() + " &f" + Txt.compact(hp) + "&7/&f" + Txt.compact(Vitals.maxHp(player));
			if (!text.equals(PLATES.put(player.getUUID(), text))) {
				ScoreAccess score = board.getOrCreatePlayerScore(player, objective);
				score.set((int) hp);
				score.numberFormatOverride(new FixedFormat(Txt.of(text)));
			}
		}
	}

	/** Recounts and saves the level, announcing a rise; returns the level. */
	private static int update(ServerPlayer player) {
		LevelMath.Breakdown now = breakdown(player);
		Data data = Profiles.of(player).get(DATA);
		int level = now.level();
		if (data.points == now.total() && data.level == level) {
			return level;
		}
		if (data.level > 0 && level > data.level) {
			Txt.send(player, "&7File level " + COLOUR + level + "&7. Mobs that spawn near you are matched to it.");
			Sfx.playTo(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 0.9f);
		}
		data.level = level;
		data.points = now.total();
		Profiles.of(player).markDirty();
		return level;
	}

	/** The player list column; it is only put in the list slot when nothing else is there. */
	private static Objective objective(Scoreboard board) {
		Objective objective = board.getObjective(OBJECTIVE);
		if (objective == null) {
			objective = board.addObjective(OBJECTIVE, ObjectiveCriteria.DUMMY, Txt.of("File level"), ObjectiveCriteria.RenderType.INTEGER, false, null);
		}
		if (board.getDisplayObjective(DisplaySlot.LIST) == null) {
			board.setDisplayObjective(DisplaySlot.LIST, objective);
		}
		return objective;
	}
}
