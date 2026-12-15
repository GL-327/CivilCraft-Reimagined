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
import java.awt.image.BufferedImage;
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
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * The hand-made item models: they parse, stay inside the range the client accepts and only use textures vanilla ships or the mod's own
 * material library. The flat icons from tools/flat.py are the other kind: a generated item model over one pixel art texture.
 */
class ModelFilesTest {
	private static final Set<String> VANILLA_TEXTURES = new HashSet<>();
	private static final String FLAT = "flat/";
	private static final Set<String> FLAT_PARENTS = Set.of("minecraft:item/generated", "minecraft:item/handheld", "minecraft:item/handheld_rod",
		"minecraft:item/bow");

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
			if (model.startsWith(FLAT)) {
				checkFlat(model, json);
				continue;
			}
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

	/**
	 * A flat icon: a generated item model whose one layer is a civilcraft texture, 16 or 32 square, every pixel fully opaque or fully
	 * clear. No elements: the client builds the thickness from the pixels. Gear takes a vanilla held model built on generated instead.
	 */
	private static void checkFlat(String model, JsonObject json) throws IOException {
		assertTrue(json.has("parent") && FLAT_PARENTS.contains(json.get("parent").getAsString()), model + " is not a generated or held item model");
		assertFalse(json.has("elements"), model + " is flat and has elements");
		JsonObject textures = json.getAsJsonObject("textures");
		assertTrue(textures != null && textures.size() == 1 && textures.has("layer0"), model + " needs exactly one layer, layer0");
		String path = textures.get("layer0").getAsString();
		assertTrue(path.startsWith("civilcraft:") && knownTexture(path), model + " uses an unknown texture " + path);
		BufferedImage image;
		try (InputStream in = ModelFilesTest.class.getResourceAsStream("/assets/civilcraft/textures/" + path.substring("civilcraft:".length()) + ".png")) {
			image = ImageIO.read(in);
		}
		assertNotNull(image, path + " does not read as an image");
		assertTrue(image.getWidth() == image.getHeight() && (image.getWidth() == 16 || image.getWidth() == 32), path + " is not 16 or 32 square");
		boolean painted = false;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				int alpha = image.getRGB(x, y) >>> 24;
				assertTrue(alpha == 0 || alpha == 255, path + " has a half clear pixel at " + x + "," + y);
				painted |= alpha == 255;
			}
		}
		assertTrue(painted, path + " is empty");
	}

	/** Every flat model in its folder, used or not, is a well formed icon. */
	@Test
	void everyFlatIconIsCleanPixelArt() throws IOException, URISyntaxException {
		Path folder = Path.of(ModelFilesTest.class.getResource("/assets/civilcraft/models/item/flat").toURI());
		List<Path> files;
		try (Stream<Path> listed = Files.list(folder)) {
			files = listed.filter(file -> file.toString().endsWith(".json")).sorted().toList();
		}
		assertFalse(files.isEmpty());
		for (Path file : files) {
			String name = file.getFileName().toString();
			checkFlat(FLAT + name.substring(0, name.length() - ".json".length()), JsonParser.parseString(Files.readString(file)).getAsJsonObject());
		}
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
