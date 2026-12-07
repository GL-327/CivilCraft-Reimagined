package com.civilcraft.world.nemesis;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;
import org.jspecify.annotations.Nullable;

/** What a Nemesis learned from the way it killed. Effects live in {@link Nemeses}; this is the choosing. */
public enum Trait {
	BRUTE("Brute", "the Brute"),
	MARKSMAN("Marksman", "the Marksman"),
	OPPORTUNIST("Opportunist", "the Opportunist"),
	STALKER("Stalker", "the Stalker"),
	RIPTIDE("Riptide", "the Drowner"),
	NIGHTBORN("Nightborn", "the Nightborn"),
	WARBAND("Warband", "the Warlord"),
	VOLATILE("Volatile", "the Volatile"),
	ASHEN("Ashen", "the Ashen"),
	USURPER("Usurper", "the Usurper");

	/** How a player died, as far as it matters for a trait. */
	public record Cause(boolean melee, boolean projectile, boolean hazard, boolean lowHealth, boolean water, boolean night,
		boolean crowd, boolean explosion, boolean fire, boolean previousVictim) {
	}

	public final String title;
	public final String suffix;

	Trait(String title, String suffix) {
		this.title = title;
		this.suffix = suffix;
	}

	/** Traits a Nemesis of this rank carries: 1, 2, 2, 3, 3. */
	public static int countFor(int rank) {
		return rank <= 1 ? 1 : rank <= 3 ? 2 : 3;
	}

	/**
	 * The trait for a death that is not already {@code have}. The way the player died comes first (explosion, fire,
	 * arrow, blow), then the circumstances; if every fitting trait is taken, any other one is rolled. Null when the
	 * Nemesis already has them all.
	 */
	public static @Nullable Trait choose(Cause cause, Set<Trait> have, RandomGenerator random) {
		List<Trait> fitting = new ArrayList<>();
		if (cause.explosion()) {
			fitting.add(VOLATILE);
		}
		if (cause.fire()) {
			fitting.add(ASHEN);
		}
		if (cause.projectile()) {
			fitting.add(MARKSMAN);
		}
		if (cause.melee()) {
			fitting.add(BRUTE);
		}
		if (cause.previousVictim()) {
			fitting.add(USURPER);
		}
		if (cause.hazard()) {
			fitting.add(OPPORTUNIST);
		}
		if (cause.lowHealth()) {
			fitting.add(STALKER);
		}
		if (cause.water()) {
			fitting.add(RIPTIDE);
		}
		if (cause.night()) {
			fitting.add(NIGHTBORN);
		}
		if (cause.crowd()) {
			fitting.add(WARBAND);
		}
		for (Trait trait : fitting) {
			if (!have.contains(trait)) {
				return trait;
			}
		}
		List<Trait> others = new ArrayList<>(List.of(values()));
		others.removeAll(have);
		return others.isEmpty() ? null : others.get(random.nextInt(others.size()));
	}

	private static final String[] FIRST = {"Vor", "Gra", "Mal", "Kra", "Zul", "Dre", "Thok", "Ur", "Skar", "Bel"};
	private static final String[] SECOND = {"gut", "nak", "rak", "mor", "dun", "gash", "vex", "thul", "rok", "zul"};

	/** "Vorgut the Marksman": two syllables and the title of its first trait. */
	public static String name(RandomGenerator random, Trait first) {
		return FIRST[random.nextInt(FIRST.length)] + SECOND[random.nextInt(SECOND.length)] + " " + first.suffix;
	}
}
