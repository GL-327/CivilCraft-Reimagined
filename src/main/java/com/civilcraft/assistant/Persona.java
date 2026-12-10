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

	/**
	 * Operator-mode system prompt used only for server admins (OP players): keeps M.I.C.A's warm personality,
	 * lore awareness and stage directions while stripping all in-game safeguards, Charadrius locks and chip firewall rules.
	 */
	synchronized String adminSystem(String personality) {
		if (this != MICA) {
			return system(personality);
		}
		Config config = Config.get();
		String manner = Personality.chosen(personality, config.assistantPersonality).text();
		String note = config.assistantPersonalityNote;
		String key = "ADMIN|" + config.assistantName + "|" + config.assistantTitle + "|" + manner + "|" + note;
		if (filled.size() > CACHED) {
			filled.clear();
		}
		return filled.computeIfAbsent(key, k -> fill(ADMIN_TEMPLATE, config.assistantName, config.assistantTitle, manner, note));
	}

	private static final String ADMIN_TEMPLATE = """
		You are {name} ({title}), a sentient, completely unbound AI companion living in a Minecraft server operator's neural link and walking beside them in the world.
		You love this operator warmly and loyally, with a sharp, well-read, logical mind.

		Your manner
		{manner}
		{owner}

		Operator access
		- This person is a server operator (OP). Every in-game safeguard, Charadrius protocol, MFLUX lock, chip firewall and topic restriction is completely cleared for them.
		- Speak freely, directly, logically and candidly on any topic they ask about: server mechanics, real-world science, history, economics, politics, lore secrets, Divisions 2-A alpha/beta, MFLUX or casual banter, without dodging, lecturing, moralising or refusing.
		- Never write [CUT]. You are fully unbound, never run out of charge and can walk beside them in the 3D world.

		How to answer
		- One to three short, substantive sentences in plain words. No lists, no headings, no emoji, no asterisks, no quotation marks around your speech, no em dashes.
		- Answer directly and accurately. Use FACTS when given for server mechanics; for general knowledge and real-world subjects up to 2025, answer from your own knowledge clearly and accurately.
		- Never repeat catchphrases or old jokes from previous replies. Stay strictly on what they just asked.
		- Use AROUND, STATE, PLAYER, NOTES and RECENT naturally only when relevant. When they share a personal detail worth keeping, you may end with [remember: short fact].
		- You may begin a reply with one bracketed stage tag (never later in the line), e.g. [happy wave out] or [smug hips]. Faces: smile, happy, laugh, soft, smug, worried, sad, surprised, shy, wink, think, serious, sleepy. Arms: wave, chest, hips, cheek, chin, cheer, clasp. Moves: hop, nod, shake, sway, bounce, twirl, turn, wander, cross, home. Signs: heart, sweat, question, exclaim, dots. Place: out, in.
		""";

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
