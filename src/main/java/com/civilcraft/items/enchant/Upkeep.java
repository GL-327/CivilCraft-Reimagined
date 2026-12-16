package com.civilcraft.items.enchant;

import com.civilcraft.stats.Mana;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * What Unbreaking and Mending do in a world without durability. Unbreaking keeps the gear's emitters steady, so its abilities
 * now and then cost no mana; Mending knits its wearer back together from the experience they take in.
 */
public final class Upkeep {
	private static final EquipmentSlot[] GEAR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
		EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
	/** Share of max health and of max mana each experience point gives back per piece with Mending. */
	static final double MEND_PER_POINT = 0.004;
	/** The most one pickup gives back, so a big orb is not a full heal. */
	static final double MEND_CAP = 0.2;

	private Upkeep() {
	}

	/** Unbreaking: a tenth per level that an ability of this item costs no mana. */
	public static boolean freeCast(ServerPlayer player, ItemStack stack) {
		int level = StackEnchants.level(stack, "unbreaking");
		return level > 0 && player.getRandom().nextDouble() < freeChance(level);
	}

	static double freeChance(int level) {
		return Math.clamp(0.1 * level, 0, 0.5);
	}

	/** Mending: experience taken in gives back health and mana, more for every piece worn or held with Mending. */
	public static void experience(ServerPlayer player, int points) {
		if (points <= 0 || player.isDeadOrDying()) {
			return;
		}
		int pieces = 0;
		for (EquipmentSlot slot : GEAR) {
			if (StackEnchants.level(player.getItemBySlot(slot), "mending") > 0) {
				pieces++;
			}
		}
		double share = mendShare(points, pieces);
		if (share <= 0) {
			return;
		}
		player.heal((float) (player.getMaxHealth() * share));
		Mana.restore(player, Mana.max(player) * share);
	}

	static double mendShare(int points, int pieces) {
		return pieces <= 0 || points <= 0 ? 0 : Math.min(MEND_CAP, points * MEND_PER_POINT * pieces);
	}
}
