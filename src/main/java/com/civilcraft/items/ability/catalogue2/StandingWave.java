package com.civilcraft.items.ability.catalogue2;

import com.civilcraft.core.Tasks;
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
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** N-41-WV "Standing Wave": a breaker caught at the top of its curl. Let go, it finishes the break and takes everything with it. */
public final class StandingWave {
	public static final String ID = "n_41_wv";

	static final double LENGTH = 14;
	static final double HALF_WIDTH = 2.3;
	static final int WINDUP = 8;
	static final int TRAVEL = 14;
	static final double CONTACT_HITS = 2;
	static final double BREAK_HITS = 3;
	static final double PER_BLOCK = 0.25;
	private static final int SEA = 0x58C8E8;
	private static final int FOAM = 0xF2FFFF;
	private static final int DEEP = 0x1C6EA0;

	private StandingWave() {
	}

	/** Weapon hits the break deals to something that rode the wave for {@code blocks}. */
	public static double breakHits(double blocks) {
		return BREAK_HITS + PER_BLOCK * blocks;
	}

	public static boolean crest(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		Vec3 flat = Cat.flat(player);
		Vec3 start = player.position().add(flat.scale(1.5));
		Vec3 end = start.add(flat.scale(LENGTH));
		// Wind-up: the sea draws back and stands up where the wave will start.
		Telegraph.line(level, start, end, HALF_WIDTH * 2, WINDUP, DEEP);
		Fx.circle(level, player.position(), 2.4, SEA, WINDUP + 4);
		Fx.pillar(level, start, 3.2, 1.3, SEA, WINDUP + 2);
		Sfx.play(level, start, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.2f, 0.6f);
		Cat.later(player, WINDUP, () -> run(player, level, start, flat));
		return true;
	}

	private static void run(ServerPlayer player, ServerLevel level, Vec3 start, Vec3 flat) {
		// Strike: a curl of sea glass runs the length of the line and the enemies it touches ride in front of it.
		Scene wave = Scene.at(level, start).budget(SceneVfx.Kind.COSMETIC, 2);
		ItemDisplayElement body = wave.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("crest_curl", SEA), Xf.at(0, 1.7, 0).scale(5.5f))),
			Display.BillboardConstraints.VERTICAL));
		ItemDisplayElement lip = wave.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("crest_curl", FOAM), Xf.at(0, 2.0, 0).scale(3.6f))),
			Display.BillboardConstraints.VERTICAL));
		wave.tween(body, Xf.at(flat.x * LENGTH, 1.7, flat.z * LENGTH).scale(5.5f), TRAVEL);
		wave.tween(lip, Xf.at(flat.x * LENGTH, 2.0, flat.z * LENGTH).scale(3.6f), TRAVEL);
		wave.lifetime(TRAVEL + 6).start();
		Sfx.play(level, start, SoundEvents.PLAYER_SWIM, 1.4f, 0.5f);
		Map<LivingEntity, Boolean> carried = new LinkedHashMap<>();
		int[] step = {0};
		Tasks.Handle[] run = new Tasks.Handle[1];
		run[0] = Tasks.every(1, () -> {
			if (!Cat.on(player)) {
				run[0].cancel();
				return;
			}
			step[0]++;
			Vec3 front = start.add(flat.scale(LENGTH * step[0] / TRAVEL));
			for (LivingEntity enemy : Cat.foes(player, front.add(0, 1, 0), HALF_WIDTH + 0.6)) {
				if (carried.putIfAbsent(enemy, !Gear.resistsControl(enemy)) == null) {
					Damage.deal(enemy, player, Shelf.hit(player, CONTACT_HITS).knockback(0));
					Fx.burst(level, Shelf.chest(enemy), 1.0, FOAM, 5, 10, "spark");
				}
				if (carried.get(enemy)) {
					Shelf.shove(enemy, new Vec3(flat.x * 1.0, 0.2, flat.z * 1.0));
				}
			}
			if (step[0] % 3 == 0) {
				Fx.burst(level, front.add(0, 1.2, 0), 2.0, FOAM, 5, 10, "shard");
				Fx.ring(level, front, 2.4, SEA, 8);
			}
			if (step[0] >= TRAVEL) {
				run[0].cancel();
				finish(player, level, start, front, carried);
			}
		});
	}

	private static void finish(ServerPlayer player, ServerLevel level, Vec3 start, Vec3 front, Map<LivingEntity, Boolean> carried) {
		// Follow-through: the crest comes down on the end of the line and breaks everything it carried.
		Fx.impact(level, front, 1.8, SEA);
		Fx.burst(level, front.add(0, 1.2, 0), 3.4, FOAM, 14, 16, "snowflake");
		Fx.ring(level, front, 6.5, SEA, 16, "ring_double");
		Sfx.play(level, front, SoundEvents.GENERIC_SPLASH, 1.5f, 0.6f);
		for (Map.Entry<LivingEntity, Boolean> ride : carried.entrySet()) {
			LivingEntity enemy = ride.getKey();
			if (!enemy.isAlive()) {
				continue;
			}
			double blocks = ride.getValue() ? Math.min(LENGTH, enemy.position().distanceTo(start)) : 0;
			Damage.deal(enemy, player, Shelf.hit(player, breakHits(blocks)).knockback(0.2));
			Cat.lift(enemy, 0.55);
			Gear.slow(enemy, 40, 60);
		}
		// Aftermath: a pool of cold water stays where it broke.
		Cat.later(player, 6, () -> {
			Fx.circle(level, front, 4.2, DEEP, 70);
			Gear.slowZone(player, front, 4.2, 70, 35, SEA);
			Fx.burst(level, front.add(0, 0.5, 0), 2.6, SEA, 8, 20, "orb_soft");
		});
	}
}
