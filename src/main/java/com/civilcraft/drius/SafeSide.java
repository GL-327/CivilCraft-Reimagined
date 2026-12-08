package com.civilcraft.drius;

import com.civilcraft.vfx.Shape;
import org.jspecify.annotations.Nullable;

/** Which way out of a telegraphed shape is shortest, said from where the player is facing. */
final class SafeSide {
	private static final int DIRECTIONS = 32;
	private static final int REFINE = 10;
	private static final double STEP = 0.5;
	private static final double REACH = 24;
	private static final double AHEAD = 0.7;

	private SafeSide() {
	}

	/** How far along the direction the shape ends, found by stepping out and then halving the last step. */
	private static double edge(Shape shape, double x, double z, double dx, double dz) {
		for (double d = STEP; d <= REACH; d += STEP) {
			if (!shape.contains(x + dx * d, z + dz * d)) {
				double in = d - STEP, out = d;
				for (int i = 0; i < REFINE; i++) {
					double mid = (in + out) / 2;
					if (shape.contains(x + dx * mid, z + dz * mid)) {
						in = mid;
					} else {
						out = mid;
					}
				}
				return out;
			}
		}
		return Double.MAX_VALUE;
	}

	/** "Move.", "Left.", "Right." or "Behind you.", or null when the shape has no edge within reach. */
	static @Nullable String call(Shape shape, double x, double z, float yawDegrees) {
		double bestX = 0, bestZ = 0, best = Double.MAX_VALUE;
		for (int i = 0; i < DIRECTIONS; i++) {
			double angle = i * 2 * Math.PI / DIRECTIONS;
			double dx = Math.cos(angle), dz = Math.sin(angle);
			double edge = edge(shape, x, z, dx, dz);
			if (edge < best) {
				best = edge;
				bestX = dx;
				bestZ = dz;
			}
		}
		if (best == Double.MAX_VALUE) {
			return null;
		}
		double yaw = Math.toRadians(yawDegrees);
		double ahead = bestX * -Math.sin(yaw) + bestZ * Math.cos(yaw);
		double left = bestX * Math.cos(yaw) + bestZ * Math.sin(yaw);
		if (ahead >= AHEAD) {
			return "Move.";
		}
		if (ahead <= -AHEAD) {
			return "Behind you.";
		}
		return left > 0 ? "Left." : "Right.";
	}
}
