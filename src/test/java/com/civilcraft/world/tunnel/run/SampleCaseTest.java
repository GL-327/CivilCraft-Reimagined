package com.civilcraft.world.tunnel.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class SampleCaseTest {
	@Test
	void everyDepthMultipliesWhatIsAdded() {
		double[] expected = {1, 1.7, 2.8, 4.5};
		for (int depth = 1; depth <= 4; depth++) {
			SampleCase sample = new SampleCase();
			sample.add(depth, 1_000, Map.of("rift_shard", 10.0));
			assertEquals((long) (1_000 * expected[depth - 1]), sample.coins());
			assertEquals((int) (10 * expected[depth - 1]), sample.items().get("rift_shard"));
		}
	}

	@Test
	void killsAddPayAndNowAndThenResidue() {
		SampleCase sample = new SampleCase();
		Random random = new Random(7);
		for (int i = 0; i < 200; i++) {
			sample.addKill(2, random);
		}
		assertEquals(200 * 150 * 1.7, sample.coins(), 1);
		assertTrue(sample.itemCount() > 90 && sample.itemCount() < 180);
		assertTrue(SampleCase.RESIDUE.containsAll(sample.items().keySet().stream().filter(id -> !id.equals(SampleCase.SHARD)).toList()));
	}

	@Test
	void theKeeperPaysCoinsShardsAndResidue() {
		SampleCase sample = new SampleCase();
		sample.addKeeper(1, new Random(3));
		assertEquals(4_000, sample.coins());
		assertEquals(12, sample.items().get(SampleCase.SHARD));
		assertEquals(20, sample.itemCount());
	}

	@Test
	void theCaseIsSplitEvenlyAndRoundedDown() {
		SampleCase sample = new SampleCase();
		sample.add(1, 1_000, Map.of("rift_shard", 7.0));
		SampleCase.Payout each = sample.split(3);
		assertEquals(333, each.coins());
		assertEquals(2, each.items().get("rift_shard"));
		assertEquals(1_000, sample.coins());
	}

	@Test
	void aContractorWhoDiesTakesHalfOfTheirShareAndTheRestStays() {
		SampleCase sample = new SampleCase();
		sample.add(1, 1_000, Map.of("rift_shard", 8.0));
		SampleCase.Payout dead = sample.leave(4, SampleCase.DEATH_SHARE);
		assertEquals(125, dead.coins());
		assertEquals(1, dead.items().get("rift_shard"));
		assertEquals(875, sample.coins());
		SampleCase.Payout rest = sample.split(3);
		assertEquals(291, rest.coins());
		assertEquals(2, rest.items().get("rift_shard"));
	}

	@Test
	void theWindowClosingKeepsThreeQuarters() {
		SampleCase sample = new SampleCase();
		sample.add(1, 2_000, Map.of("gloom_spore", 8.0));
		sample.scale(SampleCase.WINDOW_SHARE);
		assertEquals(1_500, sample.coins());
		assertEquals(6, sample.items().get("gloom_spore"));
	}

	@Test
	void theLastTunnelPaysABonus() {
		SampleCase sample = new SampleCase();
		sample.add(4, 1_000, Map.of());
		sample.scale(SampleCase.END_BONUS);
		assertEquals(6_750, sample.coins());
	}

	@Test
	void aPayoutReadsPlainlyWithoutAnOxfordComma() {
		SampleCase.Payout payout = new SampleCase.Payout(2_500, new java.util.LinkedHashMap<>(Map.of("rift_shard", 3)));
		assertEquals("2,500 coins and 3 Shard", payout.describe(id -> "Shard"));
		SampleCase.Payout three = new SampleCase.Payout(10, new java.util.LinkedHashMap<>());
		three.items().put("a", 1);
		three.items().put("b", 2);
		assertEquals("10 coins, 1 A and 2 B", three.describe(String::toUpperCase));
		assertEquals("nothing", new SampleCase.Payout(0, Map.of()).describe(id -> id));
		assertFalse(three.describe(String::toUpperCase).contains(", and"));
	}

	@Test
	void whatDoesNotDivideIsDealtOutAndNothingIsLost() {
		SampleCase sample = new SampleCase();
		sample.add(1, 1_000, Map.of("rift_shard", 3.0, "echo_lattice", 6.0));
		var parts = sample.deal(4);
		assertEquals(4, parts.size());
		assertEquals(3, parts.stream().mapToInt(part -> part.items().getOrDefault("rift_shard", 0)).sum());
		assertEquals(6, parts.stream().mapToInt(part -> part.items().getOrDefault("echo_lattice", 0)).sum());
		int[] sizes = parts.stream().mapToInt(part -> part.items().values().stream().mapToInt(Integer::intValue).sum()).sorted().toArray();
		assertTrue(sizes[3] - sizes[0] <= 1, "one member got far more than another");
		assertEquals(250, parts.get(0).coins());
	}
}
