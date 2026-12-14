package com.civilcraft.core.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonStoreTest {
	static class Data {
		int count;
		String label = "fresh";
		List<String> names = new ArrayList<>();
	}

	static class World {
		UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
		BlockPos pos = new BlockPos(1, -64, 300);
		Identifier item = Identifier.parse("civilcraft:coin");
		ResourceKey<Level> level = Level.NETHER;
	}

	@TempDir
	Path dir;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private JsonStore<Data> store() {
		return new JsonStore<>("data.json", Data.class, Data::new);
	}

	private List<String> files() throws IOException {
		try (Stream<Path> stream = Files.list(dir)) {
			return stream.map(p -> p.getFileName().toString()).sorted().toList();
		}
	}

	@Test
	void getBeforeLoadFails() {
		assertThrows(IllegalStateException.class, () -> store().get());
	}

	@Test
	void roundTrip() throws IOException {
		JsonStore<Data> first = store();
		first.load(dir);
		assertEquals("fresh", first.get().label);
		first.get().count = 7;
		first.get().names.add("Ada");
		first.markDirty();
		first.save();

		JsonStore<Data> second = store();
		second.load(dir);
		assertEquals(7, second.get().count);
		assertEquals(List.of("Ada"), second.get().names);
		assertEquals(List.of("data.json"), files());
	}

	@Test
	void saveWritesOnlyWhenDirty() throws IOException {
		JsonStore<Data> first = store();
		first.load(dir);
		first.save();
		Files.delete(dir.resolve("data.json"));
		first.save();
		assertFalse(Files.exists(dir.resolve("data.json")));
		first.markDirty();
		first.save();
		assertTrue(Files.exists(dir.resolve("data.json")));
	}

	@Test
	void unknownFieldsAreIgnored() throws IOException {
		Files.writeString(dir.resolve("data.json"), "{\"count\": 3, \"removedFeature\": {\"a\": 1}}");
		JsonStore<Data> loaded = store();
		loaded.load(dir);
		assertEquals(3, loaded.get().count);
	}

	@Test
	void brokenFileIsSetAsideAndReplaced() throws IOException {
		Files.writeString(dir.resolve("data.json"), "{ this is not json");
		JsonStore<Data> loaded = store();
		loaded.load(dir);
		assertEquals("fresh", loaded.get().label);
		List<String> files = files();
		assertEquals(1, files.size());
		assertTrue(files.get(0).startsWith("data.json.broken-"), files.toString());
		loaded.save();
		assertEquals(2, files().size());
		assertTrue(Files.readString(dir.resolve("data.json")).contains("\"label\""));
	}

	@Test
	void emptyFileIsTreatedAsBroken() throws IOException {
		Files.writeString(dir.resolve("data.json"), "");
		JsonStore<Data> loaded = store();
		loaded.load(dir);
		assertEquals("fresh", loaded.get().label);
		assertTrue(files().get(0).startsWith("data.json.broken-"));
	}

	@Test
	void adaptersWriteWorldTypesAsPlainStrings() {
		String json = Json.GSON.toJson(new World());
		assertTrue(json.contains("\"123e4567-e89b-12d3-a456-426614174000\""), json);
		assertTrue(json.contains("\"1,-64,300\""), json);
		assertTrue(json.contains("\"civilcraft:coin\""), json);
		assertTrue(json.contains("\"minecraft:the_nether\""), json);

		World back = Json.GSON.fromJson(json, World.class);
		assertEquals(new BlockPos(1, -64, 300), back.pos);
		assertEquals(Identifier.parse("civilcraft:coin"), back.item);
		assertEquals(ResourceKey.create(Registries.DIMENSION, Identifier.parse("minecraft:the_nether")), back.level);
	}

	/** Good JSON with a damaged position in it used to stop the server from starting. */
	@Test
	void aDamagedValueIsSetAsideLikeABrokenFile() throws IOException {
		Files.writeString(dir.resolve("world.json"), "{\"pos\": \"12 north 4\"}");
		JsonStore<World> loaded = new JsonStore<>("world.json", World.class, World::new);
		loaded.load(dir);
		assertEquals(new BlockPos(1, -64, 300), loaded.get().pos);
		assertTrue(files().get(0).startsWith("world.json.broken-"), files().toString());
	}
}
