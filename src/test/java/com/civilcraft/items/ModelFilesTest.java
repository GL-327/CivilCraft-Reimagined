package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.content.ItemContent;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The hand-made item models: they parse, stay inside the range the client accepts and only use textures vanilla ships or the mod's own material library. */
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

	/** A vanilla block texture the game ships, or a civilcraft texture that exists in the mod's assets (the material library). */
	private static boolean knownTexture(String path) {
		if (path.startsWith("minecraft:")) {
			return VANILLA_TEXTURES.contains(path.substring("minecraft:".length()));
		}
		if (path.startsWith("civilcraft:")) {
			return ModelFilesTest.class.getResource("/assets/civilcraft/textures/" + path.substring("civilcraft:".length()) + ".png") != null;
		}
		return false;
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
				assertTrue(knownTexture(path), model + " uses an unknown texture " + path);
			}
			if (RealItems.wornAsModel(item)) {
				assertTrue(json.getAsJsonObject("display").has("head"), model + " is worn but has no head display");
			}
		}
		assertTrue(checked >= 19, "expected the 19 hero models, found " + checked);
	}

	/** Every model in the folder, used or not, goes through the parser the game reads them with. */
	@Test
	void everyModelFileParsesWithTheClient() throws IOException, URISyntaxException {
		Path folder = Path.of(ModelFilesTest.class.getResource("/assets/civilcraft/models/item").toURI());
		List<Path> files;
		try (Stream<Path> listed = Files.list(folder)) {
			files = listed.filter(file -> file.toString().endsWith(".json")).sorted().toList();
		}
		assertFalse(files.isEmpty());
		for (Path file : files) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				CuboidModel model = assertDoesNotThrow(() -> CuboidModel.fromStream(reader), file.getFileName().toString());
				assertNotNull(model.geometry(), file.getFileName() + " has no elements");
			}
			JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			for (var texture : json.getAsJsonObject("textures").entrySet()) {
				String path = texture.getValue().getAsString();
				assertTrue(knownTexture(path), file.getFileName() + " uses an unknown texture " + path);
			}
			assertTrue(json.has("display") && json.getAsJsonObject("display").has("gui"), file.getFileName() + " has no inventory display");
		}
	}
}
