package com.civilcraft.mobs;

import java.util.List;
import java.util.stream.IntStream;

/** The ten mob tiers and how a wild mob's level scales it. Tier 0 is an ordinary mob. */
public final class MobTiers {
	/** {@code colour} is a {@code Txt} colour code for the name plate; {@code motes} the colour of the specks it sheds from Warlord up, or -1. */
	public record Tier(String name, double hp, double damage, double speed, String colour, int motes) {
	}

	public static final Tier NONE = new Tier("", 1, 1, 1, "&f", -1);

	private static final List<Tier> TIERS = List.of(
		NONE,
		new Tier("Enhanced", 1.5, 1.3, 1.0, "&a", -1),
		new Tier("Hardened", 2.5, 1.65, 1.0, "&2", -1),
		new Tier("Vicious", 4, 2.1, 1.0, "&e", -1),
		new Tier("Elite", 6, 2.6, 1.0, "&6", -1),
		new Tier("Champion", 9, 3.3, 1.08, "&c", -1),
		new Tier("Warlord", 14, 4.2, 1.1, "&4", Motes.DARK_RED),
		new Tier("Mythic", 22, 5.6, 1.12, "&d", Motes.LIGHT_PURPLE),
		new Tier("Ancient", 35, 7.5, 1.15, "&6&l", Motes.GOLD),
		new Tier("Primordial", 55, 10.0, 1.18, "&3&l", Motes.DARK_AQUA),
		new Tier("Eternal", 90, 13.0, 1.2, "&5&l", Motes.DARK_PURPLE));

	public static final int MAX = TIERS.size() - 1;

	private static final List<Loot> LOOT = IntStream.rangeClosed(0, MAX).mapToObj(MobTiers::buildLoot).toList();

	/** Each level above 1 multiplies a wild mob's HP by this up to {@link #SOFT_FROM}. */
	public static final double LEVEL_GROWTH = 1.09;
	/** From this level on HP and damage stop growing by a fixed share each level and grow as a power of the level instead. */
	public static final int SOFT_FROM = 45;
	/** HP above {@link #SOFT_FROM} grows as (level / SOFT_FROM) to this power: about x105 at 60, x250 at 80 and x490 at 100. */
	public static final double HP_POWER = 3.0;
	/** Damage above {@link #SOFT_FROM} grows as (level / SOFT_FROM) to this power, a little slower than HP. */
	public static final double DAMAGE_POWER = 2.3;
	/** Linear early ramp per level so low-level mobs meaningfully threaten armored players without one-shotting fresh spawns. */
	public static final double EARLY_SLOPE = 0.09;
	/** Damage climbs one step every this many levels above 1. A smaller value makes every level hit harder. */
	public static final double DAMAGE_STEP = 9.0;
	/** How sharply damage bends upward. Above 1 keeps the first levels fair and high levels lethal. */
	public static final double DAMAGE_BEND = 2.35;

	private MobTiers() {
	}

	public static Tier tier(int tier) {
		return TIERS.get(Math.clamp(tier, 0, MAX));
	}

	/**
	 * How many times a level 1 mob's HP a mob of this level has. Up to {@link #SOFT_FROM} each level adds 9 percent; past it the
	 * growth slows to a power curve, so a level 100 mob has about 490 times the HP and not the 5,000 times compounding would give.
	 */
	public static double levelScale(int level) {
		if (level <= SOFT_FROM) {
			return Math.pow(LEVEL_GROWTH, Math.max(0, level - 1));
		}
		return Math.pow(LEVEL_GROWTH, SOFT_FROM - 1) * Math.pow((double) level / SOFT_FROM, HP_POWER);
	}

	/** The lowest tier a mob of this level spawns at: from level 40 at least Enhanced, from 55 Hardened and from 70 Vicious. */
	public static int floorTier(int level) {
		return level >= 70 ? 3 : level >= 55 ? 2 : level >= 40 ? 1 : 0;
	}

	/** The chance of a tier that a mob's level adds to its ring's own: 0.4 points for every level above 20. */
	public static double levelTierChance(int level) {
		return Math.max(0, level - 20) * 0.004;
	}

	/** A wild mob's max HP from its vanilla max health, as a whole number so a name plate never reads 87.2 or 275/274. */
	public static double maxHp(double vanillaMaxHealth, int level, int tier) {
		return Math.max(1, Math.round(vanillaMaxHealth * 5 * levelScale(level) * tier(tier).hp()));
	}

	/**
	 * How much harder a mob hits at {@code level} than at level 1:
	 * {@code 1 + EARLY_SLOPE * (level - 1) + ((level - 1) / DAMAGE_STEP) ^ DAMAGE_BEND}.
	 * About x2.8 at 10, x13 at 25, x47 at 45, x87 at 60 and x167 at 78.
	 */
	public static double levelDamage(int level) {
		if (level > SOFT_FROM) {
			return levelDamage(SOFT_FROM) * Math.pow((double) level / SOFT_FROM, DAMAGE_POWER);
		}
		int above = Math.max(0, level - 1);
		return 1 + EARLY_SLOPE * above + Math.pow(above / DAMAGE_STEP, DAMAGE_BEND);
	}

	/** Multiplier on a wild mob's vanilla attack (already x5). The tier multiplies on top of the level. */
	public static double damageScale(int level, int tier) {
		return levelDamage(level) * tier(tier).damage();
	}

	/** Feral Essence, Feral Crystals, Primal Ichor and rare materials that grow with the tier. */
	public static Loot loot(int tier) {
		return LOOT.get(Math.clamp(tier, 0, MAX));
	}

	private static Loot buildLoot(int tier) {
		if (tier <= 0) {
			return Loot.EMPTY;
		}
		int minEss = 1 + tier / 3;
		int maxEss = 2 + tier;
		if (tier < 2) {
			return Loot.of(
				Loot.drop("feral_essence", minEss, maxEss, 1),
				Loot.scaled("feral_crystal", 1, 1, 0.25),
				Loot.rare("minecraft:diamond", 0.015 * tier));
		}
		if (tier < 4) {
			return Loot.of(
				Loot.drop("feral_essence", minEss, maxEss, 1),
				Loot.drop("feral_crystal", 1, 1 + tier / 2, 0.6),
				Loot.rare("minecraft:diamond", 0.015 * tier));
		}
		if (tier < 8) {
			return Loot.of(
				Loot.drop("feral_essence", minEss, maxEss, 1),
				Loot.drop("feral_crystal", 1, 1 + tier / 2, 0.85),
				Loot.scaled("primal_ichor", 1, 1 + (tier - 3) / 2, 0.35 + 0.06 * tier),
				Loot.rare("minecraft:diamond", 0.02 * tier));
		}
		return Loot.of(
			Loot.drop("feral_essence", minEss, maxEss, 1),
			Loot.drop("feral_crystal", 2, 2 + tier / 2, 1.0),
			Loot.drop("primal_ichor", 1, 2 + (tier - 6), 0.85),
			Loot.rare("minecraft:diamond", 0.025 * tier),
			Loot.rare("minecraft:netherite_scrap", 0.03 * (tier - 7)));
	}

	/** Coins a tiered kill pays the killer. */
	public static long coins(int level, int tier) {
		if (tier <= 0) {
			return 0;
		}
		return Math.round(10 * tier(tier).hp() * (1 + level / 16.0));
	}
}
