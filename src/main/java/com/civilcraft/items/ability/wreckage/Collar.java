package com.civilcraft.items.ability.wreckage;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.CombatMath;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Holdopen Pike: clamps a collar on one enemy and spreads it open. For eight seconds a share of every point of health it loses,
 * from anyone's hand, leaves through the gap and lands on the enemies standing behind it.
 */
public final class Collar {
	public static final String PIKE = "holdopen_pike";

	static final double REACH = 22;
	static final int HOLD = 160;
	static final double LEAK = 0.6;
	static final double BEHIND = 10;
	static final double HALF_ANGLE = 40;
	static final int MOST_BEHIND = 5;
	static final double OPENING = 1.2;
	private static final int WIND = 8;
	private static final int POLL = 2;

	private static final class Held {
		LivingEntity target;
		Scene clamp;
		Tasks.Handle poll;

		void release() {
			if (poll != null) {
				poll.cancel();
			}
			if (clamp != null) {
				clamp.stop();
			}
		}
	}

	private static final PlayerState<Held[]> HELD = PlayerState.of(() -> new Held[1], slot -> {
		if (slot[0] != null) {
			slot[0].release();
		}
	});

	private Collar() {
	}

	/** The share of what the held enemy loses that goes on to those behind it. */
	public static double leaked(double hpLost) {
		return Math.max(0, hpLost) * LEAK;
	}

	public static boolean hold(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		LivingEntity enemy = Gear.aimedEnemy(player, REACH);
		if (enemy == null) {
			Hue.tell(player, "&cNothing in sight to hold open");
			return false;
		}
		Held[] slot = HELD.get(player);
		if (slot[0] != null) {
			slot[0].release();
		}
		Held held = new Held();
		held.target = enemy;
		slot[0] = held;
		double base = Damage.meleeBase(player) * 1.2;

		// Wind-up: a line of light runs from the pike to the enemy and a ring closes round its feet.
		Fx.beam(level, player.getEyePosition().add(player.getLookAngle().scale(1.2)).add(0, -0.3, 0), Hue.chest(enemy), Hue.RIM, WIND);
		Fx.ring(level, enemy.position(), 2.2, Hue.HAZARD, 14, "ring_dotted");
		Fx.orb(level, Hue.chest(enemy), 0.35, Hue.RIM, WIND);
		Sfx.play(level, enemy.position(), SoundEvents.CHAIN.placeSound().orElseThrow().value(), 1.2f, 0.6f);

		// Strike: the collar shuts and is spread open. The enemy is cut and slowed.
		Tasks.later(WIND, () -> {
			if (slot[0] != held || !enemy.isAlive() || player.isRemoved()) {
				return;
			}
			Fx.impact(level, enemy.position(), 1.0, Hue.HAZARD);
			Fx.burst(level, Hue.chest(enemy), 1.4, Hue.STEEL, 10, 14, "shard");
			Sfx.play(level, enemy.position(), SoundEvents.ANVIL_LAND, 1.0f, 0.5f);
			Damage.deal(enemy, player, Hit.melee(base).knockback(0.1));
			Gear.slow(enemy, 40, HOLD);
			held.clamp = clamp(enemy);
			float[] seen = {enemy.getHealth()};

			// Follow-through: whatever it loses from here on leaks out behind it.
			held.poll = Tasks.every(POLL, () -> {
				if (slot[0] != held || !enemy.isAlive() || player.isRemoved()) {
					finish(slot, held, level, enemy);
					return;
				}
				float now = enemy.getHealth();
				if (now < seen[0]) {
					double lost = CombatMath.toHp(seen[0] - now, enemy.getMaxHealth(), Vitals.maxHp(enemy));
					leak(player, level, enemy, leaked(lost));
				}
				seen[0] = enemy.getHealth();
			});
			Tasks.later(HOLD, () -> finish(slot, held, level, enemy));
		});
		return true;
	}

	private static void leak(ServerPlayer player, ServerLevel level, LivingEntity held, double amount) {
		if (amount < 1) {
			return;
		}
		Vec3 away = new Vec3(held.getX() - player.getX(), 0, held.getZ() - player.getZ());
		if (away.lengthSqr() < 1e-6) {
			return;
		}
		Vec3 dir = away.normalize();
		List<LivingEntity> behind = Gear.nearby(level, held.position(), BEHIND, Gear.enemies(player)).stream()
			.filter(e -> e != held && Gear.inCone(e.getX() - held.getX(), e.getZ() - held.getZ(), dir.x, dir.z, HALF_ANGLE))
			.sorted(Comparator.comparingDouble(e -> e.distanceToSqr(held)))
			.limit(MOST_BEHIND)
			.toList();
		if (behind.isEmpty()) {
			return;
		}
		Fx.burst(level, Hue.chest(held).add(dir.scale(0.6)), 0.8, Hue.RIM, 5, 10, "spark");
		for (LivingEntity victim : behind) {
			Fx.bolt(level, Hue.chest(held), Hue.chest(victim), Hue.RIM, 6);
			Fx.burst(level, Hue.chest(victim), 0.8, Hue.WHITE, 4, 10, "spark");
			Damage.deal(victim, player, Hit.trueDamage(amount).ignoringIFrames());
		}
		Sfx.play(level, held.position(), SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4f, 1.8f);
	}

	/** Aftermath: the collar breaks and falls away in pieces. */
	private static void finish(Held[] slot, Held held, ServerLevel level, LivingEntity enemy) {
		if (held.poll == null && held.clamp == null) {
			return;
		}
		held.release();
		held.poll = null;
		held.clamp = null;
		if (slot[0] == held) {
			slot[0] = null;
		}
		Vec3 at = enemy.position();
		Fx.ring(level, at, 2.0, Hue.STEEL, 14, "ring_cracked");
		Fx.burst(level, Hue.chest(enemy), 1.2, Hue.STEEL, 8, 18, "shard");
		Sfx.play(level, at, SoundEvents.GLASS.breakSound().orElseThrow().value(), 0.9f, 0.7f);
	}

	/** The clamp on the enemy: a lit iris at its chest that breathes, and a hazard ring at its feet. */
	private static Scene clamp(LivingEntity enemy) {
		float h = enemy.getBbHeight();
		Scene scene = Scene.on(enemy).budget(SceneVfx.Kind.COSMETIC, 2).lifetime(HOLD + 4);
		ItemDisplayElement iris = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("iris_aperture", Hue.HAZARD),
			Xf.at(0, h * 0.6, 0).scale(0.1f))), Display.BillboardConstraints.CENTER));
		ItemDisplayElement ring = scene.add(Displays.fullBright(Displays.item(Fx.stack("hazard_chevron", Hue.HAZARD), Xf.at(0, 0.06, 0).rotX(90).scale(0.1f))));
		float size = Math.max(1.4f, h * 1.1f);
		scene.at(1, () -> {
			scene.tween(iris, Xf.at(0, h * 0.6, 0).scale(size), 6);
			scene.tween(ring, Xf.at(0, 0.06, 0).rotX(90).scale(size * 1.6f), 6);
		});
		scene.every(4, () -> {
			float k = (float) (1 + 0.08 * Math.sin(scene.age() / 2.0));
			scene.tween(iris, Xf.at(0, h * 0.6, 0).scale(size * k), 4);
			scene.tween(ring, Xf.at(0, 0.06, 0).rotY(scene.age() * 9f).rotX(90).scale(size * 1.6f), 4);
		});
		return scene.start();
	}
}
