package com.civilcraft.vfx;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** The pure maths behind {@link Fx}: easing, colour dimming, directions and bolt paths. No world access. */
final class FxMath {
	private static final double GOLDEN = Math.PI * (3 - Math.sqrt(5));

	private FxMath() {
	}

	/** Fast start, soft landing: 0 at 0, 1 at 1. */
	static double easeOut(double t) {
		double u = 1 - Math.max(0, Math.min(1, t));
		return 1 - u * u * u;
	}

	static double easeIn(double t) {
		double u = Math.max(0, Math.min(1, t));
		return u * u * u;
	}

	/** Displays have no opacity, so a fade is a darker tint; each channel is scaled by {@code k} (0 to 1). */
	static int dim(int rgb, double k) {
		double s = Math.max(0, Math.min(1, k));
		int r = (int) Math.round(((rgb >> 16) & 255) * s);
		int g = (int) Math.round(((rgb >> 8) & 255) * s);
		int b = (int) Math.round((rgb & 255) * s);
		return (r << 16) | (g << 8) | b;
	}

	/** Moves each channel towards white by {@code k} (0 keeps the colour, 1 is white). */
	static int lighten(int rgb, double k) {
		double s = Math.max(0, Math.min(1, k));
		int r = (rgb >> 16) & 255;
		int g = (rgb >> 8) & 255;
		int b = rgb & 255;
		return ((int) Math.round(r + (255 - r) * s) << 16) | ((int) Math.round(g + (255 - g) * s) << 8) | (int) Math.round(b + (255 - b) * s);
	}

	/** Oscillates between {@code lo} and {@code hi} with the given period in ticks. */
	static double pulse(int tick, int period, double lo, double hi) {
		double w = 0.5 - 0.5 * Math.cos(2 * Math.PI * tick / Math.max(1, period));
		return lo + (hi - lo) * w;
	}

	/** Angle of item {@code i} of {@code n} spread round a circle, in degrees, plus a rotation in degrees. */
	static double spread(int i, int n, double offsetDegrees) {
		return offsetDegrees + 360.0 * i / Math.max(1, n);
	}

	/** Even directions over the upper hemisphere (or the whole sphere), deterministic; {@code y} is up. */
	static Vec3 fan(int i, int n, boolean upperOnly) {
		double h = upperOnly ? (i + 0.5) / n : 1 - 2 * (i + 0.5) / n;
		double r = Math.sqrt(Math.max(0, 1 - h * h));
		double a = GOLDEN * i;
		return new Vec3(r * Math.cos(a), h, r * Math.sin(a));
	}

	/** Rotation taking the model's +Y axis (the long axis of tubes and bolt quads) onto the given direction. */
	static Quaternionf alongY(double dx, double dy, double dz) {
		double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (len < 1e-9) {
			return new Quaternionf();
		}
		return new Quaternionf().rotateTo(0, 1, 0, (float) (dx / len), (float) (dy / len), (float) (dz / len));
	}

	/**
	 * A jagged path from {@code a} to {@code b} with {@code segments} pieces: both ends are exact and the points between are
	 * pushed sideways by up to {@code jitter}, fading to nothing at the ends. The same seed gives the same bolt.
	 */
	static List<Vec3> bolt(Vec3 a, Vec3 b, int segments, double jitter, long seed) {
		int n = Math.max(1, segments);
		Vec3 d = b.subtract(a);
		Vec3 side = Math.abs(d.y) > 0.95 * d.length() ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
		Vec3 u = d.cross(side).normalize();
		Vec3 v = d.cross(u).normalize();
		Random random = new Random(seed);
		List<Vec3> points = new ArrayList<>(n + 1);
		points.add(a);
		for (int i = 1; i < n; i++) {
			double t = (double) i / n;
			double envelope = Math.sin(Math.PI * t);
			double p = (random.nextDouble() * 2 - 1) * jitter * envelope;
			double q = (random.nextDouble() * 2 - 1) * jitter * envelope;
			points.add(a.add(d.scale(t)).add(u.scale(p)).add(v.scale(q)));
		}
		points.add(b);
		return points;
	}

	/** Up to this many pieces per bolt, whatever its length, to stay within the element budget. */
	static int boltPieces(double length) {
		return (int) Math.max(3, Math.min(12, Math.round(length / 1.4)));
	}

	/** Whole ticks of the way through {@code total} at which part {@code index} of {@code parts} starts, never before tick 1. */
	static int stagger(int index, int parts, int total) {
		return 1 + (int) Math.floor((double) index * Math.max(0, total - 1) / Math.max(1, parts));
	}
}
