package com.civilcraft.vfx;

import com.mojang.math.Transformation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Display transform builder. The client composes translation * rotation * scale, so a block
 * (whose origin is a corner) needs a pivot to turn about its middle; {@link #pivot} does that
 * so callers never compensate by hand. Rotation calls chain like glRotate: the last call
 * is applied to the model first.
 */
public final class Xf {
	private static final float DEG = (float) (Math.PI / 180.0);

	private final Vector3f translation = new Vector3f();
	private final Quaternionf rotation = new Quaternionf();
	private final Vector3f scale = new Vector3f(1, 1, 1);
	private final Vector3f pivot = new Vector3f();

	private Xf() {
	}

	public static Xf identity() {
		return new Xf();
	}

	public static Xf at(double x, double y, double z) {
		Xf xf = new Xf();
		xf.translation.set((float) x, (float) y, (float) z);
		return xf;
	}

	public static Xf at(Vec3 v) {
		return at(v.x, v.y, v.z);
	}

	public Xf move(double x, double y, double z) {
		translation.add((float) x, (float) y, (float) z);
		return this;
	}

	public Xf scale(float s) {
		scale.set(s, s, s);
		return this;
	}

	public Xf scale(float x, float y, float z) {
		scale.set(x, y, z);
		return this;
	}

	public Xf rotX(float degrees) {
		rotation.rotateX(degrees * DEG);
		return this;
	}

	public Xf rotY(float degrees) {
		rotation.rotateY(degrees * DEG);
		return this;
	}

	public Xf rotZ(float degrees) {
		rotation.rotateZ(degrees * DEG);
		return this;
	}

	public Xf rotate(Quaternionf q) {
		rotation.mul(q);
		return this;
	}

	/** Replaces the rotation so the model's +Z axis points along the given direction. */
	public Xf aim(double dx, double dy, double dz) {
		float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (len < 1e-6f) {
			rotation.identity();
			return this;
		}
		rotation.identity().rotateTo(0, 0, 1, (float) dx / len, (float) dy / len, (float) dz / len);
		return this;
	}

	/**
	 * Model-space point (before scaling, e.g. 0.5/0.5/0.5 for the middle of a block) that ends up at the
	 * translation, so scale and rotation happen about it.
	 */
	public Xf pivot(float x, float y, float z) {
		pivot.set(x, y, z);
		return this;
	}

	public Xf centered() {
		return pivot(0.5f, 0.5f, 0.5f);
	}

	private Vector3f effectiveTranslation() {
		Vector3f shift = new Vector3f(pivot).mul(scale);
		rotation.transform(shift);
		return new Vector3f(translation).sub(shift);
	}

	public Matrix4f matrix() {
		return new Matrix4f().translation(effectiveTranslation()).rotate(rotation).scale(scale);
	}

	public Transformation build() {
		return new Transformation(effectiveTranslation(), new Quaternionf(rotation), new Vector3f(scale), new Quaternionf());
	}
}
