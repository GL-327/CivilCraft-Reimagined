package com.civilcraft.assistant;

import com.civilcraft.core.config.Config;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Who is talking: Cara in every head, or Drius in the armour. Each has one fixed system prompt, so a model can keep it cached. */
enum Persona {
	CARA("/civilcraft/assistant.txt", "assistant"),
	DRIUS("/civilcraft/drius.txt", "drius");

	private final String resource;
	private final String key;
	private String system;

	Persona(String resource, String key) {
		this.resource = resource;
		this.key = key;
	}

	String key() {
		return key;
	}

	/** The chat prefix: "Cara » " in her colour, or the armour's blue. */
	String prefix() {
		return this == DRIUS ? "&9Drius &8» &f" : "&d" + Assistant.name() + " &8» &f";
	}

	/** The same text for every player. Only the name is filled in, once, when it is first read. */
	synchronized String system() {
		if (system == null) {
			try (InputStream in = Persona.class.getResourceAsStream(resource)) {
				if (in == null) {
					throw new IOException(resource + " is missing from the jar");
				}
				system = fill(new String(in.readAllBytes(), StandardCharsets.UTF_8), Config.get().assistantName);
			} catch (IOException error) {
				throw new IllegalStateException(error);
			}
		}
		return system;
	}

	static String fill(String template, String name) {
		return template.replace("{name}", name).stripTrailing();
	}
}
