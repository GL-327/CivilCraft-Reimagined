package com.civilcraft.items.ability.thirteen;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.Abilities;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Spindle Rail: hold to charge, release to send a slug through everything in a line. */
public final class RailShot {
	public static final String RAIL = "spindle_rail";

	static final int FULL = 30;
	static final int LEAST = 8;
	static final double RANGE = 40;
	static final double BASE = 3200;
	static final double FLOOR = 0.2;
	private static final double WIDTH = 0.6;
	private static final int WHITE = 0xCFEFFF;
	private static final int BLUE = 0x5CB8FF;

	private static final class Charge {
		int ticks;
	}

	private static final PlayerState<Charge> CHARGING = PlayerState.of(Charge::new);
	private static boolean ready;

	private RailShot() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(1, RailShot::tick));
	}

	/** Share of full damage for a charge of {@code ticks}: a fifth at the least, all of it at full charge. */
	public static double share(int ticks) {
		return FLOOR + (1 - FLOOR) * Math.min(1, ticks / (double) FULL);
	}

	public static boolean start(AbilityUse use) {
		ServerPlayer player = use.player();
		player.startUsingItem(InteractionHand.MAIN_HAND);
		CHARGING.get(player).ticks = 0;
		Sfx.play(player.level(), player.position(), SoundEvents.BEACON_ACTIVATE, 0.6f, 1.9f);
		Fx.ring(player.level(), player.position(), 1.2, BLUE, 10, "ring_dotted");
		return true;
	}

	private static Vec3 muzzle(ServerPlayer player) {
		return player.getEyePosition().add(player.getLookAngle().scale(1.1)).add(0, -0.25, 0);
	}

	private static void tick() {
		for (UUID id : CHARGING.ids()) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
			Charge charge = CHARGING.peek(id);
			if (player == null || charge == null) {
				CHARGING.remove(id);
				continue;
			}
			if (!player.isAlive() || !Abilities.holding(player) || Gear.weaponForm(player, RAIL) == 0) {
				CHARGING.remove(id);
				if (player.isAlive() && Gear.weaponForm(player, RAIL) > 0) {
					release(player, charge.ticks);
				}
				continue;
			}
			wind(player, charge);
		}
	}

	/** Wind-up: rings close in on the muzzle and its light swells, a note climbs, and a flash marks full charge. */
	private static void wind(ServerPlayer player, Charge charge) {
		ServerLevel level = player.level();
		if (charge.ticks < FULL) {
			charge.ticks++;
		}
		double f = charge.ticks / (double) FULL;
		if (charge.ticks % 4 == 0) {
			Fx.orb(level, muzzle(player), 0.1 + 0.22 * f, f > 0.9 ? WHITE : BLUE, 8);
		}
		if (charge.ticks % 6 == 0) {
			Fx.ring(level, player.position(), 2.4 - 1.4 * f, BLUE, 8, "ring_clean");
			Sfx.play(level, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.5f, (float) (0.6 + f));
		}
		if (charge.ticks == FULL) {
			Fx.burst(level, muzzle(player), 0.9, WHITE, 10, 8, "star4");
			Sfx.play(level, player.position(), SoundEvents.BEACON_POWER_SELECT, 0.8f, 1.8f);
			ActionBar.flash(player, Txt.of("&bRail charged"), 20);
		}
	}

	private static void release(ServerPlayer player, int ticks) {
		player.stopUsingItem();
		if (ticks < LEAST) {
			ActionBar.flash(player, Txt.of("&7The rail fizzles"), 20);
			return;
		}
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 aim = player.getLookAngle();
		HitResult wall = level.clip(new ClipContext(eye, eye.add(aim.scale(RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 end = wall.getLocation();
		Vec3 from = muzzle(player);
		double amount = BASE * share(ticks);
		Fx.beam(level, from, end, WHITE, 8);
		Fx.bolt(level, from, end, BLUE, 6);
		Fx.slash(level, from.add(aim.scale(0.8)), player.getYRot(), 90, 2.2, WHITE, 6, "slash_thin");
		Sfx.play(level, player.position(), SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 1.8f);
		Sfx.line(level, from, end, net.minecraft.core.particles.ParticleTypes.END_ROD, 1.5);
		for (LivingEntity enemy : Gear.along(player, eye, end, WIDTH)) {
			if (Damage.deal(enemy, player, Hit.ability(amount, 1.0).ignoringIFrames().knockback(0.3))) {
				Fx.impact(level, enemy.position().add(0, enemy.getBbHeight() * 0.5, 0), 0.7, BLUE);
			}
		}
		// Aftermath: a scorch where it ended, a recoil, and a pale copy of the shooter left standing.
		Tasks.later(5, () -> {
			Fx.crack(level, end, 1.4, BLUE, 40);
			Fx.shards(level, end, 1.2, WHITE, 8, 16);
		});
		Fx.afterimage(player, BLUE, 12);
		player.push(-aim.x * 0.5, 0.1, -aim.z * 0.5);
		player.needsSync = true;
	}
}
