package com.civilcraft.world.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The structures must not be the same build twice: not in their blocks and ops, not in their footprint, not in their palette. */
class SpecsAreDistinctTest {
	private static final Path FOLDER = Path.of("structures");

	private static List<Path> files() throws IOException {
		try (Stream<Path> stream = Files.list(FOLDER)) {
			return stream.filter(path -> path.getFileName().toString().endsWith(".json")).sorted().toList();
		}
	}

	private static JsonObject read(Path path) throws IOException {
		return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
	}

	/** The palette with its keys in order, then the ops as written. */
	private static String canonical(JsonObject spec) {
		TreeMap<String, String> palette = new TreeMap<>();
		for (Map.Entry<String, JsonElement> entry : spec.getAsJsonObject("palette").entrySet()) {
			palette.put(entry.getKey(), entry.getValue().getAsString());
		}
		return palette + "|" + spec.getAsJsonArray("ops");
	}

	private static String sha256(String text) throws NoSuchAlgorithmException {
		return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
	}

	private static String blocks(JsonObject spec) {
		TreeSet<String> blocks = new TreeSet<>();
		for (JsonElement value : spec.getAsJsonObject("palette").asMap().values()) {
			String id = value.getAsString();
			blocks.add(id.contains(":") ? id : "minecraft:" + id);
		}
		return String.join(",", blocks);
	}

	@Test
	void everySpecIsFound() throws IOException {
		int sites = 0;
		StringBuilder copies = new StringBuilder();
		try (Stream<Path> sources = Files.walk(Path.of("src/main/java/com/civilcraft/world/copies"))) {
			for (Path source : sources.filter(path -> path.toString().endsWith(".java")).toList()) {
				copies.append(Files.readString(source, StandardCharsets.UTF_8));
			}
		}
		for (Path path : files()) {
			// A spec with a boss in it is an arena. A fight puts it down, so it is not a site to be found.
			// The Capitol specs are laid by the Capitol command, so they are not wild sites either.
			// What stands in another copy is named in that copy's own file.
			if (read(path).has("copy")) {
				String name = path.getFileName().toString().replace(".json", "");
				assertTrue(copies.indexOf('"' + name + '"') >= 0, name + " stands in no copy");
				continue;
			}
			if (read(path).has("boss") || path.getFileName().toString().startsWith("capitol_")) {
				continue;
			}
			sites++;
			String id = path.getFileName().toString().replace(".json", "");
			assertTrue(Sites.get(id) != null, id + " is not in the site table");
		}
		assertEquals(Sites.all().size(), sites, "the registry and structures/ list different specs");
	}

	@Test
	void noTwoSpecsShareTheirOpsAndPalette() throws Exception {
		Map<String, String> seen = new HashMap<>();
		for (Path path : files()) {
			String hash = sha256(canonical(read(path)));
			String other = seen.put(hash, path.getFileName().toString());
			assertTrue(other == null, path.getFileName() + " is the same build as " + other);
		}
	}

	@Test
	void noTwoSpecsShareAFootprint() throws IOException {
		Map<String, String> seen = new HashMap<>();
		for (Path path : files()) {
			// The copies have far too many for each to have a size of its own. Their ops and their blocks still have to differ.
			if (read(path).has("copy")) {
				continue;
			}
			var size = read(path).getAsJsonArray("size");
			String footprint = size.get(0).getAsInt() + "x" + size.get(2).getAsInt();
			String other = seen.put(footprint, path.getFileName().toString());
			assertTrue(other == null, path.getFileName() + " has the footprint " + footprint + " of " + other);
		}
	}

	@Test
	void noTwoSpecsShareTheirBlocks() throws IOException {
		Map<String, String> seen = new HashMap<>();
		for (Path path : files()) {
			String blocks = blocks(read(path));
			assertFalse(blocks.isEmpty(), path.getFileName() + " has an empty palette");
			String other = seen.put(blocks, path.getFileName().toString());
			assertTrue(other == null, path.getFileName() + " uses the same blocks as " + other);
		}
	}
}
