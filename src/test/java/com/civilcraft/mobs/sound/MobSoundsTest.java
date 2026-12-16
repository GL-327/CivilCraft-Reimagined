package com.civilcraft.mobs.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.mobs.MobType;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Every custom mob has its own ambient, hurt, death and step sounds in the pack, and they only name files the game has. */
class MobSoundsTest {
	private static final String[] KINDS = {"ambient", "hurt", "death", "step"};
	private static JsonObject sounds;
	private static Set<String> vanilla;

	@BeforeAll
	static void load() throws Exception {
		AllMobTypes.load();
		try (InputStream in = MobSoundsTest.class.getResourceAsStream("/assets/civilcraft/sounds.json")) {
			assertTrue(in != null, "assets/civilcraft/sounds.json is missing; run tools/mob_sounds.py");
			sounds = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
		try (InputStream in = MobSoundsTest.class.getResourceAsStream("/vanilla_sound_files.txt")) {
			vanilla = new HashSet<>(List.of(new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\s+")));
		}
		if (System.getenv("DUMP_MOBS") != null) {
			Files.write(Path.of("tools/mob_ids.tsv"), AllMobTypes.rows());
		}
	}

	@Test
	void everyMobTypeHasAllFourEvents() {
		assertTrue(MobType.all().size() >= 250, "the mob types did not load: " + MobType.all().size());
		List<String> missing = new ArrayList<>();
		for (MobType type : MobType.all()) {
			for (String kind : KINDS) {
				String key = "mob." + type.id() + "." + kind;
				if (!sounds.has(key) || sounds.getAsJsonObject(key).getAsJsonArray("sounds").size() < 2) {
					missing.add(key);
				}
			}
		}
		assertTrue(missing.isEmpty(), "no sounds for (dump tools/mob_ids.tsv with DUMP_MOBS=1, then run tools/mob_sounds.py): " + missing);
	}

	@Test
	void everyFileNamedIsOneOfTheGamesOwn() {
		List<String> unknown = new ArrayList<>();
		for (Map.Entry<String, JsonElement> event : sounds.entrySet()) {
			JsonArray list = event.getValue().getAsJsonObject().getAsJsonArray("sounds");
			assertTrue(list.size() >= 2 && list.size() <= 4, event.getKey() + " mixes " + list.size() + " files");
			for (JsonElement sound : list) {
				JsonObject entry = sound.getAsJsonObject();
				String name = entry.get("name").getAsString();
				assertTrue(name.startsWith("minecraft:"), event.getKey() + " names " + name);
				if (!vanilla.contains(name.substring("minecraft:".length()))) {
					unknown.add(event.getKey() + " -> " + name);
				}
				double pitch = entry.get("pitch").getAsDouble();
				assertTrue(pitch >= 0.5 && pitch <= 2.0, event.getKey() + " pitch " + pitch);
			}
		}
		assertTrue(unknown.isEmpty(), "not in the game's sound list: " + unknown);
	}

	@Test
	void noTwoMobsShareASetOfSounds() {
		Map<String, String> seen = new HashMap<>();
		for (Map.Entry<String, JsonElement> event : sounds.entrySet()) {
			String kind = event.getKey().substring(event.getKey().lastIndexOf('.'));
			String other = seen.put(kind + event.getValue(), event.getKey());
			assertEquals(null, other, event.getKey() + " sounds the same as " + other);
		}
	}
}
