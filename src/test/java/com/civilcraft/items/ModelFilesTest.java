package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.content.ItemContent;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The hand-made item models: they parse, stay inside the range the client accepts and only use textures vanilla ships. */
class ModelFilesTest {
	private static final Set<String> VANILLA_TEXTURES = new HashSet<>();

	@BeforeAll
	static void register() throws IOException {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
		try (InputStream in = ModelFilesTest.class.getResourceAsStream("/vanilla_model_textures.txt")) {
			assertNotNull(in);
			new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(line -> !line.isBlank()).forEach(VANILLA_TEXTURES::add);
		}
	}

	private static JsonObject read(String model) throws IOException {
		try (InputStream in = ModelFilesTest.class.getResourceAsStream("/assets/civilcraft/models/item/" + model + ".json")) {
			assertNotNull(in, "missing model " + model);
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	@Test
	void everyModelUsedByAnItemIsWellFormed() throws IOException {
		int checked = 0;
		for (CustomItem item : CustomItems.all()) {
			String model = item.look().model();
			if (model == null) {
				continue;
			}
			checked++;
			JsonObject json = read(model);
			JsonArray elements = json.getAsJsonArray("elements");
			assertFalse(elements.isEmpty(), model + " has no elements");
			for (JsonElement element : elements) {
				for (String corner : new String[] {"from", "to"}) {
					for (JsonElement value : element.getAsJsonObject().getAsJsonArray(corner)) {
						double v = value.getAsDouble();
						assertTrue(v >= -16 && v <= 32, model + " has a coordinate outside -16..32: " + v);
					}
				}
			}
			assertTrue(json.has("display") && !json.getAsJsonObject("display").isEmpty(), model + " has no display block");
			for (var texture : json.getAsJsonObject("textures").entrySet()) {
				String path = texture.getValue().getAsString();
				assertTrue(path.startsWith("minecraft:") && VANILLA_TEXTURES.contains(path.substring("minecraft:".length())), model + " uses an unknown texture " + path);
			}
			if (item.kind().isArmor()) {
				assertTrue(json.getAsJsonObject("display").has("head"), model + " is worn but has no head display");
			}
		}
		assertTrue(checked >= 19, "expected the 19 hero models, found " + checked);
	}
}
