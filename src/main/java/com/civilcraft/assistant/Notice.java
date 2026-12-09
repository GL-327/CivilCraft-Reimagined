package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * Every player has their own M.I.C.A, and when two of them stand close with both of theirs out, each notices the other's now and
 * then: a glance towards the other player's side, sometimes a wave, rarely a word about the other one. Never in a fight or with
 * anything hostile near, and once per pair in a long while.
 */
final class Notice {
	/** How close two players stand for their assistants to notice each other, in blocks. */
	static final double RANGE = 6;
	/** How often she looks for another one near. */
	static final int SCAN_TICKS = 5 * 20;
	/** At most once per pair of players in this long, and at most once for any one player in this long. */
	static final long PAIR_GAP_TICKS = 20 * 60 * 20;
	static final long PLAYER_GAP_TICKS = 3 * 60 * 20;
	/** Of the times she notices the other one, she says something on this share and waves on this share; otherwise she only looks. */
	static final double LINE_ODDS = 0.15;
	static final double WAVE_ODDS = 0.35;

	/** What she does when she notices the other one. */
	enum Act {
		LOOK, WAVE, LINE
	}

	static final List<String> LINES = List.of(
		"Look, {other}'s {me} is out. Hi! I have the better hair, {name}. Don't tell her.",
		"{other}'s {me} just waved at me. I waved back. Bigger.",
		"There's another one of me with {other}. She looks well looked after. So am I, {name}.",
		"Their {me} and I are having a little contest, {name}. Say hi to {other}. I'm winning.",
		"{other}'s {me} looks happy. Good. I'm still the happier one, {name}.");
	static final Direction SAYING = Direction.of("smug", "wave", null, null, null);

	/** A player with their assistant out, where they stand. */
	record Spot(UUID id, String level, double x, double y, double z) {
	}

	/** When each pair, and each player, last had a notice, in ticks. Kept until the server stops, so a relog changes nothing. */
	private static final Map<String, Long> PAIRS = new HashMap<>();
	private static final Map<UUID, Long> PLAYERS = new HashMap<>();

	private Notice() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(SCAN_TICKS, Notice::scan));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			PAIRS.clear();
			PLAYERS.clear();
		});
	}

	/**
	 * Every pair of players standing within {@code range} of each other in the same level, each pair once. The players are put in
	 * squares as wide as the range and each looks only in its own square and the ones around it, so the cost grows with the players
	 * near each other and not with everyone online.
	 */
	static List<Spot[]> pairs(List<Spot> spots, double range) {
		Map<String, List<Spot>> squares = new HashMap<>();
		for (Spot spot : spots) {
			squares.computeIfAbsent(square(spot.level(), cell(spot.x(), range), cell(spot.z(), range)), key -> new ArrayList<>()).add(spot);
		}
		List<Spot[]> out = new ArrayList<>();
		for (Spot a : spots) {
			long cx = cell(a.x(), range);
			long cz = cell(a.z(), range);
			for (long dx = -1; dx <= 1; dx++) {
				for (long dz = -1; dz <= 1; dz++) {
					for (Spot b : squares.getOrDefault(square(a.level(), cx + dx, cz + dz), List.of())) {
						double x = a.x() - b.x();
						double y = a.y() - b.y();
						double z = a.z() - b.z();
						if (a.id().compareTo(b.id()) < 0 && x * x + y * y + z * z <= range * range) {
							out.add(new Spot[] {a, b});
						}
					}
				}
			}
		}
		return out;
	}

	private static long cell(double at, double range) {
		return (long) Math.floor(at / range);
	}

	private static String square(String level, long x, long z) {
		return level + ":" + x + ":" + z;
	}

	/** The pair as one key, the same whichever of the two comes first. */
	static String key(UUID a, UUID b) {
		return a.compareTo(b) < 0 ? a + "/" + b : b + "/" + a;
	}

	/** True when this pair may have a notice now: neither player had one lately and the pair not in a long while. */
	static boolean due(long now, Long pair, Long a, Long b) {
		return Worry.rested(now, pair, PAIR_GAP_TICKS) && Worry.rested(now, a, PLAYER_GAP_TICKS) && Worry.rested(now, b, PLAYER_GAP_TICKS);
	}

	/** Lets go of every time that has rested {@code gap} ticks, so the maps stay as small as the players who met lately. */
	static void forget(Map<?, Long> last, long now, long gap) {
		last.values().removeIf(at -> Worry.rested(now, at, gap));
	}

	/** What she does, from a roll: rarely a word, sometimes a wave, else a look. */
	static Act act(double roll) {
		if (roll < LINE_ODDS) {
			return Act.LINE;
		}
		return roll < LINE_ODDS + WAVE_ODDS ? Act.WAVE : Act.LOOK;
	}

	/**
	 * Which side of the screen the other player is on, as their own player sees it: {@code "l"} or {@code "r"}. {@code yaw} is
	 * where the player faces, in degrees as the game keeps it, and {@code dx}, {@code dz} the way to the other player.
	 */
	static String side(double yaw, double dx, double dz) {
		double rad = Math.toRadians(yaw);
		// Facing yaw 0 is facing south, and their right hand is to the west.
		double right = -Math.cos(rad) * dx - Math.sin(rad) * dz;
		return right > 0 ? "r" : "l";
	}

	/** True when this player's assistant is out and may notice another: awake, tips on, not restarting, not silenced, not in a fight. */
	private static boolean ready(ServerPlayer player) {
		return !player.isSpectator() && player.isAlive() && Stage.out(player) && Tips.enabled(player) && !Reboot.active(player)
			&& !Assistant.silenced(player) && !Dread.fighting(player);
	}

	private static void scan() {
		if (!Config.get().assistantNotice) {
			return;
		}
		List<Spot> spots = new ArrayList<>();
		Map<UUID, ServerPlayer> players = new HashMap<>();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (ready(player)) {
				spots.add(new Spot(player.getUUID(), player.level().dimension().identifier().toString(), player.getX(), player.getY(), player.getZ()));
				players.put(player.getUUID(), player);
			}
		}
		if (spots.size() < 2) {
			return;
		}
		long now = Tasks.tick();
		// A pair that has rested is the same as one never seen, so it is let go.
		forget(PAIRS, now, PAIR_GAP_TICKS);
		forget(PLAYERS, now, PLAYER_GAP_TICKS);
		ThreadLocalRandom random = ThreadLocalRandom.current();
		// Whether anything hostile is near each player, looked at once per scan however many pairs they are in.
		Map<UUID, Boolean> calm = new HashMap<>();
		for (Spot[] pair : pairs(spots, RANGE)) {
			UUID a = pair[0].id();
			UUID b = pair[1].id();
			String key = key(a, b);
			if (!due(now, PAIRS.get(key), PLAYERS.get(a), PLAYERS.get(b))) {
				continue;
			}
			ServerPlayer one = players.get(a);
			ServerPlayer two = players.get(b);
			// Looking around for anything hostile goes through everything near, so it is only done for a pair that is due.
			if (!calm.computeIfAbsent(a, id -> Surroundings.of(one).threats().isEmpty()) || !calm.computeIfAbsent(b, id -> Surroundings.of(two).threats().isEmpty())) {
				continue;
			}
			PAIRS.put(key, now);
			PLAYERS.put(a, now);
			PLAYERS.put(b, now);
			notice(one, two, act(random.nextDouble()));
			notice(two, one, act(random.nextDouble()));
		}
	}

	/** Her player's assistant notices the other one's. */
	private static void notice(ServerPlayer player, ServerPlayer other, Act act) {
		switch (act) {
			case LINE -> Assistant.say(player, Lines.pick(player.getUUID(), LINES, "name", player.getPlainTextName(), "other", other.getPlainTextName(), "me",
				Assistant.name()), SAYING);
			case WAVE -> {
				Stage.wave(player);
				Stage.look(player, side(player.getYRot(), other.getX() - player.getX(), other.getZ() - player.getZ()));
			}
			case LOOK -> Stage.look(player, side(player.getYRot(), other.getX() - player.getX(), other.getZ() - player.getZ()));
		}
	}
}
