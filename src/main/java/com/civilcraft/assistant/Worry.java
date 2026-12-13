package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * M.I.C.A fusses. She is overprotective of her player and she sees what is around them, so she speaks up without being asked:
 * when they are badly hurt, when something hostile is behind them, when they have gone too long without eating and when the
 * night is coming in on them out in the open. Each kind of worry has its own pause, so she does not nag. She keeps quiet with
 * tips off, during a restart and while Drius is listening.
 */
final class Worry {
	/** What she can worry about. */
	enum Kind {
		HURT, BEHIND, HUNGER, DUSK,
		/** What killed them last time is near again. She checks for it only when nothing worse is on. */
		GRUDGE
	}

	/** Below this share of their health she speaks up. */
	static final float HURT = 0.3f;
	static final long GAP_TICKS = 180 * 20;
	static final long BEHIND_GAP_TICKS = 75 * 20;
	static final long HUNGER_GAP_TICKS = 300 * 20;
	/** Longer than a night, so she says it once an evening. */
	static final long DUSK_GAP_TICKS = 900 * 20;
	/** At this much food or less she tells them to eat. */
	static final int FAMISHED = 4;
	static final List<String> LINES = List.of(
		"You're hurt, {name}. Please eat something. For me.",
		"That was too close, {name}. Get somewhere safe and catch your breath.",
		"I don't like how low that is. Step back for a moment, please.",
		"Careful, {name}. I can feel your heart going from in here.",
		"Enough for now. Sit down and eat, then we go again. I'll keep watch.");
	static final List<String> BEHIND_LINES = List.of(
		"Behind you, {name}! {Threat}.",
		"{name}, turn around. There is {threat} right behind you.",
		"Something is behind you, {name}. {Threat}. Move.");
	static final List<String> HUNGER_LINES = List.of(
		"You haven't eaten, {name}. Please eat something before you do anything else.",
		"{name}, you are running on nothing. Food first, then the rest.");
	static final List<String> DUSK_LINES = List.of(
		"It's getting dark, {name}. Let's get somewhere with light before the night comes in.",
		"The sun is going, {name}. I'd like you indoors or by a fire before it is gone.");
	/** She steps out for this: a hand on her chest and worry on her face. */
	static final Direction CONCERN = Direction.of("worried", "chest", null, "sweat", Direction.Place.OUT);
	static final Direction ALARM = Direction.of("surprised", "chest", "hop", "exclaim", Direction.Place.OUT);
	static final Direction GENTLE = Direction.of("worried", "clasp", null, null, null);
	/** After any of these she waits this long before a grudge, so two warnings do not come on top of each other. */
	static final long QUIET_TICKS = 100;
	private static final int SCAN_TICKS = 20;
	/** She looks for a grudge every this many scans, every five seconds. */
	static final int GRUDGE_SCANS = 5;

	private static final Map<UUID, EnumMap<Kind, Long>> LAST = new HashMap<>();
	/** The line each player last heard from each set of her lines, so the same one never comes twice running. */
	private static final Map<UUID, Map<Object, Integer>> USED = new HashMap<>();

	private Worry() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(SCAN_TICKS, Worry::scan));
		// The pauses, the grudge's among them, are kept until the server stops, so a relog does not bring a warning straight back.
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			LAST.clear();
			USED.clear();
		});
	}

	/** Which of {@code size} lines to say, from a roll, never {@code last} again unless there is only one. A {@code last} of -1 is none yet. */
	static int next(int size, int last, int roll) {
		if (size <= 1) {
			return 0;
		}
		if (last < 0 || last >= size) {
			return Math.floorMod(roll, size);
		}
		int pick = Math.floorMod(roll, size - 1);
		return pick >= last ? pick + 1 : pick;
	}

	/** A line from this set for this player that is not the one they heard from it last. Server thread only. */
	static int fresh(UUID player, Object set, int size) {
		Map<Object, Integer> used = USED.computeIfAbsent(player, id -> new HashMap<>());
		int pick = next(size, used.getOrDefault(set, -1), ThreadLocalRandom.current().nextInt(Math.max(1, size)));
		used.put(set, pick);
		return pick;
	}

	/** True when a living player is badly hurt and she has not said so lately. {@code last} is null when she has not spoken this session. */
	static boolean due(float health, float max, long now, Long last) {
		return max > 0 && health > 0 && health / max < HURT && rested(now, last, GAP_TICKS);
	}

	/** True once {@code gap} ticks have passed since she last said this kind of thing, or if she never has. */
	static boolean rested(long now, Long last, long gap) {
		return last == null || now - last >= gap;
	}

	static String line(String name, int pick) {
		return LINES.get(Math.floorMod(pick, LINES.size())).replace("{name}", name);
	}

	/** One of her lines with the player's name and, where the line has a place for it, what she is warning them of. */
	static String line(List<String> lines, String name, String threat, int pick) {
		String capital = threat.isEmpty() ? threat : threat.substring(0, 1).toUpperCase(Locale.ROOT) + threat.substring(1);
		return lines.get(Math.floorMod(pick, lines.size())).replace("{name}", name).replace("{Threat}", capital).replace("{threat}", threat);
	}

	/**
	 * What she should speak up about, or null. The first that applies wins: something behind them, then a bad wound, then hunger,
	 * then the night coming in while they are out in the open.
	 */
	static Kind worst(Surroundings.View view, long now, Map<Kind, Long> last) {
		if (!view.behind().isEmpty() && rested(now, last.get(Kind.BEHIND), BEHIND_GAP_TICKS)) {
			return Kind.BEHIND;
		}
		if (due(view.health(), view.maxHealth(), now, last.get(Kind.HURT))) {
			return Kind.HURT;
		}
		if (view.food() <= FAMISHED && rested(now, last.get(Kind.HUNGER), HUNGER_GAP_TICKS)) {
			return Kind.HUNGER;
		}
		if (view.hour().equals("sunset") && view.sky() && rested(now, last.get(Kind.DUSK), DUSK_GAP_TICKS)) {
			return Kind.DUSK;
		}
		return null;
	}

	/** True on the scans she looks around for a grudge on: one in every few, as it means going through everything near. */
	static boolean grudgeScan(long now) {
		return now / SCAN_TICKS % GRUDGE_SCANS == 0;
	}

	/** True when she has said none of these things in the last {@code gap} ticks. */
	static boolean quiet(long now, Map<Kind, Long> last, long gap) {
		for (Long at : last.values()) {
			if (!rested(now, at, gap)) {
				return false;
			}
		}
		return true;
	}

	private static void scan() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!Rest.awake(player) || player.isCreative() || player.isSpectator() || !player.isAlive()) {
				continue;
			}
			if (!Tips.enabled(player) || Reboot.active(player) || Assistant.silenced(player)) {
				continue;
			}
			EnumMap<Kind, Long> last = LAST.computeIfAbsent(player.getUUID(), id -> new EnumMap<>(Kind.class));
			Surroundings.View view = Surroundings.of(player);
			long now = Tasks.tick();
			Kind kind = worst(view, now, last);
			if (kind == null) {
				// Nothing worse on: what killed them last time, if it is near again.
				if (rested(now, last.get(Kind.GRUDGE), Grudges.GAP_TICKS) && quiet(now, last, QUIET_TICKS) && grudgeScan(now)) {
					Grudges.Sighting seen = Grudges.near(player);
					if (seen != null) {
						last.put(Kind.GRUDGE, now);
						List<String> lines = Grudges.nearLines(seen.kind());
						Assistant.say(player, seen.line(fresh(player.getUUID(), lines, lines.size()), player.getPlainTextName()), ALARM);
					}
				}
				continue;
			}
			last.put(kind, now);
			String name = player.getPlainTextName();
			UUID who = player.getUUID();
			switch (kind) {
				case BEHIND -> Assistant.say(player, line(BEHIND_LINES, name, Surroundings.counted(view.behind(), 1), fresh(who, BEHIND_LINES, BEHIND_LINES.size())), ALARM);
				case HURT -> Assistant.say(player, line(name, fresh(who, LINES, LINES.size())), CONCERN);
				case HUNGER -> Assistant.say(player, line(HUNGER_LINES, name, "", fresh(who, HUNGER_LINES, HUNGER_LINES.size())), CONCERN);
				case DUSK -> Assistant.say(player, line(DUSK_LINES, name, "", fresh(who, DUSK_LINES, DUSK_LINES.size())), GENTLE);
			}
		}
	}
}
