package com.civilcraft.items;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Ids;
import com.civilcraft.core.data.Json;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import eu.pb4.polymer.resourcepack.api.AssetPaths;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import eu.pb4.polymer.resourcepack.api.ResourcePackBuilder;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;

/**
 * The server resource pack. Models and textures are plain files under {@code assets/civilcraft}, most of them written by the
 * scripts in {@code tools}; the item model definitions (tints, model choice) and equipment assets are generated here from each
 * item's {@link Look}.
 */
public final class Pack {
	private static final int WHITE = 0xFFFFFF;

	private Pack() {
	}

	static void init() {
		PolymerResourcePackUtils.addModAssets(CivilCraft.MOD_ID);
		PolymerResourcePackUtils.markAsRequired();
		PolymerResourcePackUtils.getInstance().setPackDescription("CivilCraft Reimagined");
		PolymerResourcePackUtils.RESOURCE_PACK_CREATION_EVENT.register(Pack::build);
	}

	private static void build(ResourcePackBuilder builder) {
		Set<ArmorLook> armor = EnumSet.noneOf(ArmorLook.class);
		Map<String, ArmorLook> worn = new TreeMap<>();
		Set<String> winged = new TreeSet<>();
		for (CustomItem item : CustomItems.all()) {
			Look look = item.look();
			if (look.needsModelDefinition()) {
				builder.addStringData(AssetPaths.itemAsset(Ids.of(item.id())), itemDefinition(look));
			}
			if (look.worn() != null) {
				worn.putIfAbsent(look.worn(), look.armor());
				if (look.winged()) {
					winged.add(look.worn());
				}
			} else if (look.armor() != null) {
				armor.add(look.armor());
			}
		}
		for (ArmorLook look : armor) {
			builder.addStringData(equipmentPath(look.assetName()), equipmentAsset(look));
		}
		worn.forEach((name, fallback) -> builder.addStringData(equipmentPath(name), wornAsset(name, fallback, winged.contains(name))));
	}

	private static String equipmentPath(String name) {
		return "assets/" + CivilCraft.MOD_ID + "/equipment/" + name + ".json";
	}

	/**
	 * The client item model definition: the vanilla model of the base item (or our own model) with a constant tint.
	 * A tint colours the model's first texture layer, which is how flat vanilla items work. Bows and fishing rods
	 * keep their drawing and casting variants.
	 */
	static String itemDefinition(Look look) {
		JsonObject root = new JsonObject();
		root.add("model", itemModel(look));
		return Json.GSON.toJson(root);
	}

	private static JsonObject itemModel(Look look) {
		int dye = look.iconDye();
		if (dye >= 0) {
			// The vanilla leather piece in the set's colour. Its first layer takes the dye and the overlay stays as it is. A set with
			// worn textures also has its pattern on top, painted by tools/armor_icons.py.
			JsonObject json = new JsonObject();
			json.addProperty("type", "minecraft:model");
			String pattern = look.worn() == null ? null : "armor_icon/" + look.worn() + "_" + look.piece();
			json.addProperty("model", pattern != null && Look.hasModel(pattern) ? Ids.of("item/" + pattern).toString() : "minecraft:item/leather_" + look.piece());
			JsonObject tint = new JsonObject();
			tint.addProperty("type", "minecraft:constant");
			tint.addProperty("value", dye);
			JsonArray tints = new JsonArray();
			tints.add(tint);
			json.add("tints", tints);
			return json;
		}
		if (look.shownModel() != null) {
			JsonObject model = shown(look.shownModel(), look);
			String loaded = look.shownModel() + "_charged";
			if (look.base() != Items.CROSSBOW || !Look.hasModel(loaded)) {
				return model;
			}
			// A crossbow with a second model shows it while a bolt or a rocket is loaded.
			JsonObject select = new JsonObject();
			select.addProperty("type", "minecraft:select");
			select.addProperty("property", "minecraft:charge_type");
			JsonArray charges = new JsonArray();
			charges.add("arrow");
			charges.add("rocket");
			JsonObject charged = new JsonObject();
			charged.add("when", charges);
			charged.add("model", shown(loaded, look));
			JsonArray cases = new JsonArray();
			cases.add(charged);
			select.add("cases", cases);
			select.add("fallback", model);
			return select;
		}
		Identifier base = BuiltInRegistries.ITEM.getKey(look.base());
		if (look.base() == Items.BOW) {
			JsonObject dispatch = new JsonObject();
			dispatch.addProperty("type", "minecraft:range_dispatch");
			dispatch.addProperty("property", "minecraft:use_duration");
			dispatch.addProperty("scale", 0.05);
			JsonArray entries = new JsonArray();
			entries.add(threshold(0.65, plain(variant(base, "_pulling_1"), look)));
			entries.add(threshold(0.9, plain(variant(base, "_pulling_2"), look)));
			dispatch.add("entries", entries);
			dispatch.add("fallback", plain(variant(base, "_pulling_0"), look));
			return condition("minecraft:using_item", dispatch, plain(variant(base, ""), look));
		}
		if (look.base() == Items.FISHING_ROD) {
			return condition("minecraft:fishing_rod/cast", plain(variant(base, "_cast"), look), plain(variant(base, ""), look));
		}
		// A clock and a compass have no one model of their own: the client picks a frame by the time or the heading. Take one frame.
		if (look.base() == Items.CLOCK) {
			return plain(variant(base, "_00"), look);
		}
		if (look.base() == Items.COMPASS || look.base() == Items.RECOVERY_COMPASS) {
			return plain(variant(base, "_16"), look);
		}
		return plain(variant(base, ""), look);
	}

	/** One of our own models, with the holds and the active model of its motion when it has one. */
	private static JsonObject shown(String name, Look look) {
		Motion motion = Motion.of(name);
		return motion == null ? plain(Ids.of("item/" + name), look) : held(motion, look);
	}

	/**
	 * A held model with a motion. In the hands it switches to the active model while its button is held: use while the item is
	 * being used, or attack while the key is down. The attack key is only this client's, so other players' items stay idle.
	 * The inventory, the ground and frames always show the idle model.
	 */
	static JsonObject held(Motion motion, Look look) {
		JsonObject idle = plain(motion.idle(), look);
		if (motion.active() == null) {
			return idle;
		}
		JsonObject active = plain(motion.active(), look);
		JsonObject inHand;
		if (motion.onUse()) {
			inHand = condition("minecraft:using_item", active, idle);
		} else {
			JsonObject keyDown = condition("minecraft:keybind_down", active, idle);
			keyDown.addProperty("keybind", "key.attack");
			inHand = condition("minecraft:view_entity", keyDown, idle);
		}
		JsonArray hands = new JsonArray();
		for (String context : new String[] {"firstperson_righthand", "firstperson_lefthand", "thirdperson_righthand", "thirdperson_lefthand"}) {
			hands.add(context);
		}
		JsonObject when = new JsonObject();
		when.add("when", hands);
		when.add("model", inHand);
		JsonArray cases = new JsonArray();
		cases.add(when);
		JsonObject select = new JsonObject();
		select.addProperty("type", "minecraft:select");
		select.addProperty("property", "minecraft:display_context");
		select.add("cases", cases);
		select.add("fallback", idle);
		return select;
	}

	private static Identifier variant(Identifier base, String suffix) {
		return Identifier.fromNamespaceAndPath(base.getNamespace(), "item/" + base.getPath() + suffix);
	}

	private static JsonObject plain(Identifier model, Look look) {
		JsonObject json = new JsonObject();
		json.addProperty("type", "minecraft:model");
		json.addProperty("model", model.toString());
		if (look.tinted()) {
			JsonObject tint = new JsonObject();
			tint.addProperty("type", "minecraft:constant");
			tint.addProperty("value", look.tint());
			JsonArray tints = new JsonArray();
			tints.add(tint);
			json.add("tints", tints);
		}
		return json;
	}

	private static JsonObject threshold(double threshold, JsonObject model) {
		JsonObject entry = new JsonObject();
		entry.addProperty("threshold", threshold);
		entry.add("model", model);
		return entry;
	}

	private static JsonObject condition(String property, JsonObject onTrue, JsonObject onFalse) {
		JsonObject json = new JsonObject();
		json.addProperty("type", "minecraft:condition");
		json.addProperty("property", property);
		json.add("on_true", onTrue);
		json.add("on_false", onFalse);
		return json;
	}

	/**
	 * A vanilla armor texture that takes the dyed colour of the item, which is how one grey material becomes any
	 * colour. Undyed pieces render as the plain vanilla material.
	 */
	static String equipmentAsset(ArmorLook look) {
		JsonObject layers = new JsonObject();
		for (String type : new String[] {"humanoid", "humanoid_leggings", "humanoid_baby"}) {
			layers.add(type, material(look));
		}
		JsonObject root = new JsonObject();
		root.add("layers", layers);
		return Json.GSON.toJson(root);
	}

	/**
	 * A set's own worn textures, painted by {@code tools/armor.py}: one sheet for the helmet, chestplate and boots and one for the
	 * leggings, both named after the set. Baby mobs use a sheet with another layout that the sets do not paint, so one that picks
	 * a piece up wears the plain material.
	 */
	static String wornAsset(String name, ArmorLook fallback) {
		return wornAsset(name, fallback, false);
	}

	/**
	 * With wings, the set also has a {@code wings} layer. The client's wings layer draws it for any chestplate that has an
	 * equipment asset, not only gliders, so a set can carry a painted wing or cape on the back.
	 */
	static String wornAsset(String name, ArmorLook fallback, boolean wings) {
		JsonObject layers = new JsonObject();
		for (String type : Look.WORN_LAYERS) {
			JsonObject layer = new JsonObject();
			layer.addProperty("texture", Ids.of(name).toString());
			JsonArray list = new JsonArray();
			list.add(layer);
			layers.add(type, list);
		}
		layers.add("humanoid_baby", material(fallback));
		if (wings) {
			JsonObject layer = new JsonObject();
			layer.addProperty("texture", Ids.of(name).toString());
			JsonArray list = new JsonArray();
			list.add(layer);
			layers.add("wings", list);
		}
		JsonObject root = new JsonObject();
		root.add("layers", layers);
		return Json.GSON.toJson(root);
	}

	private static JsonArray material(ArmorLook look) {
		JsonArray list = new JsonArray();
		list.add(layer(look.material(), look == ArmorLook.LEATHER ? ArmorLook.LEATHER_BROWN : WHITE));
		if (look.hasOverlay()) {
			JsonObject overlay = new JsonObject();
			overlay.addProperty("texture", "minecraft:" + look.material() + "_overlay");
			list.add(overlay);
		}
		return list;
	}

	private static JsonObject layer(String texture, int colorWhenUndyed) {
		JsonObject layer = new JsonObject();
		layer.addProperty("texture", "minecraft:" + texture);
		JsonObject dyeable = new JsonObject();
		dyeable.addProperty("color_when_undyed", colorWhenUndyed);
		layer.add("dyeable", dyeable);
		return layer;
	}
}
