package com.civilcraft.vfx;

import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A weapon cleave: the blade swings through an arc with a fading afterimage. */
public final class Slash {
	/** {@code glow} is the afterimage outline colour, or -1 for none. */
	public record Options(int ticks, int glow, boolean sound) {
		public static final Options DEFAULT = new Options(6, 0xFFFFFF, true);
	}

	private static final float DEG = (float) (Math.PI / 180.0);
	private static final int GHOSTS = 3;
	private static final float MAX_STEP = 45;

	private Slash() {
	}

	/** Horizontal sweep centred on where the caster looks. */
	public static Scene arc(ServerLevel level, Vec3 origin, float yaw, float pitch, double radius, double sweepDegrees, ItemStack blade, Options options) {
		return swing(level, origin, yaw, pitch, radius, (float) -sweepDegrees / 2, (float) sweepDegrees / 2, false, blade, options);
	}

	/** Vertical chop from above and behind the caster down to the front. */
	public static Scene overhead(ServerLevel level, Vec3 origin, float yaw, float pitch, double radius, double sweepDegrees, ItemStack blade, Options options) {
		float end = 30;
		return swing(level, origin, yaw, pitch, radius, (float) (end - sweepDegrees), end, true, blade, options);
	}

	private static Scene swing(ServerLevel level, Vec3 origin, float yaw, float pitch, double radius, float from, float to, boolean vertical, ItemStack blade, Options o) {
		Scene scene = Scene.at(level, origin).budget(SceneVfx.Kind.COSMETIC, GHOSTS + 1);
		Quaternionf frame = new Quaternionf().rotationYXZ(-yaw * DEG, pitch * DEG, 0);
		// Item sprites have their tip at the upper right; lay the sprite in the swing plane with the tip pointing outward.
		Quaternionf tilt = new Quaternionf().rotateX(90 * DEG).rotateZ(45 * DEG);
		if (vertical) {
			tilt.premul(new Quaternionf().rotateZ(90 * DEG));
		}
		float blade0 = (float) (radius * 0.9);
		ItemDisplayElement[] blades = new ItemDisplayElement[GHOSTS + 1];
		for (int i = 0; i <= GHOSTS; i++) {
			float scale = blade0 * (1 - 0.16f * i);
			blades[i] = scene.add(Displays.fullBright(Displays.item(blade, pose(frame, tilt, from, vertical, radius, scale))));
			if (i > 0 && o.glow() >= 0) {
				Displays.glow(blades[i], o.glow());
			}
		}

		int ticks = Math.max(2, o.ticks());
		int steps = Math.max(1, (int) Math.ceil(Math.abs(to - from) / MAX_STEP));
		int per = Math.max(1, ticks / steps);
		for (int s = 1; s <= steps; s++) {
			float angle = from + (to - from) * s / steps;
			for (int i = 0; i <= GHOSTS; i++) {
				ItemDisplayElement e = blades[i];
				float scale = blade0 * (1 - 0.16f * i);
				scene.at(s * per - per + 1 + i, () -> scene.tween(e, pose(frame, tilt, angle, vertical, radius, scale), per));
			}
		}
		scene.at(steps * per + GHOSTS + 2, () -> {
			for (ItemDisplayElement e : blades) {
				scene.tween(e, pose(frame, tilt, to, vertical, radius, 0.01f), 2);
			}
		});
		if (o.sound()) {
			Sfx.play(level, origin, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9f, 0.9f + level.getRandom().nextFloat() * 0.2f);
		}
		Vec3 mid = origin.add(forward(frame).scale(radius * 0.7));
		scene.at(per, () -> level.sendParticles(ParticleTypes.CRIT, mid.x, mid.y, mid.z, 6, radius * 0.3, 0.2, radius * 0.3, 0.1));
		return scene.lifetime(steps * per + GHOSTS + 5).start();
	}

	private static Vec3 forward(Quaternionf frame) {
		Vector3f f = frame.transform(new Vector3f(0, 0, 1));
		return new Vec3(f.x, f.y, f.z);
	}

	/** Blade centre sits on the arc at {@code angle}; the swing axis is the frame's Y (flat) or X (overhead). */
	private static Xf pose(Quaternionf frame, Quaternionf tilt, float angleDeg, boolean vertical, double radius, float scale) {
		Quaternionf swing = vertical ? new Quaternionf().rotateX(angleDeg * DEG) : new Quaternionf().rotateY(angleDeg * DEG);
		Quaternionf total = new Quaternionf(frame).mul(swing);
		Vector3f offset = total.transform(new Vector3f(0, 0, (float) (radius * 0.55)));
		Quaternionf rot = new Quaternionf(total).mul(tilt);
		return Xf.at(offset.x, offset.y, offset.z).rotate(rot).scale(scale);
	}
}
