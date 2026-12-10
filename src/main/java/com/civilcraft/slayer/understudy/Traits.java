package com.civilcraft.slayer.understudy;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * What The Understudy learns about the summoner rather than the damage: staying far away teaches a lunge, leaning on Defense
 * teaches true damage, heavy healing teaches Wound and staying in the air teaches a slam. Numbers only, no world.
 */
public final class Traits {
	public static final double FAR = 12;
	public static final int FAR_TICKS = 300;
	public static final int AIR_TICKS = 100;
	/** A hit counts as absorbed when Defense let through no more than this share of it. */
	public static final double ABSORBED_SHARE = 0.25;
	public static final int ABSORBED_PER_RANK = 6;
	public static final int MAX_TRUE_RANK = 4;
	/** Share of the player's max health each rank of true damage adds to every hit. */
	public static final double TRUE_SHARE_PER_RANK = 0.02;
	public static final double HEAL_BURST = 0.6;
	public static final int HEAL_WINDOW_TICKS = 200;
	public static final int WOUND_TICKS = 100;
	/** Share of healing that is lost while wounded. */
	public static final double WOUND_CUT = 0.6;

	private record Heal(int tick, double share) {
	}

	private final Deque<Heal> heals = new ArrayDeque<>();
	private int far;
	private int air;
	private int absorbed;
	private boolean lunge;
	private boolean wound;
	private boolean slam;

	/** One tick of the summoner's distance. Returns true on the tick the lunge is learned. */
	public boolean distance(double blocks) {
		far = blocks > FAR ? far + 1 : Math.max(0, far - 2);
		if (!lunge && far >= FAR_TICKS) {
			lunge = true;
			return true;
		}
		return false;
	}

	/** One tick of the summoner's feet. Returns true on the tick the slam is learned. */
	public boolean feet(boolean airborne) {
		air = airborne ? air + 1 : Math.max(0, air - 2);
		if (!slam && air >= AIR_TICKS) {
			slam = true;
			return true;
		}
		return false;
	}

	/** Healing as a share of max health at {@code tick}. Returns true when Wound is learned. */
	public boolean healed(int tick, double share) {
		heals.addLast(new Heal(tick, share));
		while (!heals.isEmpty() && heals.peekFirst().tick() < tick - HEAL_WINDOW_TICKS) {
			heals.removeFirst();
		}
		if (wound) {
			return false;
		}
		double total = 0;
		for (Heal heal : heals) {
			total += heal.share();
		}
		wound = total >= HEAL_BURST;
		return wound;
	}

	/** A hit on the summoner: {@code raw} before Defense, {@code taken} after. Returns true when true damage went up a rank. */
	public boolean hit(double raw, double taken) {
		if (raw <= 0 || taken > raw * ABSORBED_SHARE || trueRank() >= MAX_TRUE_RANK) {
			return false;
		}
		absorbed++;
		return absorbed % ABSORBED_PER_RANK == 0;
	}

	public boolean lunge() {
		return lunge;
	}

	public boolean wound() {
		return wound;
	}

	public boolean slam() {
		return slam;
	}

	public int trueRank() {
		return Math.min(MAX_TRUE_RANK, absorbed / ABSORBED_PER_RANK);
	}

	/** The share of the victim's max health added to every hit as true damage. */
	public double trueShare() {
		return trueRank() * TRUE_SHARE_PER_RANK;
	}
}
