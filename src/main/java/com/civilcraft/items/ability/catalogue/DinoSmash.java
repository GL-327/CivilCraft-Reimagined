package com.civilcraft.items.ability.catalogue;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Niamh's Dino Smash, catalogued as N-14-MH: a fossil that came through smiling. It leaps, bites and stampedes. */
public final class DinoSmash {
	public static final String ID = "n_14_mh";

	static final int PALE = 0x9FDCFF;
	static final int DEEP = 0x3F9CFF;
	static final int WHITE = 0xEAF8FF;
	static final double RANGE = 30;
	static final int WINDUP = 10;
	static final int FALL = 10;
	static final double COMET_HITS = 6;
	static final double RING_HITS = 1.5;
	static final double[] RINGS = {3.5, 6, 8.5};
	static final int HOLD_TICKS = 40;
	static final int WEAK_PERCENT = 30;
	static final int WEAK_TICKS = 100;
	static final int BITE_EVERY = 4;
	static final double BITE_EXTRA_PERCENT = 200;
	static final double BITE_HEAL = 0.06;
	static final double STAMPEDE_LENGTH = 14;
	static final double STAMPEDE_HITS = 5;

	private static final class Bite {
		final Gear.Streak streak = new Gear.Streak();
		UUID biting;
	}

	private static final PlayerState<Bite> BITES = PlayerState.of(Bite::new);
	private static boolean ready;

	private DinoSmash() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Cat.init();
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			if (player == null || strike.kind() != Hit.Kind.MELEE || Gear.weaponForm(player, ID) == 0) {
				return;
			}
			Bite bite = BITES.get(player);
			boolean due = bite.streak.due(null, BITE_EVERY);
			if (due) {
				strike.addPercent(BITE_EXTRA_PERCENT);
			}
			strike.onLand(() -> {
				bite.streak.advance(null, BITE_EVERY);
				if (due) {
					bite.biting = strike.victim().getUUID();
				}
			});
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (!(attacker instanceof ServerPlayer player)) {
				return;
			}
			Bite bite = BITES.peek(player.getUUID());
			if (bite == null || bite.biting == null || !bite.biting.equals(victim.getUUID())) {
				return;
			}
			bite.biting = null;
			bite(player, victim, amount);
		});
	}

	/** Weapon hits dealt by the comet at its centre. */
	public static double cometHits() {
		return COMET_HITS;
	}

	private static void bite(ServerPlayer player, LivingEntity victim, double amount) {
		ServerLevel level = player.level();
		Vec3 at = victim.position().add(0, victim.getBbHeight() * 0.6, 0);
		Vec3 toward = at.subtract(player.getEyePosition());
		Fx.slash(level, at, Cat.yawOf(toward), 0, 3.4, PALE, 8, "slash_heavy");
		Fx.slash(level, at, Cat.yawOf(toward), 180, 3.4, WHITE, 8, "slash_jagged");
		Fx.burst(level, at, 1.6, WHITE, 8, 9, "bite_arc");
		Fx.burst(level, at, 1.4, PALE, 8, 10, "shard");
		Sfx.play(level, at, SoundEvents.PLAYER_ATTACK_CRIT, 1.2f, 0.6f);
		Damage.heal(player, amount * BITE_HEAL);
	}

	public static boolean extinction(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		Vec3 target = Cat.aim(player, RANGE);
		Vec3 flat = Cat.flat(player);
		double hop = Math.min(0.9, 0.35 + player.position().distanceTo(target) * 0.04);
		Cat.launch(player, new Vec3(flat.x * hop, 0.9, flat.z * hop));
		Telegraph.circle(level, target, RINGS[0] + 2.5, WINDUP + FALL, PALE);
		Fx.trail(player, PALE, WINDUP + FALL, "orb_soft");
		Fx.afterimage(player, PALE, 10);
		Fx.burst(level, player.position().add(0, 0.2, 0), 1.8, WHITE, 10, 10, "snowflake");
		Sfx.play(level, player.position(), SoundEvents.ENDER_DRAGON_GROWL, 0.9f, 1.7f);
		Cat.later(player, 4, () -> Fx.afterimage(player, PALE, 10));
		Cat.later(player, WINDUP, () -> {
			Fx.comet(level, target, 16, PALE, FALL);
			Sfx.play(level, target, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8f, 1.5f);
		});
		Tasks.later(WINDUP + FALL, () -> {
			if (Cat.on(player)) {
				land(player, level, target);
			}
		});
		return true;
	}

	private static void land(ServerPlayer player, ServerLevel level, Vec3 target) {
		double base = Damage.meleeBase(player);
		Fx.impact(level, target, 3, PALE);
		Erupt.spikes(level, target, 4.5, 9, Blocks.BONE_BLOCK.defaultBlockState(), Erupt.Options.DEFAULT);
		Sfx.impactStack(level, target, 2.4f);
		for (LivingEntity enemy : Damage.area(level, target, RINGS[2] - 2.5, player, Hit.melee(base * COMET_HITS).knockback(0.2), Gear.enemies(player))) {
			Cat.hold(enemy, HOLD_TICKS);
			Cat.mark(enemy, WEAK_PERCENT, WEAK_TICKS);
			Fx.aura(enemy, PALE, WEAK_TICKS, "snowflake");
		}
		String[] sprites = {"ring_cracked", "ring_double", "ring_dotted"};
		for (int i = 0; i < RINGS.length; i++) {
			double inner = i == 0 ? 0 : RINGS[i - 1];
			double outer = RINGS[i];
			Cat.later(player, i * 3, () -> {
				Fx.ring(level, target, outer, shade(outer), 12, sprites[(int) (outer * 2) % 3]);
				for (LivingEntity enemy : Damage.area(level, target, outer, player, Hit.melee(base * RING_HITS).knockback(0.3).ignoringIFrames(),
					Gear.enemies(player).and(e -> e.position().distanceTo(target) > inner))) {
					Cat.lift(enemy, 0.35);
				}
			});
		}
	}

	private static int shade(double radius) {
		return radius > 5 ? DEEP : PALE;
	}

	public static boolean stampede(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		Vec3 flat = Cat.flat(player);
		Vec3 from = player.position().add(flat.scale(1.5));
		Vec3 to = player.position().add(flat.scale(STAMPEDE_LENGTH));
		Telegraph.line(level, from, to, 3.4, 8, PALE);
		Fx.circle(level, player.position(), 2.4, PALE, 12);
		Sfx.play(level, player.position(), SoundEvents.RAVAGER_ROAR, 1.0f, 1.2f);
		float yaw = Cat.yawOf(flat);
		Vec3 side = new Vec3(-flat.z, 0, flat.x);
		Cat.later(player, 8, () -> charge(player, level, from, to, flat, side, yaw));
		return true;
	}

	private static void charge(ServerPlayer player, ServerLevel level, Vec3 from, Vec3 to, Vec3 flat, Vec3 side, float yaw) {
		Vec3 span = to.subtract(from);
		int steps = 4;
		double base = Damage.meleeBase(player);
		Scene ghosts = Scene.at(level, from).budget(SceneVfx.Kind.COSMETIC, 5);
		double[] lanes = {-1.5, 0, 1.5};
		ItemDisplayElement[] figures = new ItemDisplayElement[lanes.length];
		for (int i = 0; i < lanes.length; i++) {
			figures[i] = ghosts.add(Displays.fullBright(Displays.item(Fx.stack("cross_shard", i == 1 ? WHITE : PALE),
				Xf.at(side.scale(lanes[i])).move(0, 1.3, 0).rotY(yaw).scale(1.8f, 2.6f, 1.8f))));
		}
		Set<UUID> thrown = new HashSet<>();
		for (int s = 1; s <= steps; s++) {
			int step = s;
			Vec3 a = from.add(span.scale((step - 1) / (double) steps));
			Vec3 b = from.add(span.scale(step / (double) steps));
			ghosts.at(2 * step - 1, () -> {
				for (int i = 0; i < lanes.length; i++) {
					ghosts.tween(figures[i], Xf.at(b.subtract(from).add(side.scale(lanes[i]))).move(0, 1.3, 0).rotY(yaw).scale(1.8f, 2.6f, 1.8f), 2);
				}
			});
			Tasks.later(2 * step, () -> {
				if (!Cat.on(player)) {
					return;
				}
				Vec3 mid = a.add(b).scale(0.5);
				Fx.burst(level, mid.add(0, 0.3, 0), 1.6, PALE, 6, 8, "snowflake");
				Fx.circle(level, mid, 1.4, WHITE, 8);
				flat(level, mid, yaw, side, step);
				List<LivingEntity> hit = Gear.along(player, a.add(0, 0.5, 0), b.add(0, 0.5, 0), 1.9);
				for (LivingEntity enemy : hit) {
					if (thrown.add(enemy.getUUID())) {
						Damage.deal(enemy, player, Hit.melee(base * STAMPEDE_HITS).knockback(0.3));
						Cat.lift(enemy, 0.95);
						Fx.burst(level, enemy.position().add(0, 1, 0), 1.2, WHITE, 6, 8, "shard");
					}
				}
			});
		}
		ghosts.lifetime(2 * steps + 3).start();
		Tasks.later(2 * steps + 2, () -> {
			Fx.impact(level, to, 1.6, PALE);
			Fx.shards(level, to, 3.2, WHITE, 14, 16);
			Fx.ring(level, to, 4.5, PALE, 12, "ring_cracked");
			Sfx.impactStack(level, to, 1.6f);
		});
	}

	/** Two stamps of cracked ground, one either side of the line, that stay a moment after the rush has gone. */
	private static void flat(ServerLevel level, Vec3 at, float yaw, Vec3 side, int step) {
		Scene prints = Scene.at(level, at).budget(SceneVfx.Kind.COSMETIC, 2);
		for (int k = -1; k <= 1; k += 2) {
			ItemDisplayElement print = prints.add(Displays.fullBright(Displays.item(Fx.stack("crack_decal", PALE),
				Xf.at(side.scale(k * 0.9)).move(0, 0.07, 0).rotY(yaw + (step % 2 == 0 ? 0 : 12)).rotX(90).scale(1.6f))));
			prints.at(14, () -> print.setItem(Fx.stack("crack_decal", 0x4C7088)));
		}
		prints.lifetime(24).start();
	}
}
