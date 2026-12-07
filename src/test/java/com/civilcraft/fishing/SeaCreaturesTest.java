package com.civilcraft.fishing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItems;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import com.civilcraft.items.enchant.EnchantBooks;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.slayer.Gear;
import java.util.List;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SeaCreaturesTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
		Loot.setCustomItems(id -> {
			ItemStack book = EnchantBooks.resolve(id);
			return book != null ? book : CustomItems.find(id) == null ? null : CustomItems.stack(id, 1);
		});
	}

	private static List<String> ids(List<Creature> creatures) {
		return creatures.stream().map(Creature::id).toList();
	}

	@Test
	void theTablesHaveEightSeaAndSixLavaCreatures() {
		assertEquals(8, SeaCreatures.all().stream().filter(c -> !c.lava()).count());
		assertEquals(6, SeaCreatures.all().stream().filter(Creature::lava).count());
	}

	@Test
	void seaCreaturesUnlockByFishingLevel() {
		assertEquals(List.of("brine_crawler"), ids(SeaCreatures.available(1, false)));
		assertEquals(List.of("brine_crawler", "kelp_strangler"), ids(SeaCreatures.available(3, false)));
		assertEquals(5, SeaCreatures.available(15, false).size());
		assertEquals(6, SeaCreatures.available(20, false).size());
		assertEquals(8, SeaCreatures.available(35, false).size());
		assertEquals(8, SeaCreatures.available(60, false).size());
	}

	@Test
	void lavaAndWaterNeverMix() {
		assertTrue(SeaCreatures.available(60, false).stream().noneMatch(Creature::lava));
		assertTrue(SeaCreatures.available(60, true).stream().allMatch(Creature::lava));
		assertTrue(SeaCreatures.available(14, true).isEmpty());
		assertEquals(List.of("ember_grub"), ids(SeaCreatures.available(15, true)));
		assertEquals(List.of("ember_grub", "slagjaw", "molten_wisp", "cinderback", "pyre_serpent"), ids(SeaCreatures.available(32, true)));
		assertEquals(6, SeaCreatures.available(40, true).size());
	}

	@Test
	void statsMatchTheCatalog() {
		Creature leviathan = SeaCreatures.byId("drowned_leviathan");
		assertEquals(20, leviathan.minLevel());
		assertEquals(4, leviathan.weight());
		assertEquals(60_000, leviathan.type().profile().maxHp());
		assertEquals(Gear.G2.raw(12), leviathan.type().profile().damage(), 1e-9);
		assertEquals(2_000, leviathan.xp());
		assertTrue(leviathan.rare());
		assertFalse(SeaCreatures.byId("tidal_wraith").rare());
		Creature titan = SeaCreatures.byId("slag_titan");
		assertEquals(350_000, titan.type().profile().maxHp());
		assertEquals(Gear.G3_PLUS.raw(12), titan.type().profile().damage(), 1e-9);
		assertEquals(9_000, titan.xp());
		assertEquals(EntityTypes.IRON_GOLEM, titan.type().entityType());
		assertEquals(1, SeaCreatures.byId("hullbreaker").weight());
		assertEquals(Gear.G1.raw(10), SeaCreatures.byId("brine_crawler").type().profile().damage(), 1e-9);
	}

	@Test
	void pickFollowsTheWeights() {
		List<Creature> options = SeaCreatures.available(1, false);
		assertEquals("brine_crawler", SeaCreatures.pick(options, c -> c.weight(), 0.99).id());
		List<Creature> level15 = SeaCreatures.available(15, false);
		double total = level15.stream().mapToInt(Creature::weight).sum();
		assertEquals(118, total);
		assertEquals("brine_crawler", SeaCreatures.pick(level15, c -> c.weight(), 39.0 / total).id());
		assertEquals("kelp_strangler", SeaCreatures.pick(level15, c -> c.weight(), 41.0 / total).id());
		assertEquals("tidal_wraith", SeaCreatures.pick(level15, c -> c.weight(), 0.999).id());
		assertEquals("slagjaw", SeaCreatures.pick(SeaCreatures.available(18, true), c -> c.weight(), 0.7).id());
		assertNull(SeaCreatures.pick(List.of(), c -> 1, 0.5));
	}

	@Test
	void aSeasonCanReweightAndZeroRemoves() {
		List<Creature> options = SeaCreatures.available(15, false);
		assertEquals("tidal_wraith", SeaCreatures.pick(options, c -> c.id().equals("tidal_wraith") ? 1_000 : 1, 0.5).id());
		assertEquals("brine_crawler", SeaCreatures.pick(options, c -> c.id().equals("brine_crawler") ? 1 : 0, 0.5).id());
	}

	@Test
	void everyDropIsARealItemAndEachTableHasItsPet() {
		for (Creature creature : SeaCreatures.all()) {
			for (Loot.Drop drop : creature.loot().drops()) {
				assertNotNull(Loot.resolve(drop.item(), 1), creature.id() + " drops " + drop.item());
			}
			String pet = creature.lava() ? "pet_ember_newt" : "pet_rivertail_otter";
			assertTrue(creature.loot().drops().stream().anyMatch(d -> d.item().equals(pet) && d.chance() == 0.005 && d.rare()), creature.id());
			assertTrue(CustomItems.exists(pet));
		}
	}

	@Test
	void everySignatureMoveBuildsWithTheCatalogWindupAndCooldown() {
		for (Creature creature : SeaCreatures.all()) {
			if (creature.signature() == null) {
				assertFalse(creature.rare() && creature.weight() > 8);
				continue;
			}
			assertEquals(creature.signature().name(), CreatureFight.signature(creature).name());
			assertEquals(creature.signature().windupTicks(), CreatureFight.signature(creature).windupTicks());
			assertTrue(creature.signature().windupTicks() >= 16);
		}
		assertEquals(24, CreatureFight.signature(SeaCreatures.byId("deepmaw")).windupTicks());
		assertEquals(30, CreatureFight.signature(SeaCreatures.byId("hullbreaker")).windupTicks());
	}

	@Test
	void everyCreatureIsAMobType() {
		for (Creature creature : SeaCreatures.all()) {
			assertEquals(creature.type(), MobType.byId(creature.id()));
			assertTrue(SeaCreatures.isCreature(creature.id()));
		}
		assertFalse(SeaCreatures.isCreature("zombie"));
		assertFalse(SeaCreatures.isCreature(null));
	}

	@Test
	void treasureLureRaisesDropChancesButNeverPastCertain() {
		Loot scaled = Angler.scaled(SeaCreatures.byId("deepmaw").loot(), 15);
		assertEquals(1, scaled.drops().get(0).chance());
		assertEquals(0.30 * 1.15, scaled.drops().get(1).chance(), 1e-9);
		assertEquals(0.005 * 1.15, scaled.drops().get(2).chance(), 1e-9);
	}
}
