package com.civilcraft.items.ability.care;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Bowknot Bow: a fully drawn arrow ties its target to the spot it stands on. The ribbon lets it wander a few blocks and pulls
 * it back each time it tries to leave, and every pull stings. Bosses cannot be tied, so they only take the knot.
 */
public final class Bowknot {
	public static final String BOW = "bowknot_bow";

	static final double LEASH = 3.5;
	static final int TICKS = 120;
	static final int MOST_TUGS = 6;
	static final double TUG = 0.5;
	static final double SNAP = 1.2;
	private static final int WIND = 6;
	private static final Set<UUID> TIED = new HashSet<>();
	private static boolean ready;

	private Bowknot() {
	}

	public static void init() {
		BowShots.init();
		if (!ready) {
			ready = true;
			ServerLifecycleEvents.SERVER_STOPPED.register(server -> TIED.clear());
		}
	}

	public static boolean tie(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity target = use.context().target();
		if (target == null || !BowShots.lastShotWasFull(player) || TIED.contains(target.getUUID())) {
			return false;
		}
		ServerLevel level = player.level();
		Vec3 knot = target.position();
		boolean bound = !Gear.resistsControl(target);
		double base = Damage.meleeBase(player);
		TIED.add(target.getUUID());

		// Wind-up: ribbon curls out of the arrow and wraps the target.
		Fx.burst(level, Care.chest(target), 1.0, Care.PINK, 6, 14, "care_curl");
		Fx.aura(target, Care.ROSE, 30, "care_curl");
		Sfx.play(level, knot, SoundEvents.WOOL.placeSound().orElseThrow().value(), 1.4f, 1.3f);

		// Strike: a knot drops to the ground with a lace circle round it.
		Tasks.later(WIND, () -> {
			Scene post = Scene.at(level, knot).budget(SceneVfx.Kind.COSMETIC, 1);
			var bow = post.add(Displays.fullBright(Displays.item(Fx.stack("stitch_knot", Care.ROSE), Xf.at(0, 0.1, 0).rotX(90).scale(0.2f))));
			post.at(1, () -> post.tween(bow, Xf.at(0, 0.1, 0).rotX(90).scale(1.5f), 8));
			post.lifetime(TICKS).start();
			Fx.ring(level, knot, LEASH, Care.CREAM, TICKS, "care_lace");
			Sfx.play(level, knot, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.6f);
			if (!bound) {
				Damage.deal(target, player, Hit.ability(base * SNAP, 0).ignoringIFrames());
			}
		});

		// Follow-through: the ribbon pulls it back every time it strays and each pull stings.
		int[] tugs = {0};
		Tasks.Handle hold = Tasks.every(2, () -> {
			if (!target.isAlive() || player.isRemoved()) {
				return;
			}
			if (bound && target instanceof Mob mob) {
				Vec3 off = target.position().subtract(knot).multiply(1, 0, 1);
				if (off.length() > LEASH) {
					Vec3 pull = off.normalize().scale(-0.45);
					target.setDeltaMovement(pull.x, Math.max(0.1, target.getDeltaMovement().y), pull.z);
					mob.getNavigation().stop();
					if (tugs[0] < MOST_TUGS) {
						tugs[0]++;
						Damage.deal(target, player, Hit.ability(base * TUG, 0).ignoringIFrames());
						Fx.burst(level, Care.chest(target), 0.7, Care.GOLD, 4, 10, "mote");
						Sfx.play(level, target.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 0.8f, 0.6f + 0.1f * tugs[0]);
					}
				}
			}
		});
		Tasks.Handle ribbon = Tasks.every(4, () -> {
			if (target.isAlive()) {
				Fx.beam(level, knot.add(0, 0.3, 0), Care.chest(target), Care.PINK, 5);
			}
		});

		// Aftermath: the knot comes undone with a snap.
		Tasks.later(WIND + TICKS, () -> {
			hold.cancel();
			ribbon.cancel();
			TIED.remove(target.getUUID());
			Vec3 at = target.isAlive() ? target.position() : knot;
			if (target.isAlive() && bound && !player.isRemoved()) {
				Damage.deal(target, player, Hit.ability(base * SNAP, 0).ignoringIFrames());
			}
			Fx.impact(level, at, 0.7, Care.PINK);
			Fx.burst(level, at.add(0, 1, 0), 1.6, Care.ROSE, 12, 22, "mote");
			Sfx.play(level, at, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.2f, 1.9f);
		});
		return true;
	}
}
