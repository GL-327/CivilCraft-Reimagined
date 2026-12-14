package com.civilcraft.items.ability.care;

import static com.civilcraft.stats.Stat.DEFENSE;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.vfx.Fx;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/** The two relics. Both work from the relic bag. */
public final class Gifts {
	public static final String NOTE = "kind_note";
	public static final String BUTTON = "held_button";

	static final double NOTE_RANGE = 10;
	static final double NOTE_BELOW = 0.6;
	static final double NOTE_HEAL = 0.03;
	static final int NOTE_EVERY = 4;
	static final int STILL_SECONDS = 2;
	static final int HELD_DEFENSE = 60;
	private static final int PERIOD = 10;
	private static final String KEY = "held_button";

	private static final PlayerState<int[]> STILL = PlayerState.of(() -> new int[1]);
	private static boolean ready;
	private static int beat;

	private Gifts() {
	}

	public static void init() {
		Buffs.init();
		if (ready) {
			return;
		}
		ready = true;
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PERIOD, Gifts::tick));
	}

	private static void tick() {
		beat++;
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!player.isAlive() || player.isSpectator()) {
				continue;
			}
			if (Relics.has(player, BUTTON)) {
				int[] held = STILL.get(player);
				held[0] = player.isShiftKeyDown() && player.onGround() ? held[0] + 1 : 0;
				if (held[0] >= STILL_SECONDS * 20 / PERIOD) {
					Buffs.give(player, KEY, StatMap.of(DEFENSE, HELD_DEFENSE), PERIOD + 10);
					if (beat % 4 == 0) {
						Fx.burst(player.level(), player.position().add(0, 1, 0), 0.7, Care.PINK, 2, 14, "mote");
					}
				}
			}
			if (beat % (NOTE_EVERY * 2) == 0 && Relics.has(player, NOTE)) {
				for (ServerPlayer other : player.level().players()) {
					if (other != player && other.isAlive() && Gear.friendly(player, other) && other.distanceTo(player) <= NOTE_RANGE
						&& other.getHealth() < other.getMaxHealth() * NOTE_BELOW) {
						Damage.heal(other, Vitals.maxHp(other) * NOTE_HEAL);
						Fx.burst(player.level(), Care.chest(other), 0.8, Care.PINK, 4, 16, "mote");
						Fx.beam(player.level(), Care.chest(player), Care.chest(other), Care.GOLD, 6);
					}
				}
			}
		}
	}
}
