package com.civilcraft.world.tunnel.device;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DeviceRulesTest {
	@Test
	void bandsEndAtTheRunStops() {
		assertEquals(25, DeviceRules.edge(1));
		assertEquals(100, DeviceRules.edge(4));
		assertEquals(1, DeviceRules.first(1));
		assertEquals(26, DeviceRules.first(2));
		assertEquals(1, DeviceRules.bandOf(1));
		assertEquals(1, DeviceRules.bandOf(25));
		assertEquals(2, DeviceRules.bandOf(26));
		assertEquals(4, DeviceRules.bandOf(100));
		assertThrows(IllegalArgumentException.class, () -> DeviceRules.bandOf(101));
	}

	@Test
	void everyoneStartsInBandOne() {
		assertEquals(25, DeviceRules.limit(0));
		assertTrue(DeviceRules.mayGo(1, 0));
		assertTrue(DeviceRules.mayGo(25, 0));
		assertFalse(DeviceRules.mayGo(26, 0));
		assertFalse(DeviceRules.mayGo(0, 0));
	}

	@Test
	void eachGuardOpensExactlyOneMoreBand() {
		assertEquals(50, DeviceRules.limit(1));
		assertEquals(75, DeviceRules.limit(2));
		assertEquals(100, DeviceRules.limit(3));
		assertEquals(100, DeviceRules.limit(4));
		assertEquals(100, DeviceRules.limit(40));
		assertTrue(DeviceRules.mayGo(50, 1));
		assertFalse(DeviceRules.mayGo(51, 1));
		assertFalse(DeviceRules.mayGo(101, 4));
	}

	@Test
	void negativeCountsAreTreatedAsNone() {
		assertEquals(25, DeviceRules.limit(-3));
	}

	@Test
	void theGuardWaitsAtTheEdgeOfTheBandYouHaveOpen() {
		assertEquals(1, DeviceRules.guardHere(25, 0));
		assertEquals(0, DeviceRules.guardHere(24, 0));
		assertEquals(0, DeviceRules.guardHere(50, 0));
		assertEquals(2, DeviceRules.guardHere(50, 1));
		assertEquals(0, DeviceRules.guardHere(25, 1));
		assertEquals(4, DeviceRules.guardHere(100, 3));
		assertEquals(0, DeviceRules.guardHere(100, 4));
	}

	@Test
	void refusalsNameTheGuard() {
		assertNull(DeviceRules.refusal(10, 0));
		assertTrue(DeviceRules.refusal(30, 0).contains("copy 25"));
		assertNotNull(DeviceRules.refusal(101, 4));
		assertNotNull(DeviceRules.refusal(0, 4));
	}
}
