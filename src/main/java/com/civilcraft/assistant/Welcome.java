package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.politics.Government;
import com.civilcraft.politics.crisis.Crises;
import com.civilcraft.politics.crisis.CrisisType;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.settlement.siege.Sieges;
import com.civilcraft.world.season.Season;
import com.civilcraft.world.season.Seasons;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * She greets a player who comes back. After hours away she walks over to them, says how long it has been and tells them one thing
 * that changed while they were gone: a siege on their town, a crisis, who holds the Chair, the season. After a short absence she
 * only says hello, and not every time they reconnect. To know what changed she keeps how things stood when she last looked.
 */
final class Welcome {
	/** Away this long is a real absence. */
	static final long LONG_MILLIS = 3 * 60 * 60_000L;
	/** Away less than this is no absence at all. */
	static final long SHORT_MILLIS = State.AWAY_WORTH;
	/** A small hello at most this often, however often they come and go. */
	static final long HELLO_GAP_MILLIS = 30 * 60_000L;
	/** She waits this long after they join, so they are in the world to see her. */
	static final int DELAY_TICKS = 100;
	/** How often she notes how things stand. */
	static final int LOOK_TICKS = 30 * 20;
	/** How a seat or a crisis is kept when there is none, so that it is told apart from never having looked. */
	static final String NONE = "none";
	private static final String DICTATOR = "dictator:";

	static final List<String> LONG_LINES = List.of(
		"You're back after {away}, {name}! I counted.",
		"There you are. {Away} is a long time, {name}.",
		"{name}! It's been {away}. Come here, let me look at you.");
	static final List<String> SHORT_LINES = List.of(
		"Oh, hi again, {name}.",
		"Back already? Good. I was getting bored.",
		"There you are. That wasn't long at all.");
	static final Direction LONG_WAY = Direction.of("happy", "wave", "cross", "heart", Direction.Place.OUT);
	static final Direction SHORT_WAY = Direction.of("smile", "wave", null, null, null);

	/** How things stood when she last looked, and how they stand now. Nothing for something she never looked at. */
	record Seen(String season, String chair, String chairName, String crisis, String siege) {
	}

	/** When each player last got a small hello, in milliseconds. Kept across their sessions until the server stops. */
	private static final Map<UUID, Long> HELLO = new HashMap<>();

	private Welcome() {
	}

	static void init() {
		ServerPlayerEvents.JOIN.register(Welcome::joined);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(LOOK_TICKS, Welcome::look));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> HELLO.clear());
	}

	/** How long a greeting this absence gets: 2 for a real one, 1 for a short one, 0 for none. */
	static int greeting(long away, long now, Long lastHello) {
		if (away >= LONG_MILLIS) {
			return 2;
		}
		if (away >= SHORT_MILLIS && (lastHello == null || now - lastHello >= HELLO_GAP_MILLIS)) {
			return 1;
		}
		return 0;
	}

	/**
	 * One thing that changed, as she would tell it, or nothing. A siege on their town comes first, then a crisis that started,
	 * then a new holder of the Chair, then a new season. Nothing she never looked at counts as a change.
	 */
	static String change(Seen then, Seen now) {
		if (!now.siege().isEmpty()) {
			return now.siege() + " is under siege. They need you.";
		}
		if (!then.crisis().isEmpty() && !now.crisis().equals(NONE) && !now.crisis().equals(then.crisis())) {
			return "There's a " + now.crisis() + " on now. The notice board has it.";
		}
		if (!then.chair().isEmpty() && !now.chair().equals(then.chair())) {
			if (now.chair().equals(NONE)) {
				return "Nobody holds the Chair right now.";
			}
			return now.chair().startsWith(DICTATOR) ? now.chairName() + " runs everything now. Not the Chair. Be careful."
				: now.chairName() + " holds the Chair now.";
		}
		if (!then.season().isEmpty() && !now.season().isEmpty() && !now.season().equals(then.season())) {
			return "And it's " + now.season() + " now.";
		}
		return "";
	}

	private static AssistantData data(ServerPlayer player) {
		return Profiles.of(player).get(Assistant.DATA);
	}

	/** How things stand now for this player. */
	static Seen now(ServerPlayer player) {
		Season season = Seasons.current();
		UUID dictator = Government.dictator();
		UUID chair = dictator != null ? dictator : Government.chair();
		String chairKey = chair == null ? NONE : (dictator != null ? DICTATOR : "") + chair;
		CrisisType crisis = Crises.active();
		Settlement town = Settlements.of(player.getUUID());
		String siege = town != null && town.name != null && Sieges.isActive(town) ? town.name : "";
		return new Seen(season == null ? "" : season.title, chairKey, chair == null ? "" : Government.nameOf(chair), crisis == null ? NONE : crisis.title, siege);
	}

	private static Seen then(AssistantData data) {
		return new Seen(data.seenSeason, data.seenChair, "", data.seenCrisis, "");
	}

	/** Keeps how things stand now. True if anything was different. */
	private static boolean keep(AssistantData data, Seen now) {
		boolean changed = !now.season().equals(data.seenSeason) || !now.chair().equals(data.seenChair) || !now.crisis().equals(data.seenCrisis);
		data.seenSeason = now.season();
		data.seenChair = now.chair();
		data.seenCrisis = now.crisis();
		return changed;
	}

	private static void look() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (keep(data(player), now(player))) {
				Profiles.of(player).markDirty();
			}
		}
	}

	private static void joined(ServerPlayer player) {
		AssistantData data = data(player);
		long now = System.currentTimeMillis();
		long away = data.away > 0 ? now - data.away : 0;
		Seen then = then(data);
		Seen seen = now(player);
		if (keep(data, seen)) {
			Profiles.of(player).markDirty();
		}
		UUID who = player.getUUID();
		int size = Config.get().assistantWelcome ? greeting(away, now, HELLO.get(who)) : 0;
		// As close as the two of them can be, she steps out and waves as they log in, even with nothing to say.
		boolean wave = size == 0 && Bond.waves(Bond.levelOf(player));
		if (size == 0 && !wave) {
			return;
		}
		String change = size == 2 ? change(then, seen) : "";
		Tasks.later(DELAY_TICKS, () -> {
			ServerPlayer there = Tasks.server().getPlayerList().getPlayer(who);
			if (there == null || !Tips.enabled(there) || Reboot.active(there) || Assistant.silenced(there)) {
				return;
			}
			if (wave) {
				Stage.wave(there);
				return;
			}
			HELLO.put(who, System.currentTimeMillis());
			String name = there.getPlainTextName();
			// Her greetings, with her own for how close the two of them are.
			if (size == 2) {
				String line = Lines.pick(who, Bond.welcomes(there, LONG_LINES), "name", name, "away", State.ago(away));
				Assistant.say(there, change.isEmpty() ? line : line + " " + change, LONG_WAY);
			} else {
				Assistant.say(there, Lines.pick(who, Bond.hellos(there, SHORT_LINES), "name", name), shortWay(Bond.levelOf(there)));
			}
		});
	}

	/** How she says a small hello: with a heart over her head once the two of them are close. */
	static Direction shortWay(int bond) {
		return Bond.hearts(bond) ? Direction.of(SHORT_WAY.face(), SHORT_WAY.arms(), SHORT_WAY.move(), "heart", SHORT_WAY.place()) : SHORT_WAY;
	}
}
