package com.civilcraft.core.hud;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.Vitals;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** The line above the hotbar: health, defense and mana. Features can take it over briefly with {@link #flash}. */
public final class ActionBar {
	private static final int PERIOD_TICKS = 10;

	private record Flash(Component text, long untilTick) {
	}

	private static final Map<UUID, Flash> FLASHES = new HashMap<>();

	private ActionBar() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PERIOD_TICKS, ActionBar::refresh));
		ServerPlayerEvents.LEAVE.register(player -> FLASHES.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> FLASHES.clear());
	}

	/** Shows this instead of the default line for the given time. */
	public static void flash(ServerPlayer player, Component text, int ticks) {
		FLASHES.put(player.getUUID(), new Flash(text, Tasks.tick() + ticks));
		player.sendSystemMessage(text, true);
	}

	private static void refresh() {
		long now = Tasks.tick();
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			Flash flash = FLASHES.get(player.getUUID());
			if (flash != null && flash.untilTick > now) {
				player.sendSystemMessage(flash.text, true);
				continue;
			}
			FLASHES.remove(player.getUUID());
			player.sendSystemMessage(defaultLine(player), true);
		}
	}

	private static Component defaultLine(ServerPlayer player) {
		return Txt.of("&c❤ " + Txt.num(Math.ceil(Vitals.hp(player))) + "/" + Txt.num(Vitals.maxHp(player))
			+ "   &a❈ " + Txt.num(PlayerStats.get(player, Stat.DEFENSE))
			+ "   &b✎ " + Txt.num(Math.floor(Mana.current(player))) + "/" + Txt.num(Mana.max(player)));
	}
}
