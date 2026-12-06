package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A weapon cleave: one large blade rides the arc in a few ticks while a fan of thin emissive slabs lights up
 * behind it and then folds away, so the eye sees a crescent rather than a sprite.
 */
public final class Slash {
	/** {@code glow} tints the trail (-1 for plain white); {@code ticks} is how long the blade takes to cross the arc. */
	public record Options(int ticks, int glow, boolean sound) {
		public static final Options DEFAULT = new Options(4, 0x7FD8FF, true);
	}

	private static final float DEG = (float) (Math.PI / 180.0);
	private static final int FAN = 10;
	private static final float MAX_STEP = 55;
	/** The swing plane is rolled so it is seen at an angle from both the wielder's eyes and a bystander's. */
	private static final float ROLL = 55;
	/** A chop comes down on a diagonal too: rolled a little and turned off the aim, so it is not edge-on from behind. */
	private static final float CHOP_ROLL = 20;
	private static final float CHOP_SLANT = 38;
	private static final float BLADE_SCALE = 0.75f;
	/** How far the swing is moved off the wielder's eye, as a share of the radius, so first person is not looking along the plane. */
	private static final float OFFSET = 0.3f;

	private Slash() {
	}

	/** Horizontal sweep centred on where the caster looks. */
	public static Scene arc(ServerLevel level, Vec3 origin, float yaw, float pitch, double radius, double sweepDegrees, ItemStack blade, Options options) {
		return swing(level, origin, yaw, pitch, radius, (float) -sweepDegrees / 2, (float) sweepDegrees / 2, false, blade, options);
	}

	/** Vertical chop from above and behind the caster down to the front, ending in a small ground hit. */
	public static Scene overhead(ServerLevel level, Vec3 origin, float yaw, float pitch, double radius, double sweepDegrees, ItemStack blade, Options options) {
		float end = 30;
		return swing(level, origin, yaw, pitch, radius, (float) (end - sweepDegrees), end, true, blade, options);
	}

	private static Scene swing(ServerLevel level, Vec3 origin, float yaw, float pitch, double radius, float from, float to, boolean vertical, ItemStack blade, Options o) {
		Scene scene = Scene.at(level, origin).budget(SceneVfx.Kind.COSMETIC, FAN * 2 + 1);
		float roll = vertical ? CHOP_ROLL : ROLL;
		float slant = vertical ? CHOP_SLANT : 0;
		Quaternionf frame = new Quaternionf().rotationYXZ((-yaw + slant) * DEG, pitch * DEG, roll * DEG);
		// Below the eye for a sweep, to the side for a chop: out of the swing plane, so the wielder sees its face.
		Vector3f lift = frame.transform(vertical ? new Vector3f((float) (radius * OFFSET), 0, 0) : new Vector3f(0, (float) (-radius * OFFSET), 0));
		// Item sprites have their tip at the upper right; lay the sprite in the swing plane with the tip pointing outward.
		Quaternionf tilt = new Quaternionf().rotateX(90 * DEG).rotateZ(45 * DEG);
		if (vertical) {
			tilt.premul(new Quaternionf().rotateZ(90 * DEG));
		}
		float scale = (float) (radius * BLADE_SCALE);
		float sweep = to - from;
		int steps = Math.max(Math.max(2, o.ticks()), (int) Math.ceil(Math.abs(sweep) / MAX_STEP));
		int end = 1 + steps;
		int tint = o.glow() >= 0 ? o.glow() : 0xFFFFFF;

		ItemDisplayElement sword = scene.add(Displays.fullBright(Displays.item(blade, bladePose(frame, tilt, lift, from - Math.signum(sweep) * 12, vertical, radius, 0.01f))));
		scene.at(1, () -> scene.tween(sword, bladePose(frame, tilt, lift, from, vertical, radius, scale), 1));
		for (int s = 1; s <= steps; s++) {
			float angle = from + sweep * s / steps;
			scene.at(1 + s, () -> scene.tween(sword, bladePose(frame, tilt, lift, angle, vertical, radius, scale), 1));
		}
		scene.at(end + 1, () -> scene.tween(sword, bladePose(frame, tilt, lift, to + Math.signum(sweep) * 6, vertical, radius, 0.01f), 2));

		// Two stacked bands: a wide tinted veil and a thin white core on its outer edge.
		float fanAngle = sweep / FAN;
		float len = (float) (radius * 1.15 * Math.abs(fanAngle) * DEG * 1.35);
		for (int i = 0; i < FAN; i++) {
			float mid = from + fanAngle * (i + 0.5f);
			BlockDisplayElement veil = scene.add(Displays.fullBright(Displays.block(Displays.glass(tint), slab(frame, vertical, lift, mid, radius * 0.6, radius * 0.5, len, 0.001f))));
			BlockDisplayElement core = scene.add(Displays.fullBright(Displays.block(Displays.concrete(0xFFFFFF), slab(frame, vertical, lift, mid, radius * 1.0, radius * 0.14, len, 0.001f))));
			int appear = 1 + (int) Math.ceil((i + 0.5) * steps / FAN);
			int vanish = end + 1 + i / 3;
			scene.at(appear, () -> {
				scene.tween(veil, slab(frame, vertical, lift, mid, radius * 0.6, radius * 0.5, len, 0.05f), 1);
				scene.tween(core, slab(frame, vertical, lift, mid, radius * 1.0, radius * 0.14, len, 0.07f), 1);
			});
			scene.at(vanish, () -> {
				scene.tween(veil, slab(frame, vertical, lift, mid, radius * 0.6, 0.001, len, 0.001f), 3);
				scene.tween(core, slab(frame, vertical, lift, mid, radius * 1.0, 0.001, len, 0.001f), 3);
			});
		}

		Vec3 tip = origin.add(point(frame, vertical, lift, to, radius * 1.1));
		for (int k = 0; k < 3; k++) {
			float angle = from + sweep * (k + 0.5f) / 3;
			Vec3 at = origin.add(point(frame, vertical, lift, angle, radius * 0.95));
			scene.at(1 + (int) Math.ceil((k + 0.5) * steps / 3), () -> {
				level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0, 0, 0, 0);
				level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 4, 0.25, 0.25, 0.25, 0.25);
			});
		}
		if (o.sound()) {
			Sfx.play(level, origin, SoundEvents.PLAYER_ATTACK_SWEEP, 1.1f, 0.85f + level.getRandom().nextFloat() * 0.2f);
			scene.at(2, () -> Sfx.play(level, origin, SoundEvents.PLAYER_ATTACK_STRONG, 0.6f, 1.25f));
		}
		if (vertical) {
			scene.at(end, () -> groundHit(level, tip));
		}
		return scene.lifetime(end + 4 + FAN / 3).start();
	}

	/** A short crunch where the chop lands: debris, a puff and a small ring of the real ground. */
	private static void groundHit(ServerLevel level, Vec3 tip) {
		double ground = Terrain.surface(level, tip.x, tip.z, tip.y, 3, 4, new BlockPos.MutableBlockPos());
		if (Double.isNaN(ground)) {
			return;
		}
		Vec3 hit = new Vec3(tip.x, ground, tip.z);
		BlockPos below = BlockPos.containing(hit.x, ground - 0.5, hit.z);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(below)), hit.x, hit.y + 0.2, hit.z, 14, 0.5, 0.15, 0.5, 0.12);
		level.sendParticles(ParticleTypes.CLOUD, hit.x, hit.y + 0.1, hit.z, 5, 0.4, 0.05, 0.4, 0.04);
		Shockwave.ring(level, hit, 1.8, new Shockwave.Options(2, 0.3, 2, 0.8));
		Sfx.impactStack(level, hit, 0.4f);
	}

	/** Point on the swing circle: the swing axis is the frame's Y (flat) or X (overhead). */
	private static Vec3 point(Quaternionf frame, boolean vertical, Vector3f lift, float angleDeg, double r) {
		Vector3f p = total(frame, vertical, angleDeg).transform(new Vector3f(0, 0, (float) r)).add(lift);
		return new Vec3(p.x, p.y, p.z);
	}

	private static Quaternionf total(Quaternionf frame, boolean vertical, float angleDeg) {
		Quaternionf swing = vertical ? new Quaternionf().rotateX(angleDeg * DEG) : new Quaternionf().rotateY(angleDeg * DEG);
		return new Quaternionf(frame).mul(swing);
	}

	/** Blade centre sits on the arc at {@code angle}, three quarters of the way out, so the grip stays clear of the wielder. */
	private static Xf bladePose(Quaternionf frame, Quaternionf tilt, Vector3f lift, float angleDeg, boolean vertical, double radius, float scale) {
		Quaternionf total = total(frame, vertical, angleDeg);
		Vector3f offset = total.transform(new Vector3f(0, 0, (float) (radius * 0.75))).add(lift);
		return Xf.at(offset.x, offset.y, offset.z).rotate(new Quaternionf(total).mul(tilt)).scale(scale);
	}

	/**
	 * A flat strip lying in the swing plane: it starts {@code r0} out from the wielder, reaches {@code depth}
	 * further, and is {@code len} long along the direction of travel.
	 */
	private static Xf slab(Quaternionf frame, boolean vertical, Vector3f lift, float angleDeg, double r0, double depth, float len, float thickness) {
		Quaternionf total = total(frame, vertical, angleDeg);
		Vector3f offset = total.transform(new Vector3f(0, 0, (float) r0)).add(lift);
		Xf xf = Xf.at(offset.x, offset.y, offset.z).rotate(total);
		xf = vertical ? xf.scale(thickness, len, (float) depth) : xf.scale(len, thickness, (float) depth);
		return xf.pivot(0.5f, 0.5f, 0);
	}
}
