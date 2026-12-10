package com.civilcraft.items.ability.reatom;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Farside Bow: a fully drawn arrow that stops in a wall or a pillar does not stop. It comes apart into ash on the near face,
 * crosses the stone and builds itself again on the far side, then flies on to the first enemy in line and hits it hard.
 * An arrow that hits an enemy first is an ordinary arrow.
 */
public final class Scatter {
	public static final String BOW = "farside_bow";

	static final int MANA = 40;
	static final int COOLDOWN = 100;
	static final double THICKNESS = 14;
	static final double RANGE = 26;
	static final double HITS = 2.4;
	static final int SLOW = 40;
	private static final int WATCH = 80;
	private static final double STEP = 0.25;

	private static final PlayerState<PlayerState.Cooldown> READY = PlayerState.of(PlayerState.Cooldown::new);
	private static final Set<UUID> FOLLOWED = new HashSet<>();
	private static boolean ready;

	private Scatter() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		BowShots.FULL_DRAW.register((shooter, arrow) -> {
			if (Gear.weaponForm(shooter, BOW) > 0 && FOLLOWED.add(arrow.getUUID())) {
				follow(shooter, arrow);
			}
		});
	}

	/**
	 * The first spot past {@code thickness} blocks of solid stone along the line from {@code from}, as seen by
	 * {@code isSolid}. Null if the line never enters stone or never leaves it.
	 */
	public static Vec3 farSide(Vec3 from, Vec3 dir, double thickness, java.util.function.Predicate<Vec3> isSolid) {
		boolean inside = false;
		for (double t = STEP; t <= thickness; t += STEP) {
			Vec3 spot = from.add(dir.scale(t));
			boolean solid = isSolid.test(spot);
			if (solid) {
				inside = true;
			} else if (inside) {
				return spot;
			}
		}
		return null;
	}

	private static void follow(ServerPlayer shooter, AbstractArrow arrow) {
		Vec3[] last = {arrow.position()};
		Vec3[] heading = {arrow.getDeltaMovement()};
		int[] age = {0};
		Tasks.Handle[] watch = new Tasks.Handle[1];
		watch[0] = Tasks.every(1, () -> {
			age[0]++;
			boolean stopped = arrow.isRemoved() || arrow.getDeltaMovement().lengthSqr() < 0.01;
			if (!stopped && age[0] <= WATCH) {
				last[0] = arrow.position();
				heading[0] = arrow.getDeltaMovement();
				return;
			}
			watch[0].cancel();
			FOLLOWED.remove(arrow.getUUID());
			if (age[0] <= WATCH && !shooter.isRemoved() && shooter.isAlive()) {
				reform(shooter, arrow.isRemoved() ? last[0] : arrow.position(), heading[0]);
			}
		});
	}

	private static void reform(ServerPlayer shooter, Vec3 wall, Vec3 velocity) {
		ServerLevel level = shooter.level();
		if (velocity.lengthSqr() < 1e-4 || !Gear.nearby(level, wall, 2.0, Gear.enemies(shooter)).isEmpty()) {
			return;
		}
		Vec3 dir = velocity.normalize();
		Vec3 far = farSide(wall, dir, THICKNESS, spot -> !level.noCollision(AABB.ofSize(spot, 0.2, 0.2, 0.2)));
		PlayerState.Cooldown cooldown = READY.get(shooter);
		if (far == null || !cooldown.ready() || !Mana.spend(shooter, MANA)) {
			return;
		}
		cooldown.start(COOLDOWN);
		List<LivingEntity> line = Gear.along(shooter, far, far.add(dir.scale(RANGE)), 0.6);
		line.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(far)));

		// Wind-up: the arrow comes apart on the near face.
		Smoke.puff(level, wall, 0.9, 10);
		Fx.burst(level, wall, 0.8, Smoke.CLEAN, 6, 12, "shard");
		Sfx.play(level, wall, SoundEvents.PHANTOM_FLAP, 1.0f, 0.5f);
		double through = wall.distanceTo(far);
		int steps = Math.max(2, (int) (through / 1.5));
		for (int i = 1; i <= steps; i++) {
			Vec3 spot = wall.add(dir.scale(through * i / steps));
			Tasks.later(i, () -> Fx.burst(level, spot, 0.3, Smoke.ASH, 2, 8, "smoke_puff"));
		}

		// Strike: it builds itself again on the far side and goes for the first enemy in line.
		Tasks.later(steps + 3, () -> {
			Fx.circle(level, far.subtract(0, 0.5, 0), 1.0, Smoke.GLOW, 10);
			Fx.burst(level, far, 0.7, Smoke.EMBER, 8, 12, "ember");
			Sfx.play(level, far, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.8f);
		});
		Tasks.later(steps + 6, () -> {
			if (line.isEmpty() || shooter.isRemoved()) {
				Smoke.puff(level, far.add(dir.scale(2)), 0.8, 6);
				return;
			}
			LivingEntity target = line.getFirst();
			if (!target.isAlive()) {
				return;
			}
			Fx.beam(level, far, Smoke.chest(target), Smoke.CLEAN, 6);
			Damage.deal(target, shooter, Hit.ranged(Damage.meleeBase(shooter) * HITS).ignoringIFrames().knockback(0.3));
			Gear.slow(target, SLOW, 50);
			Fx.slash(level, Smoke.chest(target), shooter.getYRot(), 0, 2.6, Smoke.CLEAN, 8, "slash_thin");
			// Aftermath: it lands as ash again and the ring says where it went through.
			Fx.impact(level, target.position(), 0.9, Smoke.EMBER);
			Smoke.puff(level, Smoke.chest(target), 1.0, 8);
			Fx.ring(level, far.subtract(0, 0.5, 0), 2.0, Smoke.CLEAN, 14, "ring_dotted");
		});
	}
}
