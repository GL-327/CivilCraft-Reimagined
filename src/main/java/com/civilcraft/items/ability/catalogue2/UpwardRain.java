package com.civilcraft.items.ability.catalogue2;

import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.catalogue.Cat;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** N-49-UR "Upward Rain": a storm falling the wrong way. It lifts what it passes through and, when it stops, everything comes down together. */
public final class UpwardRain {
	public static final String ID = "n_49_ur";

	static final double REACH = 22;
	static final double RADIUS = 6.5;
	static final int WINDUP = 10;
	static final int LIFT = 70;
	static final int PULSE = 10;
	static final double PULSE_HITS = 0.5;
	static final double LAND_BASE = 1.2;
	static final double LAND_PER_BLOCK = 0.8;
	static final double LAND_MOST = 8;
	private static final int RAIN = 0x8FC4FF;
	private static final int PALE = 0xE4F2FF;
	private static final int STREAKS = 10;

	private UpwardRain() {
	}

	/** Weapon hits an enemy takes on landing after rising {@code blocks}. */
	public static double landingHits(double blocks) {
		return Math.min(LAND_MOST, LAND_BASE + LAND_PER_BLOCK * Math.max(0, blocks));
	}

	public static boolean weather(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		Vec3 at = Cat.aim(player, REACH);
		// Wind-up: the ground darkens and the first drops leave it.
		Telegraph.circle(level, at, RADIUS, WINDUP, RAIN);
		Fx.circle(level, at, RADIUS, RAIN, WINDUP + 14);
		Fx.shards(level, at, RADIUS * 0.7, PALE, 8, WINDUP + 10);
		Sfx.play(level, at, SoundEvents.WEATHER_RAIN_ABOVE, 1.4f, 0.6f);
		Cat.later(player, WINDUP, () -> rise(player, level, at));
		return true;
	}

	private static void rise(ServerPlayer player, ServerLevel level, Vec3 at) {
		// Strike: the rain starts to climb and everything in the circle starts with it.
		Map<LivingEntity, Double> start = new LinkedHashMap<>();
		for (LivingEntity enemy : Cat.foes(player, at, RADIUS)) {
			start.put(enemy, enemy.getY());
			if (!Gear.resistsControl(enemy)) {
				enemy.addEffect(new MobEffectInstance(MobEffects.LEVITATION, LIFT, 1, false, false));
			}
			Damage.deal(enemy, player, Shelf.hit(player, PULSE_HITS).knockback(0));
		}
		streaks(level, at);
		Fx.pillar(level, at, 9, RADIUS * 0.6, RAIN, LIFT);
		Sfx.play(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 1.6f);
		for (int t = PULSE; t < LIFT; t += PULSE) {
			Cat.later(player, t, () -> {
				for (LivingEntity enemy : start.keySet()) {
					if (enemy.isAlive()) {
						Damage.deal(enemy, player, Shelf.hit(player, PULSE_HITS).knockback(0).ignoringIFrames());
						Fx.burst(level, Shelf.chest(enemy), 0.9, PALE, 3, 8, "rain_streak");
					}
				}
			});
		}
		// Follow-through: the rain stops. What it held lets go together.
		Cat.later(player, LIFT, () -> {
			Fx.ring(level, at, RADIUS, PALE, 14, "ring_double");
			Map<LivingEntity, Double> risen = new LinkedHashMap<>();
			for (Map.Entry<LivingEntity, Double> entry : start.entrySet()) {
				LivingEntity enemy = entry.getKey();
				if (!enemy.isAlive()) {
					continue;
				}
				risen.put(enemy, enemy.getY() - entry.getValue());
				enemy.removeEffect(MobEffects.LEVITATION);
				Shelf.shove(enemy, new Vec3(0, -1.8, 0));
			}
			Cat.later(player, 6, () -> land(player, level, at, risen));
		});
	}

	private static void land(ServerPlayer player, ServerLevel level, Vec3 at, Map<LivingEntity, Double> risen) {
		for (Map.Entry<LivingEntity, Double> entry : risen.entrySet()) {
			LivingEntity enemy = entry.getKey();
			if (!enemy.isAlive()) {
				continue;
			}
			Damage.deal(enemy, player, Shelf.hit(player, landingHits(entry.getValue())).knockback(0.1).ignoringIFrames());
			Fx.impact(level, enemy.position(), 0.9, RAIN);
		}
		// Aftermath: a standing pool where it came down.
		Gear.slowZone(player, at, RADIUS, 60, 30, RAIN);
		Fx.burst(level, at.add(0, 0.4, 0), RADIUS * 0.8, PALE, 12, 20, "orb_soft");
		Sfx.play(level, at, SoundEvents.GENERIC_SPLASH, 1.4f, 0.8f);
	}

	/** Streaks of rain that climb out of the circle for as long as the lift lasts. */
	private static void streaks(ServerLevel level, Vec3 at) {
		Scene scene = Scene.at(level, at).budget(SceneVfx.Kind.COSMETIC, STREAKS);
		ItemDisplayElement[] drops = new ItemDisplayElement[STREAKS];
		double[][] spot = new double[STREAKS][];
		for (int i = 0; i < STREAKS; i++) {
			double angle = i * 2.399;
			double radius = RADIUS * 0.9 * Math.sqrt((i + 0.5) / STREAKS);
			spot[i] = new double[] {Math.cos(angle) * radius, Math.sin(angle) * radius};
			drops[i] = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("rain_streak", PALE), Xf.at(spot[i][0], 0.4, spot[i][1]).scale(1.6f))),
				net.minecraft.world.entity.Display.BillboardConstraints.VERTICAL));
		}
		scene.every(2, () -> {
			int phase = (scene.age() / 2 + 3) % 5;
			for (int i = 0; i < STREAKS; i++) {
				int p = (phase + i) % 5;
				double y = 0.4 + p * 2.0;
				scene.tween(drops[i], Xf.at(spot[i][0], y, spot[i][1]).scale(1.6f), p == 0 ? 0 : 2);
			}
		});
		scene.lifetime(LIFT).start();
	}
}
