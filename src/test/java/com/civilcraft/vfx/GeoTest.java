package com.civilcraft.vfx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GeoTest {
	@Test
	void ringCountScalesWithCircumferenceAndHasAFloor() {
		assertEquals(6, Geo.ringCount(0.2, 1));
		assertEquals(63, Geo.ringCount(10, 1));
		assertEquals(31, Geo.ringCount(10, 2));
	}

	@Test
	void ringAnglesAreEvenlySpacedAndDistinct() {
		int n = 24;
		Set<Long> seen = new HashSet<>();
		double prev = Geo.ringAngle(0, n);
		for (int i = 1; i < n; i++) {
			double a = Geo.ringAngle(i, n);
			assertEquals(2 * Math.PI / n, a - prev, 1e-12);
			prev = a;
			seen.add(Math.round(a * 1e6));
		}
		assertEquals(n - 1, seen.size());
		assertTrue(prev < 2 * Math.PI);
	}

	@Test
	void ringSamplesSitOnTheRequestedRadius() {
		int n = Geo.ringCount(7, 1.15);
		for (int i = 0; i < n; i++) {
			double a = Geo.ringAngle(i, n);
			assertEquals(7, Math.hypot(Math.cos(a) * 7, Math.sin(a) * 7), 1e-9);
		}
	}

	@Test
	void sphereSamplesAreUnitAndSpreadOverBothHemispheres() {
		int n = 30;
		int up = 0;
		for (int i = 0; i < n; i++) {
			double[] p = Geo.spherePoint(i, n);
			assertEquals(1.0, Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]), 1e-9);
			if (p[1] > 0) {
				up++;
			}
		}
		assertEquals(n / 2, up);
	}

	@Test
	void piecesSplitEvenlyWithoutExceedingTheLimit() {
		assertEquals(1, Geo.pieces(0, 4, 4));
		assertEquals(2, Geo.pieces(0, 4.1, 4));
		assertEquals(3, Geo.pieces(-6, 6, 4));
		assertEquals(1, Geo.pieces(2, 2, 4));
	}

	@Test
	void clampAndLerp() {
		assertEquals(0, Geo.clamp01(-3));
		assertEquals(1, Geo.clamp01(9));
		assertEquals(5, Geo.lerp(0, 10, 0.5));
	}
}
