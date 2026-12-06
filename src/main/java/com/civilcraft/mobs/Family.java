package com.civilcraft.mobs;

import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

/** The mob family a kill counts toward: the seven slayer families first, then broad groups for everything else. */
public enum Family {
	ZOMBIE, SPIDER, SKELETON, SLIME, ENDERMAN, PIGLIN, WARDEN,
	BEAST, UNDEAD, AQUATIC, NETHER, ILLAGER, ARTHROPOD, OTHER;

	private static final Map<EntityType<?>, Family> VANILLA = Map.ofEntries(
		Map.entry(EntityTypes.ZOMBIE, ZOMBIE),
		Map.entry(EntityTypes.HUSK, ZOMBIE),
		Map.entry(EntityTypes.DROWNED, ZOMBIE),
		Map.entry(EntityTypes.ZOMBIE_VILLAGER, ZOMBIE),
		Map.entry(EntityTypes.GIANT, ZOMBIE),
		Map.entry(EntityTypes.SPIDER, SPIDER),
		Map.entry(EntityTypes.CAVE_SPIDER, SPIDER),
		Map.entry(EntityTypes.SKELETON, SKELETON),
		Map.entry(EntityTypes.STRAY, SKELETON),
		Map.entry(EntityTypes.BOGGED, SKELETON),
		Map.entry(EntityTypes.PARCHED, SKELETON),
		Map.entry(EntityTypes.WITHER_SKELETON, SKELETON),
		Map.entry(EntityTypes.SLIME, SLIME),
		Map.entry(EntityTypes.MAGMA_CUBE, SLIME),
		Map.entry(EntityTypes.SULFUR_CUBE, SLIME),
		Map.entry(EntityTypes.ENDERMAN, ENDERMAN),
		Map.entry(EntityTypes.ENDERMITE, ENDERMAN),
		Map.entry(EntityTypes.SHULKER, ENDERMAN),
		Map.entry(EntityTypes.PIGLIN, PIGLIN),
		Map.entry(EntityTypes.PIGLIN_BRUTE, PIGLIN),
		Map.entry(EntityTypes.ZOMBIFIED_PIGLIN, PIGLIN),
		Map.entry(EntityTypes.WARDEN, WARDEN),
		Map.entry(EntityTypes.HOGLIN, BEAST),
		Map.entry(EntityTypes.ZOGLIN, BEAST),
		Map.entry(EntityTypes.RAVAGER, BEAST),
		Map.entry(EntityTypes.CREEPER, BEAST),
		Map.entry(EntityTypes.CREAKING, BEAST),
		Map.entry(EntityTypes.BREEZE, BEAST),
		Map.entry(EntityTypes.PHANTOM, UNDEAD),
		Map.entry(EntityTypes.ZOMBIE_HORSE, UNDEAD),
		Map.entry(EntityTypes.SKELETON_HORSE, UNDEAD),
		Map.entry(EntityTypes.ZOMBIE_NAUTILUS, UNDEAD),
		Map.entry(EntityTypes.WITHER, UNDEAD),
		Map.entry(EntityTypes.GUARDIAN, AQUATIC),
		Map.entry(EntityTypes.ELDER_GUARDIAN, AQUATIC),
		Map.entry(EntityTypes.BLAZE, NETHER),
		Map.entry(EntityTypes.GHAST, NETHER),
		Map.entry(EntityTypes.PILLAGER, ILLAGER),
		Map.entry(EntityTypes.VINDICATOR, ILLAGER),
		Map.entry(EntityTypes.EVOKER, ILLAGER),
		Map.entry(EntityTypes.ILLUSIONER, ILLAGER),
		Map.entry(EntityTypes.VEX, ILLAGER),
		Map.entry(EntityTypes.WITCH, ILLAGER),
		Map.entry(EntityTypes.SILVERFISH, ARTHROPOD));

	public static Family of(EntityType<?> type) {
		return VANILLA.getOrDefault(type, OTHER);
	}
}
