package com.civilcraft.world.ore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.mobs.Danger;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class VoidOreTest {
	@BeforeAll
	static void boot() {
		net.minecraft.SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void everyOreHasDropsABandAndAFidelityRule() {
		for (VoidOre ore : VoidOre.values()) {
			assertTrue(ore.dropMin >= 1 && ore.dropMax >= ore.dropMin, ore + " drops");
			assertTrue(ore.minY < ore.maxY, ore + " band");
			assertTrue(ore.veins > 0 && ore.size > 0, ore + " vein");
			assertTrue(ore.fullBelow < ore.goneAbove, ore + " fidelity rule");
			assertTrue(ore.nearShare >= 0 && ore.nearShare <= 1, ore + " near share");
			assertTrue(ore.tier >= 0 && ore.tier <= 3, ore + " tier");
			assertTrue(ore.xp > 0 && ore.refineCost > 0, ore + " reward");
			assertEquals("raw_" + ore.id, ore.rawId());
			assertEquals("pure_" + ore.id, ore.pureId());
			assertFalse(ore.blurb.isBlank());
		}
	}

	private static int countUses(String source, String id) {
		int count = 0;
		for (int at = source.indexOf(id); at >= 0; at = source.indexOf(id, at + 1)) {
			count++;
		}
		return count;
	}

	@Test
	void everyPureOreIsUsedBySomethingBesidesItsOwnRecipe() throws IOException {
		String gear = Files.readString(Path.of("src/main/java/com/civilcraft/items/content/VoidOreGear.java"))
			+ Files.readString(Path.of("src/main/java/com/civilcraft/items/content/MiningGear.java"));
		String fuel = Files.readString(Path.of("src/main/java/com/civilcraft/automation/drill/DrillFuel.java"));
		for (VoidOre ore : VoidOre.values()) {
			assertTrue(countUses(gear, "\"" + ore.pureId() + "\"") > 0 || fuel.contains("\"" + ore.pureId() + "\""), ore + " is used by nothing");
		}
	}

	@Test
	void abundanceNeverRisesWithFidelity() {
		for (VoidOre ore : VoidOre.values()) {
			double last = Double.MAX_VALUE;
			for (double fidelity = 0; fidelity <= 100; fidelity += 0.5) {
				double share = OreRules.share(ore, fidelity);
				assertTrue(share <= last + 1e-12, ore + " rises at " + fidelity);
				assertTrue(share >= 0 && share <= 1);
				last = share;
			}
		}
	}

	@Test
	void theFaithfulLandIsPoorAndTheWornCopiesAreRich() {
		for (VoidOre ore : VoidOre.values()) {
			assertEquals(1, OreRules.share(ore, 2), 1e-9, ore + " in a deep copy");
			assertTrue(OreRules.share(ore, 100) <= OreRules.share(ore, 50), ore.id);
		}
		assertTrue(OreRules.share(VoidOre.KERRITE, 100) > 0, "the commonest metal reaches the Capitol");
		for (VoidOre ore : new VoidOre[] {VoidOre.VANTITE, VoidOre.ORREL, VoidOre.LUMENITE, VoidOre.MARROWSTONE, VoidOre.QUARKITE, VoidOre.NULLIUM}) {
			assertEquals(0, OreRules.share(ore, 100), ore + " near the Capitol");
		}
	}

	@Test
	void theRarestOresNeverGenerateInTheServerWorld() {
		// The server world's fidelity never falls below what it is at the end of the worn rings.
		double lowestInServerWorld = Danger.fidelity(1_000_000_000d);
		assertTrue(lowestInServerWorld > 0);
		assertEquals(0, OreRules.share(VoidOre.QUARKITE, lowestInServerWorld), "quarkite in the far server world");
		assertEquals(0, OreRules.share(VoidOre.NULLIUM, lowestInServerWorld), "nullium in the far server world");
		assertTrue(OreRules.share(VoidOre.NULLIUM, 5) > 0 && OreRules.share(VoidOre.QUARKITE, 20) > 0, "both turn up deep in the copies");
	}

	@Test
	void harderOresAskForBetterToolsAndGoDeeper() {
		assertEquals(0, VoidOre.KERRITE.tier);
		assertEquals(3, VoidOre.NULLIUM.tier);
		assertTrue(VoidOre.NULLIUM.maxY < VoidOre.KERRITE.minY + 100);
		assertTrue(OreRules.canCut(2, 1) && OreRules.canCut(2, 2) && !OreRules.canCut(1, 2));
	}

	@Test
	void veinCountsFollowTheShareAndTheRoll() {
		VoidOre ore = VoidOre.KERRITE;
		assertEquals(7, OreRules.veins(ore, 10, 0.99));
		assertEquals(Math.floor(ore.veins * OreRules.share(ore, 100)), OreRules.veins(ore, 100, 0.999999), 1);
		int low = OreRules.veins(VoidOre.NULLIUM, 2, 0.1);
		int high = OreRules.veins(VoidOre.NULLIUM, 2, 0.9);
		assertEquals(2, low);
		assertEquals(1, high);
	}

	@Test
	void dropsStayInTheirRange() {
		for (VoidOre ore : VoidOre.values()) {
			for (double roll : new double[] {0, 0.25, 0.5, 0.999999}) {
				int drop = OreRules.drop(ore, roll);
				assertTrue(drop >= ore.dropMin && drop <= ore.dropMax, ore + " " + roll);
			}
		}
	}

	@Test
	void bandsStayInsideTheWorld() {
		int[] band = OreRules.band(VoidOre.NULLIUM, -64, 320);
		assertEquals(-63, band[0]);
		assertEquals(-32, band[1]);
		int[] high = OreRules.band(VoidOre.KERRITE, -64, 100);
		assertEquals(98, high[1]);
	}

	@Test
	void everySkinIsARealBlockOnlyOneOreWears() {
		Set<Block> seen = new HashSet<>();
		for (VoidOre ore : VoidOre.values()) {
			Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(ore.skin));
			assertNotNull(block);
			assertTrue(block != Blocks.AIR, ore.skin + " is not a block");
			assertTrue(seen.add(block), ore.skin + " is worn twice");
		}
	}

	@Test
	void marksSaveAndLoadWithTheirOreAndPlace() {
		OreMarks marks = new OreMarks();
		marks.put(33, -60, -17, VoidOre.NULLIUM);
		marks.put(34, 300, 5, VoidOre.KERRITE);
		var encoded = OreMarks.CODEC.encodeStart(JsonOps.INSTANCE, marks).getOrThrow();
		OreMarks back = OreMarks.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
		assertEquals(VoidOre.NULLIUM, back.get(33, -60, -17));
		assertEquals(VoidOre.KERRITE, back.get(34 + 16, 300, 5 + 32), "the same spot in another chunk shares the note, as it is chunk local");
		assertNull(back.get(33, -61, -17));
		back.remove(33, -60, -17);
		assertFalse(back.isEmpty());
		assertEquals(1, back.size());
	}

	@Test
	void theXrayVeilCoversEveryOreSkin() {
		// The veil hides every block that counts as ore, and sends it as the rock it sits in: stone unless the name says deepslate or nether.
		for (VoidOre ore : VoidOre.values()) {
			Block skin = VoidOres.skin(ore).getBlock();
			assertTrue(VoidOres.isSkin(skin), ore.id);
			assertTrue(com.civilcraft.gather.GatherBlocks.isOre(skin.defaultBlockState()), ore.id + " counts as ore, so the veil covers it");
			String name = BuiltInRegistries.BLOCK.getKey(skin).getPath();
			assertFalse(name.startsWith("deepslate_") || name.startsWith("nether_"), ore.id + " is sent as plain stone");
		}
		assertFalse(VoidOres.isSkin(Blocks.STONE));
	}

	@Test
	void theWorldgenDataPointsAtTheRegisteredFeature() throws IOException {
		Path root = Path.of("src/main/resources/data/civilcraft/worldgen");
		String feature = Files.readString(root.resolve("feature/void_ores.json"));
		String placed = Files.readString(root.resolve("placed_feature/void_ores.json"));
		assertTrue(feature.contains("\"civilcraft:void_ores\""), "the feature names its type");
		assertTrue(placed.contains("\"civilcraft:void_ores\""), "the placement names the feature");
		assertTrue(Files.readString(Path.of("src/main/java/com/civilcraft/world/ore/VoidOreGen.java")).contains("Ids.of(\"void_ores\")"));
	}
}
