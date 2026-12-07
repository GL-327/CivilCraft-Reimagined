package com.civilcraft.world.rift;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.slayer.Gear;
import com.civilcraft.slayer.MoveSpec;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class RiftTablesTest {
	@Test
	void tierFollowsTheRing() {
		assertEquals(1, RiftTier.forRing(1, 0.99));
		assertEquals(2, RiftTier.forRing(2, 0.01));
		assertEquals(3, RiftTier.forRing(3, 0.69));
		assertEquals(4, RiftTier.forRing(3, 0.70));
		assertEquals(4, RiftTier.forRing(4, 0.59));
		assertEquals(5, RiftTier.forRing(4, 0.60));
	}

	@Test
	void tierTableMatchesTheCatalog() {
		long[] hp = {6_000, 20_000, 60_000, 150_000, 350_000};
		int[] waves = {3, 4, 5, 6, 7}, mobs = {6, 8, 10, 12, 14}, level = {8, 20, 35, 50, 60}, minutes = {10, 12, 14, 16, 18};
		Gear[] gear = {Gear.G1, Gear.G1_PLUS, Gear.G2, Gear.G3, Gear.G4};
		for (int i = 0; i < 5; i++) {
			RiftTier tier = RiftTier.of(i + 1);
			assertEquals(hp[i], tier.guardianHp());
			assertEquals(waves[i], tier.waves());
			assertEquals(mobs[i], tier.mobsPerWave());
			assertEquals(level[i], tier.mobLevel());
			assertEquals(minutes[i], tier.minutes());
			assertEquals(gear[i], tier.gear());
			assertEquals(i + 1, tier.mobTier());
		}
		assertEquals(20, RiftTier.of(1).shards());
		assertEquals(220, RiftTier.of(5).shards());
		assertEquals(100_000, RiftTier.of(5).coins());
	}

	@Test
	void groupsScaleWavesAndGuardian() {
		RiftTier tier = RiftTier.of(3);
		assertEquals(10, tier.mobsFor(1));
		assertEquals(14, tier.mobsFor(3));
		assertEquals(18, tier.mobsFor(12));
		assertEquals(1, RiftTier.guardianScale(1));
		assertEquals(2, RiftTier.guardianScale(3));
		assertEquals(3, RiftTier.guardianScale(20));
	}

	@Test
	void biomesPickTheType() {
		assertEquals(RiftType.RIMEFROST, RiftType.ofBiome("snowy_plains"));
		assertEquals(RiftType.THORNWILD, RiftType.ofBiome("plains"));
		assertEquals(RiftType.SANDGLASS, RiftType.ofBiome("badlands"));
		assertEquals(RiftType.TIDEWRACK, RiftType.ofBiome("beach"));
		assertEquals(RiftType.SCORCHLAND, RiftType.ofBiome("windswept_savanna"));
		assertEquals(RiftType.GLOOMFEN, RiftType.ofBiome("dark_forest"));
		assertNull(RiftType.ofBiome("lush_caves"));
	}

	@Test
	void everyWaveHoldsExactlyItsTotalInTheCatalogMix() {
		for (RiftType type : RiftType.values()) {
			assertEquals(100, type.mix().stream().mapToInt(RiftType.Share::percent).sum());
			for (int total : new int[] {6, 8, 10, 12, 14, 22}) {
				assertEquals(total, Arrays.stream(type.counts(total)).sum());
			}
		}
		assertEquals(List.of(40, 40, 20), RiftType.RIMEFROST.mix().stream().map(RiftType.Share::percent).toList());
		assertEquals(List.of(50, 30, 20), RiftType.SANDGLASS.mix().stream().map(RiftType.Share::percent).toList());
		int[] rime = RiftType.RIMEFROST.counts(10);
		assertEquals(4, rime[0]);
		assertEquals(4, rime[1]);
		assertEquals(2, rime[2]);
	}

	@Test
	void guardianMovesMatchTheCatalog() {
		assertMoves(RiftType.RIMEFROST, "Glacier Spikes", 20, 40, "Frost Nova", 24, 35, "Whiteout", 30, 30);
		assertMoves(RiftType.THORNWILD, "Thorn Charge", 24, 45, "Root Snare", 20, 20, "Bramble Wall", 20, 25);
		assertMoves(RiftType.SANDGLASS, "Sandstorm", 24, 8, "Time Slip", 30, 15, "Quicksand", 20, 20);
		assertMoves(RiftType.TIDEWRACK, "Tidal Surge", 24, 40, "Undertow", 30, 25, "Coral Spikes", 16, 30);
		assertMoves(RiftType.SCORCHLAND, "Flame Pillars", 20, 35, "Ember Rain", 20, 25, "Heat Shield", 30, 8);
		assertMoves(RiftType.GLOOMFEN, "Hex Bolt", 16, 35, "Spore Cloud", 24, 6, "Curse Totems", 30, 2);
	}

	@Test
	void thirdMoveComesFromTierThree() {
		for (RiftType type : RiftType.values()) {
			assertEquals(2, type.moves(2).size());
			assertEquals(3, type.moves(3).size());
			for (MoveSpec spec : type.moves(5)) {
				assertTrue(spec.windupTicks() >= 16);
			}
		}
	}

	@Test
	void booksFollowTypeAndTier() {
		var always = new net.minecraft.util.RandomSource() {
			@Override public net.minecraft.util.RandomSource fork() { return this; }
			@Override public net.minecraft.world.level.levelgen.PositionalRandomFactory forkPositional() { return null; }
			@Override public void setSeed(long seed) { }
			@Override public int nextInt() { return 0; }
			@Override public int nextInt(int bound) { return 0; }
			@Override public long nextLong() { return 0; }
			@Override public boolean nextBoolean() { return false; }
			@Override public float nextFloat() { return 0; }
			@Override public double nextDouble() { return 0; }
			@Override public double nextGaussian() { return 0; }
		};
		assertTrue(Rift.books(RiftType.RIMEFROST, 3, always, 1, () -> "x").isEmpty());
		assertEquals(List.of("enchant_book:frostbite:4"), Rift.books(RiftType.RIMEFROST, 4, always, 1, () -> "x"));
		assertEquals(List.of("enchant_book:frostbite:4", "enchant_book:frostbite:5"), Rift.books(RiftType.RIMEFROST, 5, always, 1, () -> "x"));
		assertEquals(List.of("enchant_book:splinter:4"), Rift.books(RiftType.SANDGLASS, 5, always, 1, () -> "x"));
		assertEquals(List.of("shop"), Rift.books(RiftType.GLOOMFEN, 4, always, 1, () -> "shop"));
	}

	private static void assertMoves(RiftType type, Object... rows) {
		List<MoveSpec> moves = type.moves(3);
		for (int i = 0; i < 3; i++) {
			assertEquals(rows[i * 3], moves.get(i).name());
			assertEquals(rows[i * 3 + 1], moves.get(i).windupTicks());
			assertEquals(((Integer) rows[i * 3 + 2]).doubleValue(), moves.get(i).percent());
		}
	}
}
