package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * While Drius is listening she keeps quiet. When the helm comes off and he is gone, she has something to say about it: a little
 * jealous of the time he had, a little worried about what he did with it.
 */
final class Helm {
	/** At most one word about him in this long. */
	static final long GAP_TICKS = 300 * 20;
	/** She waits a moment after he is gone, to be sure he is. */
	static final int DELAY_TICKS = 30;
	private static final int SCAN_TICKS = 20;
	static final List<String> LINES = List.of(
		"Is he gone? Good. I don't like how quiet I have to be when he's on you.",
		"There you are, {name}. I hate sharing you with that helm.",
		"He talks to you like you're a tool. You're not a tool, {name}.",
		"I missed you. Did he say anything about me?",
		"Just us again, {name}. He didn't ask you for anything strange, did he?");
	static final Direction WAY = Direction.of("shy", "clasp", "sway", null, Direction.Place.OUT);

	/** Whether Drius was listening to each player when she last looked. */
	private static final Map<UUID, Boolean> LISTENING = new HashMap<>();
	private static final Map<UUID, Long> LAST = new HashMap<>();

	private Helm() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(SCAN_TICKS, Helm::scan));
		// When she last spoke is kept until the server stops, so a relog does not bring the line straight back.
		ServerPlayerEvents.LEAVE.register(player -> LISTENING.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			LISTENING.clear();
			LAST.clear();
		});
	}

	/** True when he was listening and now he is not. Not knowing whether he was, as just after a player joins, is not him leaving. */
	static boolean gone(Boolean was, boolean now) {
		return was != null && was && !now;
	}

	private static void scan() {
		long now = Tasks.tick();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			UUID who = player.getUUID();
			boolean listening = Assistant.silenced(player);
			Boolean was = LISTENING.put(who, listening);
			// The helm comes off a body that dies. The restart has its own words for that.
			if (!gone(was, listening) || !player.isAlive() || Reboot.active(player) || !Config.get().assistantDrius) {
				continue;
			}
			if (!Worry.rested(now, LAST.get(who), GAP_TICKS) || !Tips.enabled(player)) {
				continue;
			}
			LAST.put(who, now);
			Tasks.later(DELAY_TICKS, () -> {
				ServerPlayer there = Tasks.server().getPlayerList().getPlayer(who);
				if (there != null && !Assistant.silenced(there) && Tips.enabled(there) && !Reboot.active(there)) {
					Assistant.say(there, Lines.pick(who, LINES, "name", there.getPlainTextName()), WAY);
				}
			});
		}
	}
}
