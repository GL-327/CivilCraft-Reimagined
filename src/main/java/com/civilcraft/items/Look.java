package com.civilcraft.items;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

/**
 * How an item appears to players. The vanilla base item is what a client sees without the resource pack;
 * with it, a generated item model definition adds the tint or a custom model. See {@link Pack}.
 *
 * @param tint RGB tint of the base model, or -1 for none
 * @param model name of a hand-made model at {@code assets/civilcraft/models/item/<name>.json}, or null for the base item's own
 * @param armor worn appearance of armor
 * @param armorColor RGB the worn model is dyed with, or -1 for undyed
 */
public record Look(Item base, int tint, boolean glinting, @Nullable String model, @Nullable ArmorLook armor, int armorColor,
		@Nullable String trimPattern, @Nullable String trimMaterial) {
	public static Look of(Item base) {
		return new Look(base, -1, false, null, null, -1, null, null);
	}

	public Look tint(int rgb) {
		return new Look(base, rgb & 0xFFFFFF, glinting, model, armor, armorColor, trimPattern, trimMaterial);
	}

	public Look glint() {
		return new Look(base, tint, true, model, armor, armorColor, trimPattern, trimMaterial);
	}

	/** A hand-made model. On armor it is also the worn look: the client draws it on the head instead of a worn texture. */
	public Look model(String name) {
		return new Look(base, tint, glinting, name, armor, armorColor, trimPattern, trimMaterial);
	}

	/** Worn look of an armor piece. The inventory icon is tinted with the same colour unless {@link #tint} says otherwise. */
	public Look armor(ArmorLook look, int rgb) {
		return new Look(base, tint >= 0 ? tint : rgb & 0xFFFFFF, glinting, model, look, rgb & 0xFFFFFF, trimPattern, trimMaterial);
	}

	/** An undyed worn look. */
	public Look armor(ArmorLook look) {
		return new Look(base, tint, glinting, model, look, -1, trimPattern, trimMaterial);
	}

	/** A vanilla trim shown on the worn model, by name: {@code trim("coast", "gold")}. */
	public Look trim(String pattern, String material) {
		return new Look(base, tint, glinting, model, armor, armorColor, pattern, material);
	}

	public boolean tinted() {
		return tint >= 0;
	}

	/** Whether the resource pack needs an item model definition for this look; otherwise the base item's own model is used. */
	public boolean needsModelDefinition() {
		return tinted() || model != null;
	}

	/** Problems that would only show up as a broken texture in game. */
	void validate(String itemId) {
		if (needsModelDefinition() && base instanceof BlockItem) {
			throw new IllegalStateException(itemId + ": a tint or custom model needs a flat vanilla item as its base, not a block item");
		}
		if ((trimPattern != null) != (trimMaterial != null)) {
			throw new IllegalStateException(itemId + ": a trim needs both a pattern and a material");
		}
		if (trimPattern != null && armor == null) {
			throw new IllegalStateException(itemId + ": only armor can have a trim");
		}
		if (model != null && Look.class.getResource("/assets/civilcraft/models/item/" + model + ".json") == null) {
			throw new IllegalStateException(itemId + ": missing model assets/civilcraft/models/item/" + model + ".json");
		}
	}
}
