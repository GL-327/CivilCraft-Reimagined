package com.civilcraft.items.ability.wreckage;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Ring Cleaver: throws the head as a wheel along the line you are looking down. It cuts everything on the way out, stops at the
 * first wall and comes back along the very same path, hotter, cutting everything again. Each enemy is hit once on each leg.
 */
public final class Wheel {
	public static final String AXE = "ring_cleaver";

	static final double SPEED = 1.1;
	static final int STEPS = 16;
	static final double RADIUS = 1.7;
	static final double OUT = 1.0;
	static final double BACK = 1.5;
	private static final int WIND = 4;
	private static final int CATCH = 4;

	private Wheel() {
	}

	/** Weapon hits dealt on the way out. */
	public static double out() {
		return OUT;
	}

	/** Weapon hits dealt on the way back. */
	public static double back() {
		return BACK;
	}

	public static boolean spin(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 look = player.getLookAngle();
		Vec3 start = player.getEyePosition().add(look.scale(0.8)).add(0, -0.45, 0);
		List<Vec3> path = new ArrayList<>();
		path.add(start);
		boolean wall = false;
		for (int i = 0; i < STEPS; i++) {
			Vec3 last = path.get(path.size() - 1);
			Vec3 next = last.add(look.scale(SPEED));
			if (level.clip(new ClipContext(last, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) {
				wall = true;
				break;
			}
			path.add(next);
		}
		if (path.size() < 3) {
			Hue.tell(player, "&cNo room to throw it");
			return false;
		}
		int last = path.size() - 1;
		boolean hitWall = wall;
		double base = Damage.meleeBase(player);

		// Wind-up: the head is torn off the haft with a heavy sweep.
		Fx.slash(level, player.position().add(0, 1.1, 0), player.getYRot(), 0, 3.2, Hue.STEEL, WIND + 2, "slash_heavy");
		Sfx.play(level, player.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 0.6f);
		Sfx.play(level, player.position(), SoundEvents.CHAIN.placeSound().orElseThrow().value(), 1.0f, 0.5f);

		Tasks.later(WIND, () -> {
			if (player.isRemoved() || !player.isAlive()) {
				return;
			}
			Scene scene = Scene.at(level, start).budget(SceneVfx.Kind.COSMETIC, 3).lifetime(last * 2 + CATCH + 6);
			ItemDisplayElement wheel = scene.add(Displays.fullBright(Displays.item(Fx.stack("ring_segment", Hue.STEEL), at(start, start, 0, 1.8f))));
			ItemDisplayElement halo = scene.add(Displays.fullBright(Displays.item(Fx.stack("ring_clean", Hue.RIM), at(start, start, 0, 2.4f))));
			ItemDisplayElement spark = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("weld_flash", Hue.HAZARD),
				Xf.identity().scale(1.3f))), Display.BillboardConstraints.CENTER));
			scene.start();
			Set<UUID> hit = new HashSet<>();
			int[] frame = {0};
			Tasks.Handle[] run = new Tasks.Handle[1];
			run[0] = Tasks.every(1, () -> {
				int f = ++frame[0];
				if (player.isRemoved() || scene.isEnded()) {
					run[0].cancel();
					scene.stop();
					return;
				}
				boolean returning = f > last;
				int index = returning ? Math.max(0, 2 * last - f) : f;
				if (f == last) {
					hit.clear();
					turn(level, path.get(last), hitWall);
					wheel.setItem(Fx.stack("ring_segment", Hue.ORANGE));
					halo.setItem(Fx.stack("ring_clean", Hue.HAZARD));
				}
				if (f > 2 * last) {
					catchIt(level, player, scene, wheel, halo, start);
					run[0].cancel();
					return;
				}
				Vec3 pos = path.get(index);
				scene.tween(wheel, at(start, pos, f, 1.8f), 1);
				scene.tween(halo, at(start, pos, -f, returning ? 3.0f : 2.4f), 1);
				scene.tween(spark, Xf.at(pos.subtract(start)).scale(returning ? 1.7f : 1.3f), 1);
				if (f % 3 == 0) {
					Fx.burst(level, pos, 0.5, returning ? Hue.ORANGE : Hue.RIM, 2, 8, "spark");
				}
				for (LivingEntity enemy : Gear.nearby(level, pos, RADIUS, Gear.enemies(player))) {
					if (hit.add(enemy.getUUID())) {
						Damage.deal(enemy, player, Hit.melee(base * (returning ? BACK : OUT)).knockback(0.15).ignoringIFrames());
						Fx.impact(level, Hue.chest(enemy), 0.5, returning ? Hue.ORANGE : Hue.STEEL);
						Sfx.play(level, enemy.position(), SoundEvents.ANVIL_LAND, 0.5f, returning ? 1.2f : 0.9f);
					}
				}
			});
		});
		return true;
	}

	private static Xf at(Vec3 start, Vec3 pos, int turn, float size) {
		return Xf.at(pos.subtract(start)).rotY(turn * 40f).rotX(90).scale(size);
	}

	/** Where it stops: a cracked ring on the ground, sparks, and the wheel turns round. */
	private static void turn(ServerLevel level, Vec3 at, boolean wall) {
		Fx.ring(level, at, 1.8, Hue.HAZARD, 12, "ring_cracked");
		Fx.burst(level, at, 1.2, Hue.HAZARD, 10, 14, "weld_flash");
		Sfx.play(level, at, wall ? SoundEvents.ANVIL_LAND : SoundEvents.CHAIN.placeSound().orElseThrow().value(), 1.0f, wall ? 0.6f : 1.0f);
	}

	/** Aftermath: the last stretch runs to the hand and the head is back on the haft. */
	private static void catchIt(ServerLevel level, ServerPlayer player, Scene scene, ItemDisplayElement wheel, ItemDisplayElement halo, Vec3 start) {
		Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.6)).add(0, -0.5, 0);
		scene.tween(wheel, at(start, hand, 0, 0.3f), CATCH);
		scene.tween(halo, at(start, hand, 0, 0.3f), CATCH);
		Tasks.later(CATCH, () -> {
			scene.stop();
			if (!player.isRemoved()) {
				Fx.burst(level, hand, 0.8, Hue.HAZARD, 6, 10, "weld_flash");
				Fx.ring(level, player.position(), 1.6, Hue.STEEL, 10, "ring_clean");
				Sfx.play(level, player.position(), SoundEvents.ANVIL.placeSound().orElseThrow().value(), 0.9f, 1.4f);
			}
		});
	}
}
