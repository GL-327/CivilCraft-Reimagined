package com.civilcraft.vfx;

/** Small pure helpers shared by the effects. */
final class Geo {
	private Geo() {
	}

	/** Samples on a ring: about one per {@code spacing} blocks, never fewer than 6. */
	static int ringCount(double radius, double spacing) {
		return Math.max(6, (int) Math.round(2 * Math.PI * radius / spacing));
	}

	/** Angle of sample {@code i} out of {@code count}, offset by half a step so rings do not all start on an axis. */
	static double ringAngle(int i, int count) {
		return (i + 0.5) * (2 * Math.PI / count);
	}

	static double lerp(double a, double b, double t) {
		return a + (b - a) * t;
	}

	static double clamp01(double t) {
		return t < 0 ? 0 : Math.min(t, 1);
	}

	/** Fibonacci sphere point {@code i} of {@code n}, unit length. */
	static double[] spherePoint(int i, int n) {
		double y = 1 - 2 * (i + 0.5) / n;
		double r = Math.sqrt(1 - y * y);
		double a = i * Math.PI * (3 - Math.sqrt(5));
		return new double[] {Math.cos(a) * r, y, Math.sin(a) * r};
	}

	/** Splits {@code [from, to]} into the fewest equal pieces no longer than {@code maxLen}. */
	static int pieces(double from, double to, double maxLen) {
		return Math.max(1, (int) Math.ceil((to - from) / maxLen - 1e-9));
	}

	static final int CIRCLE = 1;
	static final int RING = 2;
	static final int LINE = 3;
	static final int CONE = 4;

	/**
	 * The stretch(es) along a shape's axis covered at lateral offset {@code u}: a disc or ring around the origin,
	 * a rectangle of length {@code to}, or a pie slice of radius {@code to} and the given half angle. These are
	 * the exact cross-sections of {@link Shape}, which is what keeps a drawn telegraph honest.
	 */
	static double[][] rowRanges(int kind, double u, double uMax, double from, double to, double halfAngle) {
		return switch (kind) {
			case CIRCLE -> chord(u, uMax, 0);
			case RING -> chord(u, uMax, from);
			case LINE -> new double[][] {{0, to}};
			default -> {
				double t1 = Math.sqrt(Math.max(0, to * to - u * u));
				double t0 = halfAngle < Math.PI / 2 - 1e-9 ? Math.abs(u) / Math.tan(halfAngle) : 0;
				yield t0 < t1 ? new double[][] {{t0, t1}} : new double[0][];
			}
		};
	}

	/** Chords of a disc of radius {@code outer} with a hole of radius {@code inner}, at lateral offset u. */
	private static double[][] chord(double u, double outer, double inner) {
		double h = Math.sqrt(Math.max(0, outer * outer - u * u));
		if (h <= 0) {
			return new double[0][];
		}
		if (Math.abs(u) >= inner) {
			return new double[][] {{-h, h}};
		}
		double hi = Math.sqrt(inner * inner - u * u);
		return new double[][] {{-h, -hi}, {hi, h}};
	}
}
