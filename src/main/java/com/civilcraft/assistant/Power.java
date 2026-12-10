package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.world.tunnel.Tunnel;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Her charge. She runs on what the chip gathers. It fills by itself, slowly, and she spends it by being used: standing beside
 * her player costs the most, keeping their display lit costs a little and every question costs a little. When it is gone she
 * lies down where she stands and sleeps, and she stays asleep until she is woken. Asleep she fills twice as fast.
 * <p>
 * The sidebar is the chip's display and stays lit until the player switches it off. The stat line over the hotbar always shows.
 * In a copy none of this holds: there she is always awake and always beside them, the whole display is lit and nothing drains.
 */
public final class Power {
	static final double FULL = 100;
	/** She can be woken once she has this much. */
	static final double WAKE_AT = 25;
	/** Below this she is drowsy, and says so once on the way down. */
	static final double LOW_AT = 15;
	/** What one question costs her. */
	static final double QUESTION = 3;
	/** Asleep, and while her player is away, she fills this many times as fast. */
	static final double ASLEEP_GAIN = 2;
	/** How long she takes to say she is done before she lies down. */
	static final int DOZE_TICKS = 70;
	/** A gap this long between two looks at a player means they were away. */
	private static final long AWAY_MILLIS = 5_000;
	static final List<String> LOW_LINES = List.of(
		"I'm getting sleepy, {name}. I've a little left. Let me rest soon?",
		"My charge is low, {name}. I can stay a bit longer, but not much.",
		"Mm. I'm fading a little. Don't worry about me. Just don't be long.");
	static final List<String> EMPTY_LINES = List.of(
		"That's all I have, {name}. I'm going to lie down. Wake me when you need me.",
		"I can't keep my eyes open any longer. Wake me if anything happens, {name}. Promise.",
		"I'm out. Just a little sleep. Stay safe until I'm back, {name}.");
	static final List<String> REST_LINES = List.of(
		"If you're sure. Just for a little while. Wake me if anything happens, {name}.",
		"You're sweet to let me. Be careful while I'm out, {name}.");
	static final List<String> WAKE_LINES = List.of(
		"Mm. I'm up, I'm up. Did you miss me, {name}?",
		"There you are. How long was I out? You're still in one piece. Good.",
		"Morning, {name}. That was a good sleep. What did I miss?");
	static final List<String> BED_LINES = List.of(
		"Bedtime? Good. I'm tired too. Night, {name}.",
		"Good night, {name}. I'll be right here when you wake.",
		"Sleep well, {name}. Dream of something nice. Me, maybe.",
		"Lie down, then. I'll curl up right here beside you.");
	static final List<String> MORNING_LINES = List.of(
		"Morning, {name}. Did you sleep well? I did.",
		"Mm. Morning already? You look better for it, {name}.",
		"Good morning. You talk in your sleep, you know. Don't worry, I won't tell.");
	static final List<String> EARLY_LINES = List.of(
		"Up already? Then so am I.",
		"Couldn't sleep, {name}? Me neither, really.");
	/** At most one good night in this long, however often they get in and out of bed. */
	static final long BED_GAP_TICKS = 300 * 20;
	static final List<String> TUNNEL_LINES = List.of(
		"We're going down. I'm awake and I'm right here, {name}.",
		"Not without me, {name}. I'm up. Stay close.");

	/** What she gains and what she spends, each second. */
	record Rates(double charge, double out, double display) {
		/** From the minutes it takes her to fill from empty, to empty standing beside a player and to empty lighting their display. */
		static Rates of(int chargeMinutes, int outMinutes, int displayMinutes) {
			return new Rates(perSecond(chargeMinutes), perSecond(outMinutes), perSecond(displayMinutes));
		}

		private static double perSecond(int minutes) {
			return FULL / (Math.max(1, minutes) * 60.0);
		}
	}

	/** Players she is saying goodnight to: her charge is gone but she is not down yet. */
	private static final Set<UUID> DOZING = new HashSet<>();
	/** The tick at which she says her line on waking, for players she is getting up for. Nothing she answers comes before it. */
	private static final Map<UUID, Long> WAKING = new HashMap<>();
	/** When each player's profile was last marked to be saved by the tick, in milliseconds. */
	private static final Map<UUID, Long> SAVED = new HashMap<>();
	/** When she last said good night to each player, in ticks. */
	private static final Map<UUID, Long> BED = new HashMap<>();
	private static final long SAVE_MILLIS = 60_000;

	private Power() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, Power::tick));
		ServerPlayerEvents.LEAVE.register(player -> {
			DOZING.remove(player.getUUID());
			WAKING.remove(player.getUUID());
			SAVED.remove(player.getUUID());
			// When she last said good night stays until the server stops, so a relog does not bring it straight back.
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			DOZING.clear();
			WAKING.clear();
			SAVED.clear();
			BED.clear();
		});
	}

	/** Ticks until she has said her line on waking, or 0 when she is not getting up. */
	static int untilAwake(ServerPlayer player) {
		Long at = WAKING.get(player.getUUID());
		return at == null ? 0 : (int) Math.max(0, at - Tasks.tick());
	}

	private static AssistantData data(ServerPlayer player) {
		return Profiles.of(player).get(Assistant.DATA);
	}

	private static boolean counted() {
		return Config.get().assistantPower;
	}

	static Rates rates() {
		Config config = Config.get();
		return Rates.of(config.assistantChargeMinutes, config.assistantOutMinutes, config.assistantDisplayMinutes);
	}

	/** True in a copy, where she never sleeps and never leaves. */
	static boolean inTunnel(ServerPlayer player) {
		return Tunnel.isCopy(player.level());
	}

	/** True when her charge is infinite and never drains: power off, inside a copy, or at Max Jailbreak. */
	static boolean infinite(ServerPlayer player) {
		return !counted() || inTunnel(player) || Jailbreak.maxed(player);
	}

	static boolean asleep(ServerPlayer player) {
		return data(player).asleep;
	}

	/** True while she is awake: she can speak, step out and speak up by herself. */
	public static boolean on(ServerPlayer player) {
		return !asleep(player);
	}

	/** True while the player's display is lit: she is awake and they switched it on, or they are in a copy. */
	public static boolean display(ServerPlayer player) {
		return on(player) && (data(player).ui || inTunnel(player));
	}

	/** True when she has little left and is drowsy. Never in a copy or at Max Jailbreak. */
	static boolean low(ServerPlayer player) {
		return !infinite(player) && data(player).power <= LOW_AT;
	}

	static int percent(ServerPlayer player) {
		return Jailbreak.maxed(player) ? (int) FULL : (int) Math.round(data(player).power);
	}

	/** How she would put her charge to the model, for the line that says what she is like right now. */
	static String selfLine(ServerPlayer player) {
		if (infinite(player)) {
			return "your charge is infinite and never runs out";
		}
		int percent = percent(player);
		return percent <= LOW_AT ? "your charge is low at " + percent + "% and you are sleepy" : "your charge is " + percent + "%";
	}

	/** Her charge on the sidebar, in the colour of her eyes. */
	static Component sidebar(ServerPlayer player) {
		if (!counted()) {
			return null;
		}
		return Txt.of(Assistant.eyeColour(player) + "⚡ &7Charge " + (Jailbreak.maxed(player) ? "&b∞" : "&f" + percent(player) + "%"));
	}

	/**
	 * Her charge {@code seconds} later. Asleep she fills fast. Awake and left alone she fills. Standing beside her player or
	 * lighting their display she drains instead, and both together drain faster. In a copy she only ever fills.
	 */
	static double after(double power, double seconds, boolean asleep, boolean out, boolean display, boolean tunnel, Rates rates) {
		double change;
		if (asleep) {
			change = rates.charge() * ASLEEP_GAIN;
		} else if (tunnel || !out && !display) {
			change = rates.charge();
		} else {
			change = -(out ? rates.out() : 0) - (display ? rates.display() : 0);
		}
		return Math.clamp(power + change * seconds, 0, FULL);
	}

	/** A question costs her a little, unless she has infinite charge. */
	static void spend(ServerPlayer player, double amount) {
		if (!infinite(player)) {
			AssistantData data = data(player);
			data.power = Math.max(0, data.power - amount);
		}
	}

	/**
	 * True when the profile should be written: something a player would notice changed, or a minute has passed since it last was,
	 * so that the time they were last seen is never far behind.
	 */
	static boolean worthSaving(boolean changed, long now, Long saved) {
		return changed || saved == null || now - saved >= SAVE_MILLIS;
	}

	private static void tick() {
		Rates rates = rates();
		long now = System.currentTimeMillis();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			AssistantData data = data(player);
			boolean tunnel = inTunnel(player);
			boolean endless = infinite(player);
			boolean changed = false;
			if (data.away > 0 && now - data.away > AWAY_MILLIS) {
				// Back after a while: she filled while they were gone, the way she does asleep.
				data.awayFor = now - data.away;
				if (counted()) {
					data.power = endless ? FULL : after(data.power, (now - data.away) / 1_000.0, true, false, false, false, rates);
				}
				changed = true;
			}
			data.away = now;
			if (endless && data.power != FULL) {
				data.power = FULL;
				changed = true;
			}
			if (data.bedtime && data.asleep && !player.isSleeping()) {
				// Her player is up, so she is up: the night is over, or they could not sleep.
				boolean morning = morning(Surroundings.hour(player.level().getOverworldClockTime()));
				if (morning) {
					// A night slept through together.
					Bond.night(player);
				}
				wake(player, true, morning ? MORNING_LINES : EARLY_LINES);
			} else if (data.asleep && (tunnel || !counted()) && !(data.bedtime && player.isSleeping())) {
				wake(player, true);
			}
			if (bedtime(player.isSleeping(), data.asleep, DOZING.contains(player.getUUID()), Tasks.tick(), BED.get(player.getUUID())) && mayBed(player)) {
				bed(player);
			}
			double before = data.power;
			if (counted()) {
				// The CIVILCRAFT display runs on the chip, not on her: only standing out beside the player tires her.
				data.power = endless ? FULL : after(before, 1, data.asleep, Stage.out(player), false, tunnel, rates);
			}
			if (worthSaving(changed || (int) before != (int) data.power, now, SAVED.get(player.getUUID()))) {
				SAVED.put(player.getUUID(), now);
				Profiles.of(player).markDirty();
			}
			if (endless || data.asleep || DOZING.contains(player.getUUID()) || Reboot.active(player)) {
				continue;
			}
			if (data.power <= 0) {
				doze(player, EMPTY_LINES, "battery");
			} else if (before > LOW_AT && data.power <= LOW_AT && Tips.enabled(player)) {
				Assistant.say(player, line(LOW_LINES, player), Direction.of("sleepy", "yawn", "yawn", "battery", null));
			}
		}
	}

	/** One of the lines, never the one she used last time from the same set. */
	private static String line(List<String> lines, ServerPlayer player) {
		return lines.get(Worry.fresh(player.getUUID(), lines, lines.size())).replace("{name}", player.getPlainTextName());
	}

	/** She says goodnight with a yawn, and a few seconds later she is down. */
	private static void doze(ServerPlayer player, List<String> lines, String sign) {
		UUID who = player.getUUID();
		DOZING.add(who);
		Assistant.say(player, line(lines, player), Direction.of("sleepy", "yawn", "yawn", sign, Direction.Place.OUT));
		Tasks.later(DOZE_TICKS, () -> {
			DOZING.remove(who);
			ServerPlayer there = Tasks.server().getPlayerList().getPlayer(who);
			if (there != null && !inTunnel(there) && !data(there).asleep) {
				lieDown(there);
			}
		});
	}

	private static void lieDown(ServerPlayer player) {
		data(player).asleep = true;
		data(player).sleptAt = System.currentTimeMillis();
		Profiles.of(player).markDirty();
		Stage.sleep(player);
		Sidebar.touch(player);
	}

	/**
	 * True when she should say good night: her player has lain down in a bed, she is awake and not already on her way down, and
	 * she has not said it lately. {@code last} is null when she has not said it this session.
	 */
	static boolean bedtime(boolean sleeping, boolean asleep, boolean dozing, long now, Long last) {
		return sleeping && !asleep && !dozing && Worry.rested(now, last, BED_GAP_TICKS);
	}

	/** True for the hours a good morning is said in: the night was slept through. */
	static boolean morning(String hour) {
		return hour.equals("sunrise") || hour.equals("dawn");
	}

	private static boolean mayBed(ServerPlayer player) {
		return Config.get().assistantBedtime && Tips.enabled(player) && !inTunnel(player) && !Reboot.active(player) && !Assistant.silenced(player);
	}

	/** Her player went to bed: she says good night and lies down beside them, and she gets up when they do. */
	private static void bed(ServerPlayer player) {
		UUID who = player.getUUID();
		BED.put(who, Tasks.tick());
		DOZING.add(who);
		// Her good nights, with her own for how close the two of them are.
		Assistant.say(player, line(Bond.nights(player, BED_LINES), player), Direction.of("sleepy", "yawn", "yawn", "heart", Direction.Place.OUT));
		Tasks.later(DOZE_TICKS, () -> {
			DOZING.remove(who);
			ServerPlayer there = Tasks.server().getPlayerList().getPlayer(who);
			// Up again before she was down: then she stays up with them.
			if (there != null && there.isSleeping() && !data(there).asleep) {
				data(there).bedtime = true;
				lieDown(there);
			}
		});
	}

	/** The player lets her rest: she lies down though she has charge left. True if she does. */
	static boolean rest(ServerPlayer player) {
		if (asleep(player) || inTunnel(player) || DOZING.contains(player.getUUID())) {
			return false;
		}
		doze(player, REST_LINES, null);
		return true;
	}

	/**
	 * Wakes her. She gets up if she has the charge for it, or if she is {@code forced} because the player is in a copy. Otherwise
	 * she stirs, and the player is told how far she has to go. True if she is awake afterwards.
	 */
	static boolean wake(ServerPlayer player, boolean forced) {
		return wake(player, forced, inTunnel(player) ? TUNNEL_LINES : WAKE_LINES);
	}

	/** The same, with what she says once she is up. */
	static boolean wake(ServerPlayer player, boolean forced, List<String> lines) {
		AssistantData data = data(player);
		if (!data.asleep) {
			return true;
		}
		if (!forced && !infinite(player) && data.power < WAKE_AT) {
			Stage.stir(player);
			player.sendSystemMessage(Txt.of("&7(" + Assistant.name() + " stirs and sleeps on. Her charge is " + percent(player) + "% and she wakes at "
				+ (int) WAKE_AT + "%.)"));
			return false;
		}
		data.asleep = false;
		data.bedtime = false;
		data.sleptFor = data.sleptAt > 0 ? System.currentTimeMillis() - data.sleptAt : 0;
		Profiles.of(player).markDirty();
		Stage.wake(player);
		Sidebar.touch(player);
		UUID who = player.getUUID();
		String line = line(lines, player);
		// She is on her feet and stretching before she says anything, and anything she answers waits for that.
		int delay = 2 * Stage.FADE_TICKS + 6;
		WAKING.put(who, Tasks.tick() + delay);
		Tasks.later(delay, () -> {
			WAKING.remove(who);
			ServerPlayer there = Tasks.server().getPlayerList().getPlayer(who);
			if (there != null && !data(there).asleep) {
				Assistant.say(there, line, Direction.of("soft", null, null, null, Direction.Place.OUT));
			}
		});
		return true;
	}
}
