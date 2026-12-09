package com.civilcraft.assistant;

import com.civilcraft.core.config.Config;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Who is talking: M.I.C.A in every head, or Drius in the armour. Each has one fixed system prompt, so a model can keep it cached. */
enum Persona {
	MICA("/civilcraft/assistant.txt", "assistant"),
	DRIUS("/civilcraft/drius.txt", "drius");

	private final String resource;
	private final String key;
	private String template;
	/** The prompt as filled in, by name, title, personality and note. Few of them are ever in use, so a model can keep each cached. */
	private final Map<String, String> filled = new HashMap<>();

	Persona(String resource, String key) {
		this.resource = resource;
		this.key = key;
	}

	String key() {
		return key;
	}

	/** The chat prefix: "M.I.C.A » " in her colour, or the armour's blue. */
	String prefix() {
		return this == DRIUS ? "&9Drius &8» &f" : "&d" + Assistant.name() + " &8» &f";
	}

	/** Her system prompt with the server's personality. */
	String system() {
		return system("");
	}

	/**
	 * The same text for every player with this personality. Her name, what it stands for, the personality and the owner's note are
	 * filled in from the config. An empty name, or one that is no personality, gives the server's.
	 */
	synchronized String system(String personality) {
		if (template == null) {
			try (InputStream in = Persona.class.getResourceAsStream(resource)) {
				if (in == null) {
					throw new IOException(resource + " is missing from the jar");
				}
				template = new String(in.readAllBytes(), StandardCharsets.UTF_8);
			} catch (IOException error) {
				throw new IllegalStateException(error);
			}
		}
		Config config = Config.get();
		String manner = Personality.chosen(personality, config.assistantPersonality).text();
		String note = config.assistantPersonalityNote;
		String key = config.assistantName + "|" + config.assistantTitle + "|" + manner + "|" + note;
		if (filled.size() > CACHED) {
			// Only a reload or an admin's change makes new ones: the old ones are of no more use.
			filled.clear();
		}
		return filled.computeIfAbsent(key, k -> fill(template, config.assistantName, config.assistantTitle, manner, note));
	}

	/** How many filled prompts are kept before they are all let go. */
	private static final int CACHED = 16;

	static String fill(String template, String name) {
		return fill(template, name, "");
	}

	static String fill(String template, String name, String title) {
		return fill(template, name, title, Personality.of(Personality.DEFAULT).text(), "");
	}

	/**
	 * A line of the template that speaks of what her name stands for is left out when it stands for nothing. The line
	 * {@code {manner}} becomes the personality and {@code {owner}} the owner's note under its heading, or nothing. Both are put in
	 * as they are, so a name or a brace in them is never read as a part of the template.
	 */
	static String fill(String template, String name, String title, String manner, String note) {
		StringBuilder out = new StringBuilder();
		for (String line : template.split("\n", -1)) {
			if (title.isBlank() && line.contains("{title}")) {
				continue;
			}
			switch (line.strip()) {
				case "{manner}" -> out.append(manner).append('\n');
				case "{owner}" -> {
					String block = Personality.ownerBlock(note);
					if (!block.isEmpty()) {
						out.append(block).append('\n');
					}
				}
				default -> out.append(line.replace("{title}", title).replace("{name}", name)).append('\n');
			}
		}
		return out.toString().stripTrailing();
	}
}
