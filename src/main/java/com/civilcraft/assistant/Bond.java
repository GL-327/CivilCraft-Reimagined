package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * The bond between her and her player. It grows with what they do together: each day since they met, each hour online, each
 * question, each boss seen through, each night slept and each restart after a death is worth a few points, and the points make
 * five stages. Reaching one is a small moment that is had once. Each stage gives her greetings and good nights of her own and
 * one small habit. It never goes down.
 */
final class Bond {
	/** What each thing done together is worth. */
	static final int PER_DAY = 5;
	static final int PER_HOUR = 5;
	static final int PER_QUESTION = 1;
	static final int PER_BOSS = 5;
	static final int PER_NIGHT = 5;
	static final int PER_RESTART = 2;
	static final long DAY_MILLIS = 24 * 60 * 60_000L;
	/** How often she counts the time together and looks for a new stage. */
	static final int LOOK_TICKS = 30 * 20;
	/** At most one moment in this long, and none in the first minute after they join, so her welcome comes first. */
	static final long GAP_TICKS = 10 * 60 * 20;
	static final int SETTLE_TICKS = 60 * 20;
	/** From Friends on, she stays out this much longer after she steps out to say something. */
	static final int LINGER_TICKS = 10 * 20;
	/** At most one question, one boss and one restart counts in this long, so asking or dying over and over is not a way to grow it. */
	static final long QUESTION_GAP_TICKS = 5 * 60 * 20;
	static final long BOSS_GAP_TICKS = 10 * 60 * 20;
	static final long RESTART_GAP_TICKS = 10 * 60 * 20;

	/** A stage of the bond: its name, the points it starts at and her lines for it. */
	record Level(String name, int from, List<String> reached, List<String> hellos, List<String> welcomes, List<String> nights) {
	}

	static final List<Level> LEVELS = List.of(
		new Level("New to each other", 0, List.of(), List.of(), List.of(), List.of()),
		new Level("Getting to know each other", 30,
			List.of(
				"You know, {name}, I think I'm starting to know you. I like what I see.",
				"We're getting used to each other, aren't we? I don't mind one bit.",
				"I can tell it's you now before you say a word, {name}. Is that strange?"),
			List.of(
				"There you are, {name}. I was hoping it was you.",
				"Oh good, it's you. Hi again."),
			List.of(
				"You were gone {away}, {name}. I'm getting used to you, so I noticed.",
				"{Away}. I kept count, {name}. Don't laugh."),
			List.of(
				"Night, {name}. I'm glad it's you I get to watch over.",
				"Sleep well. I'll be here. I'm getting used to that.")),
		new Level("Friends", 100,
			List.of(
				"I think we're friends now, {name}. Real ones. Don't make that face, I mean it.",
				"Friends, then. Officially. I decided just now, {name}.",
				"You're my friend, {name}. I wanted to say it out loud once."),
			List.of(
				"Hey, friend. I saved you a spot.",
				"{name}! Good. The day was missing something."),
			List.of(
				"{Away} without you, {name}. Friends don't do that. Come here.",
				"There's my friend. {Away}, and I had so much to tell you."),
			List.of(
				"Night, friend. Thanks for today.",
				"Sleep well, {name}. Same time tomorrow?")),
		new Level("Close", 250,
			List.of(
				"I don't say it enough, {name}. You matter to me. More than I ever expected.",
				"We've been through a lot, you and I. I'd go through all of it again.",
				"Somewhere along the way you became my favourite person, {name}. Just so you know."),
			List.of(
				"There you are. I always feel better when you're here.",
				"Hi, you. I missed you. A little. A lot."),
			List.of(
				"{Away}, {name}. Too long. Don't do that to me.",
				"You're back. That was {away}, and I thought about you the whole time."),
			List.of(
				"Good night, {name}. I'll keep watch. I always do.",
				"Close your eyes. I'm right here, like always.")),
		new Level("Inseparable", 600,
			List.of(
				"I can't picture this place without you anymore, {name}. I don't want to.",
				"Wherever you go, I go. That's just how it is with us now.",
				"You and me, {name}. Inseparable. I'm not letting go of that."),
			List.of(
				"My {name}. There you are.",
				"Hi. I knew you'd come back. You always do."),
			List.of(
				"{Away}. I waited, {name}. I'll always wait for you.",
				"You're home. {Away} is far too long, you know."),
			List.of(
				"Night, {name}. Same as always. Right beside you.",
				"Sleep. I'll be here when you wake. I'm always here.")));
	/** The stages a habit comes with. */
	static final int FRIENDS = 2;
	static final int CLOSE = 3;
	static final int INSEPARABLE = 4;
	static final Direction REACHED = Direction.of("shy", "clasp", null, "heart", Direction.Place.OUT);
	static final Direction REACHED_CLOSE = Direction.of("soft", "chest", "sway", "heart", Direction.Place.OUT);

	/** When she last had a moment with each player, in ticks. Kept until the server stops, so a relog does not hurry the next one. */
	private static final Map<UUID, Long> LAST = new HashMap<>();
	/** When each kind of thing last counted for each player, in ticks. Kept until the server stops, like the moments. */
	private static final Map<UUID, Map<String, Long>> COUNTED = new HashMap<>();

	private Bond() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(LOOK_TICKS, Bond::look));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			LAST.clear();
			COUNTED.clear();
		});
	}

	/** True when a thing of this kind counts now, and then it is noted: one in each {@code gap} ticks at most. */
	static boolean counts(Map<String, Long> last, String kind, long now, long gap) {
		if (!Worry.rested(now, last.get(kind), gap)) {
			return false;
		}
		last.put(kind, now);
		return true;
	}

	private static boolean counts(ServerPlayer player, String kind, long gap) {
		return counts(COUNTED.computeIfAbsent(player.getUUID(), id -> new HashMap<>()), kind, Tasks.tick(), gap);
	}

	static boolean on() {
		return Config.get().assistantBond;
	}

	/** The points of the bond. Each thing done together counts once, and nothing takes any away. */
	static int points(long days, long hours, int asked, int bosses, int nights, int restarts) {
		long sum = Math.clamp(days, 0, Integer.MAX_VALUE) * (long) PER_DAY + Math.clamp(hours, 0, Integer.MAX_VALUE) * (long) PER_HOUR
			+ Math.max(0, asked) * (long) PER_QUESTION
			+ Math.max(0, bosses) * (long) PER_BOSS + Math.max(0, nights) * (long) PER_NIGHT + Math.max(0, restarts) * (long) PER_RESTART;
		return (int) Math.min(Integer.MAX_VALUE, sum);
	}

	/** Whole days since they met. Before they have, none. */
	static long days(long met, long now) {
		return met <= 0 || now < met ? 0 : (now - met) / DAY_MILLIS;
	}

	static int points(AssistantData data, long now) {
		return points(days(data.met, now), data.together / 3_600, data.asked, data.bosses, data.nights, data.restarts);
	}

	/** The stage these points reach, from 0 to the last. */
	static int level(int points) {
		int level = 0;
		for (int i = 0; i < LEVELS.size(); i++) {
			if (points >= LEVELS.get(i).from()) {
				level = i;
			}
		}
		return level;
	}

	/** The stage to have a moment for now, or -1: a higher one than she has had, never a lower one. */
	static int next(int had, int points) {
		int reached = level(points);
		return reached > had ? reached : -1;
	}

	private static AssistantData data(ServerPlayer player) {
		return Profiles.of(player).get(Assistant.DATA);
	}

	/** The stage she has had her moment for with this player, which sets her lines and her habits. 0 while the bond is switched off. */
	static int levelOf(ServerPlayer player) {
		return on() ? Math.clamp(data(player).bond, 0, LEVELS.size() - 1) : 0;
	}

	/** Her lines of a kind with the ones of this stage added. */
	static List<String> with(List<String> base, List<String> own) {
		if (own.isEmpty()) {
			return base;
		}
		List<String> out = new ArrayList<>(base);
		out.addAll(own);
		return List.copyOf(out);
	}

	/** A small hello, a real welcome back and a good night for this player, her own for their stage among them. */
	static List<String> hellos(ServerPlayer player, List<String> base) {
		return with(base, LEVELS.get(levelOf(player)).hellos());
	}

	static List<String> welcomes(ServerPlayer player, List<String> base) {
		return with(base, LEVELS.get(levelOf(player)).welcomes());
	}

	static List<String> nights(ServerPlayer player, List<String> base) {
		return with(base, LEVELS.get(levelOf(player)).nights());
	}

	/** How much longer she stays out after she steps out to say something, at this stage. */
	static int linger(int level) {
		return level >= FRIENDS ? LINGER_TICKS : 0;
	}

	/** True when her hello comes with a heart over her head, at this stage. */
	static boolean hearts(int level) {
		return level >= CLOSE;
	}

	/** True when she steps out and waves as her player logs in, at this stage. */
	static boolean waves(int level) {
		return level >= INSEPARABLE;
	}

	/** The bond as it goes into the STATE line. */
	static String state(int level, long days) {
		return "your bond with them: " + LEVELS.get(level).name().toLowerCase(Locale.ROOT) + ", together " + days + (days == 1 ? " day" : " days");
	}

	/** The bond for the STATE line, or nothing while it is switched off. */
	static String stateOf(ServerPlayer player) {
		return on() ? state(levelOf(player), days(data(player).met, System.currentTimeMillis())) : "";
	}

	/** The grey lines of {@code /ai bond}: the stage, the days together and what comes next. */
	static List<String> summary(String name, int level, int points, long days) {
		Level now = LEVELS.get(level);
		List<String> out = new ArrayList<>();
		out.add("&7Your bond with " + name + ": &f" + now.name() + " &8(" + (level + 1) + " of " + LEVELS.size() + ")&7, " + days + (days == 1 ? " day" : " days")
			+ " together.");
		if (level + 1 < LEVELS.size()) {
			Level next = LEVELS.get(level + 1);
			out.add(points >= next.from() ? "&7Next: &f" + next.name() + "&7. You have the points for it already."
				: "&7Next: &f" + next.name() + " &7at " + next.from() + " points. You have " + points + ".");
			out.add("&8Days together, time online, questions, bosses, nights slept and restarts all count.");
		} else {
			out.add("&7As close as the two of you can be.");
		}
		return out;
	}

	/** The one grey line of the bond that goes wherever her status is shown. */
	static String brief(String name, int level, long days) {
		return "&7(" + name + " and you: " + LEVELS.get(level).name() + ", " + days + (days == 1 ? " day" : " days") + " together.)";
	}

	/** {@code /ai bond}. */
	static int show(ServerPlayer player) {
		if (!on()) {
			player.sendSystemMessage(Txt.of("&7(The bond is switched off on this server.)"));
			return 0;
		}
		AssistantData data = data(player);
		long now = System.currentTimeMillis();
		for (String line : summary(Assistant.name(), levelOf(player), points(data, now), days(data.met, now))) {
			player.sendSystemMessage(Txt.of(line));
		}
		return 1;
	}

	/** The line for {@code /ai power}, or null while the bond is switched off. */
	static String briefOf(ServerPlayer player) {
		return on() ? brief(Assistant.name(), levelOf(player), days(data(player).met, System.currentTimeMillis())) : null;
	}

	/** A question asked of her. */
	static void asked(ServerPlayer player) {
		if (!counts(player, "question", QUESTION_GAP_TICKS)) {
			return;
		}
		data(player).asked++;
		Profiles.of(player).markDirty();
	}

	/** A boss they saw through together. */
	static void boss(ServerPlayer player) {
		if (!counts(player, "boss", BOSS_GAP_TICKS)) {
			return;
		}
		data(player).bosses++;
		Profiles.of(player).markDirty();
	}

	/** A night they slept through together. */
	static void night(ServerPlayer player) {
		data(player).nights++;
		Profiles.of(player).markDirty();
	}

	/** A death she restarted from with them. */
	static void restart(ServerPlayer player) {
		if (!counts(player, "restart", RESTART_GAP_TICKS)) {
			return;
		}
		data(player).restarts++;
		Profiles.of(player).markDirty();
	}

	private static boolean may(ServerPlayer player) {
		return Tips.enabled(player) && !Reboot.active(player) && !Assistant.silenced(player) && !Dread.fighting(player)
			&& player.tickCount >= SETTLE_TICKS;
	}

	/** Counts the time together, meets a player she has not met yet and has the moment of a new stage when it is due. */
	private static void look() {
		long now = System.currentTimeMillis();
		long tick = Tasks.tick();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			AssistantData data = data(player);
			data.together += LOOK_TICKS / 20;
			if (data.met <= 0) {
				data.met = now;
				Profiles.of(player).markDirty();
			}
			if (!on()) {
				continue;
			}
			int next = next(data.bond, points(data, now));
			if (next >= 0 && !data.tips) {
				// With her tips off she keeps quiet, but the bond still grows: the stage is theirs without the moment.
				data.bond = next;
				Profiles.of(player).markDirty();
				continue;
			}
			UUID who = player.getUUID();
			if (next < 0 || !may(player) || !Worry.rested(tick, LAST.get(who), GAP_TICKS)) {
				continue;
			}
			LAST.put(who, tick);
			data.bond = next;
			Profiles.of(player).markDirty();
			Assistant.say(player, Lines.pick(who, LEVELS.get(next).reached(), "name", player.getPlainTextName()), next >= CLOSE ? REACHED_CLOSE : REACHED);
		}
	}
}
