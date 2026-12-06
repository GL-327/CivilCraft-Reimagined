package com.civilcraft.vfx;

/**
 * Horizontal footprint of a telegraph. Damage code and the visuals both read this
 * one definition, so what the player sees is what gets hit. Edges are inclusive.
 */
public sealed interface Shape {
	double EPS = 1e-9;

	boolean contains(double x, double z);

	record Circle(double x, double z, double radius) implements Shape {
		@Override
		public boolean contains(double px, double pz) {
			double dx = px - x, dz = pz - z;
			return dx * dx + dz * dz <= radius * radius + EPS;
		}
	}

	record Ring(double x, double z, double inner, double outer) implements Shape {
		@Override
		public boolean contains(double px, double pz) {
			double dx = px - x, dz = pz - z;
			double d2 = dx * dx + dz * dz;
			return d2 >= inner * inner - EPS && d2 <= outer * outer + EPS;
		}
	}

	/** Rectangle from one end point to the other, {@code width} across. */
	record Line(double fromX, double fromZ, double toX, double toZ, double width) implements Shape {
		@Override
		public boolean contains(double px, double pz) {
			double ax = toX - fromX, az = toZ - fromZ;
			double len2 = ax * ax + az * az;
			double dx = px - fromX, dz = pz - fromZ;
			double half = width / 2;
			if (len2 < EPS) {
				return dx * dx + dz * dz <= half * half + EPS;
			}
			double len = Math.sqrt(len2);
			double along = (dx * ax + dz * az) / len;
			double across = (dx * az - dz * ax) / len;
			return along >= -EPS && along <= len + EPS && Math.abs(across) <= half + EPS;
		}

		public double length() {
			return Math.hypot(toX - fromX, toZ - fromZ);
		}
	}

	/** Pie slice; {@code dirX/dirZ} is a unit vector and {@code halfAngle} is in radians. */
	record Cone(double x, double z, double dirX, double dirZ, double halfAngle, double length) implements Shape {
		@Override
		public boolean contains(double px, double pz) {
			double dx = px - x, dz = pz - z;
			double d2 = dx * dx + dz * dz;
			if (d2 > length * length + EPS) {
				return false;
			}
			if (d2 < EPS) {
				return true;
			}
			return dx * dirX + dz * dirZ >= Math.cos(halfAngle) * Math.sqrt(d2) - EPS;
		}
	}

	/** {@code angleDegrees} is the full opening and is capped at 180 so the slice is always convex. */
	static Cone cone(double x, double z, double dirX, double dirZ, double angleDegrees, double length) {
		double n = Math.hypot(dirX, dirZ);
		if (n < EPS) {
			dirX = 0;
			dirZ = 1;
			n = 1;
		}
		double half = Math.toRadians(Math.min(Math.max(angleDegrees, 1), 180) / 2);
		return new Cone(x, z, dirX / n, dirZ / n, half, length);
	}
}
