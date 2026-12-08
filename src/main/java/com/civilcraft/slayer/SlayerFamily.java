package com.civilcraft.slayer;

import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.MobProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.ToIntFunction;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * A slayer family: its access rules, its charge rule, its colour and its tiers. Declared once in the family's own
 * file and handed to {@link Slayers#register}.
 */
public final class SlayerFamily {
	/** What a kill is worth: charge before the ring multiplier, and the chance of a family common drop. */
	public record Kill(double charge, double commonChance) {
	}

	@FunctionalInterface
	public interface KillRule {
		/** Null when this kill does not count toward the family's quest. */
		@Nullable Kill of(LivingEntity mob, MobProfile profile);
	}

	/** At least {@code level} Slayer in any one of the families {@code anyOf} (ids such as "zombie"). */
	public record Requirement(List<String> anyOf, int level) {
	}

	/** T2 of every family needs this much Slayer in the family itself. */
	public static final int TIER_TWO_LEVEL = 3;
	private static final double UNTIERED_COMMON_CHANCE = 0.01;
	private static final int TIERED_CHARGE = 3;

	private final Family mobs;
	private final String id;
	private final String name;
	private String boss = "";
	private int colour = 0xFFFFFF;
	private BossEvent.BossBarColor barColour = BossEvent.BossBarColor.WHITE;
	private Item icon = Items.PAPER;
	private int combat;
	private final List<Requirement> requirements = new ArrayList<>();
	private String common = "";
	private List<SlayerTier> tiers = List.of();
	private KillRule rule;

	private SlayerFamily(Family mobs, String name) {
		this.mobs = mobs;
		this.id = mobs.name().toLowerCase(Locale.ROOT);
		this.name = name;
		this.rule = (mob, profile) -> profile.family() != this.mobs ? null
			: profile.tier() > 0 ? new Kill(TIERED_CHARGE, 0) : new Kill(1, UNTIERED_COMMON_CHANCE);
	}

	/** The id is the lower-case family name ("zombie"), which is also what {@code Gates} recipes use. */
	public static SlayerFamily of(Family mobs, String name) {
		return new SlayerFamily(mobs, name);
	}

	public SlayerFamily boss(String bossName) {
		this.boss = bossName;
		return this;
	}

	/** The family colour: the altar flame, the arena runes and the charge bar. */
	public SlayerFamily colour(int rgb, BossEvent.BossBarColor bar) {
		this.colour = rgb;
		this.barColour = bar;
		return this;
	}

	public SlayerFamily icon(Item item) {
		this.icon = item;
		return this;
	}

	/** Minimum Combat level to start any quest of this family. */
	public SlayerFamily combat(int level) {
		this.combat = level;
		return this;
	}

	/** Also needs {@code level} Slayer in any one of these families. */
	public SlayerFamily requires(int level, String... anyOf) {
		requirements.add(new Requirement(List.of(anyOf), level));
		return this;
	}

	/** The material a charging quest drops from untiered kills (1% by default). */
	public SlayerFamily common(String itemId) {
		this.common = itemId;
		return this;
	}

	/** Replaces the default rule (the family's own mobs, 1 charge, 3 when tiered) for families with special kills. */
	public SlayerFamily kills(KillRule killRule) {
		this.rule = killRule;
		return this;
	}

	public SlayerFamily tiers(SlayerTier... rows) {
		this.tiers = List.of(rows);
		return this;
	}

	/** Why this player may not start {@code tier} of this family yet, or null if they may. */
	public @Nullable String denial(int tier, int combatLevel, ToIntFunction<String> slayerLevel) {
		if (combatLevel < combat) {
			return "Requires Combat " + combat;
		}
		for (Requirement requirement : requirements) {
			if (requirement.anyOf().stream().mapToInt(slayerLevel).max().orElse(0) < requirement.level()) {
				return "Requires Slayer " + roman(requirement.level()) + " in " + String.join(" or ", requirement.anyOf().stream().map(SlayerFamily::capitalise).toList());
			}
		}
		if (tier >= 2 && slayerLevel.applyAsInt(id) < TIER_TWO_LEVEL) {
			return "Requires " + name + " Slayer " + roman(TIER_TWO_LEVEL);
		}
		return null;
	}

	public Family mobs() {
		return mobs;
	}

	public String id() {
		return id;
	}

	public String name() {
		return name;
	}

	public String boss() {
		return boss;
	}

	/** The System's file number for this family's boss. */
	public String designation() {
		return switch (mobs) {
			case ZOMBIE -> "CRD-001";
			case SPIDER -> "CRD-002";
			case SKELETON -> "CRD-003";
			case SLIME -> "CRD-004";
			case ENDERMAN -> "CRD-005";
			case WARDEN -> "CRD-006";
			case PIGLIN -> "CRD-007";
			default -> throw new IllegalStateException("No designation for " + mobs);
		};
	}

	public int colour() {
		return colour;
	}

	public BossEvent.BossBarColor barColour() {
		return barColour;
	}

	public Item icon() {
		return icon;
	}

	public String common() {
		return common;
	}

	public List<SlayerTier> tiers() {
		return tiers;
	}

	public @Nullable SlayerTier tier(int number) {
		return tiers.stream().filter(t -> t.number() == number).findFirst().orElse(null);
	}

	public @Nullable Kill kill(LivingEntity mob, MobProfile profile) {
		return rule.of(mob, profile);
	}

	private static String capitalise(String text) {
		return text.substring(0, 1).toUpperCase(Locale.ROOT) + text.substring(1);
	}

	private static String roman(int value) {
		return Txt.roman(value);
	}
}
