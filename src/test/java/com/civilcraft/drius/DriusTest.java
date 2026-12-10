package com.civilcraft.drius;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Sets;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.DivisionGear;
import com.civilcraft.items.content.ItemContent;
import com.civilcraft.vfx.Shape;
import java.util.Random;
import org.junit.jupiter.api.Test;

class DriusTest {
	@Test
	void corpseHashIsStableAndSparse() {
		assertEquals(CorpseRules.spot(7, -3, 30, 80, 60), CorpseRules.spot(7, -3, 30, 80, 60));
		int hits = 0;
		int chunks = 200 * 200;
		for (int x = 0; x < 200; x++) {
			for (int z = 0; z < 200; z++) {
				CorpseRules.Spot spot = CorpseRules.spot(x, z, 40, 80, 60);
				if (spot != null) {
					hits++;
					assertTrue(spot.localX() >= 0 && spot.localX() < 16 && spot.localZ() >= 0 && spot.localZ() < 16);
				}
			}
		}
		assertEquals(chunks / 80.0, hits, chunks / 80.0 * 0.2);
	}

	@Test
	void corpsesStayOutOfHighFidelity() {
		for (int x = 0; x < 100; x++) {
			for (int z = 0; z < 100; z++) {
				assertNull(CorpseRules.spot(x, z, 60, 80, 60));
				assertNull(CorpseRules.spot(x, z, 100, 80, 60));
			}
		}
	}

	@Test
	void salvageRollsStayInRange() {
		Random random = new Random(5);
		int home = 0, copy = 0;
		int rolls = 20_000;
		for (int i = 0; i < rolls; i++) {
			CorpseRules.Salvage a = CorpseRules.salvage(random, false);
			CorpseRules.Salvage b = CorpseRules.salvage(random, true);
			assertTrue(a.scrap() >= 1 && a.scrap() <= 3 && b.scrap() >= 1 && b.scrap() <= 3);
			home += a.fragment() ? 1 : 0;
			copy += b.fragment() ? 1 : 0;
		}
		assertEquals(0.10, home / (double) rolls, 0.015);
		assertEquals(0.25, copy / (double) rolls, 0.02);
	}

	@Test
	void copiesHoldBodiesFromDepthTwo() {
		assertEquals(0, CorpseRules.copyCount(1));
		assertEquals(1, CorpseRules.copyCount(2));
		assertEquals(2, CorpseRules.copyCount(3));
		assertEquals(2, CorpseRules.copyCount(4));
	}

	@Test
	void missionOrderAndNone() {
		assertNull(Missions.current(false, false, false, false, false));
		assertEquals(Mission.CONTRACT, Missions.current(true, false, false, false, false));
		assertEquals(Mission.RUN, Missions.current(true, true, false, true, true));
		assertEquals(Mission.FIGHT, Missions.current(true, true, true, true, true));
		assertEquals(Mission.HUNT, Missions.current(false, false, false, true, true));
		assertEquals(Mission.INCIDENT, Missions.current(false, false, false, true, false));
	}

	@Test
	void debriefReadsPlainly() {
		assertEquals("Contract closed. 41 seconds.", Missions.debrief(Mission.CONTRACT, 41));
		assertEquals("Run closed. 1 second.", Missions.debrief(Mission.RUN, 1));
		assertEquals("Hunt closed. 5 minutes.", Missions.debrief(Mission.HUNT, 330));
	}

	@Test
	void safeSideIsRelativeToFacing() {
		Shape.Circle circle = new Shape.Circle(0, 0, 3);
		// Standing 2 south of the centre, the short way out is further south (+z).
		assertEquals("Move.", SafeSide.call(circle, 0, 2, 0));
		assertEquals("Behind you.", SafeSide.call(circle, 0, 2, 180));
		// Facing west (yaw 90) with the exit to the south: south is on the left.
		assertEquals("Left.", SafeSide.call(circle, 0, 2, 90));
		assertEquals("Right.", SafeSide.call(circle, 0, 2, -90));
	}

	@Test
	void safeSideFindsTheNearEdgeOfALine() {
		Shape.Line line = new Shape.Line(0, -10, 0, 10, 4);
		String call = SafeSide.call(line, 1.5, 0, 0);
		assertEquals("Left.", call);
		assertNull(SafeSide.call(new Shape.Circle(0, 0, 500), 0, 0, 0));
	}

	@Test
	void firstBreachWarnsAndARepeatLocks() {
		Discipline discipline = new Discipline();
		assertEquals(Discipline.Response.WARNED, discipline.breach(Breach.ABANDON, 100, 120));
		assertFalse(discipline.locked(101));
		assertEquals(Discipline.Response.WARNED, discipline.breach(Breach.COUP, 110, 120));
		assertEquals(Discipline.Response.LOCKED, discipline.breach(Breach.ABANDON, 200, 120));
		assertTrue(discipline.locked(200));
		assertTrue(discipline.locked(319));
		assertFalse(discipline.locked(320));
	}

	@Test
	void anOldWarningIsForgotten() {
		Discipline discipline = new Discipline();
		discipline.breach(Breach.STRIKE_PLAYER, 0, 120);
		assertEquals(Discipline.Response.WARNED, discipline.breach(Breach.STRIKE_PLAYER, Discipline.WARNING_TICKS + 1, 120));
		assertFalse(discipline.locked(Discipline.WARNING_TICKS + 2));
	}

	@Test
	void nudgeComesOnceAfterTenQuietMinutes() {
		Nudge nudge = new Nudge();
		long gap = 12_000;
		assertFalse(nudge.due(false, 0, gap));
		assertFalse(nudge.due(false, gap - 1, gap));
		assertTrue(nudge.due(false, gap, gap));
		assertFalse(nudge.due(false, gap * 5, gap));
	}

	@Test
	void aMissionResetsTheNudgeButNotItsRate() {
		Nudge nudge = new Nudge();
		long gap = 12_000;
		nudge.due(false, 0, gap);
		assertTrue(nudge.due(false, gap, gap));
		assertFalse(nudge.due(true, gap + 10, gap));
		assertFalse(nudge.due(false, gap + 20, gap));
		assertFalse(nudge.due(false, gap + 20 + gap - 1, gap));
		assertTrue(nudge.due(false, gap + 20 + gap, gap));
	}

	@Test
	void divisionGearIsRegisteredAndTagged() {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
		assertEquals(4, Sets.find("division_plate").pieces().size());
		CustomItem helm = CustomItems.get("drius_helm");
		assertEquals(ItemKind.HELMET, helm.kind());
		assertEquals(Rarity.LEGENDARY, helm.rarity());
		assertNull(helm.set());
		assertEquals("&8[MFLUX: Powered field armour | DRIUS fitted]", ItemTags.line(helm, false));
		assertEquals("&8[MFLUX: Powered field armour | Division 13 issue]", ItemTags.line(CustomItems.get("division_boots"), false));
		assertEquals("&8[MFLUX: Salvage | Division 13 issue]", ItemTags.line(CustomItems.get("division_scrap"), false));
		assertEquals("&8[MFLUX: Field intelligence core | DRIUS]", ItemTags.line(CustomItems.get("drius_core_fragment"), false));
		assertNotNull(CustomItems.get("drius_core"));
	}

	@Test
	void driusRidesInTheThirteenSalvageHelmetsToo() {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
		for (String id : new String[] {"drius_helm", "redoubt_helmet", "vane_helmet"}) {
			assertEquals(ItemKind.HELMET, CustomItems.get(id).kind());
			assertTrue(DivisionGear.carriesDrius(id), id);
		}
		for (String id : new String[] {"division_helmet", "redoubt_chestplate", "vane_boots", "whitebird_helmet"}) {
			assertFalse(DivisionGear.carriesDrius(id), id);
		}
	}
}
