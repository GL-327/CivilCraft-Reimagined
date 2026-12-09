package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.skills.SkillMath;
import com.civilcraft.skills.Skills;
import com.civilcraft.world.boss.WorldBossFight;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * She celebrates: a skill level, a slayer boss put back in its box, a world boss down. A small thing gets a smile and a nod from
 * wherever she is, a bigger one has her step out and hop, and a big one has her out twirling. Things that come together, such as
 * a slayer boss and the combat level it brings, are gathered for a moment and only the biggest is cheered.
 */
public final class Cheer {
	/** How big a thing it is. */
	enum Size {
		SMALL, MEDIUM, BIG
	}

	/** She waits this long for anything else that comes with it, and cheers only the biggest. */
	static final int GATHER_TICKS = 10;
	/** At most one cheer of this size in this long. A big one always gets its cheer. */
	static final long SMALL_GAP_TICKS = 60 * 20;
	static final long MEDIUM_GAP_TICKS = 20 * 20;
	/** What she said for a slayer boss before she cheered, and still says when she does not. */
	static final String LOGGED = "Got it. Back in its box and logged.";

	static final List<String> SKILL_SMALL = List.of(
		"{Skill} {level}. Look at you, {name}.",
		"Another {skill} level. I'm keeping count, you know.",
		"{Skill} {level}! I knew you had it in you.",
		"Mm, {skill} {level}. You're getting good at this.");
	static final List<String> SKILL_MEDIUM = List.of(
		"{Skill} {level}, {name}! That one comes with a perk. Go and pick it in /skills.",
		"{Skill} {level}! There's a perk waiting for you in /skills. I'm so pleased.",
		"Look at that. {Skill} {level}. A perk is yours in /skills, {name}.");
	static final List<String> SKILL_BIG = List.of(
		"{Skill} {level}. That's as far as it goes, {name}. I'm so proud of you.",
		"You did it. {Skill} {level}, all the way to the top. I watched every bit of it.");
	static final List<String> SLAYER = List.of(
		"Got it! {boss} is back in its box and logged. Nicely fought, {name}.",
		"{boss}, done. Back in its box and logged. That's my {name}.",
		"There. {boss} is logged and boxed. You make it look easy.");
	static final List<String> SLAYER_BIG = List.of(
		"{boss} is down, {name}! Back in its box. I can't stop smiling.",
		"You beat {boss}! Logged and boxed. I knew you would.",
		"{boss}, gone. Do you know how good you are, {name}? I do.");
	static final List<String> WORLD = List.of(
		"{boss} is down! We did it, {name}!",
		"Did you see that? {boss}, gone. I'm so proud of you.",
		"{boss} won't trouble anyone now. That was you, {name}.");

	/** What she is gathering: the line to cheer, a line that must be said either way, and whether the cheer already says it. */
	record Pending(Size size, String line, String fallback, boolean covered) {
		Pending(Size size, String line, String fallback) {
			this(size, line, fallback, true);
		}

		/**
		 * The bigger of the two is kept; of two the same size, the one with a line that must be said, so a slayer boss is not lost
		 * behind the combat level it brought. A line that must be said is kept with whichever wins.
		 */
		Pending with(Pending next) {
			boolean wins = next.size.compareTo(size) > 0 || next.size == size && next.fallback != null;
			String kept = fallback != null ? fallback : next.fallback;
			boolean said = wins ? next.fallback != null || kept == null : fallback != null ? covered : next.fallback == null;
			return new Pending(wins ? next.size : size, wins ? next.line : line, kept, said);
		}

		/** What she says when she cheers: the line, and after it the one that must be said if the line does not say it already. */
		String cheer() {
			return covered || fallback == null ? line : line + " " + fallback;
		}
	}

	private static final Map<UUID, Pending> PENDING = new HashMap<>();
	private static final Map<UUID, Map<Size, Long>> LAST = new HashMap<>();

	private Cheer() {
	}

	static void init() {
		Skills.LEVEL_UP.register((player, skill, from, to) -> skill(player, skill.displayName, from, to));
		BossFight.ENDED.register((fight, defeated) -> {
			if (defeated && fight instanceof WorldBossFight) {
				worldBoss(fight);
			}
		});
		// The pauses are kept until the server stops, so a relog does not bring a cheer straight back.
		ServerPlayerEvents.LEAVE.register(player -> PENDING.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			PENDING.clear();
			LAST.clear();
		});
	}

	/** How big a skill level is: the last one is big, one that comes with a perk, at the levels {@code Perk.MILESTONES} has, is bigger than the rest. */
	static Size skillSize(int from, int to) {
		if (to >= SkillMath.MAX_LEVEL) {
			return Size.BIG;
		}
		return SkillMath.perkBetween(from, to) ? Size.MEDIUM : Size.SMALL;
	}

	/** How big a slayer boss is: the higher tiers are big. */
	static Size slayerSize(int tier) {
		return tier >= 3 ? Size.BIG : Size.MEDIUM;
	}

	/** True when a cheer of this size may come now: big ones always, the others once their pause is over. */
	static boolean due(Size size, long now, Map<Size, Long> last) {
		return switch (size) {
			case BIG -> true;
			case MEDIUM -> Worry.rested(now, last.get(Size.MEDIUM), MEDIUM_GAP_TICKS);
			case SMALL -> Worry.rested(now, last.get(Size.SMALL), SMALL_GAP_TICKS) && Worry.rested(now, last.get(Size.MEDIUM), SMALL_GAP_TICKS);
		};
	}

	/** How she carries it: a nod from where she is, a hop out beside them, or a twirl with a heart over her head. */
	static Direction direction(Size size) {
		return switch (size) {
			case SMALL -> Direction.of("happy", "cheer", "nod", null, null);
			case MEDIUM -> Direction.of("happy", "cheer", "hop", "exclaim", Direction.Place.OUT);
			case BIG -> Direction.of("laugh", "cheer", "twirl", "heart", Direction.Place.OUT);
		};
	}

	static List<String> skillLines(Size size) {
		return switch (size) {
			case SMALL -> SKILL_SMALL;
			case MEDIUM -> SKILL_MEDIUM;
			case BIG -> SKILL_BIG;
		};
	}

	private static boolean may(ServerPlayer player) {
		return Config.get().assistantCheer && Tips.enabled(player) && !Reboot.active(player) && !Assistant.silenced(player);
	}

	private static void skill(ServerPlayer player, String skill, int from, int to) {
		Size size = skillSize(from, to);
		List<String> lines = skillLines(size);
		String name = skill.toLowerCase(Locale.ROOT);
		offer(player, size, Lines.pick(player.getUUID(), lines, "name", player.getPlainTextName(), "skill", name, "level", Integer.toString(to)), null);
	}

	/**
	 * A slayer boss was put back in its box. She cheers it, or says that it is logged as she always did when she is not cheering
	 * just now.
	 */
	public static void slayer(ServerPlayer player, String boss, int tier) {
		Bond.boss(player);
		Size size = slayerSize(tier);
		List<String> lines = size == Size.BIG ? SLAYER_BIG : SLAYER;
		offer(player, size, Lines.pick(player.getUUID(), lines, "name", player.getPlainTextName(), "boss", boss), LOGGED);
	}

	/** Everyone who was there when a world boss went down. */
	private static void worldBoss(BossFight fight) {
		String boss = Mobs.plainName(fight.boss());
		Vec3 centre = fight.centre();
		for (ServerPlayer player : fight.level().players()) {
			double dx = player.getX() - centre.x;
			double dz = player.getZ() - centre.z;
			if (!player.isSpectator() && dx * dx + dz * dz <= WorldBossFight.COUNT_RADIUS * WorldBossFight.COUNT_RADIUS) {
				Bond.boss(player);
				offer(player, Size.BIG, Lines.pick(player.getUUID(), WORLD, "name", player.getPlainTextName(), "boss", boss), null);
			}
		}
	}

	/** Keeps the biggest thing to cheer for a moment, then cheers it. {@code fallback} is said instead when she may not cheer, if there is one. */
	private static void offer(ServerPlayer player, Size size, String line, String fallback) {
		UUID who = player.getUUID();
		if (!may(player)) {
			if (fallback != null) {
				Assistant.say(player, fallback);
			}
			return;
		}
		Pending was = PENDING.get(who);
		if (was != null) {
			// Already gathering: the bigger of the two is kept, and a line that must be said is kept with it.
			PENDING.put(who, was.with(new Pending(size, line, fallback)));
			return;
		}
		PENDING.put(who, new Pending(size, line, fallback));
		Tasks.later(GATHER_TICKS, () -> flush(who));
	}

	private static void flush(UUID who) {
		Pending pending = PENDING.remove(who);
		ServerPlayer player = Tasks.server().getPlayerList().getPlayer(who);
		if (pending == null || player == null) {
			return;
		}
		long now = Tasks.tick();
		Map<Size, Long> last = LAST.computeIfAbsent(who, id -> new HashMap<>());
		if (!may(player) || !due(pending.size(), now, last)) {
			// Too soon for another cheer. Anything that has to be said still is.
			if (pending.fallback() != null) {
				Assistant.say(player, pending.fallback());
			}
			return;
		}
		last.put(pending.size(), now);
		Assistant.say(player, pending.cheer(), direction(pending.size()));
	}
}
