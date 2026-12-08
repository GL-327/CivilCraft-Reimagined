package com.civilcraft.assistant;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** What answers a player's question. The reply is plain text and never fails: a brain that cannot answer falls back. */
interface Brain {
	/** What the assistant knows about the asker. It goes at the top of the user message, never into the system prompt. */
	record Context(String player, String ring, int fidelity, long purse, String quest, boolean inCopy) {
		String header() {
			return "[Player: " + player + ". Ring: " + ring + ". Fidelity: " + fidelity + "%. Purse: " + purse + " coins. Slayer quest: " + quest
				+ ". In a copy of the Capitol: " + (inCopy ? "yes" : "no") + ".]";
		}
	}

	record Exchange(String user, String reply) {
	}

	CompletableFuture<String> reply(Context context, List<Exchange> history, String message);
}
