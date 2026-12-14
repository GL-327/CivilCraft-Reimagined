package com.civilcraft.items.compare;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Plain pros and cons for an ability, worked out from the numbers it declares: mana cost, cooldown and the damage and
 * reach its description names. Each ability is judged against the other item's abilities. Pure, so it can be tested.
 */
public final class AbilityNotes {
	/** What an ability says about itself. {@code multiplier}, {@code damage} and {@code range} are 0 when the text names none. */
	public record Facts(String name, boolean passive, int mana, double cooldown, double multiplier, double damage, double range) {
	}

	/** The judgement of one ability. */
	public record Verdict(List<String> pros, List<String> cons) {
	}

	private static final Pattern MULTIPLIER = Pattern.compile("(\\d+(?:\\.\\d+)?)x\\s+(?:\\w+\\s+)?damage");
	private static final Pattern DAMAGE = Pattern.compile("(\\d[\\d,]*)\\s+(?:base\\s+)?(?:ability\\s+|weapon\\s+)?damage");
	private static final Pattern RANGE = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s+blocks?");
	/** A cooldown at or under this many seconds is quick, one at or over {@link #SLOW} is slow. */
	private static final double QUICK = 3;
	private static final double SLOW = 15;

	private AbilityNotes() {
	}

	/** Reads the numbers out of a description. */
	public static Facts facts(String name, boolean passive, int mana, double cooldown, String description) {
		return new Facts(name, passive, mana, cooldown, largest(MULTIPLIER, description), largest(DAMAGE, description), largest(RANGE, description));
	}

	private static double largest(Pattern pattern, String text) {
		double best = 0;
		Matcher matcher = pattern.matcher(text.toLowerCase(Locale.ROOT));
		while (matcher.find()) {
			best = Math.max(best, Double.parseDouble(matcher.group(1).replace(",", "")));
		}
		return best;
	}

	/** Pros and cons of {@code ability} next to everything the other item can do. */
	public static Verdict judge(Facts ability, List<Facts> other) {
		List<String> pros = new ArrayList<>();
		List<String> cons = new ArrayList<>();
		if (ability.passive()) {
			pros.add("Always on. It costs no mana and has no cooldown.");
		} else {
			mana(ability, other, pros, cons);
			cooldown(ability, other, pros, cons);
		}
		strength("Hits for " + number(ability.multiplier()) + "x weapon damage", "Hits harder", "Hits softer", ability.multiplier(), best(other, Facts::multiplier), "x", pros, cons);
		strength("Deals " + number(ability.damage()) + " damage", "Deals more damage", "Deals less damage", ability.damage(), best(other, Facts::damage), "", pros, cons);
		strength("Reaches " + number(ability.range()) + " blocks", "Longer reach", "Shorter reach", ability.range(), best(other, Facts::range), " blocks", pros, cons);
		if (other.isEmpty() && !ability.passive()) {
			pros.add("The other item has no ability at all.");
		}
		return new Verdict(pros, cons);
	}

	private static void mana(Facts ability, List<Facts> other, List<String> pros, List<String> cons) {
		if (ability.mana() == 0) {
			pros.add("Costs no mana.");
			return;
		}
		List<Facts> actives = other.stream().filter(f -> !f.passive()).toList();
		if (actives.isEmpty()) {
			cons.add("Costs " + ability.mana() + " mana each time. The other item never asks for any.");
			return;
		}
		int cheapest = actives.stream().mapToInt(Facts::mana).min().orElse(0);
		if (ability.mana() < cheapest) {
			pros.add("Cheaper to cast: " + ability.mana() + " mana against " + cheapest + ".");
		} else if (ability.mana() > cheapest) {
			cons.add("Dearer to cast: " + ability.mana() + " mana against " + cheapest + ".");
		}
	}

	private static void cooldown(Facts ability, List<Facts> other, List<String> pros, List<String> cons) {
		if (ability.cooldown() <= 0) {
			pros.add("No cooldown.");
			return;
		}
		List<Facts> actives = other.stream().filter(f -> !f.passive()).toList();
		if (!actives.isEmpty()) {
			double shortest = actives.stream().mapToDouble(Facts::cooldown).min().orElse(0);
			if (ability.cooldown() < shortest) {
				pros.add("Ready again sooner: " + number(ability.cooldown()) + "s against " + number(shortest) + "s.");
				return;
			}
			if (ability.cooldown() > shortest) {
				cons.add("Slower to come back: " + number(ability.cooldown()) + "s against " + number(shortest) + "s.");
				return;
			}
		}
		if (ability.cooldown() <= QUICK) {
			pros.add("Quick to use again: " + number(ability.cooldown()) + "s.");
		} else if (ability.cooldown() >= SLOW) {
			cons.add("Long wait between uses: " + number(ability.cooldown()) + "s.");
		}
	}

	private static void strength(String plain, String more, String less, double mine, double theirs, String unit, List<String> pros, List<String> cons) {
		if (mine <= 0) {
			return;
		}
		if (theirs <= 0) {
			pros.add(plain + ". The other item has nothing like it.");
		} else if (mine > theirs) {
			pros.add(more + ": " + number(mine) + unit + " against " + number(theirs) + unit + ".");
		} else if (mine < theirs) {
			cons.add(less + ": " + number(mine) + unit + " against " + number(theirs) + unit + ".");
		}
	}

	private static double best(List<Facts> facts, java.util.function.ToDoubleFunction<Facts> pick) {
		return facts.stream().mapToDouble(pick).max().orElse(0);
	}

	private static String number(double value) {
		return StatDiff.number(value);
	}

	/** Breaks text into lines of about {@code width} letters without cutting a word. */
	public static List<String> wrap(String text, int width) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			if (line.length() > 0 && line.length() + 1 + word.length() > width) {
				lines.add(line.toString());
				line.setLength(0);
			}
			if (line.length() > 0) {
				line.append(' ');
			}
			line.append(word);
		}
		if (line.length() > 0) {
			lines.add(line.toString());
		}
		return lines;
	}
}
