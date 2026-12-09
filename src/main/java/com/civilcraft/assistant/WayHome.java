package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * The way back. When her player has been wandering far from any town at night she offers it once: which way the nearest town or
 * the Capitol is and roughly how far. {@code /ai home} asks for it at any time, and it goes with every question so she can say it
 * when asked.
 */
final class WayHome {
	/** Further than this from every town and from the Capitol, the player is far out. */
	static final int FAR_BLOCKS = 400;
	/** Far out this long without coming near a town, they have been wandering. */
	static final long WANDER_TICKS = 6 * 60 * 20;
	/** At most one offer in this long, and one for each time they wander off. */
	static final long GAP_TICKS = 900 * 20;
	static final String CAPITOL = "the Capitol";
	/** How the way goes in the line of what she sees, so the scripted brain can find it there. */
	static final String AROUND = "nearest town: ";
	private static final int SCAN_TICKS = 20 * 20;
	private static final List<String> COMPASS = List.of("north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west");

	static final List<String> LOST_LINES = List.of(
		"It's dark and we're a long way out, {name}. {Place} is {distance} to the {way}, if you want it.",
		"We've been wandering a while, {name}. If you want to go back, {place} is {distance} to the {way}.",
		"I don't love being this far out at night. {Place} is {distance} to the {way}. Just saying.");
	static final List<String> WAY_LINES = List.of(
		"{Place} is {distance} to the {way}. I'll keep watch on the way.",
		"That way, {name}. {Place}, {distance} to the {way}.",
		"{Place} is closest. {Distance} to the {way}. Stay with me.");
	static final String HERE = "You're in {town} already, {name}. I'd know.";
	static final String NOWHERE = "I can't find a town from here, {name}. Stay close to me.";
	static final Direction LOST = Direction.of("worried", "clasp", null, null, null);
	static final Direction POINT = Direction.of("smile", "chin", null, null, null);

	/** A place to go back to: its name and where it stands. */
	record Spot(String name, int x, int z) {
	}

	/** The nearest place, how far it is and which way. */
	record Way(String place, int distance, String compass) {
	}

	private static final Map<UUID, Long> FAR_SINCE = new HashMap<>();
	private static final Set<UUID> OFFERED = new HashSet<>();
	private static final Map<UUID, Long> LAST = new HashMap<>();

	private WayHome() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(SCAN_TICKS, WayHome::scan));
		ServerPlayerEvents.LEAVE.register(player -> {
			FAR_SINCE.remove(player.getUUID());
			OFFERED.remove(player.getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			FAR_SINCE.clear();
			OFFERED.clear();
			LAST.clear();
		});
	}

	/** Which way something this far east ({@code dx}) and south ({@code dz}) lies, on eight points of the compass. */
	static String compass(double dx, double dz) {
		double degrees = Math.toDegrees(Math.atan2(dx, -dz));
		return COMPASS.get(Math.floorMod((int) Math.round(degrees / 45), COMPASS.size()));
	}

	/** A distance the way she would say it: "about 350 blocks", in fifties under a thousand and in hundreds past it. */
	static String rough(int blocks) {
		int step = blocks < 1_000 ? 50 : 100;
		int rounded = Math.max(step, Math.round(blocks / (float) step) * step);
		return "about " + rounded + " blocks";
	}

	/** The nearest of the places to where the player stands, or null when there are none. */
	static Way nearest(List<Spot> spots, int x, int z) {
		Spot best = null;
		double bestSq = Double.MAX_VALUE;
		for (Spot spot : spots) {
			double dx = spot.x() - x;
			double dz = spot.z() - z;
			double sq = dx * dx + dz * dz;
			if (sq < bestSq) {
				best = spot;
				bestSq = sq;
			}
		}
		return best == null ? null : new Way(best.name(), (int) Math.round(Math.sqrt(bestSq)), compass(best.x() - x, best.z() - z));
	}

	/** True when she offers the way: it is night and they have been far out a while, and they have not had the offer this time. */
	static boolean lost(boolean night, int distance, long farFor, boolean offered) {
		return night && distance >= FAR_BLOCKS && farFor >= WANDER_TICKS && !offered;
	}

	/** One of her lines filled in with the way. */
	static String line(String line, String name, Way way) {
		return Lines.fill(line, "name", name, "place", way.place(), "distance", rough(way.distance()), "way", way.compass());
	}

	/** The way as it goes in the line of what she sees: "nearest town: Oakhold, about 350 blocks to the north-east". */
	static String around(Way way) {
		return AROUND + way.place() + ", " + rough(way.distance()) + " to the " + way.compass();
	}

	/** The way read back out of the line of what she sees, as she would say it, or nothing when it is not there. */
	static String fromAround(String around) {
		int at = around.indexOf(AROUND);
		if (at < 0) {
			return "";
		}
		String way = around.substring(at + AROUND.length());
		int comma = way.indexOf(", ");
		return comma < 0 ? "" : Lines.capital(way.substring(0, comma)) + " is " + way.substring(comma + 2) + ".";
	}

	/** The way to the nearest town or the Capitol from where the player stands, or null outside the overworld. */
	static Way of(ServerPlayer player) {
		ServerLevel level = player.level();
		if (level.dimension() != Level.OVERWORLD) {
			return null;
		}
		List<Spot> spots = new ArrayList<>();
		BlockPos capitol = level.getRespawnData().globalPos().pos();
		spots.add(new Spot(CAPITOL, capitol.getX(), capitol.getZ()));
		for (Settlement town : Settlements.all()) {
			if (town.dimension == level.dimension() && town.center != null && town.name != null) {
				spots.add(new Spot(town.name, town.center.getX(), town.center.getZ()));
			}
		}
		return nearest(spots, player.getBlockX(), player.getBlockZ());
	}

	/** The way for the line of what she sees, or nothing inside a town or outside the overworld. */
	static String aroundFor(ServerPlayer player) {
		if (Settlements.at(player.level(), player.blockPosition()) != null) {
			return "";
		}
		Way way = of(player);
		return way == null ? "" : around(way);
	}

	/** {@code /ai home}: she says which way to go. */
	static int ask(ServerPlayer player) {
		if (Power.asleep(player)) {
			player.sendSystemMessage(Txt.of("&7(" + Assistant.name() + " is asleep.)"));
			return 0;
		}
		if (Reboot.active(player)) {
			player.sendSystemMessage(Txt.of("&7(" + Assistant.name() + " is restarting)"));
			return 0;
		}
		if (Assistant.silenced(player)) {
			Assistant.answer(player, CutOff.SILENCED, Direction.guess(CutOff.SILENCED));
			return 0;
		}
		String name = player.getPlainTextName();
		Settlement here = Settlements.at(player.level(), player.blockPosition());
		if (here != null && here.name != null) {
			Assistant.answer(player, Lines.fill(HERE, "town", here.name, "name", name), Direction.of("smug", "hips", null, null, null));
			return 1;
		}
		Way way = of(player);
		if (way == null) {
			Assistant.answer(player, Lines.fill(NOWHERE, "name", name), LOST);
			return 0;
		}
		Assistant.answer(player, line(Lines.pick(player.getUUID(), WAY_LINES), name, way), POINT);
		return 1;
	}

	private static void scan() {
		long now = Tasks.tick();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			UUID who = player.getUUID();
			Way way = player.isAlive() && !player.isSpectator() ? of(player) : null;
			if (way == null || way.distance() < FAR_BLOCKS || Settlements.at(player.level(), player.blockPosition()) != null) {
				// Near a town again: the next time they wander off counts anew.
				FAR_SINCE.remove(who);
				OFFERED.remove(who);
				continue;
			}
			long since = FAR_SINCE.computeIfAbsent(who, id -> now);
			boolean night = Surroundings.hour(player.level().getOverworldClockTime()).equals("night");
			if (!lost(night, way.distance(), now - since, OFFERED.contains(who)) || !Worry.rested(now, LAST.get(who), GAP_TICKS)) {
				continue;
			}
			if (!Config.get().assistantWayHome || !Tips.enabled(player) || Reboot.active(player) || Assistant.silenced(player) || Dread.fighting(player)) {
				continue;
			}
			OFFERED.add(who);
			LAST.put(who, now);
			Assistant.say(player, line(Lines.pick(who, LOST_LINES), player.getPlainTextName(), way), LOST);
		}
	}
}
