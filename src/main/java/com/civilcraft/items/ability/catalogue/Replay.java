package com.civilcraft.items.ability.catalogue;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** N-08-RP "Replay": the sword keeps the hits it lands and can play them all back at once. */
public final class Replay {
	public static final String ID = "n_08_rp";

	static final int MAX_HITS = 12;
	static final int FORGET = 200;
	static final double GROWTH = 0.06;
	static final double SPLASH = 0.35;
	static final double SPLASH_RADIUS = 4;
	static final int WINDUP = 12;
	private static final int BLUE = 0x7FC4FF;
	private static final int WHITE = 0xEAF6FF;

	private static final class Reel {
		final Deque<Double> hits = new ArrayDeque<>();
		long last;
	}

	private static final PlayerState<Reel> REELS = PlayerState.of(Reel::new);
	private static boolean ready;

	private Replay() {
	}

	/** The damage a reel of hits plays back as: what they cost the victims, and a little more for each one stored. */
	public static double playback(double[] hits) {
		double sum = 0;
		for (double hit : hits) {
			sum += hit;
		}
		return sum * (1 + GROWTH * hits.length);
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (!(attacker instanceof ServerPlayer player) || victim == player || kind != Hit.Kind.MELEE || Gear.weaponForm(player, ID) == 0 || amount <= 0) {
				return;
			}
			Reel reel = REELS.get(player);
			if (Tasks.tick() - reel.last > FORGET) {
				reel.hits.clear();
			}
			reel.last = Tasks.tick();
			reel.hits.addLast(amount);
			while (reel.hits.size() > MAX_HITS) {
				reel.hits.removeFirst();
			}
			ServerLevel level = player.level();
			Vec3 at = victim.position().add(0, victim.getBbHeight() * 0.6, 0);
			Fx.burst(level, at, 0.9, BLUE, 3, 6, "spark");
			Sfx.play(level, at, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6f, 0.7f + 0.07f * reel.hits.size());
		});
	}

	public static boolean play(AbilityUse use) {
		ServerPlayer player = use.player();
		Reel reel = REELS.peek(player.getUUID());
		if (reel == null || reel.hits.isEmpty() || Tasks.tick() - reel.last > FORGET) {
			return false;
		}
		LivingEntity target = Gear.aimedEnemy(player, 20);
		if (target == null) {
			target = Gear.nearestEnemy(player, player.position(), 12);
		}
		if (target == null) {
			return false;
		}
		double[] hits = reel.hits.stream().mapToDouble(Double::doubleValue).toArray();
		reel.hits.clear();
		double total = playback(hits);
		ServerLevel level = use.level();
		LivingEntity victim = target;
		Fx.circle(level, player.position(), 3.0, BLUE, WINDUP + 2);
		Fx.orb(level, player.getEyePosition().add(player.getLookAngle().scale(1.2)), 0.9, BLUE, WINDUP);
		Sfx.risingChime(level, player.position(), 4, 3, 0.7f);
		Cat.later(player, WINDUP, () -> {
			if (!victim.isAlive()) {
				return;
			}
			Vec3 at = victim.position().add(0, victim.getBbHeight() * 0.6, 0);
			for (int k = 0; k < hits.length; k++) {
				Fx.slash(level, at, k * 360f / hits.length, (k * 37) % 180, 2.4 + 0.1 * (k % 4), k % 2 == 0 ? BLUE : WHITE, 6, k % 2 == 0 ? "slash_thin" : "slash_jagged");
			}
			Sfx.play(level, at, SoundEvents.PLAYER_ATTACK_STRONG, 1.3f, 0.8f);
			Cat.later(player, 2, () -> land(player, level, victim, total, hits.length));
		});
		return true;
	}

	private static void land(ServerPlayer player, ServerLevel level, LivingEntity victim, double total, int count) {
		Vec3 at = victim.position();
		Damage.deal(victim, player, Hit.trueDamage(total).ignoringIFrames());
		Damage.area(level, at, SPLASH_RADIUS, player, Hit.trueDamage(total * SPLASH).ignoringIFrames(), Gear.enemies(player).and(e -> e != victim));
		Fx.impact(level, at, 0.8 + 0.15 * count, BLUE);
		Fx.ring(level, at, SPLASH_RADIUS + 1, WHITE, 12, "ring_double");
		Fx.shards(level, at, 2.4, BLUE, 8 + count, 14);
	}
}
