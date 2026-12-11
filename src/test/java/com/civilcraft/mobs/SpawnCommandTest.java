package com.civilcraft.mobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.TestItems;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SpawnCommandTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@Test
	void warmsCustomMobTypesAndScalesStats() {
		SpawnCommand.warmMobTypes();
		assertTrue(MobType.all().size() >= 25, "Expected CivilCraft custom mobs to be registered: " + MobType.all().size());
		MobType brute = MobType.byId("barrow_brute");
		assertNotNull(brute);
		assertEquals(brute.maxHp(), SpawnCommand.scaledCustomHp(brute, brute.level(), 0), 1e-6);
		assertTrue(SpawnCommand.scaledCustomHp(brute, brute.level() + 20, 0) > brute.maxHp());
		assertTrue(SpawnCommand.scaledCustomHp(brute, brute.level(), 5) > brute.maxHp());
		if (brute.damage() > 0) {
			assertTrue(SpawnCommand.scaledCustomDamage(brute, brute.level() + 20) > brute.damage());
		}
	}

	@Test
	void resolvesVanillaMobsAndRejectsNonMobs() {
		assertEquals(EntityTypes.ZOMBIE, SpawnCommand.resolveVanillaMob("zombie"));
		assertEquals(EntityTypes.WARDEN, SpawnCommand.resolveVanillaMob("minecraft:warden"));
		assertEquals(EntityTypes.IRON_GOLEM, SpawnCommand.resolveVanillaMob("iron_golem"));
		assertNull(SpawnCommand.resolveVanillaMob("arrow"));
		assertNull(SpawnCommand.resolveVanillaMob("tnt"));
		assertNull(SpawnCommand.resolveVanillaMob("not_a_real_mob_xyz"));
	}

	@Test
	void customMobTypesWithoutExplicitHpInheritTheirBaseMobHealth() {
		SpawnCommand.warmMobTypes();
		MobType polarBear = MobType.byId("rift_polar_bear");
		MobType crab = MobType.byId("rift_wrack_crab");
		MobType totem = MobType.byId("rift_curse_totem");
		assertNotNull(polarBear);
		assertNotNull(crab);
		assertNotNull(totem);
		// Polar Bear (30x5=150) > Silverfish crab (8x5=40), Iron Golem totem (100x5=500) > Polar Bear
		assertEquals(150.0, polarBear.maxHp(), 1e-6);
		assertEquals(40.0, crab.maxHp(), 1e-6);
		assertEquals(500.0, totem.maxHp(), 1e-6);
		assertTrue(Mobs.baseDamageFactor(EntityTypes.HUSK) > Mobs.baseDamageFactor(EntityTypes.ZOMBIE));
		assertTrue(Mobs.baseDamageFactor(EntityTypes.SPIDER) < Mobs.baseDamageFactor(EntityTypes.ZOMBIE));
	}
}
