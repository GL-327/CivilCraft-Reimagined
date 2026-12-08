package com.civilcraft.core.text;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Player-facing strings follow the writing rules: no em dashes and no Oxford commas. */
class StyleTest {
	private static final Pattern OXFORD = Pattern.compile(", [^,.;:\"]{1,40}, (and|or) ");
	private static final String EM_DASH = "\u2014";

	@Test
	void stringLiteralsFollowTheWritingRules() throws IOException {
		List<String> problems = new ArrayList<>();
		try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
			for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
				for (String literal : literals(Files.readString(file))) {
					if (literal.contains(EM_DASH) || OXFORD.matcher(literal).find()) {
						problems.add(file + ": " + literal);
					}
				}
			}
		}
		assertTrue(problems.isEmpty(), String.join("\n", problems));
	}

	/** The contents of every string literal and text block, skipping comments and char literals. */
	static List<String> literals(String source) {
		List<String> out = new ArrayList<>();
		int i = 0;
		int n = source.length();
		while (i < n) {
			char c = source.charAt(i);
			if (source.startsWith("//", i)) {
				while (i < n && source.charAt(i) != '\n') {
					i++;
				}
			} else if (source.startsWith("/*", i)) {
				int end = source.indexOf("*/", i + 2);
				i = end < 0 ? n : end + 2;
			} else if (source.startsWith("\"\"\"", i)) {
				int end = source.indexOf("\"\"\"", i + 3);
				end = end < 0 ? n : end;
				out.add(source.substring(i + 3, end));
				i = end + 3;
			} else if (c == '"') {
				StringBuilder text = new StringBuilder();
				i++;
				while (i < n && source.charAt(i) != '"' && source.charAt(i) != '\n') {
					if (source.charAt(i) == '\\' && i + 1 < n) {
						i++;
					}
					text.append(source.charAt(i));
					i++;
				}
				out.add(text.toString());
				i++;
			} else if (c == '\'') {
				i++;
				while (i < n && source.charAt(i) != '\'' && source.charAt(i) != '\n') {
					i += source.charAt(i) == '\\' ? 2 : 1;
				}
				i++;
			} else {
				i++;
			}
		}
		return out;
	}

	@Test
	void theScannerSeesThroughComments() {
		assertTrue(literals("// \"a, b, and c\"\nString s = \"ok\"; char q = '\"';").equals(List.of("ok")));
		assertTrue(OXFORD.matcher("mine, farm, and log").find());
		assertTrue(!OXFORD.matcher("mine, farm and log").find());
	}
}
