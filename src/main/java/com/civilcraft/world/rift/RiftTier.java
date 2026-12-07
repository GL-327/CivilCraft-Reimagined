package com.civilcraft.world.rift;

import com.civilcraft.slayer.Gear;

/**
 * One tier of rift, straight from the catalog table. {@code mobTier} is the {@code MobTiers} index of the wave
 * mobs (1 Enhanced ... 5 Champion). {@code materialChance} is the chance of the biome material; the count is
 * {@code materials}. {@code wispChance} is the Lantern Wisp pet.
 */
public record RiftTier(int number, Gear gear, int waves, int mobsPerWave, int mobLevel, int mobTier, long guardianHp, int minutes,
	int shards, int materials, double materialChance, long coins, double wispChance) {
	public static final RiftTier[] ALL = {
		new RiftTier(1, Gear.G1, 3, 6, 8, 1, 6_000, 10, 20, 1, 0.15, 2_000, 0),
		new RiftTier(2, Gear.G1_PLUS, 4, 8, 20, 2, 20_000, 12, 40, 1, 1, 6_000, 0),
		new RiftTier(3, Gear.G2, 5, 10, 35, 3, 60_000, 14, 80, 2, 1, 15_000, 0),
		new RiftTier(4, Gear.G3, 6, 12, 50, 4, 150_000, 16, 140, 3, 1, 40_000, 0.02),
		new RiftTier(5, Gear.G4, 7, 14, 60, 5, 350_000, 18, 220, 5, 1, 100_000, 0.02)
	};

	public static RiftTier of(int number) {
		return ALL[Math.clamp(number, 1, ALL.length) - 1];
	}

	/** Tier from the danger ring (1 to 4) and a roll in [0, 1): ring III is III or IV, ring IV is IV or V. */
	public static int forRing(int ring, double roll) {
		return switch (ring) {
			case 1 -> 1;
			case 2 -> 2;
			case 3 -> roll < 0.7 ? 3 : 4;
			default -> roll < 0.6 ? 4 : 5;
		};
	}

	/** Mobs in one wave: +2 for every extra player, at most +8. */
	public int mobsFor(int players) {
		return mobsPerWave + Math.min(8, 2 * Math.max(0, players - 1));
	}

	/** Guardian HP multiplier: +0.5 per extra player, at most x3. */
	public static double guardianScale(int players) {
		return Math.min(3, 1 + 0.5 * Math.max(0, players - 1));
	}

	public boolean hasThirdMove() {
		return number >= 3;
	}

	/** Raw damage that takes {@code percent} of a matched player's HP. */
	public double raw(double percent) {
		return gear.raw(percent);
	}
}
