package com.civilcraft.items.ability.catalogue2;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.catalogue.Cat;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Burrow: a pick that went into the ground and has not come out yet. Swing it and you go in with it. */
public final class Burrow {
	public static final String ID = "n_54_bw";

	static final int WINDUP = 6;
	static final int RUN = 12;
	static final double SPEED = 1.25;
	static final double THROUGH_HITS = 3;
	static final double ERUPT_HITS = 2.5;
	static final double ERUPT_RADIUS = 4.5;
	static final double COLLAPSE_HITS = 1;
	private static final int ROCK = 0x9A7448;
	private static final int AMBER = 0xFFB52E;

	private Burrow() {
	}

	/** How far the run goes in blocks. */
	public static double length() {
		return SPEED * RUN;
	}

	public static boolean dig(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		Vec3 flat = Cat.flat(player);
		Vec3 from = player.position();
		Vec3 to = from.add(flat.scale(length()));
		// Wind-up: the floor cracks round your feet and a line shows where the run ends.
		Telegraph.line(level, from, to, 2.4, WINDUP, ROCK);
		Fx.crack(level, from, 2.6, ROCK, WINDUP + 16);
		Fx.circle(level, from, 1.8, AMBER, WINDUP + 4);
		Sfx.play(level, from, SoundEvents.GRAVEL.breakSound().orElseThrow().value(), 1.4f, 0.5f);
		Cat.later(player, WINDUP, () -> run(player, level, from, flat));
		return true;
	}

	private static void run(ServerPlayer player, ServerLevel level, Vec3 from, Vec3 flat) {
		// Strike: you go under. Nothing can see you and everything you pass is thrown up.
		player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, RUN + 4, 0, false, false));
		Fx.burst(level, from.add(0, 0.5, 0), 2.0, ROCK, 10, 14, "shard");
		Fx.pillar(level, from, 3, 0.9, AMBER, 10);
		Sfx.play(level, from, SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 1.6f);
		Set<LivingEntity> thrown = new HashSet<>();
		int[] step = {0};
		Tasks.Handle[] run = new Tasks.Handle[1];
		run[0] = Tasks.every(1, () -> {
			if (!Cat.on(player)) {
				run[0].cancel();
				return;
			}
			step[0]++;
			Cat.launch(player, new Vec3(flat.x * SPEED, -0.1, flat.z * SPEED));
			Vec3 at = player.position();
			if (step[0] % 2 == 0) {
				Fx.crack(level, at, 1.8, ROCK, 40);
				Fx.burst(level, at.add(0, 0.3, 0), 1.2, ROCK, 4, 10, "shard");
			}
			for (LivingEntity enemy : Cat.foes(player, at, 1.8)) {
				if (thrown.add(enemy)) {
					Damage.deal(enemy, player, Shelf.hit(player, THROUGH_HITS).knockback(0));
					Cat.lift(enemy, 0.6);
					Fx.impact(level, enemy.position(), 0.6, AMBER);
				}
			}
			if (step[0] >= RUN) {
				run[0].cancel();
				erupt(player, level, from, thrown);
			}
		});
	}

	private static void erupt(ServerPlayer player, ServerLevel level, Vec3 from, Set<LivingEntity> thrown) {
		// Follow-through: you come up under whatever is at the end of it.
		Vec3 at = player.position();
		player.removeEffect(MobEffects.INVISIBILITY);
		Fx.impact(level, at, 2.4, AMBER);
		Fx.pillar(level, at, 6, 1.4, ROCK, 14);
		Fx.ring(level, at, ERUPT_RADIUS + 1.5, ROCK, 16, "ring_cracked");
		Fx.burst(level, at.add(0, 0.8, 0), 3.4, ROCK, 16, 18, "shard");
		Sfx.play(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.0f, 0.8f);
		for (LivingEntity enemy : Damage.area(level, at, ERUPT_RADIUS, player, Shelf.hit(player, ERUPT_HITS).knockback(0.2), Gear.enemies(player))) {
			Cat.lift(enemy, 0.9);
			Cat.hold(enemy, 20);
			Cat.mark(enemy, 20, 60);
		}
		// Aftermath: the tunnel behind you comes down on what followed.
		Cat.later(player, 16, () -> {
			Vec3 low = new Vec3(0, 0.5, 0);
			for (LivingEntity enemy : Gear.along(player, from.add(low), at.add(low), 1.6)) {
				Damage.deal(enemy, player, Shelf.hit(player, COLLAPSE_HITS).knockback(0));
				Gear.slow(enemy, 45, 50);
			}
			Vec3 span = at.subtract(from);
			for (int i = 0; i <= 4; i++) {
				Vec3 spot = from.add(span.scale(i / 4.0));
				Fx.burst(level, spot.add(0, 0.4, 0), 1.6, ROCK, 6, 14, "smoke_puff");
			}
			Sfx.play(level, from.add(span.scale(0.5)), SoundEvents.GRAVEL.fallSound().orElseThrow().value(), 1.5f, 0.5f);
		});
	}
}
