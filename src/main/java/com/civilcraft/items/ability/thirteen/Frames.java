package com.civilcraft.items.ability.thirteen;

import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.StatMap;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** The two late-issue frames: a heavy one that plants itself when you stand still and a light one that runs hot while you sprint. */
public final class Frames {
	public static final String REDOUBT = "redoubt";
	public static final String VANE = "vane";

	static final int PLANT_SECONDS = 2;
	static final int AMBER = 0xFFB02E;
	static final int TEAL = 0x5CE6FF;

	private static final class Stance {
		Vec3 last = Vec3.ZERO;
		int still;
	}

	private static final PlayerState<Stance> STANCE = PlayerState.of(Stance::new);
	private static final WornAura REDOUBT_AURA = new WornAura(REDOUBT, AMBER, "hex_cell");
	private static final WornAura VANE_AURA = new WornAura(VANE, TEAL, "wisp");
	private static boolean ready;

	private Frames() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Buffs.init();
		REDOUBT_AURA.init();
		VANE_AURA.init();
	}

	/** Whole seconds spent standing still that plant the heavy frame. */
	public static boolean planted(int stillSeconds) {
		return stillSeconds >= PLANT_SECONDS;
	}

	/** Once a second while the Redoubt Frame is worn. */
	public static void redoubt(ServerPlayer player) {
		REDOUBT_AURA.keep(player);
		Stance stance = STANCE.get(player);
		Vec3 here = player.position();
		stance.still = here.distanceToSqr(stance.last) < 0.04 && player.onGround() ? stance.still + 1 : 0;
		stance.last = here;
		boolean down = planted(stance.still);
		boolean was = Buffs.has(player, "redoubt_planted");
		Buffs.set(player, "redoubt_planted", down, StatMap.of(DEFENSE, 180, STRENGTH, 50), REDOUBT);
		if (down && !was) {
			Fx.impact(player.level(), here, 0.6, AMBER);
			Sfx.play(player.level(), here, SoundEvents.ANVIL_LAND, 0.8f, 0.6f);
		}
		if (down) {
			Fx.ring(player.level(), here, 1.8, AMBER, 18, "ring_double");
		}
	}

	/** Once a second while the Vane Rig is worn. */
	public static void vane(ServerPlayer player) {
		VANE_AURA.keep(player);
		boolean running = player.isSprinting();
		Buffs.set(player, "vane_slipstream", running, StatMap.of(SPEED, 60, CRIT_DAMAGE, 35), VANE);
		if (running) {
			Fx.trail(player, TEAL, 22, "orb_soft");
		}
	}
}
