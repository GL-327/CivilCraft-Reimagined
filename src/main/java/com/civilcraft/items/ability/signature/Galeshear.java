package com.civilcraft.items.ability.signature;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Galeshear Bow: arrows that lean toward enemies and every fifth shot a tornado. */
public final class Galeshear {
	public static final String BOW = "galeshear_bow";

	private static final double STEER_DEGREES = 5;
	private static final double CONE_DEGREES = 20;
	private static final double SEEK_RANGE = 40;
	private static final int STEER_TICKS = 60;
	private static final int TORNADO_EVERY = 5;
	private static final int TORNADO_TICKS = 60;
	private static final double TORNADO_RANGE = 12;
	private static final double TORNADO_RADIUS = 3;
	private static final int PULL_PERIOD = 10;
	private static final double TORNADO_SHARE = 0.4;
	private static final int PIECES = 16;
	private static final double HEIGHT = 4;

	private static final PlayerState<Gear.Streak> SHOTS = PlayerState.of(Gear.Streak::new);

	private Galeshear() {
	}

	public static void init() {
		Buffs.init();
		BowShots.FULL_DRAW.register((shooter, arrow) -> {
			if (Gear.weaponForm(shooter, BOW) == 0) {
				return;
			}
			steer(shooter, arrow);
			if (SHOTS.get(shooter).advance(null, TORNADO_EVERY)) {
				tornado(shooter, arrow);
			}
		});
	}

	public static boolean rush(AbilityUse use) {
		Buffs.give(use.player(), "galeshear_rush", StatMap.of(Stat.SPEED, 20), 80);
		return true;
	}

	/**
	 * The velocity turned toward {@code toTarget} by at most {@code maxDegrees}, or unchanged when the target lies outside the
	 * {@code coneDegrees} cone around the current heading. Speed is kept.
	 */
	public static Vec3 steered(Vec3 velocity, Vec3 toTarget, double maxDegrees, double coneDegrees) {
		double speed = velocity.length();
		if (speed < 1e-6 || toTarget.lengthSqr() < 1e-6) {
			return velocity;
		}
		Vec3 heading = velocity.scale(1 / speed);
		Vec3 wanted = toTarget.normalize();
		double angle = Math.toDegrees(Math.acos(Math.clamp(heading.dot(wanted), -1, 1)));
		if (angle > coneDegrees || angle < 1e-6) {
			return velocity;
		}
		double t = Math.min(1, maxDegrees / angle);
		Vec3 turned = heading.scale(1 - t).add(wanted.scale(t));
		return turned.lengthSqr() < 1e-9 ? velocity : turned.normalize().scale(speed);
	}

	private static void steer(ServerPlayer shooter, AbstractArrow arrow) {
		int[] age = {0};
		Tasks.Handle[] task = new Tasks.Handle[1];
		task[0] = Tasks.every(1, () -> {
			Vec3 velocity = arrow.getDeltaMovement();
			if (arrow.isRemoved() || ++age[0] > STEER_TICKS || velocity.lengthSqr() < 0.05) {
				task[0].cancel();
				return;
			}
			LivingEntity target = nearestInCone(shooter, arrow, velocity);
			if (target != null) {
				arrow.setDeltaMovement(steered(velocity, target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(arrow.position()), STEER_DEGREES, CONE_DEGREES));
				arrow.needsSync = true;
			}
		});
	}

	private static @Nullable LivingEntity nearestInCone(ServerPlayer shooter, AbstractArrow arrow, Vec3 velocity) {
		LivingEntity best = null;
		double bestDistance = Double.MAX_VALUE;
		Vec3 heading = velocity.normalize();
		for (LivingEntity entity : Gear.nearby(shooter.level(), arrow.position(), SEEK_RANGE, Gear.enemies(shooter))) {
			Vec3 to = entity.position().add(0, entity.getBbHeight() * 0.6, 0).subtract(arrow.position());
			double distance = to.lengthSqr();
			if (distance < bestDistance && distance > 1 && Math.toDegrees(Math.acos(Math.clamp(heading.dot(to.normalize()), -1, 1))) <= CONE_DEGREES) {
				best = entity;
				bestDistance = distance;
			}
		}
		return best;
	}

	/** A spiral of wool and feathers walks 12 blocks in 3 seconds, drags small enemies in and shreds everything it touches. */
	private static void tornado(ServerPlayer shooter, AbstractArrow arrow) {
		ServerLevel level = shooter.level();
		Vec3 velocity = arrow.getDeltaMovement();
		Vec3 heading = new Vec3(velocity.x, 0, velocity.z).normalize();
		Vec3 start = floor(level, arrow.position(), shooter);
		double damage = Damage.meleeBase(shooter) * TORNADO_SHARE;
		Scene scene = Scene.at(level, start);
		var elements = new eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement[PIECES];
		for (int i = 0; i < PIECES; i++) {
			elements[i] = scene.add(Displays.fullBright(Displays.item(new ItemStack(i % 2 == 0 ? Items.WOOL.white() : Items.FEATHER), spiral(0, i, 0))));
		}
		int[] age = {0};
		Vec3[] at = {start};
		scene.every(2, () -> {
			age[0] += 2;
			Vec3 flat = start.add(heading.scale(TORNADO_RANGE * age[0] / TORNADO_TICKS));
			at[0] = floor(level, flat, shooter);
			for (int i = 0; i < PIECES; i++) {
				scene.tween(elements[i], spiral(age[0], i, at[0].y - start.y).move(at[0].x - start.x, 0, at[0].z - start.z), 2);
			}
			if (age[0] % PULL_PERIOD == 0) {
				churn(shooter, at[0], damage);
			}
		});
		scene.lifetime(TORNADO_TICKS).start();
		Sfx.play(level, start, SoundEvents.ELYTRA_FLYING, 1.2f, 0.5f);
	}

	private static void churn(ServerPlayer shooter, Vec3 centre, double damage) {
		ServerLevel level = shooter.level();
		for (LivingEntity enemy : Gear.nearby(level, centre, TORNADO_RADIUS, Gear.enemies(shooter))) {
			if (!Gear.resistsControl(enemy)) {
				Vec3 pull = centre.subtract(enemy.position());
				enemy.setDeltaMovement(enemy.getDeltaMovement().scale(0.4).add(pull.x * 0.25, 0.25, pull.z * 0.25));
				enemy.syncVelocity = true;
			}
			Damage.deal(enemy, shooter, Hit.ranged(damage).crits(false).ignoringIFrames().knockback(0));
		}
	}

	/** A piece's place on the funnel: wider toward the top, turning with time. */
	private static Xf spiral(int age, int piece, double lift) {
		double height = HEIGHT * piece / PIECES;
		double radius = 0.3 + (TORNADO_RADIUS / 3) * height / HEIGHT * 0.7;
		double angle = Math.toRadians(age * 28 + piece * 137);
		return Xf.at(Math.cos(angle) * radius, height + lift, Math.sin(angle) * radius).scale(0.55f).rotY((float) Math.toDegrees(angle)).centered();
	}

	private static Vec3 floor(ServerLevel level, Vec3 pos, ServerPlayer shooter) {
		Vec3 top = pos.add(0, 2, 0);
		return level.clip(new ClipContext(top, top.add(0, -8, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter)).getLocation();
	}
}
