package com.civilcraft.mobs;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Scales wild mob drops with mob level and tier, awarding both extra vanilla resources and 14 themed crafting drops
 * so fighting higher-level and higher-tier enemies feels genuinely rewarding beyond Feral Essence.
 */
public final class WildDrops {
	private WildDrops() {
	}

	/** Bonus vanilla XP orbs granted on top of Minecraft's flat mob XP, scaling smoothly with level and tier. */
	public static int bonusXp(int level, int tier) {
		if (level <= 1 && tier <= 0) {
			return 0;
		}
		return Math.max(1, (int) Math.round((level - 1) * 1.5 + tier * 6.0 + level * tier * 0.6));
	}

	/** Extra drop multiplier for higher-level and higher-tier mobs. */
	public static int countScale(int level, int tier) {
		return 1 + Math.max(0, level - 1) / 14 + Math.max(0, tier) / 2;
	}

	/** Rolls scaled vanilla bonus drops and themed custom wild drops for non-typed hostile mobs. */
	public static void drop(ServerLevel level, LivingEntity entity, MobProfile profile, @Nullable ServerPlayer killer, double bestiaryBonus) {
		if (!(entity instanceof Enemy) || profile.typeId() != null) {
			return;
		}
		int mobLevel = Math.max(1, profile.level());
		int tier = Math.max(0, profile.tier());
		int scale = countScale(mobLevel, tier);
		List<Loot.Drop> drops = new ArrayList<>();

		// Extra vanilla item volume as mob level & tier climb.
		String vanillaExtra = primaryVanillaDrop(entity.getType());
		if (vanillaExtra != null && (mobLevel >= 4 || tier >= 1)) {
			int extraMin = Math.max(1, scale / 2);
			int extraMax = Math.max(extraMin, scale + 1);
			drops.add(Loot.drop(vanillaExtra, extraMin, extraMax, Math.min(1.0, 0.35 + mobLevel * 0.02 + tier * 0.12)));
		}

		// Themed custom wild crafting drops (available from Lv 2+ or Tier 1+, scaling up in count and chance).
		EntityType<?> type = entity.getType();
		double baseChance = Math.min(0.95, 0.22 + mobLevel * 0.015 + tier * 0.14);
		int matMax = Math.max(1, scale);

		if (isUndead(type)) {
			drops.add(Loot.scaled("tainted_marrow", 1, matMax, baseChance));
			if (type == EntityTypes.SKELETON || type == EntityTypes.STRAY || type == EntityTypes.BOGGED || type == EntityTypes.PHANTOM) {
				drops.add(Loot.scaled("spectral_dust", 1, Math.max(1, scale - 1), baseChance * 0.75));
			}
			if (type == EntityTypes.WITHER_SKELETON || mobLevel >= 22 || tier >= 4) {
				drops.add(Loot.rare("withered_heart", Math.min(0.45, 0.04 + mobLevel * 0.004 + tier * 0.04)));
			}
		}
		if (type == EntityTypes.SPIDER || type == EntityTypes.CAVE_SPIDER || type == EntityTypes.SILVERFISH || type == EntityTypes.ENDERMITE) {
			drops.add(Loot.scaled("chitin_plate", 1, matMax, baseChance));
			if (mobLevel >= 10 || tier >= 1) {
				drops.add(Loot.scaled("apex_fang", 1, Math.max(1, scale / 2), Math.min(0.65, 0.14 + mobLevel * 0.01 + tier * 0.08)));
			}
		}
		if (type == EntityTypes.CREEPER || type == EntityTypes.GHAST || type == EntityTypes.BREEZE) {
			drops.add(Loot.scaled("blast_core", 1, matMax, baseChance));
			if (mobLevel >= 15 || tier >= 2 || type == EntityTypes.BREEZE) {
				drops.add(Loot.scaled("storm_core", 1, Math.max(1, scale / 2), Math.min(0.6, 0.16 + tier * 0.08)));
			}
		}
		if (type == EntityTypes.BLAZE || type == EntityTypes.MAGMA_CUBE || type == EntityTypes.PIGLIN || type == EntityTypes.PIGLIN_BRUTE || type == EntityTypes.HOGLIN) {
			drops.add(Loot.scaled("ember_cinder", 1, matMax, baseChance));
			if (type == EntityTypes.PIGLIN_BRUTE) {
				drops.add(Loot.scaled("raider_steel", 1, matMax, Math.min(0.95, baseChance + 0.2)));
			}
		}
		if (type == EntityTypes.ENDERMAN || type == EntityTypes.SHULKER || type == EntityTypes.ENDERMITE || (tier >= 3 && mobLevel >= 20)) {
			drops.add(Loot.scaled("void_sinew", 1, Math.max(1, scale), type == EntityTypes.ENDERMAN || type == EntityTypes.SHULKER ? baseChance : 0.25 + tier * 0.06));
		}
		if (type == EntityTypes.STRAY || type == EntityTypes.DROWNED || type == EntityTypes.GUARDIAN || type == EntityTypes.ELDER_GUARDIAN) {
			drops.add(Loot.scaled("frost_shard", 1, matMax, baseChance * 0.85));
			if (type == EntityTypes.GUARDIAN || type == EntityTypes.ELDER_GUARDIAN || type == EntityTypes.DROWNED) {
				drops.add(Loot.scaled("abyssal_scale", 1, matMax, baseChance * 0.8));
			}
		}
		if (type == EntityTypes.PILLAGER || type == EntityTypes.VINDICATOR || type == EntityTypes.RAVAGER || type == EntityTypes.EVOKER || type == EntityTypes.WITCH) {
			drops.add(Loot.scaled("raider_steel", 1, matMax, baseChance));
			if (type == EntityTypes.WITCH || type == EntityTypes.EVOKER) {
				drops.add(Loot.scaled("spectral_dust", 1, matMax, baseChance));
			}
		}
		if (mobLevel >= 8 && tier == 0) {
			// Untiered high-level mobs also yield Feral Essence & Apex Fangs so wild grinding scales cleanly.
			drops.add(Loot.scaled("feral_essence", 1, Math.max(1, mobLevel / 10), Math.min(0.75, 0.15 + mobLevel * 0.015)));
		}
		if (mobLevel >= 14 || tier >= 2) {
			drops.add(Loot.scaled("apex_fang", 1, Math.max(1, scale / 2), Math.min(0.55, 0.10 + mobLevel * 0.008 + tier * 0.06)));
		}
		if (mobLevel >= 20 || tier >= 3) {
			drops.add(Loot.scaled("storm_core", 1, 1, Math.min(0.45, 0.08 + tier * 0.05)));
		}

		if (!drops.isEmpty()) {
			Loot.dynamic(drops.toArray(Loot.Drop[]::new)).dropAt(level, entity.position(), killer, bestiaryBonus);
		}
	}

	private static boolean isUndead(EntityType<?> type) {
		return type == EntityTypes.ZOMBIE || type == EntityTypes.HUSK || type == EntityTypes.DROWNED
			|| type == EntityTypes.ZOMBIE_VILLAGER || type == EntityTypes.ZOMBIFIED_PIGLIN
			|| type == EntityTypes.SKELETON || type == EntityTypes.STRAY || type == EntityTypes.BOGGED
			|| type == EntityTypes.WITHER_SKELETON || type == EntityTypes.PHANTOM;
	}

	private static @Nullable String primaryVanillaDrop(EntityType<?> type) {
		if (type == EntityTypes.ZOMBIE || type == EntityTypes.HUSK || type == EntityTypes.DROWNED) {
			return "minecraft:rotten_flesh";
		}
		if (type == EntityTypes.SKELETON || type == EntityTypes.STRAY || type == EntityTypes.BOGGED || type == EntityTypes.WITHER_SKELETON) {
			return "minecraft:bone";
		}
		if (type == EntityTypes.SPIDER || type == EntityTypes.CAVE_SPIDER) {
			return "minecraft:string";
		}
		if (type == EntityTypes.CREEPER || type == EntityTypes.GHAST) {
			return "minecraft:gunpowder";
		}
		if (type == EntityTypes.ENDERMAN) {
			return "minecraft:ender_pearl";
		}
		if (type == EntityTypes.BLAZE) {
			return "minecraft:blaze_rod";
		}
		if (type == EntityTypes.SLIME) {
			return "minecraft:slime_ball";
		}
		if (type == EntityTypes.MAGMA_CUBE) {
			return "minecraft:magma_cream";
		}
		if (type == EntityTypes.GUARDIAN || type == EntityTypes.ELDER_GUARDIAN) {
			return "minecraft:prismarine_shard";
		}
		if (type == EntityTypes.PHANTOM) {
			return "minecraft:phantom_membrane";
		}
		if (type == EntityTypes.PILLAGER || type == EntityTypes.VINDICATOR || type == EntityTypes.RAVAGER) {
			return "minecraft:emerald";
		}
		if (type == EntityTypes.PIGLIN || type == EntityTypes.PIGLIN_BRUTE || type == EntityTypes.ZOMBIFIED_PIGLIN) {
			return "minecraft:gold_nugget";
		}
		return null;
	}
}
