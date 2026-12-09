package com.civilcraft.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigTest {
	@Test
	void aReloadWithoutAFileKeepsTheRunningValues(@TempDir Path folder) throws Exception {
		Path file = folder.resolve("civilcraft.json");
		try {
			// A start without a file begins from the defaults and writes them out.
			assertTrue(Config.load(file, true));
			assertTrue(Files.exists(file));
			assertEquals("M.I.C.A", Config.get().assistantName);
			Config.get().assistantName = "Vera";
			Files.delete(file);
			// A reload after the file was deleted by mistake must not reset every setting.
			assertTrue(Config.load(file, false));
			assertEquals("Vera", Config.get().assistantName);
			assertTrue(Files.readString(file).contains("Vera"));
			// A reload of a broken file keeps the old values and leaves the file where it is.
			Files.writeString(file, "{ not json");
			assertFalse(Config.load(file, false));
			assertEquals("Vera", Config.get().assistantName);
			assertTrue(Files.exists(file));
		} finally {
			// The config is shared by every test: put the defaults back.
			Config.load(folder.resolve("fresh.json"), true);
		}
		assertEquals("M.I.C.A", Config.get().assistantName);
	}

	@Test
	void sheMayRoamAndCrossTheHotbarUnlessTheConfigSaysOtherwise(@TempDir Path folder) throws Exception {
		Path file = folder.resolve("civilcraft.json");
		try {
			assertTrue(Config.load(file, true));
			assertEquals(60, Config.get().assistantRoam);
			assertTrue(Config.get().assistantCrossHotbar);
			assertTrue(Config.get().assistantStaffWardrobe);
			String written = Files.readString(file);
			assertTrue(written.contains("assistantRoam") && written.contains("assistantCrossHotbar"));
			Files.writeString(file, "{\"assistantRoam\": 0, \"assistantCrossHotbar\": false}");
			assertTrue(Config.load(file, false));
			assertEquals(0, Config.get().assistantRoam);
			assertFalse(Config.get().assistantCrossHotbar);
			// Too far and she would walk off the screen; less than nothing is nothing.
			Files.writeString(file, "{\"assistantRoam\": 5000}");
			assertTrue(Config.load(file, false));
			assertEquals(Config.MAX_ROAM, Config.get().assistantRoam);
			Files.writeString(file, "{\"assistantRoam\": -3}");
			assertTrue(Config.load(file, false));
			assertEquals(0, Config.get().assistantRoam);
		} finally {
			Config.load(folder.resolve("fresh.json"), true);
		}
		assertEquals(60, Config.get().assistantRoam);
	}

	@Test
	void herNewHabitsAreOnUnlessTheConfigSaysOtherwise(@TempDir Path folder) throws Exception {
		Path file = folder.resolve("civilcraft.json");
		try {
			assertTrue(Config.load(file, true));
			Config config = Config.get();
			assertTrue(config.assistantGrudge && config.assistantCheer && config.assistantWelcome);
			assertTrue(config.assistantDrius && config.assistantBedtime && config.assistantWeather);
			String written = Files.readString(file);
			for (String name : new String[] {"assistantGrudge", "assistantCheer", "assistantWelcome", "assistantDrius", "assistantBedtime", "assistantWeather"}) {
				assertTrue(written.contains(name), name);
			}
			Files.writeString(file, "{\"assistantGrudge\": false, \"assistantCheer\": false, \"assistantWelcome\": false, "
				+ "\"assistantDrius\": false, \"assistantBedtime\": false, \"assistantWeather\": false}");
			assertTrue(Config.load(file, false));
			config = Config.get();
			assertFalse(config.assistantGrudge || config.assistantCheer || config.assistantWelcome);
			assertFalse(config.assistantDrius || config.assistantBedtime || config.assistantWeather);
		} finally {
			Config.load(folder.resolve("fresh.json"), true);
		}
		assertTrue(Config.get().assistantWeather);
	}

	@Test
	void herLatestHabitsAreOnUnlessTheConfigSaysOtherwise(@TempDir Path folder) throws Exception {
		Path file = folder.resolve("civilcraft.json");
		try {
			assertTrue(Config.load(file, true));
			Config config = Config.get();
			assertTrue(config.assistantPace && config.assistantDread && config.assistantTown && config.assistantWayHome);
			String written = Files.readString(file);
			for (String name : new String[] {"assistantPace", "assistantDread", "assistantTown", "assistantWayHome"}) {
				assertTrue(written.contains(name), name);
			}
			Files.writeString(file, "{\"assistantPace\": false, \"assistantDread\": false, \"assistantTown\": false, \"assistantWayHome\": false}");
			assertTrue(Config.load(file, false));
			config = Config.get();
			assertFalse(config.assistantPace || config.assistantDread || config.assistantTown || config.assistantWayHome);
		} finally {
			Config.load(folder.resolve("fresh.json"), true);
		}
		assertTrue(Config.get().assistantWayHome);
	}

	@Test
	void herFeelingTheWorldAndHerWordsAboutItAreOnUnlessTheConfigSaysOtherwise(@TempDir Path folder) throws Exception {
		Path file = folder.resolve("civilcraft.json");
		try {
			assertTrue(Config.load(file, true));
			Config config = Config.get();
			assertTrue(config.assistantElements && config.assistantElementLines);
			String written = Files.readString(file);
			for (String name : new String[] {"assistantElements", "assistantElementLines"}) {
				assertTrue(written.contains(name), name);
			}
			Files.writeString(file, "{\"assistantElements\": false, \"assistantElementLines\": false}");
			assertTrue(Config.load(file, false));
			config = Config.get();
			assertFalse(config.assistantElements || config.assistantElementLines);
			// A file from before they were added has them on.
			Files.writeString(file, "{\"assistantRoam\": 30}");
			assertTrue(Config.load(file, false));
			assertTrue(Config.get().assistantElements && Config.get().assistantElementLines);
		} finally {
			Config.load(folder.resolve("fresh.json"), true);
		}
		assertTrue(Config.get().assistantElements);
	}

	@Test
	void herBondAndHerNoticingOthersAreOnUnlessTheConfigSaysOtherwise(@TempDir Path folder) throws Exception {
		Path file = folder.resolve("civilcraft.json");
		try {
			assertTrue(Config.load(file, true));
			Config config = Config.get();
			assertTrue(config.assistantBond && config.assistantNotice);
			String written = Files.readString(file);
			for (String name : new String[] {"assistantBond", "assistantNotice"}) {
				assertTrue(written.contains(name), name);
			}
			Files.writeString(file, "{\"assistantBond\": false, \"assistantNotice\": false}");
			assertTrue(Config.load(file, false));
			config = Config.get();
			assertFalse(config.assistantBond || config.assistantNotice);
		} finally {
			Config.load(folder.resolve("fresh.json"), true);
		}
		assertTrue(Config.get().assistantBond && Config.get().assistantNotice);
	}

	@Test
	void herWardrobeAndHerPersonalityHaveDefaultsSoOldFilesLoad(@TempDir Path folder) throws Exception {
		Path file = folder.resolve("civilcraft.json");
		try {
			// A file from before these settings were added.
			Files.writeString(file, "{\"assistantRoam\": 30}");
			assertTrue(Config.load(file, true));
			Config config = Config.get();
			assertTrue(config.assistantSkirtLift);
			assertTrue(config.assistantWardrobe.isEmpty());
			assertEquals("default", config.assistantPersonality);
			assertEquals("", config.assistantPersonalityNote);
			String written = Files.readString(file);
			for (String name : new String[] {"assistantWardrobe", "assistantSkirtLift", "assistantPersonality", "assistantPersonalityNote"}) {
				assertTrue(written.contains(name), name);
			}
			// What a command sets is saved and read back.
			config.assistantWardrobe.put("tube", "off");
			config.assistantSkirtLift = false;
			config.assistantPersonality = "shy";
			config.assistantPersonalityNote = "She likes cats.";
			assertTrue(Config.save(file));
			assertTrue(Config.load(file, false));
			config = Config.get();
			assertEquals("off", config.assistantWardrobe.get("tube"));
			assertFalse(config.assistantSkirtLift);
			assertEquals("shy", config.assistantPersonality);
			assertEquals("She likes cats.", config.assistantPersonalityNote);
			// A file that wrote null for them reads as having none.
			Files.writeString(file, "{\"assistantWardrobe\": null, \"assistantPersonality\": null, \"assistantPersonalityNote\": null}");
			assertTrue(Config.load(file, false));
			config = Config.get();
			assertTrue(config.assistantWardrobe.isEmpty());
			assertEquals("default", config.assistantPersonality);
			assertEquals("", config.assistantPersonalityNote);
		} finally {
			Config.load(folder.resolve("fresh.json"), true);
		}
		assertTrue(Config.get().assistantSkirtLift);
	}

	@Test
	void aFileFromBeforeSheWasRenamedIsBroughtUpToHerNewName(@TempDir Path folder) throws Exception {
		Path file = folder.resolve("civilcraft.json");
		try {
			Files.writeString(file, "{\"assistantName\": \"Cara\"}");
			assertTrue(Config.load(file, true));
			assertEquals("M.I.C.A", Config.get().assistantName);
			assertEquals("MFLUX Intelligence & Coordination Assistant", Config.get().assistantTitle);
			// A name an owner chose themself is theirs to keep.
			Files.writeString(file, "{\"assistantName\": \"Vera\"}");
			assertTrue(Config.load(file, true));
			assertEquals("Vera", Config.get().assistantName);
		} finally {
			Config.load(folder.resolve("fresh.json"), true);
		}
	}
}
