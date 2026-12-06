package com.civilcraft.mobs;

import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.world.scores.TeamColor;
import org.jspecify.annotations.Nullable;

/** The ten mob tiers and how a wild mob's level scales it. Tier 0 is an ordinary mob. */
public final class MobTiers {
	/** {@code colour} is a {@code Txt} colour code for the name plate; {@code glow} the outline from Warlord up. */
	public record Tier(String name, double hp, double damage, double speed, String colour, @Nullable TeamColor glow) {
	}

	public static final Tier NONE = new Tier("", 1, 1, 1, "&f", null);

	private static final List<Tier> TIERS = List.of(
		NONE,
		new Tier("Enhanced", 1.5, 1.2, 1.0, "&a", null),
		new Tier("Hardened", 2.5, 1.4, 1.0, "&2", null),
		new Tier("Vicious", 4, 1.7, 1.0, "&e", null),
		new Tier("Elite", 6, 2.0, 1.0, "&6", null),
		new Tier("Champion", 9, 2.5, 1.08, "&c", null),
		new Tier("Warlord", 14, 3.0, 1.1, "&4", TeamColor.RED),
		new Tier("Mythic", 22, 4.0, 1.12, "&d", TeamColor.LIGHT_PURPLE),
		new Tier("Ancient", 35, 5.0, 1.15, "&6&l", TeamColor.GOLD),
		new Tier("Primordial", 55, 6.5, 1.18, "&3&l", TeamColor.DARK_AQUA),
		new Tier("Eternal", 90, 8.0, 1.2, "&5&l", TeamColor.DARK_PURPLE));

	public static final int MAX = TIERS.size() - 1;

	private static final List<Loot> LOOT = IntStream.rangeClosed(0, MAX).mapToObj(MobTiers::buildLoot).toList();

	/** Each level above 1 multiplies a wild mob's HP and damage by this; level 60 is about x160. */
	public static final double LEVEL_GROWTH = 1.09;

	private MobTiers() {
	}

	public static Tier tier(int tier) {
		return TIERS.get(Math.clamp(tier, 0, MAX));
	}

	public static double levelScale(int level) {
		return Math.pow(LEVEL_GROWTH, Math.max(0, level - 1));
	}

	/** A wild mob's max HP from its vanilla max health. */
	public static double maxHp(double vanillaMaxHealth, int level, int tier) {
		return vanillaMaxHealth * 5 * levelScale(level) * tier(tier).hp();
	}

	/** Multiplier on a wild mob's vanilla attack (already x5). */
	public static double damageScale(int level, int tier) {
		return levelScale(level) * tier(tier).damage();
	}

	/** Feral Essence for every tiered kill, and rare materials that grow with the tier. */
	public static Loot loot(int tier) {
		return LOOT.get(Math.clamp(tier, 0, MAX));
	}

	private static Loot buildLoot(int tier) {
		if (tier <= 0) {
			return Loot.EMPTY;
		}
		if (tier < 8) {
			return Loot.of(
				Loot.drop("feral_essence", 1, 1 + tier / 2, 1),
				Loot.rare("minecraft:diamond", 0.01 * tier));
		}
		return Loot.of(
			Loot.drop("feral_essence", 1, 1 + tier / 2, 1),
			Loot.rare("minecraft:diamond", 0.01 * tier),
			Loot.rare("minecraft:netherite_scrap", 0.02 * (tier - 7)));
	}

	/** Coins a tiered kill pays the killer. */
	public static long coins(int level, int tier) {
		if (tier <= 0) {
			return 0;
		}
		return Math.round(8 * tier(tier).hp() * (1 + level / 20.0));
	}
}
