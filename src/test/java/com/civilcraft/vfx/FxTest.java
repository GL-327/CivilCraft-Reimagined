package com.civilcraft.vfx;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class FxTest {
	private static final Path ASSETS = Path.of("src/main/resources/assets/civilcraft");

	@Test
	void easingRunsFromZeroToOne() {
		assertEquals(0, FxMath.easeOut(0), 1e-9);
		assertEquals(1, FxMath.easeOut(1), 1e-9);
		assertTrue(FxMath.easeOut(0.5) > 0.5, "fast start");
		assertTrue(FxMath.easeIn(0.5) < 0.5, "slow start");
		assertEquals(1, FxMath.easeOut(7), 1e-9, "clamped");
	}

	@Test
	void dimmingScalesEachChannelAndLightenGoesToWhite() {
		assertEquals(0x804000, FxMath.dim(0xFF8000, 0.5));
		assertEquals(0, FxMath.dim(0xFFFFFF, 0));
		assertEquals(0xFFFFFF, FxMath.dim(0xFFFFFF, 3));
		assertEquals(0xFFFFFF, FxMath.lighten(0x102030, 1));
		assertEquals(0x102030, FxMath.lighten(0x102030, 0));
	}

	@Test
	void pulseStaysInRangeAndRepeats() {
		for (int t = 0; t < 40; t++) {
			double v = FxMath.pulse(t, 12, 0.8, 1.2);
			assertTrue(v >= 0.8 - 1e-9 && v <= 1.2 + 1e-9);
		}
		assertEquals(FxMath.pulse(3, 12, 0, 1), FxMath.pulse(15, 12, 0, 1), 1e-9);
		assertEquals(0.8, FxMath.pulse(0, 12, 0.8, 1.2), 1e-9);
	}

	@Test
	void fanDirectionsAreUnitLengthAndSpreadOut() {
		Set<Long> seen = new HashSet<>();
		for (int i = 0; i < 16; i++) {
			Vec3 d = FxMath.fan(i, 16, true);
			assertEquals(1, d.length(), 1e-9);
			assertTrue(d.y > 0);
			seen.add(Math.round(d.x * 100) * 1000 + Math.round(d.z * 100));
		}
		assertEquals(16, seen.size());
		assertTrue(FxMath.fan(0, 8, false).y > 0 && FxMath.fan(7, 8, false).y < 0);
	}

	@Test
	void alongYTurnsTheLongAxisOntoTheDirection() {
		Quaternionf q = FxMath.alongY(3, 0, 4);
		Vector3f v = q.transform(new Vector3f(0, 1, 0));
		assertEquals(0.6f, v.x, 1e-5f);
		assertEquals(0f, v.y, 1e-5f);
		assertEquals(0.8f, v.z, 1e-5f);
		Vector3f same = FxMath.alongY(0, 0, 0).transform(new Vector3f(0, 1, 0));
		assertEquals(1f, same.y, 1e-6f);
	}

	@Test
	void boltKeepsItsEndsAndIsRepeatable() {
		Vec3 a = new Vec3(1, 2, 3);
		Vec3 b = new Vec3(9, -4, 7);
		List<Vec3> one = FxMath.bolt(a, b, 8, 0.5, 42);
		List<Vec3> two = FxMath.bolt(a, b, 8, 0.5, 42);
		assertEquals(9, one.size());
		assertEquals(a, one.get(0));
		assertEquals(b, one.get(8));
		assertEquals(one, two);
		assertTrue(!one.equals(FxMath.bolt(a, b, 8, 0.5, 43)));
		Vec3 axis = b.subtract(a).normalize();
		for (Vec3 p : one) {
			Vec3 off = p.subtract(a);
			double sideways = off.subtract(axis.scale(off.dot(axis))).length();
			assertTrue(sideways <= 0.5 * Math.sqrt(2) + 1e-9, "within the jitter box");
		}
	}

	@Test
	void verticalBoltsStillGetASideDirection() {
		List<Vec3> v = FxMath.bolt(new Vec3(0, 10, 0), new Vec3(0, 0, 0), 5, 1, 1);
		assertTrue(v.stream().anyMatch(p -> Math.abs(p.x) > 1e-6 || Math.abs(p.z) > 1e-6));
	}

	@Test
	void boltPiecesAreCappedForTheBudget() {
		assertEquals(3, FxMath.boltPieces(0.5));
		assertEquals(12, FxMath.boltPieces(500));
		assertTrue(FxMath.boltPieces(7) > 3);
	}

	@Test
	void staggerStartsAfterTickZeroAndStaysInsideTheSpan() {
		assertEquals(1, FxMath.stagger(0, 10, 20));
		for (int i = 0; i < 10; i++) {
			int s = FxMath.stagger(i, 10, 20);
			assertTrue(s >= 1 && s <= 20);
		}
		assertEquals(1, FxMath.stagger(3, 5, 0));
	}

	@Test
	void everyListedSpriteHasATextureModelAndItemDefinition() {
		for (String name : Fx.SPRITES) {
			assertTrue(Files.exists(ASSETS.resolve("textures/item/fx/" + name + ".png")), name + " texture");
			assertTrue(Files.exists(ASSETS.resolve("models/item/fx/" + name + ".json")), name + " model");
			assertTrue(Files.exists(ASSETS.resolve("items/fx/" + name + ".json")), name + " item");
		}
		for (String name : Fx.MESHES) {
			assertTrue(Files.exists(ASSETS.resolve("models/item/fx/" + name + ".json")), name + " model");
			assertTrue(Files.exists(ASSETS.resolve("items/fx/" + name + ".json")), name + " item");
		}
		assertTrue(Fx.SPRITES.size() >= 40);
	}

	@Test
	void noTextureIsUnlisted() throws IOException {
		Set<String> listed = new HashSet<>(Fx.SPRITES);
		try (Stream<Path> files = Files.list(ASSETS.resolve("textures/item/fx"))) {
			for (Path file : files.toList()) {
				String n = file.getFileName().toString();
				if (n.endsWith(".png")) {
					assertTrue(listed.contains(n.substring(0, n.length() - 4)), n + " is not in Fx.SPRITES");
				}
			}
		}
	}

	@Test
	void everyFxModelParsesWithTheClientAndItemsAreTinted() throws IOException {
		int checked = 0;
		try (Stream<Path> files = Files.list(ASSETS.resolve("models/item/fx"))) {
			for (Path file : files.filter(f -> f.toString().endsWith(".json")).sorted().toList()) {
				try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
					CuboidModel model = assertDoesNotThrow(() -> CuboidModel.fromStream(reader), file.getFileName().toString());
					assertNotNull(model.geometry(), file.getFileName() + " has no elements");
				}
				checked++;
			}
		}
		assertTrue(checked >= Fx.SPRITES.size() + Fx.MESHES.size());
		try (Stream<Path> files = Files.list(ASSETS.resolve("items/fx"))) {
			for (Path file : files.toList()) {
				JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonObject("model");
				assertEquals("minecraft:custom_model_data", json.getAsJsonArray("tints").get(0).getAsJsonObject().get("type").getAsString());
				String model = json.get("model").getAsString();
				assertTrue(Files.exists(ASSETS.resolve("models/" + model.substring("civilcraft:".length()) + ".json")), model);
			}
		}
	}

	@Test
	void animatedStripsAreWholeFramesWithMetadata() throws IOException {
		for (String name : List.of("flame", "beam_core", "portal_swirl", "aurora", "glitch_blocks", "smoke_puff", "ember", "plume", "motes")) {
			Path png = ASSETS.resolve("textures/item/fx/" + name + ".png");
			assertTrue(Files.exists(Path.of(png + ".mcmeta")), name + " mcmeta");
			var image = javax.imageio.ImageIO.read(png.toFile());
			assertEquals(0, image.getHeight() % image.getWidth(), name + " is a whole number of square frames");
			assertTrue(image.getHeight() > image.getWidth());
		}
	}

	@Test
	void spritesArePixelArtAtNativeSize() throws IOException {
		Set<Integer> steps = Set.of(0, 48, 104, 176, 255);
		for (String name : Fx.SPRITES) {
			var image = javax.imageio.ImageIO.read(ASSETS.resolve("textures/item/fx/" + name + ".png").toFile());
			int w = image.getWidth();
			assertTrue(w == 8 || w == 16 || w == 32, name + " is " + w + " pixels wide");
			for (int y = 0; y < image.getHeight(); y++) {
				for (int x = 0; x < w; x++) {
					int alpha = image.getRGB(x, y) >>> 24;
					assertTrue(steps.contains(alpha), name + " has a soft pixel at " + x + "," + y);
				}
			}
		}
	}

	@Test
	void retiredNamesPointAtLiveSprites() {
		for (var entry : Fx.RETIRED.entrySet()) {
			String to = entry.getValue();
			assertTrue(Fx.SPRITES.contains(to) || Fx.MESHES.contains(to), entry.getKey() + " points at " + to);
			assertFalse(Fx.SPRITES.contains(entry.getKey()) || Fx.MESHES.contains(entry.getKey()), entry.getKey() + " is still live");
		}
	}
}
