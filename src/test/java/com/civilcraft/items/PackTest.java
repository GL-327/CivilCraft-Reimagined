package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.Ids;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.EquipmentAssets;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PackTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	private static JsonObject model(Look look) {
		return JsonParser.parseString(Pack.itemDefinition(look)).getAsJsonObject().getAsJsonObject("model");
	}

	@Test
	void tintedFlatItemUsesTheVanillaModelWithAConstantTint() {
		JsonObject model = model(Look.of(Items.IRON_SWORD).tint(0x4CAF50));
		assertEquals("minecraft:model", model.get("type").getAsString());
		assertEquals("minecraft:item/iron_sword", model.get("model").getAsString());
		JsonObject tint = model.getAsJsonArray("tints").get(0).getAsJsonObject();
		assertEquals("minecraft:constant", tint.get("type").getAsString());
		assertEquals(0x4CAF50, tint.get("value").getAsInt());
	}

	@Test
	void untintedFlatItemNeedsNoDefinition() {
		assertFalse(Look.of(Items.IRON_SWORD).needsModelDefinition());
		assertFalse(Look.of(Items.IRON_SWORD).glint().needsModelDefinition());
		assertTrue(Look.of(Items.IRON_SWORD).tint(1).needsModelDefinition());
	}

	@Test
	void bowKeepsItsDrawingStatesAndTintsEveryOne() {
		JsonObject model = model(Look.of(Items.BOW).tint(0x112233));
		assertEquals("minecraft:condition", model.get("type").getAsString());
		assertEquals("minecraft:using_item", model.get("property").getAsString());
		JsonObject drawing = model.getAsJsonObject("on_true");
		assertEquals("minecraft:range_dispatch", drawing.get("type").getAsString());
		JsonArray entries = drawing.getAsJsonArray("entries");
		assertEquals("minecraft:item/bow_pulling_1", entries.get(0).getAsJsonObject().getAsJsonObject("model").get("model").getAsString());
		assertEquals("minecraft:item/bow_pulling_0", drawing.getAsJsonObject("fallback").get("model").getAsString());
		assertTrue(drawing.getAsJsonObject("fallback").has("tints"));
		assertEquals("minecraft:item/bow", model.getAsJsonObject("on_false").get("model").getAsString());
	}

	@Test
	void fishingRodKeepsItsCastState() {
		JsonObject model = model(Look.of(Items.FISHING_ROD).tint(0x112233));
		assertEquals("minecraft:fishing_rod/cast", model.get("property").getAsString());
		assertEquals("minecraft:item/fishing_rod_cast", model.getAsJsonObject("on_true").get("model").getAsString());
	}

	@Test
	void armorAssetTintsAVanillaTexture() {
		JsonObject layers = JsonParser.parseString(Pack.equipmentAsset(ArmorLook.IRON)).getAsJsonObject().getAsJsonObject("layers");
		JsonObject layer = layers.getAsJsonArray("humanoid").get(0).getAsJsonObject();
		assertEquals("minecraft:iron", layer.get("texture").getAsString());
		assertTrue(layer.has("dyeable"));
		assertTrue(layers.has("humanoid_leggings"));
		assertEquals(2, JsonParser.parseString(Pack.equipmentAsset(ArmorLook.LEATHER)).getAsJsonObject()
			.getAsJsonObject("layers").getAsJsonArray("humanoid").size());
	}

	/** The real client decoders accept what we generate. */
	@Test
	void generatedJsonDecodesWithTheClientCodecs() {
		net.minecraft.client.core.registries.BuiltInClientRegistries.bootStrap();
		for (Look look : new Look[] {Look.of(Items.IRON_SWORD).tint(0x4CAF50), Look.of(Items.BOW).tint(0x123456), Look.of(Items.FISHING_ROD).tint(0xABCDEF)}) {
			var parsed = ClientItem.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Pack.itemDefinition(look)));
			assertTrue(parsed.result().isPresent(), () -> parsed.error().map(error -> error.message()).orElse("") + " for " + look);
		}
		for (ArmorLook armor : ArmorLook.values()) {
			var parsed = EquipmentClientInfo.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Pack.equipmentAsset(armor)));
			assertTrue(parsed.result().isPresent(), () -> parsed.error().map(error -> error.message()).orElse("") + " for " + armor);
		}
	}

	/** A held model with a motion switches to its active model in the hands only, and the client decodes it. */
	@Test
	void heldMotionsSwitchModelsInTheHandsAndDecode() {
		net.minecraft.client.core.registries.BuiltInClientRegistries.bootStrap();
		if (net.minecraft.client.KeyMapping.get("key.attack") == null) {
			new net.minecraft.client.KeyMapping("key.attack", com.mojang.blaze3d.platform.InputConstants.Type.MOUSE, 0,
				net.minecraft.client.KeyMapping.Category.GAMEPLAY);
		}
		Motion drill = Motion.of("coring_drill");
		assertEquals("drill", drill.name());
		assertFalse(drill.onUse());
		JsonObject select = Pack.held(drill, Look.of(Items.NETHERITE_PICKAXE).model("coring_drill"));
		assertEquals("minecraft:display_context", select.get("property").getAsString());
		assertEquals("civilcraft:item/coring_drill", select.getAsJsonObject("fallback").get("model").getAsString());
		JsonObject keyed = select.getAsJsonArray("cases").get(0).getAsJsonObject().getAsJsonObject("model").getAsJsonObject("on_true");
		assertEquals("key.attack", keyed.get("keybind").getAsString());
		assertEquals("civilcraft:item/held/coring_drill_active", keyed.getAsJsonObject("on_true").get("model").getAsString());
		assertTrue(Motion.of("hpebm_mk1").onUse());
		assertEquals("civilcraft:item/held/the_gavel", Motion.of("the_gavel").idle().toString());
		for (String model : new String[] {"coring_drill", "hpebm_mk1", "the_gavel", "kettle_axe"}) {
			Look look = Look.of(Items.STICK).model(model).tint(0x123456);
			var parsed = ClientItem.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Pack.itemDefinition(look)));
			assertTrue(parsed.result().isPresent(), () -> parsed.error().map(error -> error.message()).orElse("") + " for " + model);
		}
	}

	/**
	 * A weapon or tool drawn flat is held like a vanilla sword only when its model comes down from a handheld parent. A flat
	 * model on item/generated is carried like an apple: lying flat and pointing out sideways from the hand.
	 */
	@Test
	void everyFlatWeaponAndToolIsHeldLikeASword() throws java.io.IOException {
		TestItems.reset();
		com.civilcraft.items.content.ItemContent.registerAll();
		java.util.List<String> flat = new java.util.ArrayList<>();
		for (CustomItem item : CustomItems.all()) {
			if (!item.kind().statsWhileHeld()) {
				continue;
			}
			Look look = item.look();
			String model = look.shownModel() != null ? "civilcraft:item/" + look.shownModel()
				: "minecraft:item/" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(look.base()).getPath();
			if (heldFlat(model)) {
				flat.add(item.id() + " (" + model + ")");
			}
		}
		assertTrue(flat.isEmpty(), () -> flat.size() + " held flat like an apple: " + String.join(", ", flat));
	}

	/** Whether the first model up the chain that says how it is held in the right hand is item/generated. */
	private static boolean heldFlat(String model) throws java.io.IOException {
		while (model != null) {
			Identifier id = Identifier.parse(model);
			if (id.equals(Identifier.withDefaultNamespace("item/generated"))) {
				return true;
			}
			try (var in = PackTest.class.getResourceAsStream("/assets/" + id.getNamespace() + "/models/" + id.getPath() + ".json")) {
				if (in == null) {
					return false;
				}
				JsonObject json = JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
				if (json.has("elements") || json.has("display") && json.getAsJsonObject("display").has("thirdperson_righthand")) {
					return false;
				}
				model = json.has("parent") ? json.get("parent").getAsString() : null;
			}
		}
		return false;
	}

	/** Every model a motion names exists, and every child under held/ has a parent and textures that exist. */
	@Test
	void everyMotionModelExists() throws java.io.IOException {
		for (CustomItem item : CustomItems.all()) {
			Motion motion = Motion.of(item.look().shownModel());
			if (motion == null) {
				continue;
			}
			for (var model : motion.active() == null ? java.util.List.of(motion.idle()) : java.util.List.of(motion.idle(), motion.active())) {
				String path = "/assets/civilcraft/models/" + model.getPath() + ".json";
				try (var in = PackTest.class.getResourceAsStream(path)) {
					assertTrue(in != null, path + " is missing for " + item.id());
					JsonObject json = JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
					if (json.has("parent")) {
						String parent = json.get("parent").getAsString().substring("civilcraft:".length());
						assertTrue(PackTest.class.getResource("/assets/civilcraft/models/" + parent + ".json") != null, path + " has no parent " + parent);
					}
					if (json.has("textures")) {
						for (var texture : json.getAsJsonObject("textures").entrySet()) {
							String name = texture.getValue().getAsString().substring("civilcraft:".length());
							assertTrue(PackTest.class.getResource("/assets/civilcraft/textures/" + name + ".png") != null, path + " uses a missing " + name);
						}
					}
				}
			}
		}
	}

	@Test
	void aSetWithItsOwnTexturesWearsThemAndBabiesKeepTheMaterial() {
		JsonObject layers = JsonParser.parseString(Pack.wornAsset("leafwrap", ArmorLook.LEATHER)).getAsJsonObject().getAsJsonObject("layers");
		for (String type : Look.WORN_LAYERS) {
			JsonArray list = layers.getAsJsonArray(type);
			assertEquals(1, list.size(), type);
			assertEquals("civilcraft:leafwrap", list.get(0).getAsJsonObject().get("texture").getAsString());
			assertFalse(list.get(0).getAsJsonObject().has("dyeable"), "painted textures are not dyed");
		}
		JsonArray baby = layers.getAsJsonArray("humanoid_baby");
		assertEquals("minecraft:leather", baby.get(0).getAsJsonObject().get("texture").getAsString());
		assertEquals(2, baby.size());
		for (ArmorLook fallback : ArmorLook.values()) {
			var parsed = EquipmentClientInfo.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Pack.wornAsset("leafwrap", fallback)));
			assertTrue(parsed.result().isPresent(), () -> parsed.error().map(error -> error.message()).orElse("") + " for " + fallback);
		}
	}

	@Test
	void aLookIsWornWithItsOwnAssetOrTheTintedMaterial() {
		Look plain = Look.of(Items.IRON_HELMET).armor(ArmorLook.IRON);
		assertEquals(ArmorLook.IRON.asset(), plain.wornAsset());
		assertEquals(ResourceKey.create(EquipmentAssets.ROOT_ID, Ids.of("leafwrap")), plain.worn("leafwrap").wornAsset());
		// The material stays, because it is what a client without the pack is shown.
		assertEquals(ArmorLook.IRON, plain.worn("leafwrap").armor());
		assertEquals("leafwrap", plain.worn("leafwrap").trim("coast", "gold").glint().model("leafwrap_helmet").tint(1).worn());
	}

	@Test
	void aSetOnlyGetsAWingsLayerWhenAskedAndTheClientAcceptsIt() {
		JsonObject plain = JsonParser.parseString(Pack.wornAsset("leafwrap", ArmorLook.LEATHER)).getAsJsonObject().getAsJsonObject("layers");
		assertFalse(plain.has("wings"));
		String json = Pack.wornAsset("leafwrap", ArmorLook.LEATHER, true);
		JsonArray wings = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("layers").getAsJsonArray("wings");
		assertEquals("civilcraft:leafwrap", wings.get(0).getAsJsonObject().get("texture").getAsString());
		var parsed = EquipmentClientInfo.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
		assertTrue(parsed.result().isPresent(), () -> parsed.error().map(error -> error.message()).orElse(""));
		assertTrue(Look.of(Items.IRON_CHESTPLATE).armor(ArmorLook.IRON).worn("leafwrap").wings().winged());
	}
}
