package com.civilcraft.items;

import net.minecraft.world.entity.EquipmentSlot;
import org.jspecify.annotations.Nullable;

public enum ItemKind {
	MATERIAL("MATERIAL", EquipmentSlot.MAINHAND, 4.0, 64),
	SWORD("SWORD", EquipmentSlot.MAINHAND, 1.6, 1),
	DAGGER("DAGGER", EquipmentSlot.MAINHAND, 2.5, 1),
	SPEAR("SPEAR", EquipmentSlot.MAINHAND, 1.25, 1),
	AXE("BATTLE AXE", EquipmentSlot.MAINHAND, 1.0, 1),
	/** A blunt head on a haft. Slow, and it hits harder the further its wielder fell onto the target. */
	MACE("MACE", EquipmentSlot.MAINHAND, 0.8, 1),
	BOW("BOW", EquipmentSlot.MAINHAND, 4.0, 1),
	STAFF("STAFF", EquipmentSlot.MAINHAND, 1.6, 1),
	PICKAXE("PICKAXE", EquipmentSlot.MAINHAND, 1.2, 1),
	TOOL_AXE("AXE", EquipmentSlot.MAINHAND, 1.0, 1),
	HOE("HOE", EquipmentSlot.MAINHAND, 2.0, 1),
	SHOVEL("SHOVEL", EquipmentSlot.MAINHAND, 1.0, 1),
	FISHING_ROD("FISHING ROD", EquipmentSlot.MAINHAND, 4.0, 1),
	HELMET("HELMET", EquipmentSlot.HEAD, 4.0, 1),
	CHESTPLATE("CHESTPLATE", EquipmentSlot.CHEST, 4.0, 1),
	LEGGINGS("LEGGINGS", EquipmentSlot.LEGS, 4.0, 1),
	BOOTS("BOOTS", EquipmentSlot.FEET, 4.0, 1),
	RELIC("RELIC", null, 4.0, 1),
	PET("PET", null, 4.0, 1),
	CONSUMABLE("CONSUMABLE", EquipmentSlot.MAINHAND, 4.0, 64),
	STATION("STATION", EquipmentSlot.MAINHAND, 4.0, 64);

	/** The attack speed of a player with an empty hand; items at this speed need no attribute. */
	public static final double BASE_ATTACK_SPEED = 4.0;

	private final String footer;
	private final @Nullable EquipmentSlot slot;
	private final double attackSpeed;
	private final int stackSize;

	ItemKind(String footer, @Nullable EquipmentSlot slot, double attackSpeed, int stackSize) {
		this.footer = footer;
		this.slot = slot;
		this.attackSpeed = attackSpeed;
		this.stackSize = stackSize;
	}

	/** The word at the end of the tooltip: "SWORD", "HELMET". */
	public String footer() {
		return footer;
	}

	/** Where the item has to be to count: the main hand, an armor slot, or null for relics and pets, which other systems wear. */
	public @Nullable EquipmentSlot slot() {
		return slot;
	}

	public boolean isArmor() {
		return slot != null && slot != EquipmentSlot.MAINHAND;
	}

	public boolean isWeapon() {
		return this == SWORD || this == DAGGER || this == SPEAR || this == AXE || this == MACE || this == BOW || this == STAFF;
	}

	public boolean isTool() {
		return this == PICKAXE || this == TOOL_AXE || this == HOE || this == SHOVEL || this == FISHING_ROD;
	}

	/** Items whose stats count while held. Everything else only counts through other systems or when worn. */
	public boolean statsWhileHeld() {
		return isWeapon() || isTool();
	}

	public double attackSpeed() {
		return attackSpeed;
	}

	public int defaultStackSize() {
		return stackSize;
	}
}
