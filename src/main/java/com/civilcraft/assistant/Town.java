package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.settlement.Tiers;
import com.civilcraft.settlement.siege.Sieges;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * Her player's town. She is proud when it grows a tier and gentle when it slips back one, and when a siege is owed to it tonight
 * she says so a while before the nightly check, early enough to get ready.
 */
final class Town {
	/** She warns of a siege owed tonight this many minutes before the hour it comes, and not earlier. */
	static final int WARN_MINUTES = 30;
	/** At most one word about a tier in this long. A tier that comes and goes in between is kept quietly. */
	static final long TIER_GAP_TICKS = 10 * 60 * 20;
	private static final int LOOK_TICKS = 30 * 20;

	static final List<String> UP_LINES = List.of(
		"{Town} is a {tier} now, {name}! I'm so proud of what you built.",
		"A {tier}! {Town} is growing up. You did that, {name}.",
		"Did you see? {Town} made {tier}. I knew it would.");
	static final List<String> DOWN_LINES = List.of(
		"{Town} slipped back to a {tier}, {name}. We'll build it back up. Together.",
		"{Town} is a {tier} again. It happens. I'm still proud of it.");
	static final List<String> SIEGE_LINES = List.of(
		"{Town} is owed a siege tonight, {name}. It comes at {hour} if two of you are on. Get ready.",
		"Heads up. Monsters are due at {town} at {hour}. Walls, food, friends. Please.",
		"{name}, {town} has a siege coming at {hour}. I'd rather you were ready than brave.");
	static final Direction UP = Direction.of("happy", "cheer", "hop", "heart", Direction.Place.OUT);
	static final Direction DOWN = Direction.of("soft", "clasp", null, null, null);
	static final Direction SIEGE = Direction.of("serious", "chest", null, "exclaim", Direction.Place.OUT);

	/** When she last spoke of a tier to each player, in ticks, and the day she last warned them of a siege, in days. */
	private static final Map<UUID, Long> TIER_SAID = new HashMap<>();
	private static final Map<UUID, Long> WARNED = new HashMap<>();

	private Town() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(LOOK_TICKS, Town::look));
		ServerPlayerEvents.LEAVE.register(player -> TIER_SAID.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			TIER_SAID.clear();
			WARNED.clear();
		});
	}

	/** Which way the tier went since she last looked: 1 up, -1 down, 0 not at all or nothing to compare with. */
	static int moved(String thenTown, int thenTier, String nowTown, int nowTier) {
		if (thenTier <= 0 || nowTier <= 0 || !thenTown.equals(nowTown)) {
			return 0;
		}
		return Integer.signum(nowTier - thenTier);
	}

	/** True in the last {@code warn} minutes before {@code hour} o'clock today, while the hour has not come yet. */
	static boolean warnNow(LocalDateTime now, int hour, int warn) {
		int minutes = hour * 60 - (now.getHour() * 60 + now.getMinute());
		return minutes > 0 && minutes <= warn;
	}

	/** The hour as she says it: "21:00". */
	static String clock(int hour) {
		return String.format("%02d:00", Math.clamp(hour, 0, 23));
	}

	private static boolean may(ServerPlayer player) {
		return Config.get().assistantTown && Tips.enabled(player) && !Reboot.active(player) && !Assistant.silenced(player);
	}

	private static void look() {
		long tick = Tasks.tick();
		LocalDateTime now = LocalDateTime.now();
		long today = now.toLocalDate().toEpochDay();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			UUID who = player.getUUID();
			Settlement town = Settlements.of(who);
			AssistantData data = Profiles.of(player).get(Assistant.DATA);
			String id = town == null ? "" : town.id;
			int tier = town == null ? 0 : town.tier;
			int moved = moved(data.seenTown, data.seenTier, id, tier);
			if (!id.equals(data.seenTown) || tier != data.seenTier) {
				data.seenTown = id;
				data.seenTier = tier;
				Profiles.of(player).markDirty();
			}
			if (town == null || town.name == null || !may(player)) {
				continue;
			}
			String name = player.getPlainTextName();
			if (moved != 0 && Worry.rested(tick, TIER_SAID.get(who), TIER_GAP_TICKS)) {
				TIER_SAID.put(who, tick);
				String tierName = Tiers.of(tier).name();
				Assistant.say(player, Lines.pick(who, moved > 0 ? UP_LINES : DOWN_LINES, "name", name, "town", town.name, "tier", tierName), moved > 0 ? UP : DOWN);
				continue;
			}
			int hour = Config.get().siegeHour;
			if (!Long.valueOf(today).equals(WARNED.get(who)) && warnNow(now, hour, WARN_MINUTES) && Sieges.owedTonight(town)) {
				WARNED.put(who, today);
				Assistant.say(player, Lines.pick(who, SIEGE_LINES, "name", name, "town", town.name, "hour", clock(hour)), SIEGE);
			}
		}
	}
}
