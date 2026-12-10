package com.civilcraft.world.tunnel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.world.tunnel.CopyDrops.Band;
import com.civilcraft.world.tunnel.CopyDrops.Need;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CopyDropsTest {
	private static final Set<Need> EVERYTHING = EnumSet.allOf(Need.class);

	@Test
	void everyBandHasTheCopiesTheBriefGave() {
		assertBand(CopyDrops.WRONG_PELT, 20, 60, Need.WRONG_SIZE);
		assertBand(CopyDrops.STAIR_ANTLER, 40, 90, Need.FROZEN_FRAME);
		assertBand(CopyDrops.DOOR_SHELL, 60, 100, Need.FOREIGN_RIDER);
		assertBand(CopyDrops.SAME_FEATHER, 70, 95, Need.SHORT_BLINK);
		assertBand(CopyDrops.BLOCKJAW, 80, 100, Need.BLOCK_HEAD);
		assertBand(CopyDrops.STUCK_PIXEL, 88, 100, Need.TIERED);
		assertBand(CopyDrops.TORN_FACET, 88, 100, Need.TIERED);
		assertBand(CopyDrops.ECHO_LATTICE, 100, 100, Need.RUN_BOSS);
	}

	@Test
	void nothingDropsOutsideItsBand() {
		for (Band band : CopyDrops.ALL) {
			for (int copy = 0; copy <= Depth.COUNT + 1; copy++) {
				if (copy < band.from() || copy > band.to()) {
					assertEquals(0, CopyDrops.chance(band, copy, EVERYTHING), band.item() + " in copy " + copy);
				} else {
					assertTrue(CopyDrops.chance(band, copy, EVERYTHING) > 0, band.item() + " in copy " + copy);
				}
			}
		}
	}

	@Test
	void theFirstAndLastCopyOfABandBothDrop() {
		for (Band band : CopyDrops.ALL) {
			assertTrue(CopyDrops.chance(band, band.from(), EVERYTHING) > 0, band.item());
			assertEquals(band.deep(), CopyDrops.chance(band, band.to(), EVERYTHING), 1e-12, band.item());
		}
	}

	@Test
	void theChanceRisesWithDepthAndNeverFalls() {
		for (Band band : CopyDrops.ALL) {
			for (int copy = band.from() + 1; copy <= band.to(); copy++) {
				double before = CopyDrops.chance(band, copy - 1, EVERYTHING);
				double now = CopyDrops.chance(band, copy, EVERYTHING);
				assertTrue(now > before, band.item() + " does not rise at copy " + copy);
				assertTrue(now - before < band.deep() * 0.15, band.item() + " jumps at copy " + copy);
			}
		}
	}

	@Test
	void theShallowEndIsAQuarterOfTheDeepEnd() {
		assertEquals(0.19 * 0.25, CopyDrops.chance(CopyDrops.WRONG_PELT, 20, EVERYTHING), 1e-12);
		assertEquals(0.12 * 0.25, CopyDrops.chance(CopyDrops.STUCK_PIXEL, 88, EVERYTHING), 1e-12);
	}

	@Test
	void theTraitIsRequired() {
		for (Band band : CopyDrops.ALL) {
			Set<Need> others = EnumSet.complementOf(EnumSet.of(band.need()));
			assertEquals(0, CopyDrops.chance(band, band.to(), others), band.item());
			assertEquals(0, CopyDrops.chance(band, band.to(), Set.of()), band.item());
			assertTrue(CopyDrops.chance(band, band.to(), Set.of(band.need())) > 0, band.item());
		}
	}

	@Test
	void everyChanceIsAProbability() {
		for (Band band : CopyDrops.ALL) {
			for (int copy = band.from(); copy <= band.to(); copy++) {
				double chance = CopyDrops.chance(band, copy, EVERYTHING);
				assertTrue(chance > 0 && chance <= 1, band.item());
			}
		}
	}

	@Test
	void theLatticeIsTheRarestAndOnlyDropsInTheLastCopy() {
		assertEquals(1, CopyDrops.ECHO_LATTICE.to() - CopyDrops.ECHO_LATTICE.from() + 1);
		assertEquals(Depth.runStop(Depth.runStops()), CopyDrops.ECHO_LATTICE.from());
		assertEquals(Depth.LAST_OPEN, CopyDrops.ECHO_LATTICE.to());
		assertEquals(0, CopyDrops.chance(CopyDrops.ECHO_LATTICE, Depth.runStop(3), EVERYTHING));
	}

	@Test
	void bandsAreFoundByItemAndDescribeThemselves() {
		assertSame(CopyDrops.BLOCKJAW, CopyDrops.of("blockjaw"));
		assertNull(CopyDrops.of("gut_lashing"));
		assertEquals("Drops in copies 20 to 60 from mobs of the wrong size.", CopyDrops.WRONG_PELT.where());
		assertEquals("Drops in copy 100 from the keeper at the end of a tunnel run.", CopyDrops.ECHO_LATTICE.where());
	}

	@Test
	void aBadBandIsRefused() {
		assertThrows(IllegalArgumentException.class, () -> new Band("x", 0, 5, Need.TIERED, 0.1, false));
		assertThrows(IllegalArgumentException.class, () -> new Band("x", 9, 5, Need.TIERED, 0.1, false));
		assertThrows(IllegalArgumentException.class, () -> new Band("x", 1, 5, Need.TIERED, 0, false));
		assertThrows(IllegalArgumentException.class, () -> new Band("x", 1, 5, Need.TIERED, 1.5, false));
	}

	private static void assertBand(Band band, int from, int to, Need need) {
		assertEquals(from, band.from(), band.item());
		assertEquals(to, band.to(), band.item());
		assertEquals(need, band.need(), band.item());
		assertTrue(to <= Depth.LAST_OPEN, band.item());
	}
}
