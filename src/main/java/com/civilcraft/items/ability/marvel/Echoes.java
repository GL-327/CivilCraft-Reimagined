package com.civilcraft.items.ability.marvel;

import com.civilcraft.items.ability.BowShots;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;

/** Threefold Bow: every full draw comes out more than once. Every third one comes out five times. */
public final class Echoes {
	public static final String BOW = "threefold_bow";

	static final int EVERY = 3;
	private static final double SHARE = 0.6;
	private static final double[] PAIR = {-7, 7};
	private static final double[] FAN = {-14, -7, 7, 14};
	private static final PlayerState<Gear.Streak> SHOTS = PlayerState.of(Gear.Streak::new);
	private static boolean ready;

	private Echoes() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		BowShots.init();
		BowShots.FULL_DRAW.register((shooter, arrow) -> {
			if (Gear.weaponForm(shooter, BOW) == 0) {
				return;
			}
			for (double yaw : yaws(SHOTS.get(shooter).advance(null, EVERY))) {
				BowShots.extraArrow(shooter, arrow, yaw, SHARE);
			}
		});
	}

	/** Degrees off the aim of each extra arrow: two either side of it, or four on every third full draw. */
	public static double[] yaws(boolean third) {
		return (third ? FAN : PAIR).clone();
	}
}
