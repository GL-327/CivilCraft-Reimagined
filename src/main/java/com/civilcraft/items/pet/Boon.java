package com.civilcraft.items.pet;

import com.civilcraft.mobs.Family;
import com.civilcraft.skills.Skill;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * One perk a pet gives from a level on, as data: what it does, how much and against which mobs. The pet's perk text is
 * written from it, so the words and the numbers cannot drift apart. {@code prefix} picks mobs by the start of their type id
 * (a copy's creatures all share one); {@code family} picks them by family; with neither the boon is against every mob.
 */
public record Boon(Kind kind, double value, @Nullable Family family, String prefix, @Nullable Skill skill, String label) {
	public enum Kind {
		/** Percent more damage to the mobs. */
		DAMAGE_VS,
		/** Percent less damage taken from the mobs. */
		DEFENSE_VS,
		/** Magic Find points against the mobs, which raises their rare drop chances. */
		FIND_VS,
		/** Percent more coins from the mobs. */
		COINS_VS,
		/** Percent more XP in a skill. */
		SKILL_XP,
		/** Percent shorter item ability cooldowns. */
		COOLDOWN,
		/** Blocks past which the mobs lose track of the player. */
		LOSE_TRACK
	}

	/** The most any one pet's boons can add up to, so a table typo cannot make a pet break the game. */
	public static final double MAX_DAMAGE = 20;
	public static final double MAX_DEFENSE = 15;
	public static final double MAX_FIND = 30;
	public static final double MAX_COINS = 15;
	public static final double MAX_XP = 12;
	public static final double MAX_COOLDOWN = 6;

	public static Boon damage(double percent, Family family, String label) {
		return new Boon(Kind.DAMAGE_VS, percent, family, "", null, label);
	}

	public static Boon damage(double percent, String prefix, String label) {
		return new Boon(Kind.DAMAGE_VS, percent, null, prefix, null, label);
	}

	public static Boon defense(double percent, Family family, String label) {
		return new Boon(Kind.DEFENSE_VS, percent, family, "", null, label);
	}

	public static Boon defense(double percent, String prefix, String label) {
		return new Boon(Kind.DEFENSE_VS, percent, null, prefix, null, label);
	}

	public static Boon find(double points, Family family, String label) {
		return new Boon(Kind.FIND_VS, points, family, "", null, label);
	}

	public static Boon find(double points, String prefix, String label) {
		return new Boon(Kind.FIND_VS, points, null, prefix, null, label);
	}

	public static Boon coins(double percent, Family family, String label) {
		return new Boon(Kind.COINS_VS, percent, family, "", null, label);
	}

	public static Boon coins(double percent, String prefix, String label) {
		return new Boon(Kind.COINS_VS, percent, null, prefix, null, label);
	}

	public static Boon xp(double percent, Skill skill) {
		return new Boon(Kind.SKILL_XP, percent, null, "", skill, skill.displayName);
	}

	public static Boon cooldown(double percent) {
		return new Boon(Kind.COOLDOWN, percent, null, "", null, "");
	}

	public static Boon loseTrack(double blocks, Family family, String label) {
		return new Boon(Kind.LOSE_TRACK, blocks, family, "", null, label);
	}

	public static Boon loseTrack(double blocks, String prefix, String label) {
		return new Boon(Kind.LOSE_TRACK, blocks, null, prefix, null, label);
	}

	/** Whether a mob of this family and type id is one the boon is about. */
	public boolean matches(Family mobFamily, @Nullable String typeId) {
		if (!prefix.isEmpty()) {
			return typeId != null && typeId.startsWith(prefix);
		}
		return family == null || family == mobFamily;
	}

	/** The perk's words, as the pet menu shows them. */
	public String text() {
		String amount = value == Math.rint(value) ? Long.toString(Math.round(value)) : String.format(Locale.ROOT, "%.1f", value);
		return switch (kind) {
			case DAMAGE_VS -> "+" + amount + "% damage to " + label + ".";
			case DEFENSE_VS -> "-" + amount + "% damage taken from " + label + ".";
			case FIND_VS -> "+" + amount + " Magic Find against " + label + ".";
			case COINS_VS -> "+" + amount + "% coins from " + label + ".";
			case SKILL_XP -> "+" + amount + "% " + label + " XP.";
			case COOLDOWN -> "Item ability cooldowns " + amount + "% shorter.";
			case LOSE_TRACK -> label + " lose track of you past " + amount + " blocks.";
		};
	}
}
