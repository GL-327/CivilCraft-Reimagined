package com.civilcraft.stats.damage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Damage.heal counts in the mod's own health, where a new player has 100. Vanilla's getMaxHealth is 20, so a share of it healed a
 * fifth of what the item said. Shares are taken of Vitals.maxHp.
 */
class HealUnitsTest {
	private static final Pattern WRONG = Pattern.compile("Damage\\.heal\\([^;]*\\.getMaxHealth\\(\\)\\s*\\*");

	@Test
	void noHealTakesItsShareOfTheVanillaHealth() throws IOException {
		try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
			List<String> wrong = files.filter(path -> path.toString().endsWith(".java")).filter(path -> {
				try {
					return WRONG.matcher(Files.readString(path)).find();
				} catch (IOException e) {
					throw new java.io.UncheckedIOException(e);
				}
			}).map(path -> path.getFileName().toString()).toList();
			assertEquals(List.of(), wrong);
		}
	}
}
