package com.civilcraft.vfx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The strips a telegraph is drawn with must cover exactly the footprint that damage checks use. */
class RowRangesTest {
	private static final double OX = 7, OZ = -3;

	/** World point for axis distance t and lateral offset u when the axis is rotated by {@code angle}. */
	private static double[] world(double angle, double t, double u) {
		double ax = Math.cos(angle), az = Math.sin(angle);
		return new double[] {OX + ax * t - az * u, OZ + az * t + ax * u};
	}

	private static void assertRowsMatch(Shape shape, int kind, double angle, double uMax, double from, double to, double half) {
		int rows = 24;
		for (int r = 0; r < rows; r++) {
			double u = -uMax + (r + 0.5) * 2 * uMax / rows;
			double[][] ranges = Geo.rowRanges(kind, u, uMax, from, to, half);
			for (double[] range : ranges) {
				for (int i = 0; i <= 8; i++) {
					double t = range[0] + (range[1] - range[0]) * i / 8;
					double[] p = world(angle, t, u);
					assertTrue(shape.contains(p[0], p[1]), "inside the range at u=" + u + " t=" + t);
				}
				double[] before = world(angle, range[0] - 0.05, u);
				double[] after = world(angle, range[1] + 0.05, u);
				assertFalse(shape.contains(before[0], before[1]), "just before the range at u=" + u);
				assertFalse(shape.contains(after[0], after[1]), "just after the range at u=" + u);
			}
		}
	}

	@Test
	void circleRowsMatchTheCircle() {
		assertRowsMatch(new Shape.Circle(OX, OZ, 6), Geo.CIRCLE, 0, 6, 0, 6, 0);
	}

	@Test
	void ringRowsLeaveTheHoleEmpty() {
		assertRowsMatch(new Shape.Ring(OX, OZ, 2.5, 6), Geo.RING, 0, 6, 2.5, 6, 0);
		assertEquals(2, Geo.rowRanges(Geo.RING, 0.5, 6, 2.5, 6, 0).length, "row through the hole splits in two");
		assertEquals(1, Geo.rowRanges(Geo.RING, 3, 6, 2.5, 6, 0).length);
	}

	@Test
	void lineRowsMatchTheRectangleAtAnyAngle() {
		for (double angle : new double[] {0, 0.6, 2.2, -1.1}) {
			double len = 9, width = 3;
			Shape line = new Shape.Line(OX, OZ, OX + Math.cos(angle) * len, OZ + Math.sin(angle) * len, width);
			assertRowsMatch(line, Geo.LINE, angle, width / 2, 0, len, 0);
		}
	}

	@Test
	void coneRowsMatchThePieSliceAtAnyAngle() {
		for (double deg : new double[] {30, 60, 90, 150, 180}) {
			for (double angle : new double[] {0, 1.3, -2.4}) {
				double length = 10;
				Shape.Cone cone = Shape.cone(OX, OZ, Math.cos(angle), Math.sin(angle), deg, length);
				double across = cone.halfAngle() >= Math.PI / 2 - 1e-9 ? length : length * Math.sin(cone.halfAngle());
				assertRowsMatch(cone, Geo.CONE, angle, across, 0, length, cone.halfAngle());
			}
		}
	}
}
