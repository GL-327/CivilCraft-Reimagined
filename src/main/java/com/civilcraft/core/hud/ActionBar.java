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
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

/** The stat line where the hearts used to be: health, defense, hunger and mana. Features show a message over it with {@link #flash}. */
public final class ActionBar {
	private static final int PERIOD_TICKS = 10;
	/** Half the hotbar's width, which the stat line matches. */
	private static final int HALF_BAR = 91;
	private static final int GAP = 6;
	private static final int FULL_FOOD = 20;
	/** At this much hunger or less the player cannot sprint. */
	private static final int LOW_FOOD = 6;
	private static final int WHITE = 0xFFFFFF;
	private static final int HEALTH_RGB = 0xFF6F7F;
	private static final int HEALTH_DIM = 0xC24F62;
	private static final int OVERHEAL_RGB = 0xFFD36A;
	private static final int DEFENSE_RGB = 0x8FE0B4;
	private static final int FOOD_RGB = 0xF2B45A;
	private static final int FOOD_LOW_RGB = 0xFF6A3D;
	private static final int MANA_RGB = 0x74E4F4;
	private static final int MANA_DIM = 0x3FA3C4;

	private record Flash(Component text, long untilTick) {
	}

	private static final Map<UUID, Flash> FLASHES = new HashMap<>();
	private static volatile BiFunction<ServerPlayer, Component, Component> dresser = (player, line) -> line;
	/** Players who have something over their hotbar right now, so it can be cleared once when there is nothing left to show. */
	private static final Set<UUID> SHOWING = new HashSet<>();

	private ActionBar() {
	}

	/** Lets one feature draw beside the line. It is handed the line as it is about to go out and returns what goes out in its place. */
	public static void setDresser(BiFunction<ServerPlayer, Component, Component> with) {
		dresser = with;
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
			return line(player, flash.text);
		}
		FLASHES.remove(player.getUUID());
		return line(player, null);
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

	/**
	 * The stats, drawn in the hud font on the row where the hearts and hunger were: health on the left under the hearts' place,
	 * mana on the right under the hunger's, defense in the middle and hunger beside it once it is below full. The line is exactly
	 * as wide as the hotbar, so everything lines up with it. A flash goes on top at the usual height and moves nothing.
	 */
	private static Component line(ServerPlayer player, Component flash) {
		MutableComponent out = stats(player);
		if (flash == null || flash.getString().isEmpty()) {
			return out;
		}
		int width = Glyphs.width(out.getString());
		int flashWidth = Glyphs.width(flash.getString());
		return out.append(HudFont.text(HudFont.space(-width / 2 - flashWidth / 2), WHITE)).append(flash)
			.append(HudFont.text(HudFont.space(width - width / 2 - (flashWidth - flashWidth / 2)), WHITE));
	}

	static MutableComponent stats(ServerPlayer player) {
		double max = Vitals.maxHp(player);
		double hp = Math.ceil(Vitals.hp(player));
		double extra = Math.ceil(player.getAbsorptionAmount() / player.getMaxHealth() * max);
		boolean over = extra > 0;
		MutableComponent left = Component.empty()
			.append(HudFont.text(String.valueOf(over ? HudFont.OVERHEAL : HudFont.HEALTH) + HudFont.space(2), WHITE))
			.append(HudFont.text(Txt.num(hp + extra), over ? OVERHEAL_RGB : HEALTH_RGB))
			.append(HudFont.text("/" + Txt.num(max), HEALTH_DIM));
		MutableComponent middle = Component.empty()
			.append(HudFont.text(String.valueOf(HudFont.DEFENSE) + HudFont.space(2), WHITE))
			.append(HudFont.text(Txt.num(Math.round(PlayerStats.get(player, Stat.DEFENSE))), DEFENSE_RGB));
		int food = player.getFoodData().getFoodLevel();
		if (food < FULL_FOOD) {
			middle.append(HudFont.text(HudFont.space(8) + HudFont.FOOD + HudFont.space(2), WHITE))
				.append(HudFont.text(String.valueOf(food), food <= LOW_FOOD ? FOOD_LOW_RGB : FOOD_RGB));
		}
		MutableComponent right = Component.empty()
			.append(HudFont.text(Txt.num(Math.floor(Mana.current(player))), MANA_RGB))
			.append(HudFont.text("/" + Txt.num(Mana.max(player)) + HudFont.space(2), MANA_DIM))
			.append(HudFont.text(String.valueOf(HudFont.MANA), WHITE));
		int l = Glyphs.width(left.getString());
		int m = Glyphs.width(middle.getString());
		int r = Glyphs.width(right.getString());
		// From the hotbar's left edge: the middle is centred, the right ends on the hotbar's right edge, and nothing overlaps.
		int toMiddle = Math.max(GAP, HALF_BAR - m / 2 - l);
		int toRight = Math.max(GAP, 2 * HALF_BAR - r - (l + toMiddle + m));
		return Component.empty().append(left).append(HudFont.text(HudFont.space(toMiddle), WHITE)).append(middle)
			.append(HudFont.text(HudFont.space(toRight), WHITE)).append(right);
	}
}
