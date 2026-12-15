package com.civilcraft.items.enchant;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemStats;
import com.civilcraft.items.VanillaGear;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.damage.CombatMath;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Vanilla enchantments directly buff CivilCraft base stats (Damage, Strength, Defense, Health, Speed, Ferocity,
 * Mining Speed, Fortune, Magic Find, Fishing Speed) so they visibly show on tooltips and meaningfully power up gear,
 * alongside situational hit and defense bonuses.
 */
public final class VanillaEnchants {
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private VanillaEnchants() {
	}

	/** Flat + scaled base Damage added by Sharpness directly to weapon stats. */
	public static double sharpnessDamage(int level, double baseDamage) {
		return level <= 0 ? 0 : 5 * level + Math.max(0, baseDamage) * 0.05 * level;
	}

	/** Percent bonus added on top by Sharpness (kept for callers/tests). */
	public static double sharpness(int level) {
		return 5 * level;
	}

	/** Percent added to melee damage against undead (Smite) or arthropods (Bane). */
	public static double specialist(int level) {
		return 12 * level;
	}

	/** Flat + scaled base Damage added by Power directly to bow/crossbow stats. */
	public static double powerDamage(int level, double baseDamage) {
		return level <= 0 ? 0 : 5 * level + Math.max(20, baseDamage) * 0.05 * level;
	}

	/** Percent added to bow damage (kept for callers/tests). */
	public static double power(int level) {
		return 5 * level;
	}

	/** Defense added by Protection: flat + share of the piece's base defense. */
	public static double protection(int level, double baseDefense) {
		return level <= 0 ? 0 : 6 * level + Math.max(0, baseDefense) * 0.05 * level;
	}

	/** Percent off a matching damage type per level of Fire, Blast or Projectile Protection. */
	public static double elemental(int level) {
		return Math.min(60, 8 * level);
	}

	/** Percent off fall damage per level of Feather Falling. */
	public static double featherFalling(int level) {
		return Math.min(80, 12 * level);
	}

	/** The factor a hit is multiplied by for a percent reduction, never below zero. */
	public static double reduced(double percent) {
		return Math.max(0, 1 - percent / 100);
	}

	/** Backwards-compatible overload with zero base weapon damage. */
	public static StatMap stats(Set<ItemKind> kinds, Map<String, Integer> levels, double baseDefense) {
		return stats(kinds, levels, 0, baseDefense);
	}

	/** The base stats a stack's vanilla enchants add while it is held or worn. */
	public static StatMap stats(Set<ItemKind> kinds, Map<String, Integer> levels, double baseDamage, double baseDefense) {
		StatMap out = new StatMap();
		if (levels.isEmpty()) {
			return out;
		}
		boolean melee = kinds.contains(ItemKind.SWORD) || kinds.contains(ItemKind.DAGGER) || kinds.contains(ItemKind.SPEAR) || kinds.contains(ItemKind.AXE) || kinds.contains(ItemKind.MACE);
		boolean bow = kinds.contains(ItemKind.BOW);
		boolean tool = kinds.contains(ItemKind.PICKAXE) || kinds.contains(ItemKind.SHOVEL) || kinds.contains(ItemKind.TOOL_AXE) || kinds.contains(ItemKind.HOE);
		boolean armor = kinds.stream().anyMatch(ItemKind::isArmor);
		boolean rod = kinds.contains(ItemKind.FISHING_ROD);

		// Offense enchants buff base weapon stats directly so tooltips, /stats and combat all scale together.
		int sharp = levels.getOrDefault("sharpness", 0);
		if (sharp > 0 && (melee || tool)) {
			out.add(Stat.DAMAGE, sharpnessDamage(sharp, baseDamage));
			out.add(Stat.STRENGTH, 3 * sharp);
		}
		int smite = levels.getOrDefault("smite", 0);
		int bane = levels.getOrDefault("bane_of_arthropods", 0);
		if (smite > 0) {
			out.add(Stat.STRENGTH, 2 * smite);
		}
		if (bane > 0) {
			out.add(Stat.STRENGTH, 2 * bane);
		}
		int pwr = levels.getOrDefault("power", 0);
		if (pwr > 0 && bow) {
			out.add(Stat.DAMAGE, powerDamage(pwr, baseDamage));
			out.add(Stat.STRENGTH, 3 * pwr);
		}
		int density = levels.getOrDefault("density", 0);
		if (density > 0) {
			out.add(Stat.DAMAGE, 5 * density);
			out.add(Stat.STRENGTH, 4 * density);
		}
		int breach = levels.getOrDefault("breach", 0);
		if (breach > 0) {
			out.add(Stat.STRENGTH, 4 * breach);
		}
		int impaling = levels.getOrDefault("impaling", 0);
		if (impaling > 0) {
			out.add(Stat.DAMAGE, 4 * impaling);
		}
		int lunge = levels.getOrDefault("lunge", 0);
		if (lunge > 0) {
			out.add(Stat.DAMAGE, 4 * lunge);
			out.add(Stat.SPEED, 4 * lunge);
		}
		int sweep = levels.getOrDefault("sweeping_edge", 0);
		if (sweep > 0) {
			out.add(Stat.FEROCITY, 4 * sweep);
		}
		int fire = levels.getOrDefault("fire_aspect", 0) + levels.getOrDefault("flame", 0);
		if (fire > 0) {
			out.add(Stat.DAMAGE, 3 * fire);
		}
		int kb = levels.getOrDefault("knockback", 0) + levels.getOrDefault("punch", 0);
		if (kb > 0) {
			out.add(Stat.STRENGTH, 2 * kb);
		}
		int qc = levels.getOrDefault("quick_charge", 0);
		if (qc > 0) {
			out.add(Stat.CRIT_CHANCE, 3 * qc);
		}
		int piercing = levels.getOrDefault("piercing", 0);
		if (piercing > 0) {
			out.add(Stat.STRENGTH, 3 * piercing);
		}
		if (levels.getOrDefault("multishot", 0) > 0) {
			out.add(Stat.CRIT_DAMAGE, 5);
		}
		int looting = levels.getOrDefault("looting", 0);
		if (looting > 0 && melee) {
			out.add(Stat.MAGIC_FIND, 4 * looting);
		}

		// Armor enchants buff base Defense, Health and Speed.
		int protection = levels.getOrDefault("protection", 0);
		if (protection > 0) {
			out.add(Stat.DEFENSE, protection(protection, baseDefense));
		}
		int elem = levels.getOrDefault("fire_protection", 0) + levels.getOrDefault("blast_protection", 0)
			+ levels.getOrDefault("projectile_protection", 0);
		if (elem > 0) {
			out.add(Stat.DEFENSE, 3 * elem);
			out.add(Stat.HEALTH, 4 * elem);
		}
		int feather = levels.getOrDefault("feather_falling", 0);
		if (feather > 0) {
			out.add(Stat.SPEED, 3 * feather);
		}
		int thorns = levels.getOrDefault("thorns", 0);
		if (thorns > 0) {
			out.add(Stat.DEFENSE, 3 * thorns);
			out.add(Stat.STRENGTH, 2 * thorns);
		}
		int resp = levels.getOrDefault("respiration", 0);
		if (resp > 0) {
			out.add(Stat.HEALTH, 6 * resp);
		}
		if (levels.getOrDefault("aqua_affinity", 0) > 0) {
			out.add(Stat.MINING_SPEED, 15);
		}
		int moveEnch = levels.getOrDefault("depth_strider", 0) + levels.getOrDefault("soul_speed", 0) + levels.getOrDefault("swift_sneak", 0);
		if (moveEnch > 0) {
			out.add(Stat.SPEED, 3 * moveEnch);
		}
		int frost = levels.getOrDefault("frost_walker", 0);
		if (frost > 0) {
			out.add(Stat.DEFENSE, 4 * frost);
		}

		// Gathering tools & rods.
		if (tool || kinds.contains(ItemKind.AXE)) {
			int eff = levels.getOrDefault("efficiency", 0);
			if (eff > 0) {
				out.add(Stat.MINING_SPEED, 12 * eff);
			}
			int fort = levels.getOrDefault("fortune", 0);
			if (fort > 0 && tool) {
				Stat fortune = kinds.contains(ItemKind.HOE) ? Stat.FARMING_FORTUNE
					: kinds.contains(ItemKind.TOOL_AXE) ? Stat.FORAGING_FORTUNE : Stat.MINING_FORTUNE;
				out.add(fortune, 8 * fort);
			}
			if (levels.getOrDefault("silk_touch", 0) > 0) {
				out.add(Stat.MINING_SPEED, 15);
			}
		}
		if (rod) {
			int lots = levels.getOrDefault("luck_of_the_sea", 0);
			if (lots > 0) {
				out.add(Stat.SEA_CREATURE_CHANCE, 2 * lots);
				out.add(Stat.MAGIC_FIND, 3 * lots);
			}
			int lure = levels.getOrDefault("lure", 0);
			if (lure > 0) {
				out.add(Stat.FISHING_SPEED, 8 * lure);
			}
		}

		// Durability is removed, so Unbreaking & Mending become useful stat buffs instead of dead enchants.
		int unb = levels.getOrDefault("unbreaking", 0);
		if (unb > 0) {
			if (armor) {
				out.add(Stat.DEFENSE, 2 * unb);
			} else if (melee || bow) {
				out.add(Stat.STRENGTH, 2 * unb);
			} else if (tool) {
				out.add(Stat.MINING_SPEED, 4 * unb);
			} else if (rod) {
				out.add(Stat.FISHING_SPEED, 3 * unb);
			}
		}
		if (levels.getOrDefault("mending", 0) > 0) {
			out.add(Stat.HEALTH_REGEN, 4);
		}
		return out;
	}

	public static void init() {
		// Custom items & vanilla tooltips: add vanilla enchants cleanly on top of item base Damage / Defense.
		ItemStats.addModifier((stack, item, out) -> out.addAll(
			stats(Set.of(item.kind()), StackEnchants.of(stack), weaponBaseDamage(stack, item), armorBaseDefense(stack, item))));
		// Vanilla gear worn/held in PlayerStats (Equipment adds profile.stats(), not ItemStats modifiers, for vanilla gear).
		PlayerStats.addSource((player, out) -> {
			ItemStack held = player.getMainHandItem();
			if (CustomItems.of(held) == null) {
				CustomItem profile = VanillaGear.of(held);
				out.addAll(stats(StackEnchants.kinds(held), StackEnchants.of(held), weaponBaseDamage(held, profile), 0));
			}
			for (EquipmentSlot slot : ARMOR) {
				ItemStack piece = player.getItemBySlot(slot);
				if (!piece.isEmpty() && CustomItems.of(piece) == null) {
					out.addAll(stats(StackEnchants.kinds(piece), StackEnchants.of(piece), 0, armorDefense(piece, slot)));
				}
			}
		});
		DamageEvents.BEFORE_HIT.register(VanillaEnchants::onStrike);
	}

	private static double weaponBaseDamage(ItemStack stack, CustomItem item) {
		double dmg = item == null ? 0 : item.stats().get(Stat.DAMAGE);
		ItemAttributeModifiers attrs = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		double vanillaDmg = CombatMath.vanillaWeaponDamage(attrs.compute(Attributes.ATTACK_DAMAGE, 1.0, EquipmentSlot.MAINHAND));
		return dmg + vanillaDmg;
	}

	private static double armorBaseDefense(ItemStack stack, CustomItem item) {
		if (!item.kind().isArmor()) {
			return 0;
		}
		double def = item.stats().get(Stat.DEFENSE);
		return def > 0 ? def : armorDefense(stack, item.kind().slot());
	}

	private static double armorDefense(ItemStack piece, EquipmentSlot slot) {
		ItemAttributeModifiers modifiers = piece.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		return CombatMath.armorDefense(modifiers.compute(Attributes.ARMOR, 0, slot), modifiers.compute(Attributes.ARMOR_TOUGHNESS, 0, slot));
	}

	private static void onStrike(Strike strike) {
		ServerPlayer player = strike.player();
		if (player != null && (strike.kind() == Hit.Kind.MELEE || strike.kind() == Hit.Kind.RANGED)) {
			ItemStack weapon = player.getMainHandItem();
			if (strike.kind() == Hit.Kind.RANGED && strike.source() != null
				&& strike.source().getDirectEntity() instanceof AbstractArrow arrow && arrow.getWeaponItem() != null && !arrow.getWeaponItem().isEmpty()) {
				weapon = arrow.getWeaponItem();
			}
			attack(strike, weapon, strike.victim());
		}
		if (strike.victim() instanceof ServerPlayer victim && strike.source() != null) {
			defend(strike, victim, strike.source());
		}
	}

	private static void attack(Strike strike, ItemStack weapon, LivingEntity victim) {
		if (strike.kind() == Hit.Kind.RANGED) {
			int piercing = StackEnchants.level(weapon, "piercing");
			if (piercing > 0) {
				strike.addDefensePierce(0.08 * piercing);
			}
			return;
		}
		if (victim.is(EntityTypeTags.UNDEAD)) {
			strike.addPercent(specialist(StackEnchants.level(weapon, "smite")));
		}
		if (victim.is(EntityTypeTags.ARTHROPOD)) {
			strike.addPercent(specialist(StackEnchants.level(weapon, "bane_of_arthropods")));
		}
		int impaling = StackEnchants.level(weapon, "impaling");
		if (impaling > 0 && (victim.isInWaterOrRain() || victim.is(EntityTypeTags.AQUATIC))) {
			strike.addPercent(15 * impaling);
		}
		int breach = StackEnchants.level(weapon, "breach");
		if (breach > 0) {
			strike.addDefensePierce(0.15 * breach);
		}
		int density = StackEnchants.level(weapon, "density");
		if (density > 0 && strike.player() != null && strike.player().fallDistance > 1.5) {
			strike.addFlat(strike.player().fallDistance * 6 * density);
		}
	}

	private static void defend(Strike strike, ServerPlayer victim, DamageSource source) {
		String enchant = source.is(DamageTypeTags.IS_FIRE) ? "fire_protection"
			: source.is(DamageTypeTags.IS_EXPLOSION) ? "blast_protection"
			: source.is(DamageTypeTags.IS_PROJECTILE) ? "projectile_protection"
			: source.is(DamageTypeTags.IS_FALL) ? "feather_falling" : null;
		if (enchant == null) {
			return;
		}
		int levels = 0;
		for (EquipmentSlot slot : ARMOR) {
			levels += StackEnchants.level(victim.getItemBySlot(slot), enchant);
		}
		if (levels > 0) {
			strike.multiply(reduced(enchant.equals("feather_falling") ? featherFalling(levels) : elemental(levels)));
		}
	}
}
