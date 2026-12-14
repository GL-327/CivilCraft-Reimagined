package com.civilcraft.items.ability.directorate;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Signing Pen: it writes a name over an enemy and the enemy is yours for a few seconds. It turns on the nearest other enemy, hits
 * twice as hard and cannot hurt a player. When the contract runs out it is left shaken. Anything that shrugs off control will not sign.
 */
public final class Pen {
	public static final String SWORD = "signing_pen";

	static final double REACH = 24;
	static final int TICKS = 140;
	static final double TURN_RANGE = 16;
	static final double HITS_HARDER = 2.0;
	private static final int STROKES = 20;
	private static final int WRITE = 16;

	private record Signed(UUID owner, long until) {
	}

	private static final Map<UUID, Signed> SIGNED = new HashMap<>();
	private static boolean ready;

	private Pen() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (strike.attacker() == null || !isSigned(strike.attacker())) {
				return;
			}
			if (strike.victim() instanceof Player) {
				strike.multiply(0);
			} else {
				strike.multiply(HITS_HARDER);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> SIGNED.clear());
	}

	public static boolean isSigned(net.minecraft.world.entity.Entity entity) {
		Signed signed = SIGNED.get(entity.getUUID());
		return signed != null && signed.until() > Tasks.tick();
	}

	private static @Nullable LivingEntity nearestOther(ServerPlayer player, ServerLevel level, Mob mob) {
		LivingEntity best = null;
		double bestDistance = Double.MAX_VALUE;
		for (LivingEntity other : Gear.nearby(level, mob.position(), TURN_RANGE, e -> e != mob && e instanceof Mob && Gear.enemies(player).test(e) && !isSigned(e))) {
			double distance = other.distanceToSqr(mob);
			if (distance < bestDistance) {
				best = other;
				bestDistance = distance;
			}
		}
		return best;
	}

	/** A cursive flourish: where the n-th of {@code STROKES} dots of the signature sits, as sideways and up from the start. */
	static double[] stroke(int n) {
		double t = n / (double) (STROKES - 1);
		double x = 1.0 * (2 * t - 1) + 0.28 * Math.sin(t * 20);
		double y = 0.34 * Math.cos(t * 20) + 0.1 * t;
		return new double[] {x, y};
	}

	public static boolean sign(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		LivingEntity aimed = Gear.aimedEnemy(player, REACH);
		if (aimed == null) {
			Dais.tell(player, "&cNothing in sight to sign");
			return false;
		}
		if (Gear.resistsControl(aimed) || !(aimed instanceof Mob mob)) {
			Dais.tell(player, "&cIt will not sign");
			return false;
		}
		if (isSigned(mob)) {
			Dais.tell(player, "&cIt is already signed");
			return false;
		}
		if (nearestOther(player, level, mob) == null) {
			Dais.tell(player, "&cNobody near it to turn it on");
			return false;
		}
		Vec3 start = player.position();
		Vec3 line = mob.position().subtract(start);
		double length = Math.max(1e-3, Math.hypot(line.x, line.z));
		Vec3 right = new Vec3(-line.z / length, 0, line.x / length);

		// Wind-up: ink pools under it and the signature is written in the air above its head, dot by dot.
		Fx.circle(level, mob.position(), 2.0, Dais.INK, WRITE + 8);
		Sfx.play(level, mob.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0f, 1.4f);
		Scene writing = Scene.on(mob).budget(SceneVfx.Kind.COSMETIC, STROKES);
		float top = mob.getBbHeight() + 0.9f;
		ItemDisplayElement[] dots = new ItemDisplayElement[STROKES];
		for (int i = 0; i < STROKES; i++) {
			double[] at = stroke(i);
			Xf where = Xf.at(right.x * at[0], top + at[1], right.z * at[0]);
			dots[i] = writing.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("orb_core", i % 5 == 4 ? Dais.GOLD : Dais.INK), where.scale(0.01f))),
				Display.BillboardConstraints.CENTER));
			int k = i;
			writing.at(1 + i * WRITE / STROKES, () -> writing.tween(dots[k], Xf.at(right.x * at[0], top + at[1], right.z * at[0]).scale(0.26f), 2));
		}
		writing.lifetime(TICKS).start();

		// Strike: the ink dries and the line to you turns green. It is yours.
		Tasks.later(WRITE + 4, () -> {
			if (!mob.isAlive() || player.isRemoved()) {
				writing.stop();
				return;
			}
			long until = Tasks.tick() + TICKS - WRITE - 4;
			SIGNED.put(mob.getUUID(), new Signed(player.getUUID(), until));
			Fx.impact(level, mob.position(), 0.8, Dais.GREEN);
			Fx.burst(level, Dais.chest(mob), 1.2, Dais.GREEN, 10, 16, "star4");
			Sfx.play(level, mob.position(), SoundEvents.BEACON_ACTIVATE, 1.0f, 1.8f);
			Scene aura = Fx.aura(mob, Dais.GREEN, TICKS, "chain_link");
			Tasks.Handle[] hold = new Tasks.Handle[1];
			int[] beat = new int[1];
			hold[0] = Tasks.every(5, () -> {
				if (!mob.isAlive() || Tasks.tick() >= until || player.isRemoved()) {
					hold[0].cancel();
					return;
				}
				LivingEntity target = mob.getTarget();
				if (target == null || !target.isAlive() || target instanceof Player) {
					mob.setTarget(nearestOther(player, level, mob));
				}
				if (++beat[0] % 2 == 0) {
					Fx.beam(level, Dais.chest(player), Dais.chest(mob), Dais.GREEN, 6);
				}
			});

			// Aftermath: the contract lapses and what is left of the creature stumbles.
			Tasks.later((int) (until - Tasks.tick()) + 1, () -> {
				hold[0].cancel();
				SIGNED.remove(mob.getUUID());
				aura.stop();
				if (mob.isAlive()) {
					mob.setTarget(null);
					Gear.slow(mob, 60, 60);
					Fx.burst(level, Dais.chest(mob), 1.2, Dais.INK, 8, 16, "shard");
					Fx.ring(level, mob.position(), 2.4, Dais.INK, 14, "ring_dotted");
				}
			});
		});
		return true;
	}
}
