package com.civilcraft.settlement.caravan;

/** The numbers of a caravan: how many llamas, what it pays, when bandits come. No world access, so it tests on its own. */
public final class CaravanRules {
	public static final int GOODS_PER_LLAMA = 16;
	/** One roll for bandits per this many blocks walked. */
	public static final double AMBUSH_EVERY = 250;
	public static final int MIN_BANDITS = 4;
	public static final int MAX_BANDITS = 8;
	public static final double LLAMA_HP_SHARE = 0.6;
	/** Escorts and the destination must be this close to the llamas when the goods are handed over. */
	public static final double DELIVERY_RANGE = 16;

	private static final int BASE_PER_GOOD = 300;
	private static final int PER_STEP = 150;
	private static final int STEP_BLOCKS = 500;
	private static final int MAX_STEPS = 4;
	private static final int ESCORT_PERCENT = 10;
	private static final int MAX_ESCORTS_PAID = 3;
	private static final int SETTLEMENT_SHARE_PERCENT = 10;

	private CaravanRules() {
	}

	public static int maxLlamas(int tier) {
		return tier >= 5 ? 5 : 4;
	}

	/** {@code extraPerLlama} is what a trained pack animal adds to each llama's load. */
	public static int maxGoods(int tier, int extraPerLlama) {
		return maxLlamas(tier) * (GOODS_PER_LLAMA + extraPerLlama);
	}

	public static int maxGoods(int tier) {
		return maxGoods(tier, 0);
	}

	public static int llamasFor(int goods, int extraPerLlama) {
		int load = GOODS_PER_LLAMA + extraPerLlama;
		return Math.max(1, (goods + load - 1) / load);
	}

	public static int llamasFor(int goods) {
		return llamasFor(goods, 0);
	}

	/** Coins per good before bonuses: 300, and 150 more for every full 500 blocks from the start, up to +600. */
	public static long perGood(double blocks) {
		int steps = Math.min(MAX_STEPS, (int) (Math.max(0, blocks) / STEP_BLOCKS));
		return BASE_PER_GOOD + (long) steps * PER_STEP;
	}

	/** +10% for each escort that is not the owner, at most three of them. */
	public static double escortMultiplier(int escorts) {
		return 1 + Math.min(MAX_ESCORTS_PAID, Math.max(0, escorts)) * ESCORT_PERCENT / 100.0;
	}

	/** {@code bonusPercent} is the Cartographer perk of the starting settlement plus any party perk. */
	public static long payout(int goods, double blocks, double bonusPercent, int escorts) {
		return Math.round(goods * perGood(blocks) * (1 + bonusPercent / 100) * escortMultiplier(escorts));
	}

	/** What a receiving settlement is paid on top, into its bank. */
	public static long settlementShare(long payout) {
		return payout * SETTLEMENT_SHARE_PERCENT / 100;
	}

	/** Safe Roads halves the base chance and a crisis scales it; never above certain. */
	public static double ambushChance(double base, double perkFactor, double crisisFactor) {
		return Math.clamp(base * perkFactor * crisisFactor, 0, 1);
	}

	/** How many ambush rolls a walk from one distance to another passes. */
	public static int rollsBetween(double before, double after) {
		return Math.max(0, (int) (after / AMBUSH_EVERY) - (int) (before / AMBUSH_EVERY));
	}

	/** {@code roll} is a random number in [0, 1). */
	public static int banditCount(double roll) {
		return Math.min(MAX_BANDITS, MIN_BANDITS + (int) (roll * (MAX_BANDITS - MIN_BANDITS + 1)));
	}

	/** A llama has 60% of the HP of the player it is matched to. */
	public static double llamaHp(double playerHp) {
		return playerHp * LLAMA_HP_SHARE;
	}

	/** The goods a killed llama drops: its share of what the train carries. */
	public static int goodsOnDeath(int goods, int llamas) {
		return llamas <= 0 ? 0 : (goods + llamas - 1) / llamas;
	}

	/** The coins the factor can still pay today; Morrow's budget lapses at midnight. */
	public static long affordable(long wanted, long budget, long spentToday) {
		return Math.max(0, Math.min(wanted, budget - spentToday));
	}
}
