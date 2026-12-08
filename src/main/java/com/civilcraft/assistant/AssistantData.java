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
	/** How many earlier questions a follow-up can lean on. */
	static final int RECENT = 2;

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
	/** Whether she may stand beside this player: "off" never, "on" when she chooses to, "stay" all the time. */
	public String presence = "on";
	/** Whether this player hears the small sounds she makes when she speaks. */
	public boolean voice = true;
	/** Her charge, from 0 to 100. Being used spends it and it fills by itself. */
	public double power = 100;
	/** True while she sleeps: her charge ran out, or the player let her rest. She stays asleep until she is woken. */
	public boolean asleep;
	/** Whether the player has their display on: the sidebar and the line over the hotbar. It is off until they ask for it. */
	public boolean ui;
	/** When the player was last seen, in milliseconds, so that she fills while they are away. */
	public long away;
	/** How this player's M.I.C.A looks. */
	public Look look = new Look();
	public Set<String> seen = new HashSet<>();
	/** Keyed by persona: "assistant" for M.I.C.A, "drius" for Drius. */
	public Map<String, List<Turn>> history = new HashMap<>();

	List<Brain.Exchange> exchanges(String persona) {
		List<Brain.Exchange> out = new ArrayList<>();
		for (Turn turn : history.getOrDefault(persona, List.of())) {
			out.add(new Brain.Exchange(turn.user, turn.reply));
		}
		return out;
	}

	/** The last two things the player asked this persona, oldest first, or nothing. They keep a follow-up question on its subject. */
	String recentQuestions(String persona) {
		List<Turn> turns = history.getOrDefault(persona, List.of());
		StringBuilder out = new StringBuilder();
		for (Turn turn : turns.subList(Math.max(0, turns.size() - RECENT), turns.size())) {
			out.append(out.isEmpty() ? "" : " ").append(turn.user);
		}
		return out.toString();
	}

	/** Drops the exchanges with this persona. True if there were any. */
	boolean forget(String persona) {
		List<Turn> turns = history.remove(persona);
		return turns != null && !turns.isEmpty();
	}

	void remember(String persona, String user, String reply) {
		List<Turn> turns = history.computeIfAbsent(persona, key -> new ArrayList<>());
		turns.add(new Turn(user, reply));
		while (turns.size() > KEEP) {
			turns.removeFirst();
		}
	}
}
