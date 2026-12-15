package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.world.miscopy.Miscopy;
import com.civilcraft.world.tunnel.Tunnel;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The deeper her player goes into the copies and the lower the fidelity where they stand, the more something about them seems off
 * to her. Now and then she says so and covers it at once, and very rarely her figure flickers as she does. Never in a fight.
 */
final class Dread {
	/** Fidelity above this does not trouble her. At the lowest fidelity there is she is as uneasy as she gets. */
	static final int UNEASY_BELOW = 90;
	static final int LOWEST_FIDELITY = 31;
	/** At most one uneasy word in this long. */
	static final long GAP_TICKS = 8 * 60 * 20;
	/** At her most uneasy, the chance at each look that she says something once her pause is over. */
	static final double ODDS = 0.25;
	/** Only this uneasy or more does she flicker, and then only on this share of her uneasy words. */
	static final double GLITCH_FROM = 0.5;
	static final double GLITCH_ODDS = 0.15;
	/** Hurt by something or striking something this recently, the player is in a fight. */
	static final int FIGHT_TICKS = 100;
	private static final int SCAN_TICKS = 30 * 20;

	static final List<String> LINES = List.of(
		"Hold still a second, {name}. No, it's nothing. The light out here is strange.",
		"Did your voice always sound like that? Sorry. Ignore me. I'm tired.",
		"You feel a little further away than you should, {name}. It's me. I'm fine.",
		"Say something, {name}. Anything. Good. I just wanted to hear it.",
		"Your hands look right. I mean, they look fine. Of course they do.");
	static final List<String> COPY_LINES = List.of(
		"Stay where I can see you down here, {name}. I keep losing your outline.",
		"I counted you twice just now. Silly of me. There's only one of you.",
		"You're you, aren't you? Of course you are. Forget I asked, {name}.");
	static final Direction UNEASY = Direction.of("worried", "cheek", null, null, null);
	static final Direction GLITCH = Direction.of("glitch", "side", "shake", null, null);

	private static final Map<UUID, Long> LAST = new HashMap<>();

	private Dread() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(SCAN_TICKS, Dread::scan));
		// Kept until the server stops, so a relog does not bring the line straight back.
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LAST.clear());
	}

	/** The depth of the copy this level is, from 1 to the deepest, or 0 when it is not a copy. */
	static int depth(String path) {
		if (!path.startsWith("copy_")) {
			return 0;
		}
		try {
			// 103.5 is written copy_103_5, and it is as deep as 103.
			return Math.clamp(Integer.parseInt(path.substring("copy_".length()).split("_")[0]), 1, Tunnel.DEPTHS);
		} catch (NumberFormatException error) {
			return 0;
		}
	}

	static int depth(ServerLevel level) {
		return Tunnel.isCopy(level) ? depth(level.dimension().identifier().getPath()) : 0;
	}

	/** How uneasy she is, from 0 to 1: whichever is worse of how deep the copy is and how low the fidelity. */
	static double level(int depth, int fidelity) {
		double deep = Math.clamp(depth / (double) Tunnel.DEPTHS, 0, 1);
		double loose = Math.clamp((UNEASY_BELOW - fidelity) / (double) (UNEASY_BELOW - LOWEST_FIDELITY), 0, 1);
		return Math.max(deep, loose);
	}

	/** True when she says something uneasy now: she is uneasy at all, her pause is over and the roll falls her way. */
	static boolean due(double level, long now, Long last, double roll) {
		return level > 0 && Worry.rested(now, last, GAP_TICKS) && roll < level * ODDS;
	}

	/** True when her figure flickers as she says it. */
	static boolean glitches(double level, double roll) {
		return level >= GLITCH_FROM && roll < GLITCH_ODDS;
	}

	/** True while the player is in a fight: something hostile hurt them or they struck something lately. */
	static boolean fighting(ServerPlayer player) {
		return player.getLastHurtByMob() != null || player.tickCount - player.getLastHurtMobTimestamp() < FIGHT_TICKS;
	}

	private static void scan() {
		if (!Config.get().assistantDread) {
			return;
		}
		long now = Tasks.tick();
		ThreadLocalRandom random = ThreadLocalRandom.current();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (player.isCreative() || player.isSpectator() || !player.isAlive()) {
				continue;
			}
			ServerLevel level = player.level();
			int depth = depth(level);
			double uneasy = level(depth, Miscopy.fidelity(level, player.blockPosition()));
			UUID who = player.getUUID();
			if (!due(uneasy, now, LAST.get(who), random.nextDouble())) {
				continue;
			}
			if (!Tips.enabled(player) || Reboot.active(player) || Assistant.silenced(player) || fighting(player)
				|| !Surroundings.of(player).threats().isEmpty()) {
				continue;
			}
			LAST.put(who, now);
			List<String> lines = depth > 0 ? COPY_LINES : LINES;
			Assistant.say(player, Lines.pick(who, lines, "name", player.getPlainTextName()), glitches(uneasy, random.nextDouble()) ? GLITCH : UNEASY);
		}
	}
}
