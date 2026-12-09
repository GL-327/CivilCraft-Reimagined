package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The weather on her. Out in the rain under open sky the air catches her now and then: her hair and her skirt lift a little and
 * swing to one side. In a thunderstorm it catches her more often and harder, though never so hard that her skirt flies up. Under
 * a roof nothing reaches her. Once in a long while she has a word about it.
 */
final class Weather {
	/** The chance each tick that a puff of air catches her, in rain and in a storm. */
	static final double RAIN_ODDS = 1 / 90.0;
	static final double STORM_ODDS = 1 / 35.0;
	/** How hard the hardest puff lifts her, and how hard it swings her to the side. A lift past about 0.25 would show what she wears under. */
	static final double RAIN_LIFT = 0.08;
	static final double STORM_LIFT = 0.16;
	static final double RAIN_SIDE = 0.8;
	static final double STORM_SIDE = 1.6;
	/** At most one word about the weather in this long, and only now and then when it is due. */
	static final long REMARK_GAP_TICKS = 20 * 60 * 20;
	static final int REMARK_ODDS = 6;
	private static final int SCAN_TICKS = 200;

	static final List<String> RAIN_LINES = List.of(
		"It's raining on both of us, {name}. My hair will never forgive you.",
		"Rain. Lovely. Could we stand under something, {name}?",
		"I'm getting soaked out here. You owe me a towel, {name}.");
	static final List<String> STORM_LINES = List.of(
		"That's thunder, {name}. Maybe not the best time to be out in the open.",
		"I don't like this storm. Get under a roof, please. For me.");

	/** A puff of air: how hard it lifts her and how hard it swings her, right being positive. */
	record Puff(double lift, double side) {
	}

	private static final Map<UUID, Long> LAST = new HashMap<>();

	private Weather() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(SCAN_TICKS, Weather::scan));
		ServerPlayerEvents.LEAVE.register(player -> LAST.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LAST.clear());
	}

	/**
	 * The puff that catches her this tick, or null. {@code rained} is true when rain falls on the player where they stand under
	 * open sky, {@code storm} when it is a thunderstorm. {@code roll} decides whether one comes, {@code size} how hard it is and
	 * {@code right} which way it swings her, each from 0 to 1.
	 */
	static Puff puff(boolean rained, boolean storm, double roll, double size, double right) {
		if (!rained || roll >= (storm ? STORM_ODDS : RAIN_ODDS)) {
			return null;
		}
		double strength = 0.5 + 0.5 * Math.clamp(size, 0, 1);
		double side = (storm ? STORM_SIDE : RAIN_SIDE) * strength * (right < 0.5 ? -1 : 1);
		return new Puff((storm ? STORM_LIFT : RAIN_LIFT) * strength, side);
	}

	/** True when rain falls on this player where they stand. Indoors, under a tree or in the snow it does not. */
	static boolean rainedOn(ServerPlayer player) {
		ServerLevel level = player.level();
		return level.isRaining() && level.isRainingAt(BlockPos.containing(player.getEyePosition()));
	}

	/** The puff that catches her beside this player this tick, or null. Called by her stage while she is out. */
	static Puff on(ServerPlayer player) {
		if (!Config.get().assistantWeather || !player.level().isRaining()) {
			return null;
		}
		ThreadLocalRandom random = ThreadLocalRandom.current();
		double roll = random.nextDouble();
		boolean storm = player.level().isThundering();
		// The cheap test first: most ticks bring no puff, and then where the rain falls does not matter.
		if (roll >= (storm ? STORM_ODDS : RAIN_ODDS) || !rainedOn(player)) {
			return null;
		}
		return puff(true, storm, roll, random.nextDouble(), random.nextDouble());
	}

	private static void scan() {
		long now = Tasks.tick();
		ThreadLocalRandom random = ThreadLocalRandom.current();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!Config.get().assistantWeather || !player.isAlive() || player.isSpectator() || !rainedOn(player)) {
				continue;
			}
			UUID who = player.getUUID();
			if (!Worry.rested(now, LAST.get(who), REMARK_GAP_TICKS) || random.nextInt(REMARK_ODDS) != 0) {
				continue;
			}
			if (!Tips.enabled(player) || Reboot.active(player) || Assistant.silenced(player)) {
				continue;
			}
			LAST.put(who, now);
			boolean storm = player.level().isThundering();
			Direction way = storm ? Direction.of("worried", "chest", null, "sweat", null) : Direction.of("sad", "hips", "shake", null, null);
			Assistant.say(player, Lines.pick(who, storm ? STORM_LINES : RAIN_LINES, "name", player.getPlainTextName()), way);
		}
	}
}
