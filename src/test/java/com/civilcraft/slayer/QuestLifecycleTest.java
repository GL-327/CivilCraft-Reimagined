package com.civilcraft.slayer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.player.Profiles;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A quest through the profile: paid, charged, interrupted by a logout or a restart, then settled. */
class QuestLifecycleTest {
	private static final SlayerTier TIER = new SlayerTier(1, Gear.G1, 2_000, 80, 25, 500, null, Loot.EMPTY, null);

	@TempDir
	Path dir;

	private final UUID player = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
	private SlayerFamily family;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@AfterEach
	void closeProfiles() {
		Profiles.stop();
	}

	private Quest quest() {
		return Profiles.of(player).get(SlayerData.KEY).quest;
	}

	private void restart() {
		Profiles.stop();
		Profiles.start(dir);
	}

	@Test
	void aChargingQuestSurvivesALogoutWithItsCharge() {
		family = SlayerFamily.of(Family.ZOMBIE, "Zombie");
		Profiles.start(dir);
		assertNull(quest());
		Quests.open(player, family, TIER);
		quest().add(12.5);
		Profiles.of(player).markDirty();

		restart();
		assertNotNull(quest());
		assertEquals("zombie", quest().family);
		assertEquals(12.5, quest().charge, 1e-9);
		assertEquals(80, quest().needed, 1e-9);
		assertTrue(quest().isCharging());
	}

	@Test
	void aRestartDuringTheFightGivesBackAFullyChargedQuest() {
		family = SlayerFamily.of(Family.ZOMBIE, "Zombie");
		Profiles.start(dir);
		Quests.open(player, family, TIER);
		quest().fill();
		quest().beginFight();
		Profiles.of(player).markDirty();

		restart();
		assertTrue(quest().fighting);
		quest().restore();
		assertFalse(quest().fighting);
		assertTrue(quest().isFull());
	}

	@Test
	void winningOrLosingEndsTheQuestAndFreesTheSlot() {
		family = SlayerFamily.of(Family.ZOMBIE, "Zombie");
		Profiles.start(dir);
		Quests.open(player, family, TIER);
		quest().fill();
		quest().beginFight();
		Quests.finish(player);
		assertNull(quest());

		restart();
		assertNull(quest());
		Quests.open(player, family, TIER);
		assertNotNull(quest());
		assertEquals(0, quest().charge, 1e-9);
	}

	@Test
	void payForAWonContractWaitsOnTheFileThroughARestart() {
		family = SlayerFamily.of(Family.ZOMBIE, "Zombie");
		Profiles.start(dir);
		Quests.open(player, family, TIER);
		Quests.finish(player);
		Quests.book(player, family, TIER);
		Quests.book(player, family, TIER);

		restart();
		var owed = Profiles.of(player).get(SlayerData.KEY).unclaimed;
		assertEquals(2, owed.size());
		assertEquals("zombie", owed.getFirst().family);
		assertEquals(25, owed.getFirst().xp);
		assertEquals(500, owed.getFirst().coins);
		assertNull(quest());
	}
}
