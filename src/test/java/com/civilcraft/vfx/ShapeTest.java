package com.civilcraft.vfx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShapeTest {
	@Test
	void circleIncludesItsEdgeAndNothingBeyond() {
		Shape c = new Shape.Circle(10, -4, 5);
		assertTrue(c.contains(10, -4));
		assertTrue(c.contains(13, 0));
		assertTrue(c.contains(15, -4));
		assertTrue(c.contains(10, -9));
		assertFalse(c.contains(15.01, -4));
		assertFalse(c.contains(13.01, 0));
	}

	@Test
	void ringExcludesTheHoleAndIncludesBothEdges() {
		Shape r = new Shape.Ring(0, 0, 3, 5);
		assertFalse(r.contains(0, 0));
		assertFalse(r.contains(2.99, 0));
		assertTrue(r.contains(3, 0));
		assertTrue(r.contains(0, 4));
		assertTrue(r.contains(3, 4));
		assertFalse(r.contains(5.01, 0));
		assertFalse(r.contains(4, 4));
	}

	@Test
	void lineIsARectangleNotACapsule() {
		Shape l = new Shape.Line(0, 0, 10, 0, 4);
		assertTrue(l.contains(0, 0));
		assertTrue(l.contains(10, 2));
		assertTrue(l.contains(5, -2));
		assertFalse(l.contains(5, 2.01));
		assertFalse(l.contains(-0.01, 0));
		assertFalse(l.contains(10.01, 0));
		assertFalse(l.contains(10.5, 1), "no rounded end caps");
	}

	@Test
	void diagonalLineMeasuresAcrossCorrectly() {
		Shape l = new Shape.Line(0, 0, 10, 10, 2);
		assertTrue(l.contains(5, 5));
		assertTrue(l.contains(5.7, 4.3), "0.99 off the axis");
		assertFalse(l.contains(6.5, 3.5), "2.1 off the axis");
		assertFalse(l.contains(-1, -1));
	}

	@Test
	void degenerateLineActsAsADisc() {
		Shape l = new Shape.Line(2, 2, 2, 2, 4);
		assertTrue(l.contains(4, 2));
		assertFalse(l.contains(4.1, 2));
	}

	@Test
	void coneRespectsAngleLengthAndApex() {
		Shape c = Shape.cone(0, 0, 0, 1, 90, 10);
		assertTrue(c.contains(0, 0), "apex");
		assertTrue(c.contains(0, 10), "tip on the axis");
		assertFalse(c.contains(0, 10.01));
		assertTrue(c.contains(5, 5), "exactly on the 45 degree edge");
		assertTrue(c.contains(-5, 5));
		assertFalse(c.contains(5.1, 5), "just outside the edge");
		assertFalse(c.contains(0, -1), "behind the apex");
		assertTrue(c.contains(7.0, 7.0), "inside angle, 9.9 away");
		assertFalse(c.contains(7.1, 7.1), "past the length");
	}

	@Test
	void coneNormalisesItsDirectionAndCapsTheAngle() {
		Shape.Cone c = Shape.cone(1, 1, 0, 50, 400, 3);
		assertEquals(1.0, c.dirZ(), 1e-12);
		assertEquals(Math.PI / 2, c.halfAngle(), 1e-12);
		assertTrue(c.contains(3, 1), "half plane includes the side");
		assertFalse(c.contains(1, 0), "but not the back");
	}

	@Test
	void coneWithNoDirectionFacesPositiveZ() {
		Shape.Cone c = Shape.cone(0, 0, 0, 0, 60, 5);
		assertEquals(1.0, c.dirZ(), 1e-12);
		assertTrue(c.contains(0, 4));
	}
}
