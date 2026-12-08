package com.civilcraft.assistant;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What the assistant has already explained to one player, and the last few things they said to each other. Saved with the profile. */
public final class AssistantData {
	/** How many exchanges she keeps per persona. */
	static final int KEEP = 6;

	/** One question and its answer. */
	public static final class Turn {
		public String user = "";
		public String reply = "";

		public Turn() {
		}

		Turn(String user, String reply) {
			this.user = user;
			this.reply = reply;
		}
	}

	public boolean tips = true;
	public Set<String> seen = new HashSet<>();
	/** Keyed by persona: "assistant" for Cara, "drius" for Drius. */
	public Map<String, List<Turn>> history = new HashMap<>();

	List<Brain.Exchange> exchanges(String persona) {
		List<Brain.Exchange> out = new ArrayList<>();
		for (Turn turn : history.getOrDefault(persona, List.of())) {
			out.add(new Brain.Exchange(turn.user, turn.reply));
		}
		return out;
	}

	void remember(String persona, String user, String reply) {
		List<Turn> turns = history.computeIfAbsent(persona, key -> new ArrayList<>());
		turns.add(new Turn(user, reply));
		while (turns.size() > KEEP) {
			turns.removeFirst();
		}
	}
}
