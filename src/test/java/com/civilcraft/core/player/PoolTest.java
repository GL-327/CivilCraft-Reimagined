package com.civilcraft.core.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class PoolTest {
	private final UUID me = UUID.randomUUID();
	private final UUID her = UUID.randomUUID();
	private final UUID third = UUID.randomUUID();
	private final Map<UUID, Long> levels = new HashMap<>();

	@AfterEach
	void alone() {
		Pool.setMembers(List::of);
	}

	private void team(UUID... players) {
		List<UUID> team = List.of(players);
		Pool.setMembers(player -> team.contains(player) ? team : List.of(player));
	}

	private long seen(UUID player) {
		return Pool.sum(player, member -> levels.getOrDefault(member, 0L));
	}

	@Test
	void aTeamSeesEveryonesLevelsAddedUp() {
		levels.put(me, 2L);
		levels.put(her, 3L);
		team(me, her);
		assertEquals(5, seen(me));
		assertEquals(5, seen(her));
	}

	@Test
	void leavingSplitsBackToWhatEachEarned() {
		levels.put(me, 2L);
		levels.put(her, 3L);
		team(me, her);
		// Gains made while together still land on whoever earned them.
		levels.merge(her, 4L, Long::sum);
		assertEquals(9, seen(me));
		Pool.setMembers(List::of);
		assertEquals(2, seen(me));
		assertEquals(7, seen(her));
	}

	@Test
	void oneLeavingKeepsTheRestTogether() {
		levels.put(me, 2L);
		levels.put(her, 3L);
		levels.put(third, 10L);
		team(me, her, third);
		assertEquals(15, seen(third));
		team(her, third);
		assertEquals(2, seen(me));
		assertEquals(13, seen(third));
	}

	@Test
	void purchasesGoWithWhoeverBoughtThem() {
		Map<UUID, Set<String>> chips = Map.of(me, Set.of("pain_filter"), her, Set.of("aim_assist"));
		team(me, her);
		assertTrue(Pool.any(me, member -> chips.get(member).contains("aim_assist")));
		Pool.setMembers(List::of);
		assertFalse(Pool.any(me, member -> chips.get(member).contains("aim_assist")));
		assertTrue(Pool.any(her, member -> chips.get(member).contains("aim_assist")));
	}

	@Test
	void matesLeaveThePlayerOut() {
		team(me, her);
		assertEquals(List.of(her), Pool.mates(me));
		Pool.setMembers(List::of);
		assertTrue(Pool.mates(me).isEmpty());
	}

	@Test
	void changesNamesOnlyWhatMoved() {
		Map<String, Long> before = new LinkedHashMap<>();
		before.put("Skill levels", 5L);
		before.put("Chips", 2L);
		before.put("Bestiary kills", 1200L);
		Map<String, Long> after = new LinkedHashMap<>(before);
		after.put("Skill levels", 2L);
		after.put("Bestiary kills", 340L);
		assertEquals("Skill levels 5 → 2, Bestiary kills 1,200 → 340", Pool.changes(before, after));
		assertEquals("", Pool.changes(before, before));
	}
}
