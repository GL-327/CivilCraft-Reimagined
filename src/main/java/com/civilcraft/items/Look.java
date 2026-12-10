package com.civilcraft.items;

import com.civilcraft.core.Ids;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import org.jspecify.annotations.Nullable;

/**
 * How an item appears to players. The vanilla base item is what a client sees without the resource pack;
 * with it, a generated item model definition adds the tint or a custom model. See {@link Pack}.
 *
 * @param tint RGB tint of the base model, or -1 for none
 * @param model name of a model at {@code assets/civilcraft/models/item/<name>.json}, or null for the base item's own
 * @param armor the vanilla armor material a piece falls back to: what a client without the pack sees worn
 * @param armorColor RGB the vanilla material is dyed with, or -1 for undyed
 * @param worn name of the set's own worn textures, or null to wear the vanilla material
 * @param winged whether the set also paints a wing sheet that this chestplate wears behind the back
 */
public record Look(Item base, int tint, boolean glinting, @Nullable String model, @Nullable ArmorLook armor, int armorColor,
		@Nullable String trimPattern, @Nullable String trimMaterial, @Nullable String worn, boolean winged) {
	/** The folders a worn texture set has a sheet in: the helmet, chestplate and boots, and the leggings. */
	static final String[] WORN_LAYERS = {"humanoid", "humanoid_leggings"};
	private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
	private static final java.util.Map<String, Boolean> MODELS = new java.util.concurrent.ConcurrentHashMap<>();
	/** Each set's inventory colour, written by {@code tools/armor.py}. */
	private static final java.util.function.Supplier<java.util.Map<String, Integer>> COLOURS = com.google.common.base.Suppliers.memoize(Look::readColours);

	private static java.util.Map<String, Integer> readColours() {
		java.util.Map<String, Integer> out = new java.util.HashMap<>();
		try (var in = Look.class.getResourceAsStream("/assets/civilcraft/armor_colours.json")) {
			if (in == null) {
				return out;
			}
			var json = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
			for (var entry : json.entrySet()) {
				out.put(entry.getKey(), Integer.parseInt(entry.getValue().getAsString().substring(1), 16));
			}
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
		return out;
	}

	public static Look of(Item base) {
		return new Look(base, -1, false, null, null, -1, null, null, null, false);
	}

	public Look tint(int rgb) {
		return new Look(base, rgb & 0xFFFFFF, glinting, model, armor, armorColor, trimPattern, trimMaterial, worn, winged);
	}

	public Look glint() {
		return new Look(base, tint, true, model, armor, armorColor, trimPattern, trimMaterial, worn, winged);
	}

	/**
	 * A model for the item in the hand and the inventory. A helmet that has a model and no {@link #worn} textures is also worn
	 * as that model: the client draws it on the head.
	 */
	public Look model(String name) {
		return new Look(base, tint, glinting, name, armor, armorColor, trimPattern, trimMaterial, worn, winged);
	}

	/** Worn look of an armor piece. The inventory icon is tinted with the same colour unless {@link #tint} says otherwise. */
	public Look armor(ArmorLook look, int rgb) {
		return new Look(base, tint >= 0 ? tint : rgb & 0xFFFFFF, glinting, model, look, rgb & 0xFFFFFF, trimPattern, trimMaterial, worn, winged);
	}

	/** An undyed worn look. */
	public Look armor(ArmorLook look) {
		return new Look(base, tint, glinting, model, look, -1, trimPattern, trimMaterial, worn, winged);
	}

	/** A vanilla trim shown on the worn model, by name: {@code trim("coast", "gold")}. Only clients that wear the vanilla material see it. */
	public Look trim(String pattern, String material) {
		return new Look(base, tint, glinting, model, armor, armorColor, pattern, material, worn, winged);
	}

	/**
	 * The set's own worn textures: {@code textures/entity/equipment/humanoid/<name>.png} for the helmet, chestplate and boots and
	 * {@code humanoid_leggings/<name>.png} for the leggings, both painted by {@code tools/armor.py}. Clients without the pack keep
	 * the material given to {@link #armor}.
	 */
	public Look worn(String name) {
		return new Look(base, tint, glinting, model, armor, armorColor, trimPattern, trimMaterial, name, winged);
	}

	/**
	 * Also wears {@code textures/entity/equipment/wings/<name>.png}, painted by {@code tools/armor.py}. The client draws that layer
	 * with the elytra model for any chestplate that has an equipment asset, glider or not: folded on the back while walking and
	 * spread while gliding. Only a chestplate with {@link #worn} textures can carry it.
	 */
	public Look wings() {
		return new Look(base, tint, glinting, model, armor, armorColor, trimPattern, trimMaterial, worn, true);
	}

	public boolean tinted() {
		return tint >= 0;
	}

	/** Whether the resource pack needs an item model definition for this look; otherwise the base item's own model is used. */
	public boolean needsModelDefinition() {
		return tinted() || shownModel() != null || iconDye() >= 0;
	}

	/** The model the pack shows for this look: a set's head for its helmet (written by {@code tools/armor.py}), otherwise {@link #model}. */
	public @Nullable String shownModel() {
		String head = headModel();
		return head != null ? head : model;
	}

	/**
	 * The colour a chestplate, leggings or boots show in the inventory, where they are the vanilla leather piece dyed that colour:
	 * the set's own colour from {@code armor_colours.json}, or the piece's dye when it has a model of its own. -1 when the piece
	 * keeps its look as it is.
	 */
	public int iconDye() {
		String piece = piece();
		if (piece == null || piece.equals("helmet")) {
			return -1;
		}
		Integer own = worn == null ? null : COLOURS.get().get(worn);
		if (own != null) {
			return own;
		}
		return armorColor >= 0 && model != null ? armorColor : -1;
	}

	/** A helmet with worn textures is worn as its set's head: a model the client draws on the wearer's head. */
	public @Nullable String headModel() {
		return worn != null && "helmet".equals(piece()) && hasModel("head/" + worn) ? "head/" + worn : null;
	}

	/** helmet, chestplate, leggings or boots, from the base item; null for anything else. */
	@Nullable String piece() {
		String path = BuiltInRegistries.ITEM.getKey(base).getPath();
		for (String piece : PIECES) {
			if (path.endsWith("_" + piece)) {
				return piece;
			}
		}
		return null;
	}

	/** The equipment asset a piece is worn with: the set's own, or the vanilla material that takes the dyed colour. */
	public ResourceKey<EquipmentAsset> wornAsset() {
		if (armor == null) {
			throw new IllegalStateException("not armor");
		}
		return worn != null ? ResourceKey.create(EquipmentAssets.ROOT_ID, Ids.of(worn)) : armor.asset();
	}

	/** Whether {@code tools/models.py} or {@code tools/armor.py} has written a model of this name. Asked often, so remembered. */
	static boolean hasModel(String name) {
		return MODELS.computeIfAbsent(name, key -> Look.class.getResource("/assets/civilcraft/models/item/" + key + ".json") != null);
	}

	/** Problems that would only show up as a broken texture in game. */
	void validate(String itemId) {
		if (needsModelDefinition() && base instanceof BlockItem) {
			throw new IllegalStateException(itemId + ": a tint or custom model needs a flat vanilla item as its base, not a block item");
		}
		if (tinted() && model != null && model.startsWith("flat/")) {
			throw new IllegalStateException(itemId + ": a flat icon from tools/flat.py is drawn in its own colours, so it takes no tint");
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
		if (worn != null && armor == null) {
			throw new IllegalStateException(itemId + ": only armor can have worn textures");
		}
		if (winged) {
			if (worn == null || !BuiltInRegistries.ITEM.getKey(base).getPath().endsWith("_chestplate")) {
				throw new IllegalStateException(itemId + ": wings need worn textures on a chestplate");
			}
			String path = "assets/civilcraft/textures/entity/equipment/wings/" + worn + ".png";
			if (Look.class.getResource("/" + path) == null) {
				throw new IllegalStateException(itemId + ": missing wing texture " + path);
			}
		}
		if (worn != null) {
			for (String layer : WORN_LAYERS) {
				String path = "assets/civilcraft/textures/entity/equipment/" + layer + "/" + worn + ".png";
				if (Look.class.getResource("/" + path) == null) {
					throw new IllegalStateException(itemId + ": missing worn texture " + path);
				}
			}
		}
	}
}
