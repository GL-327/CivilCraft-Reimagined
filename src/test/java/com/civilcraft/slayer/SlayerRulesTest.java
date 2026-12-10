package com.civilcraft.slayer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.data.Json;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.MobProfile;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SlayerRulesTest {
	private static final double EPS = 1e-9;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void levelsFollowTheCumulativeThresholds() {
		long[] thresholds = {50, 250, 1_000, 3_000, 8_000, 20_000, 50_000};
		assertEquals(0, Levels.forXp(0));
		assertEquals(0, Levels.forXp(49));
		for (int level = 1; level <= 7; level++) {
			assertEquals(level, Levels.forXp(thresholds[level - 1]));
			assertEquals(level - 1, Levels.forXp(thresholds[level - 1] - 1));
			assertEquals(thresholds[level - 1], Levels.xpFor(level));
		}
		assertEquals(7, Levels.forXp(1_000_000));
		assertEquals(0, Levels.xpFor(0));
		assertEquals(200, Levels.toNext(50));
		assertEquals(0, Levels.toNext(60_000));
	}

	@Test
	void matchedGearTurnsPercentIntoRawDamage() {
		assertEquals(7.8, Gear.G1.raw(1), EPS);
		assertEquals(10.5, Gear.G1_PLUS.raw(1), EPS);
		assertEquals(23.4, Gear.G2.raw(1), 0.03);
		assertEquals(32.5, Gear.G2_PLUS.raw(1), EPS);
		assertEquals(61.75, Gear.G3.raw(1), EPS);
		assertEquals(82.5, Gear.G3_PLUS.raw(1), EPS);
		assertEquals(148, Gear.G4.raw(1), EPS);
		assertEquals(312, Gear.G1.raw(40), EPS);
	}

	@Test
	void ringsMultiplyTheCharge() {
		assertEquals(1, Quests.ringCharge(0), EPS);
		assertEquals(1, Quests.ringCharge(1), EPS);
		assertEquals(1.25, Quests.ringCharge(2), EPS);
		assertEquals(1.6, Quests.ringCharge(3), EPS);
		assertEquals(2, Quests.ringCharge(4), EPS);
	}

	@Test
	void aQuestChargesByWeightedKillsThenFills() {
		Quest quest = new Quest("zombie", 1, 80);
		assertTrue(quest.isCharging());
		assertEquals(0, quest.progress(), EPS);
		quest.add(1);
		quest.add(3 * Quests.ringCharge(2));
		assertEquals(4.75, quest.charge, EPS);
		assertTrue(quest.isCharging());
		quest.add(1_000);
		assertEquals(80, quest.charge, EPS);
		assertTrue(quest.isFull());
		assertFalse(quest.isCharging());
		assertEquals(1, quest.progress(), EPS);
	}

	@Test
	void aFightingQuestTakesNoMoreKillsAndRestoresToFullAfterARestart() {
		Quest quest = new Quest("spider", 2, 120);
		quest.fill();
		quest.beginFight();
		assertTrue(quest.fighting);
		assertFalse(quest.isCharging());
		quest.restore();
		assertFalse(quest.fighting);
		assertTrue(quest.isFull());
	}

	@Test
	void questAndXpSurviveASaveAndLoad() {
		SlayerData data = new SlayerData();
		data.xp.put("zombie", 1_250L);
		data.quest = new Quest("zombie", 2, 120);
		data.quest.add(33.5);
		data.quest.beginFight();
		SlayerData loaded = Json.GSON.fromJson(Json.GSON.toJson(data), SlayerData.class);
		assertEquals(1_250L, loaded.xp("zombie"));
		assertNotNull(loaded.quest);
		assertEquals("zombie", loaded.quest.family);
		assertEquals(2, loaded.quest.tier);
		assertEquals(33.5, loaded.quest.charge, EPS);
		assertEquals(120, loaded.quest.needed, EPS);
		assertTrue(loaded.quest.fighting);
		assertNull(Json.GSON.fromJson(Json.GSON.toJson(new SlayerData()), SlayerData.class).quest);
	}

	@Test
	void accessFollowsTheCatalog() {
		SlayerFamily zombie = SlayerFamily.of(Family.ZOMBIE, "Zombie").combat(5);
		SlayerFamily enderman = SlayerFamily.of(Family.ENDERMAN, "Enderman").combat(15).requires(3, "zombie", "spider", "skeleton", "slime");
		SlayerFamily piglin = SlayerFamily.of(Family.PIGLIN, "Piglin").requires(2, "enderman");
		SlayerFamily warden = SlayerFamily.of(Family.WARDEN, "Warden").combat(30).requires(3, "piglin");

		assertEquals("Requires Combat 5", zombie.denial(1, 4, levels(Map.of())));
		assertNull(zombie.denial(1, 5, levels(Map.of())));
		assertEquals("Requires Zombie bounty level III", zombie.denial(2, 50, levels(Map.of("zombie", 2))));
		assertNull(zombie.denial(2, 50, levels(Map.of("zombie", 3))));

		assertEquals("Requires Combat 15", enderman.denial(1, 14, levels(Map.of("slime", 3))));
		assertEquals("Requires bounty level III in Zombie, Spider, Skeleton or Slime", enderman.denial(1, 15, levels(Map.of("slime", 2, "zombie", 2))));
		assertEquals(List.of(new SlayerFamily.Condition("Combat 15", true), new SlayerFamily.Condition("bounty level III in Zombie, Spider, Skeleton or Slime", true),
			new SlayerFamily.Condition("Enderman bounty level III", false)), enderman.conditions(2, 15, levels(Map.of("zombie", 3))));
		assertNull(enderman.denial(1, 15, levels(Map.of("slime", 2, "zombie", 3))));
		assertNotNull(enderman.denial(2, 15, levels(Map.of("zombie", 3))));
		assertNull(enderman.denial(2, 15, levels(Map.of("zombie", 3, "enderman", 3))));

		assertNotNull(piglin.denial(1, 99, levels(Map.of("enderman", 1))));
		assertNull(piglin.denial(1, 99, levels(Map.of("enderman", 2))));
		assertNotNull(warden.denial(1, 29, levels(Map.of("piglin", 3))));
		assertNotNull(warden.denial(1, 30, levels(Map.of("piglin", 2))));
		assertNull(warden.denial(1, 30, levels(Map.of("piglin", 3))));
	}

	@Test
	void killsCountOneOrThreeAndOnlyForTheFamily() {
		SlayerFamily zombie = SlayerFamily.of(Family.ZOMBIE, "Zombie");
		SlayerFamily.Kill plain = zombie.kill(null, new MobProfile(null, Family.ZOMBIE, 5, 0, 100, 0, 0));
		assertEquals(1, plain.charge(), EPS);
		assertEquals(0.01, plain.commonChance(), EPS);
		SlayerFamily.Kill tiered = zombie.kill(null, new MobProfile(null, Family.ZOMBIE, 5, 3, 100, 0, 0));
		assertEquals(3, tiered.charge(), EPS);
		assertEquals(0, tiered.commonChance(), EPS);
		assertNull(zombie.kill(null, new MobProfile(null, Family.SPIDER, 5, 0, 100, 0, 0)));
	}

	@Test
	void aFamilyMayCountOtherKillsLikeAWardenWorthTwenty() {
		SlayerFamily warden = SlayerFamily.of(Family.WARDEN, "Warden")
			.kills((mob, profile) -> profile.family() == Family.WARDEN ? new SlayerFamily.Kill(20, 0.02) : null);
		assertEquals(20, warden.kill(null, new MobProfile(null, Family.WARDEN, 5, 0, 100, 0, 0)).charge(), EPS);
		assertNull(warden.kill(null, new MobProfile(null, Family.ZOMBIE, 5, 0, 100, 0, 0)));
	}

	private static ToIntFunction<String> levels(Map<String, Integer> levels) {
		return id -> levels.getOrDefault(id, 0);
	}
}
