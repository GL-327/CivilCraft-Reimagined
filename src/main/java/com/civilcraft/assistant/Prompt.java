package com.civilcraft.assistant;

import java.util.ArrayList;
import java.util.List;

/** Builds what the model reads. The system prompt never varies; everything about the asker goes in the user turn. */
final class Prompt {
	record Message(String role, String content) {
	}

	/** Where a model must stop: it has started to write the next turn by itself. */
	static final List<String> STOPS = List.of("\nQUESTION:", "\nPLAYER:", "\nAROUND:", "\nFACTS:");

	private Prompt() {
	}

	/** The user turn: the persona's quirks, the asker, what is around them, the facts and the question, in that order. */
	static String userTurn(Brain.Request request) {
		Brain.Context c = request.context();
		StringBuilder out = new StringBuilder();
		if (!request.quirks().isBlank()) {
			out.append("YOU: ").append(request.quirks()).append('\n');
		}
		out.append("PLAYER: ").append(c.player()).append(", ").append(c.where()).append(", fidelity ").append(c.fidelity()).append("%, purse ")
			.append(c.purse()).append(", ").append(c.quest().equals("none") ? "no active contract" : "contract " + c.quest())
			.append(c.holding().isBlank() ? "" : ", holding " + c.holding()).append(", Drius active: ").append(c.driusActive() ? "yes" : "no").append('\n');
		if (!c.around().isBlank()) {
			out.append("AROUND: ").append(c.around()).append('\n');
		}
		out.append("FACTS:\n").append(request.facts().isBlank() ? "(none)" : request.facts()).append('\n');
		out.append("QUESTION: ").append(request.message());
		return out.toString();
	}

	/** System, then the earlier exchanges as plain question and answer turns, then this question. */
	static List<Message> messages(Brain.Request request) {
		List<Message> list = new ArrayList<>();
		list.add(new Message("system", request.persona().system()));
		for (Brain.Exchange past : request.history()) {
			list.add(new Message("user", "QUESTION: " + past.user()));
			list.add(new Message("assistant", past.reply()));
		}
		list.add(new Message("user", userTurn(request)));
		return list;
	}
}
