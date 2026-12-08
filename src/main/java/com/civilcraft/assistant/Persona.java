package com.civilcraft.assistant;

import com.civilcraft.core.config.Config;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Who is talking: M.I.C.A in every head, or Drius in the armour. Each has one fixed system prompt, so a model can keep it cached. */
enum Persona {
	MICA("/civilcraft/assistant.txt", "assistant"),
	DRIUS("/civilcraft/drius.txt", "drius");

	private final String resource;
	private final String key;
	private String template;
	private String filledFor;
	private String system;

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

	/** The same text for every player. Only her name and what it stands for are filled in, and again only if a reload of the config changed them. */
	synchronized String system() {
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
		String name = Config.get().assistantName;
		String title = Config.get().assistantTitle;
		String key = name + "|" + title;
		if (!key.equals(filledFor)) {
			system = fill(template, name, title);
			filledFor = key;
		}
		return system;
	}

	static String fill(String template, String name) {
		return fill(template, name, "");
	}

	/** A line of the template that speaks of what her name stands for is left out when it stands for nothing. */
	static String fill(String template, String name, String title) {
		StringBuilder out = new StringBuilder();
		for (String line : template.split("\n", -1)) {
			if (title.isBlank() && line.contains("{title}")) {
				continue;
			}
			out.append(line).append('\n');
		}
		return out.toString().replace("{title}", title).replace("{name}", name).stripTrailing();
	}
}
