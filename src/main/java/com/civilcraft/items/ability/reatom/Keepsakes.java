package com.civilcraft.items.ability.reatom;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Fx;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/** The two relics. Both work from the relic bag. */
public final class Keepsakes {
	public static final String RING = "humming_ring";
	public static final String LENS = "smoke_lens";

	static final int QUIET = 100;
	static final double MEND = 0.01;
	static final double MEND_LOW = 0.03;
	static final double LOW = 0.3;
	static final double RETURN = 0.06;

	private static final PlayerState<long[]> HURT = PlayerState.of(() -> new long[1]);
	private static boolean ready;

	private Keepsakes() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (victim instanceof ServerPlayer player) {
				HURT.get(player)[0] = Tasks.tick();
			}
		});
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (killer != null && Relics.has(killer, LENS)) {
				Mana.restore(killer, Mana.max(killer) * RETURN);
				Fx.burst(killer.level(), Smoke.chest(mob), 0.8, Smoke.SMOKE, 6, 14, "smoke_puff");
				Fx.afterimage(killer, Smoke.CLEAN, 8);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, Keepsakes::hum));
	}

	/** Share of maximum health the ring puts back each second, more the lower you are. */
	public static double mend(double healthShare) {
		return healthShare < LOW ? MEND_LOW : MEND;
	}

	/** Humming Ring: when nothing has hurt you for five seconds the missing parts are rebuilt a little each second. */
	private static void hum() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!player.isAlive() || player.isSpectator() || player.getHealth() >= player.getMaxHealth() || !Relics.has(player, RING)) {
				continue;
			}
			if (Tasks.tick() - HURT.get(player)[0] < QUIET) {
				continue;
			}
			Damage.heal(player, Vitals.maxHp(player) * mend(player.getHealth() / player.getMaxHealth()));
			Fx.burst(player.level(), player.position().add(0, 1.0, 0), 0.7, Smoke.EMBER, 3, 14, "ember");
		}
	}
}
