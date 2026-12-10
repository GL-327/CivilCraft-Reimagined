package com.civilcraft.core.hud;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.Vitals;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Predicate;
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
	private static volatile BiFunction<ServerPlayer, Component, Component> dresser = (player, line) -> line;
	private static volatile Predicate<ServerPlayer> gate = player -> true;
	/** Players who have something over their hotbar right now, so it can be cleared once when there is nothing left to show. */
	private static final Set<UUID> SHOWING = new HashSet<>();

	private ActionBar() {
	}

	/** Lets one feature draw beside the line. It is handed the line as it is about to go out and returns what goes out in its place. */
	public static void setDresser(BiFunction<ServerPlayer, Component, Component> with) {
		dresser = with;
	}

	/** Lets one feature say when a player's line shows at all. While it says no, only a flash and what is drawn beside the line go out. */
	public static void setGate(Predicate<ServerPlayer> shown) {
		gate = shown;
	}

	/** Sends the line as it stands now. For when what is drawn beside it has changed between two refreshes. */
	public static void send(ServerPlayer player) {
		Component out = dresser.apply(player, current(player));
		if (out.getString().isEmpty()) {
			// Nothing to show. What was there is cleared once, and after that nothing is sent at all.
			if (!SHOWING.remove(player.getUUID())) {
				return;
			}
		} else {
			SHOWING.add(player.getUUID());
		}
		player.sendSystemMessage(out, true);
	}

	private static Component current(ServerPlayer player) {
		Flash flash = FLASHES.get(player.getUUID());
		if (flash != null && flash.untilTick > Tasks.tick()) {
			return flash.text;
		}
		FLASHES.remove(player.getUUID());
		return gate.test(player) ? defaultLine(player) : Component.empty();
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PERIOD_TICKS, ActionBar::refresh));
		ServerPlayerEvents.LEAVE.register(player -> {
			FLASHES.remove(player.getUUID());
			SHOWING.remove(player.getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			FLASHES.clear();
			SHOWING.clear();
		});
	}

	/** Shows this instead of the default line for the given time. */
	public static void flash(ServerPlayer player, Component text, int ticks) {
		FLASHES.put(player.getUUID(), new Flash(text, Tasks.tick() + ticks));
		send(player);
	}

	private static void refresh() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			send(player);
		}
	}

	private static Component defaultLine(ServerPlayer player) {
		return Txt.of("&#d9576b❤ " + Txt.num(Math.ceil(Vitals.hp(player))) + "/" + Txt.num(Vitals.maxHp(player))
			+ "   &#7fb7a0⛨ " + Txt.num(PlayerStats.get(player, Stat.DEFENSE))
			+ "   &#5cc8d0✎ " + Txt.num(Math.floor(Mana.current(player))) + "/" + Txt.num(Mana.max(player)));
	}
}
