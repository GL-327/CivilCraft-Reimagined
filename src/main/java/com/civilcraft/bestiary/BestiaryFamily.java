package com.civilcraft.bestiary;

import java.util.Set;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** The 14 bestiary families and the vanilla mobs in each. Sea, lava and rift families have no vanilla members: their mobs are recognised elsewhere. */
public enum BestiaryFamily {
	UNDEAD("Undead", Items.ROTTEN_FLESH, EntityTypes.ZOMBIE, EntityTypes.HUSK, EntityTypes.DROWNED, EntityTypes.ZOMBIE_VILLAGER),
	SKELETAL("Skeletal", Items.BONE, EntityTypes.SKELETON, EntityTypes.STRAY, EntityTypes.BOGGED, EntityTypes.PARCHED),
	ARACHNID("Arachnid", Items.SPIDER_EYE, EntityTypes.SPIDER, EntityTypes.CAVE_SPIDER),
	CREEPER("Creeper", Items.GUNPOWDER, EntityTypes.CREEPER),
	OOZE("Ooze", Items.SLIME_BALL, EntityTypes.SLIME, EntityTypes.MAGMA_CUBE, EntityTypes.SULFUR_CUBE),
	ENDER("Ender", Items.ENDER_PEARL, EntityTypes.ENDERMAN, EntityTypes.ENDERMITE),
	PIGLIN("Piglin", Items.GOLD_INGOT, EntityTypes.PIGLIN, EntityTypes.PIGLIN_BRUTE, EntityTypes.ZOMBIFIED_PIGLIN, EntityTypes.HOGLIN, EntityTypes.ZOGLIN),
	BLAZEBORN("Blazeborn", Items.BLAZE_ROD, EntityTypes.BLAZE, EntityTypes.GHAST, EntityTypes.WITHER_SKELETON),
	ILLAGER("Illager", Items.CROSSBOW, EntityTypes.PILLAGER, EntityTypes.VINDICATOR, EntityTypes.EVOKER, EntityTypes.RAVAGER, EntityTypes.WITCH, EntityTypes.VEX, EntityTypes.ILLUSIONER),
	DEEP("Deep", Items.ECHO_SHARD, EntityTypes.WARDEN),
	DRIFTERS("Drifters", Items.PHANTOM_MEMBRANE, EntityTypes.PHANTOM, EntityTypes.BREEZE, EntityTypes.SILVERFISH),
	SEA_CREATURES("Sea Creatures", Items.PRISMARINE_SHARD),
	LAVA_CREATURES("Lava Creatures", Items.MAGMA_CREAM),
	RIFT_SPAWN("Rift Spawn", Items.AMETHYST_SHARD);

	public final String displayName;
	public final Item icon;
	private final Set<EntityType<?>> members;

	BestiaryFamily(String displayName, Item icon, EntityType<?>... members) {
		this.displayName = displayName;
		this.icon = icon;
		this.members = Set.of(members);
	}

	/** The family a vanilla mob type belongs to, or null (cows, bats and anything else the bestiary ignores). */
	public static @Nullable BestiaryFamily of(EntityType<?> type) {
		for (BestiaryFamily family : values()) {
			if (family.members.contains(type)) {
				return family;
			}
		}
		return null;
	}

	/** The key this family is saved under. */
	public String id() {
		return name().toLowerCase();
	}
}
