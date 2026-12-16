package com.civilcraft.world.copies;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItems;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/**
 * The copies name Minecraft things in plain strings: blocks, items and sounds. A wrong name does nothing and says nothing,
 * so every name written in the kinds is looked up in the game's registries here. A name built with a + is skipped.
 */
class NamesExistTest {
	private static final Path KINDS = Path.of("src/main/java/com/civilcraft/world/copies/kinds");
	private static final Path MODELS = Path.of("src/main/resources/assets/civilcraft/models/block");
	private static final String STRING = "\"((?:[^\"\\\\\\r\\n]|\\\\.)*)\"";
	private static final Pattern LITERAL = Pattern.compile(STRING);
	private static final Pattern CALL_BEFORE = Pattern.compile("(?:^|[^\\w.])((?:\\w+\\.)*\\w+)\\s*\\(\\s*$");
	private static final Pattern SOUND_CALL = Pattern.compile("Acts\\.sound\\(");
	private static final Pattern SOUND_ARRAY = Pattern.compile(",\\s*(\\w+)\\[");

	private enum Kind { BLOCK, ITEM, SOUND }

	private record Miss(String file, int line, String name, String why) {
	}

	private final Map<Kind, Integer> checked = new EnumMap<>(Kind.class);
	private final List<Miss> wrong = new ArrayList<>();
	private int skipped;
	private int unresolvedSounds;

	@Test
	void everyNameInTheKindsExists() throws IOException {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
		for (Kind kind : Kind.values()) {
			checked.put(kind, 0);
		}
		List<Path> files;
		try (Stream<Path> stream = Files.list(KINDS)) {
			files = stream.filter(path -> path.toString().endsWith(".java")).sorted().toList();
		}
		for (Path file : files) {
			scan(file, Files.readString(file, StandardCharsets.UTF_8));
		}
		System.out.println("NamesExistTest checked: blocks " + checked.get(Kind.BLOCK) + ", items " + checked.get(Kind.ITEM)
			+ ", sounds " + checked.get(Kind.SOUND) + "; skipped built from parts " + skipped + "; sound calls with a name in a variable not read "
			+ unresolvedSounds);
		assertTrue(checked.get(Kind.BLOCK) >= 500, "too few block names found: " + checked.get(Kind.BLOCK));
		assertTrue(checked.get(Kind.ITEM) >= 300, "too few item names found: " + checked.get(Kind.ITEM));
		assertTrue(checked.get(Kind.SOUND) >= 50, "too few sound names found: " + checked.get(Kind.SOUND));
		assertTrue(wrong.isEmpty(), () -> wrong.size() + " names do not exist:\n" + String.join("\n", wrong.stream()
			.map(miss -> miss.file() + ", line " + miss.line() + ": \"" + miss.name() + "\" (" + miss.why() + ")")
			.toList()));
	}

	private void scan(Path file, String text) {
		String name = file.getFileName().toString();
		Matcher literal = LITERAL.matcher(text);
		while (literal.find()) {
			String before = text.substring(Math.max(0, literal.start() - 120), literal.start());
			Matcher call = CALL_BEFORE.matcher(before);
			if (!call.find()) {
				continue;
			}
			String callee = call.group(1);
			Kind kind;
			if (callee.equals("b") || callee.endsWith("Blk.of")) {
				kind = Kind.BLOCK;
			} else if (callee.equals("drop") || callee.equals("rare") || callee.endsWith("Loot.drop") || callee.endsWith("Loot.rare")
				|| callee.endsWith("CustomItems.stack")) {
				kind = Kind.ITEM;
			} else {
				continue;
			}
			if (isPartOfConcatenation(text, literal.start(), literal.end())) {
				skipped++;
				continue;
			}
			check(kind, name, lineOf(text, literal.start()), literal.group(1));
		}
		// A sound is a literal in the arguments of Acts.sound, both halves of a ternary included. A variable name is read from an array.
		Set<String> arrays = new HashSet<>();
		Matcher statement = SOUND_CALL.matcher(text);
		while (statement.find()) {
			int open = statement.end();
			int close = text.indexOf(';', open);
			String args = text.substring(open, close);
			boolean hasLiteral = false;
			Matcher each = LITERAL.matcher(args);
			while (each.find()) {
				hasLiteral = true;
				int at = open + each.start();
				if (isPartOfConcatenation(text, at, open + each.end())) {
					skipped++;
				} else {
					check(Kind.SOUND, name, lineOf(text, at), each.group(1));
				}
			}
			Matcher array = SOUND_ARRAY.matcher(args);
			if (!hasLiteral && array.find()) {
				arrays.add(array.group(1));
			} else if (!hasLiteral) {
				unresolvedSounds++;
			}
		}
		for (String array : arrays) {
			Matcher declared = Pattern.compile("String\\[\\]\\s+" + array + "\\s*=\\s*\\{([^}]*)\\}").matcher(text);
			if (!declared.find()) {
				unresolvedSounds++;
				continue;
			}
			Matcher each = LITERAL.matcher(declared.group(1));
			while (each.find()) {
				check(Kind.SOUND, name, lineOf(text, declared.start(1) + each.start()), each.group(1));
			}
		}
	}

	private void check(Kind kind, String file, int line, String name) {
		checked.merge(kind, 1, Integer::sum);
		String why = switch (kind) {
			case BLOCK -> blockProblem(name);
			case ITEM -> itemProblem(name);
			case SOUND -> BuiltInRegistries.SOUND_EVENT.containsKey(Identifier.withDefaultNamespace(name)) ? null : "no such sound";
		};
		if (why != null) {
			wrong.add(new Miss(file, line, name, why));
		}
	}

	/** A block of the mod is a model in the resources; a vanilla one must parse, properties and all. */
	private static String blockProblem(String name) {
		if (name.startsWith("cc:")) {
			String base = name.substring("cc:".length()).split("\\[", 2)[0];
			return Files.exists(MODELS.resolve(base + ".json")) ? null : "no model " + base + ".json";
		}
		String full = name.contains(":") ? name : "minecraft:" + name;
		try {
			BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, full, false);
			return null;
		} catch (CommandSyntaxException error) {
			return error.getMessage();
		}
	}

	private static String itemProblem(String name) {
		if (name.startsWith("minecraft:")) {
			return BuiltInRegistries.ITEM.containsKey(Identifier.parse(name)) ? null : "no such vanilla item";
		}
		if (name.contains(":")) {
			return "not a vanilla or custom item name";
		}
		return CustomItems.find(name) == null ? "no custom item" : null;
	}

	/** A + right before or after the literal means the name is put together from parts. */
	private static boolean isPartOfConcatenation(String text, int start, int end) {
		String before = text.substring(0, start).stripTrailing();
		String after = text.substring(end).stripLeading();
		return before.endsWith("+") || after.startsWith("+");
	}

	private static int lineOf(String text, int index) {
		int line = 1;
		for (int i = 0; i < index; i++) {
			if (text.charAt(i) == '\n') {
				line++;
			}
		}
		return line;
	}
}
