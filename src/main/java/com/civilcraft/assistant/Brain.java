package com.civilcraft.assistant;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** What answers a player's question. A brain that cannot answer completes with an error and the caller falls back to the scripted one. */
interface Brain {
	/** What the assistant knows about the asker. It goes in the user turn, never in the system prompt. */
	record Context(java.util.UUID playerId, String player, String where, int fidelity, long purse, String quest, boolean driusActive) {
	}

	record Exchange(String user, String reply) {
	}

	record Request(Persona persona, Context context, String quirks, List<Exchange> history, String facts, String message) {
	}

	CompletableFuture<String> reply(Request request);
}
