package com.civilcraft.items;

import com.civilcraft.core.Ids;
import java.util.Locale;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

/** The worn model of a vanilla armor material, which the equipment asset tints with the item's dyed colour. */
public enum ArmorLook {
	LEATHER("leather", true),
	CHAINMAIL("chainmail", false),
	COPPER("copper", false),
	IRON("iron", false),
	GOLD("gold", false),
	DIAMOND("diamond", false),
	NETHERITE("netherite", false);

	/** What an undyed vanilla leather piece is tinted with. */
	public static final int LEATHER_BROWN = 0xA06540;

	private final String material;
	private final boolean hasOverlay;

	ArmorLook(String material, boolean hasOverlay) {
		this.material = material;
		this.hasOverlay = hasOverlay;
	}

	/** The vanilla texture name, for example "iron". */
	public String material() {
		return material;
	}

	/** Leather has a second, never tinted layer. */
	public boolean hasOverlay() {
		return hasOverlay;
	}

	public String assetName() {
		return "armor_" + name().toLowerCase(Locale.ROOT);
	}

	/** Our own equipment asset, tinted through the dyed colour component. */
	public ResourceKey<EquipmentAsset> asset() {
		return ResourceKey.create(EquipmentAssets.ROOT_ID, Ids.of(assetName()));
	}

	/** The plain vanilla asset shown to players without the resource pack. */
	public ResourceKey<EquipmentAsset> vanillaAsset() {
		return EquipmentAssets.createId(material);
	}
}
