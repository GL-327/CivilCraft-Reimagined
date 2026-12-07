package com.civilcraft.items.enchant;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemStats;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Vanilla enchants re-expressed in stats (catalog table in the upgrades chapter). The numbers are the pure methods at the
 * top; the listeners below feed them into the stat sources and the damage pipeline.
 */
public final class VanillaEnchants {
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private VanillaEnchants() {
	}

	/** Percent added to melee damage. */
	public static double sharpness(int level) {
		return 2 * level;
	}

	/** Percent added to melee damage against undead (Smite) or arthropods (Bane). */
	public static double specialist(int level) {
		return 5 * level;
	}

	/** Percent added to bow damage. */
	public static double power(int level) {
		return 2 * level;
	}

	/** Defense added by Protection, as a share of the piece's own base defense. */
	public static double protection(int level, double baseDefense) {
		return baseDefense * 0.03 * level;
	}

	/** Percent off a matching damage type per level of Fire, Blast or Projectile Protection. */
	public static double elemental(int level) {
		return 2 * level;
	}

	/** Percent off fall damage per level of Feather Falling. */
	public static double featherFalling(int level) {
		return 8 * level;
	}

	/** The factor a hit is multiplied by for a percent reduction, never below zero. */
	public static double reduced(double percent) {
		return Math.max(0, 1 - percent / 100);
	}

	/** The stats a stack's vanilla enchants add while it is held or worn; {@code baseDefense} is the piece's own defense. */
	public static StatMap stats(Set<ItemKind> kinds, Map<String, Integer> levels, double baseDefense) {
		StatMap out = new StatMap();
		int protection = levels.getOrDefault("protection", 0);
		if (protection > 0) {
			out.add(Stat.DEFENSE, protection(protection, baseDefense));
		}
		if (kinds.contains(ItemKind.PICKAXE) || kinds.contains(ItemKind.SHOVEL) || kinds.contains(ItemKind.TOOL_AXE) || kinds.contains(ItemKind.HOE)) {
			out.add(Stat.MINING_SPEED, 6 * levels.getOrDefault("efficiency", 0));
			Stat fortune = kinds.contains(ItemKind.HOE) ? Stat.FARMING_FORTUNE : kinds.contains(ItemKind.TOOL_AXE) ? Stat.FORAGING_FORTUNE : Stat.MINING_FORTUNE;
			out.add(fortune, 5 * levels.getOrDefault("fortune", 0));
		}
		if (kinds.contains(ItemKind.SWORD) || kinds.contains(ItemKind.DAGGER) || kinds.contains(ItemKind.AXE)) {
			out.add(Stat.MAGIC_FIND, 3 * levels.getOrDefault("looting", 0));
		}
		if (kinds.contains(ItemKind.FISHING_ROD)) {
			out.add(Stat.SEA_CREATURE_CHANCE, levels.getOrDefault("luck_of_the_sea", 0));
			out.add(Stat.FISHING_SPEED, 5 * levels.getOrDefault("lure", 0));
		}
		return out;
	}

	public static void init() {
		// Custom items: their own stat rows get the vanilla enchants on top.
		ItemStats.addModifier((stack, item, out) -> out.addAll(stats(Set.of(item.kind()), StackEnchants.of(stack), defense(item, out))));
		// Vanilla gear in hand or worn has no stat row, so the enchants are its only stats.
		PlayerStats.addSource((player, out) -> {
			ItemStack held = player.getMainHandItem();
			if (CustomItems.of(held) == null) {
				out.addAll(stats(StackEnchants.kinds(held), StackEnchants.of(held), 0));
			}
			for (EquipmentSlot slot : ARMOR) {
				ItemStack piece = player.getItemBySlot(slot);
				if (!piece.isEmpty() && CustomItems.of(piece) == null) {
					out.addAll(stats(StackEnchants.kinds(piece), StackEnchants.of(piece), armorDefense(piece, slot)));
				}
			}
		});
		DamageEvents.BEFORE_HIT.register(VanillaEnchants::onStrike);
	}

	private static double defense(CustomItem item, StatMap out) {
		return item.kind().isArmor() ? item.stats().get(Stat.DEFENSE) : 0;
	}

	private static double armorDefense(ItemStack piece, EquipmentSlot slot) {
		ItemAttributeModifiers modifiers = piece.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		return CombatMath.armorDefense(modifiers.compute(Attributes.ARMOR, 0, slot), modifiers.compute(Attributes.ARMOR_TOUGHNESS, 0, slot));
	}

	private static void onStrike(Strike strike) {
		ServerPlayer player = strike.player();
		if (player != null && (strike.kind() == Hit.Kind.MELEE || strike.kind() == Hit.Kind.RANGED)) {
			attack(strike, player.getMainHandItem(), strike.victim());
		}
		if (strike.victim() instanceof ServerPlayer victim && strike.source() != null) {
			defend(strike, victim, strike.source());
		}
	}

	private static void attack(Strike strike, ItemStack weapon, LivingEntity victim) {
		if (strike.kind() == Hit.Kind.RANGED) {
			strike.addPercent(power(StackEnchants.level(weapon, "power")));
			return;
		}
		strike.addPercent(sharpness(StackEnchants.level(weapon, "sharpness")));
		if (victim.is(EntityTypeTags.UNDEAD)) {
			strike.addPercent(specialist(StackEnchants.level(weapon, "smite")));
		}
		if (victim.is(EntityTypeTags.ARTHROPOD)) {
			strike.addPercent(specialist(StackEnchants.level(weapon, "bane_of_arthropods")));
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
