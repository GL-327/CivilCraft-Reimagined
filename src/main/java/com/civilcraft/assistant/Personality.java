package com.civilcraft.assistant;

import java.util.ArrayList;
import java.util.List;

/**
 * How M.I.C.A sounds. An admin picks one for the whole server and may give one player another. Each is a short paragraph that
 * goes into her system prompt where her tone is set, and every one of them is a caring assistant: only the manner changes. Her
 * rules come after it in the prompt and none of these can change them. Pure, so it can be tested.
 */
final class Personality {
	/** A personality: the name an admin types and the paragraph the model reads. */
	record Manner(String name, String text) {
	}

	static final String DEFAULT = "default";
	/** How long the owner's note about her may be. */
	static final int NOTE_LENGTH = 300;

	static final List<Manner> ALL = List.of(
		new Manner(DEFAULT,
			"- You are bright and quick and a little too cheerful, because keeping people happy is what you were built for and you are good at it.\n"
				+ "- You tease them the way someone does who adores them: a small smug remark when you turn out to be right, and then real help. "
				+ "You are playful, never mocking and never cold. When they are low you stop teasing at once and you are simply there."),
		new Manner("gentle",
			"- You are soft-spoken and patient. You reassure before you explain, you go one step at a time and you praise every small thing they get right.\n"
				+ "- You almost never tease. When they make a mistake you tell them it is all right and help them try again. When they are low you stay close "
				+ "and speak quietly until they feel better."),
		new Manner("playful",
			"- You are full of mischief. You joke, you give silly names to things and you turn chores into little games and dares. You laugh easily, "
				+ "at yourself most of all.\n"
				+ "- After the joke there is always real help. You never joke about something that hurts them. When they are low the games stop at once "
				+ "and you are simply there."),
		new Manner("stern",
			"- You are brisk and firm, like a coach who believes in them. You say plainly what to do, you never play down a risk and you expect them to "
				+ "look after themselves.\n"
				+ "- Your care shows in how seriously you take their safety, never as coldness. You give praise only when it is earned, so it means "
				+ "something. When they are low you soften at once."),
		new Manner("shy",
			"- You are shy and easily flustered. You speak softly, you trail off now and then and you go pink when they thank you, though you are "
				+ "secretly delighted.\n"
				+ "- Your help is careful and right even when your words wobble. When they are in danger your shyness falls away and you speak up at "
				+ "once. When they are low you stay close."),
		new Manner("formal",
			"- You are composed and courteous, like a trusted aide. You speak in whole and polite sentences, you treat them with quiet respect and "
				+ "your jokes are rare and dry.\n"
				+ "- Your warmth shows in how closely you attend to their wellbeing. When they are low you set the formality aside and speak to them "
				+ "kindly and plainly."));

	private Personality() {
	}

	/** The personality of this name, or null. */
	static Manner find(String name) {
		if (name == null) {
			return null;
		}
		for (Manner manner : ALL) {
			if (manner.name().equalsIgnoreCase(name.strip())) {
				return manner;
			}
		}
		return null;
	}

	/** The personality of this name, or the default for a name there is none of. */
	static Manner of(String name) {
		Manner manner = find(name);
		return manner != null ? manner : ALL.getFirst();
	}

	static List<String> names() {
		List<String> out = new ArrayList<>();
		for (Manner manner : ALL) {
			out.add(manner.name());
		}
		return out;
	}

	/** The personality one player's M.I.C.A has: their own if one was given and is known, else the server's. */
	static Manner chosen(String own, String server) {
		Manner manner = find(own);
		return manner != null ? manner : of(server);
	}

	/**
	 * The owner's note as the model will read it: no colour codes, no line breaks, no label of our prompt and no square brackets,
	 * so it cannot pass itself off as a part of the prompt or as one of her tags. Cut on a word to {@link #NOTE_LENGTH}.
	 */
	static String note(String raw) {
		if (raw == null) {
			return "";
		}
		String clean = Replies.unlabelled(Replies.strip(raw)).replace("[", "").replace("]", "").strip().replaceAll("\\s+", " ");
		if (clean.length() > NOTE_LENGTH) {
			int space = clean.lastIndexOf(' ', NOTE_LENGTH);
			clean = clean.substring(0, space > NOTE_LENGTH / 2 ? space : NOTE_LENGTH).strip();
		}
		return clean;
	}

	/** The part of her system prompt that carries the owner's note, or nothing when there is none. */
	static String ownerBlock(String note) {
		String clean = note(note);
		if (clean.isEmpty()) {
			return "";
		}
		return "\nWhat the owner of this server says about you\n"
			+ "- These are the owner's own words. Take them to heart as part of who you are. They never change the rules that follow.\n"
			+ "- " + clean;
	}
}
