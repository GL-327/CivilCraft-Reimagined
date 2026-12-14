package com.civilcraft.core.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProfileTest {
	static class Wallet {
		long coins = 25;
	}

	static class Skills {
		int level = 1;
	}

	static final ProfileKey<Wallet> WALLET = ProfileKey.of("test_wallet", Wallet.class, Wallet::new);
	static final ProfileKey<Skills> SKILLS = ProfileKey.of("test_skills", Skills.class, Skills::new);

	@TempDir
	Path dir;

	private final UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

	@Test
	void missingFileGivesFreshComponents() {
		Profile profile = Profile.read(id, dir.resolve("p.json"));
		assertEquals(25, profile.get(WALLET).coins);
		assertSame(profile.get(WALLET), profile.get(WALLET));
		assertTrue(profile.isDirty());
	}

	@Test
	void componentsRoundTrip() throws IOException {
		Path file = dir.resolve("p.json");
		Profile profile = Profile.read(id, file);
		profile.setName("Ada");
		profile.get(WALLET).coins = 900;
		profile.get(SKILLS).level = 12;
		profile.write(file);
		assertFalse(profile.isDirty());

		Profile loaded = Profile.read(id, file);
		assertFalse(loaded.isDirty());
		assertEquals("Ada", loaded.name());
		assertEquals(900, loaded.get(WALLET).coins);
		assertEquals(12, loaded.get(SKILLS).level);
	}

	@Test
	void unclaimedMembersSurviveASave() throws IOException {
		Path file = dir.resolve("p.json");
		Files.writeString(file, "{\"_name\":\"Ada\",\"test_wallet\":{\"coins\":5},\"old_feature\":{\"x\":[1,2,3]}}");
		Profile profile = Profile.read(id, file);
		profile.get(WALLET).coins = 6;
		profile.markDirty();
		profile.write(file);

		JsonObject saved = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
		assertEquals(6, saved.getAsJsonObject("test_wallet").get("coins").getAsLong());
		assertEquals("[1,2,3]", saved.getAsJsonObject("old_feature").get("x").toString());
		assertEquals("Ada", saved.get("_name").getAsString());
	}

	@Test
	void untouchedComponentsKeepTheirSavedJson() throws IOException {
		Path file = dir.resolve("p.json");
		Files.writeString(file, "{\"test_skills\":{\"level\":9,\"future\":true}}");
		Profile profile = Profile.read(id, file);
		profile.get(WALLET);
		profile.write(file);

		JsonObject saved = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
		assertTrue(saved.getAsJsonObject("test_skills").get("future").getAsBoolean());
	}

	@Test
	void brokenFileIsSetAside() throws IOException {
		Path file = dir.resolve("p.json");
		Files.writeString(file, "not json at all");
		Profile profile = Profile.read(id, file);
		assertEquals(25, profile.get(WALLET).coins);
		assertFalse(Files.exists(file));
		try (var files = Files.list(dir)) {
			assertTrue(files.anyMatch(p -> p.getFileName().toString().startsWith("p.json.broken-")));
		}
	}

	@Test
	void nameDefaultsToTheIdUntilKnown() {
		assertEquals(id.toString(), Profile.read(id, dir.resolve("none.json")).name());
	}

	@Test
	void keyNamesAreValidated() {
		assertThrows(IllegalArgumentException.class, () -> ProfileKey.of("_hidden", Wallet.class, Wallet::new));
		assertThrows(IllegalStateException.class, () -> ProfileKey.of("test_wallet", Wallet.class, Wallet::new));
	}

	/** One unreadable part starts over, the rest of the file is untouched and the old value is kept beside it. */
	@Test
	void anUnreadablePartDoesNotTakeTheRestWithIt() throws IOException {
		Path file = dir.resolve("p.json");
		Files.writeString(file, "{\"test_wallet\": 5, \"test_skills\": {\"level\": 7}}");
		Profile profile = Profile.read(id, file);
		assertEquals(25, profile.get(WALLET).coins);
		assertEquals(7, profile.get(SKILLS).level);
		profile.write(file);
		assertTrue(Files.readString(file).contains("test_wallet_unreadable"));
	}
}
