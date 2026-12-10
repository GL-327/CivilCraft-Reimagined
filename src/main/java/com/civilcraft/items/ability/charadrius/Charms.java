package com.civilcraft.items.ability.charadrius;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.vfx.Fx;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** The two relics. Both work from the relic bag. */
public final class Charms {
	public static final String BAND = "patient_band";
	public static final String PRIMARY = "dropped_primary";

	static final int EXTRA = 20;
	private static final int DRIFT_PERIOD = 4;
	private static boolean ready;
	private static int beat;

	private Charms() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Tasks.every(20, Charms::ease);
			Tasks.every(DRIFT_PERIOD, Charms::drift);
		});
	}

	/** Ticks a sickness has left once the band has eased it for a second, or 0 when it is gone. */
	public static int eased(int ticksLeft) {
		return Math.max(0, ticksLeft - EXTRA);
	}

	/** Patient Band: every sickness on the wearer runs out twice as fast. */
	private static void ease() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!Relics.has(player, BAND)) {
				continue;
			}
			for (MobEffectInstance effect : Lancet.sicknesses(player)) {
				int left = eased(effect.getDuration());
				player.removeEffect(effect.getEffect());
				if (left > 0) {
					player.addEffect(new MobEffectInstance(effect.getEffect(), left, effect.getAmplifier(), effect.isAmbient(), effect.isVisible()));
				}
			}
		}
	}

	/** Dropped Primary: sneaking in the air lets you down slowly and unhurt. */
	private static void drift() {
		beat++;
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (player.isShiftKeyDown() && !player.onGround() && !player.isSpectator() && Relics.has(player, PRIMARY)) {
				player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 12, 0, true, false));
				if (beat % 3 == 0) {
					Fx.burst(player.level(), player.position().add(0, 0.8, 0), 0.5, Rite.WHITE, 2, 14, "feather");
				}
			}
		}
	}
}
