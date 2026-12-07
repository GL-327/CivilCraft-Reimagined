package com.civilcraft.world.nemesis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.data.Json;
import java.util.EnumSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class NemesisTest {
	private static final Random RANDOM = new Random(7);

	private static Trait.Cause cause(boolean melee, boolean projectile, boolean explosion, boolean fire) {
		return new Trait.Cause(melee, projectile, false, false, false, false, false, explosion, fire, false);
	}

	@Test
	void deathCauseDecidesTheFirstTrait() {
		Set<Trait> none = EnumSet.noneOf(Trait.class);
		assertEquals(Trait.BRUTE, Trait.choose(cause(true, false, false, false), none, RANDOM));
		assertEquals(Trait.MARKSMAN, Trait.choose(cause(false, true, false, false), none, RANDOM));
		assertEquals(Trait.VOLATILE, Trait.choose(cause(false, false, true, false), none, RANDOM));
		assertEquals(Trait.ASHEN, Trait.choose(cause(false, false, false, true), none, RANDOM));
		assertEquals(Trait.OPPORTUNIST, Trait.choose(new Trait.Cause(false, false, true, false, false, false, false, false, false, false), none, RANDOM));
		assertEquals(Trait.STALKER, Trait.choose(new Trait.Cause(false, false, false, true, false, false, false, false, false, false), none, RANDOM));
		assertEquals(Trait.RIPTIDE, Trait.choose(new Trait.Cause(false, false, false, false, true, false, false, false, false, false), none, RANDOM));
		assertEquals(Trait.NIGHTBORN, Trait.choose(new Trait.Cause(false, false, false, false, false, true, false, false, false, false), none, RANDOM));
		assertEquals(Trait.WARBAND, Trait.choose(new Trait.Cause(false, false, false, false, false, false, true, false, false, false), none, RANDOM));
		assertEquals(Trait.USURPER, Trait.choose(new Trait.Cause(false, false, false, false, false, false, false, false, false, true), none, RANDOM));
	}

	@Test
	void duplicatesAreSkippedThenRerolled() {
		Trait.Cause both = new Trait.Cause(true, false, false, false, true, false, false, false, false, false);
		assertEquals(Trait.RIPTIDE, Trait.choose(both, EnumSet.of(Trait.BRUTE), RANDOM));
		for (int i = 0; i < 50; i++) {
			Trait rolled = Trait.choose(cause(true, false, false, false), EnumSet.of(Trait.BRUTE), RANDOM);
			assertNotEquals(Trait.BRUTE, rolled);
		}
		assertNull(Trait.choose(cause(true, false, false, false), EnumSet.allOf(Trait.class), RANDOM));
	}

	@Test
	void ranksScaleAsInTheCatalog() {
		double[] hp = {3, 5, 8, 12, 18}, damage = {1.3, 1.5, 1.8, 2.1, 2.5};
		int[] traits = {1, 2, 2, 3, 3};
		for (int rank = 1; rank <= 5; rank++) {
			assertEquals(hp[rank - 1], Nemeses.hpMultiplier(rank));
			assertEquals(damage[rank - 1], Nemeses.damageMultiplier(rank));
			assertEquals(traits[rank - 1], Trait.countFor(rank));
		}
		assertEquals(18, Nemeses.hpMultiplier(9));
	}

	@Test
	void namesCarryTheTraitTitle() {
		String name = Trait.name(new Random(1), Trait.MARKSMAN);
		assertTrue(name.endsWith(" the Marksman"), name);
		assertTrue(Character.isUpperCase(name.charAt(0)));
	}

	@Test
	void aGrudgeSurvivesSavingAndLoading() {
		NemesisData data = new NemesisData();
		Grudge grudge = new Grudge();
		grudge.id = "abc";
		grudge.name = "Vorgut the Marksman";
		grudge.entity = "minecraft:skeleton";
		grudge.rank = 3;
		grudge.tier = 4;
		grudge.baseHp = 1234.5;
		grudge.traits.add(Trait.MARKSMAN.name());
		grudge.traits.add(Trait.BRUTE.name());
		data.grudges.add(grudge);
		NemesisData back = Json.GSON.fromJson(Json.GSON.toJson(data), NemesisData.class);
		Grudge loaded = back.grudges.getFirst();
		assertEquals("Vorgut the Marksman", loaded.name);
		assertEquals(3, loaded.rank);
		assertEquals(4, loaded.tier);
		assertEquals(1234.5, loaded.baseHp);
		assertEquals(java.util.List.of("MARKSMAN", "BRUTE"), loaded.traits);
	}
}
