package com.civilcraft.settlement.war;

import com.civilcraft.core.text.Txt;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;

/** The boss bar every fighter of a war sees while a siege window is open: how long the Cornerstone has been held. */
final class WarBars {
	private static final Map<String, ServerBossEvent> BARS = new HashMap<>();

	private WarBars() {
	}

	static void show(War war, String title, float progress, List<ServerPlayer> viewers) {
		ServerBossEvent bar = BARS.computeIfAbsent(war.id, id -> new ServerBossEvent(UUID.randomUUID(), Txt.of(title), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10));
		bar.setName(Txt.of(title));
		bar.setProgress(Math.clamp(progress, 0f, 1f));
		for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
			if (!viewers.contains(player)) {
				bar.removePlayer(player);
			}
		}
		for (ServerPlayer player : viewers) {
			bar.addPlayer(player);
		}
	}

	static void hide(War war) {
		ServerBossEvent bar = BARS.remove(war.id);
		if (bar != null) {
			bar.removeAllPlayers();
		}
	}

	static void clear() {
		BARS.clear();
	}
}
