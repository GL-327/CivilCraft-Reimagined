package com.civilcraft.assistant;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** What answers a player's question. A brain that cannot answer completes with an error and the caller falls back to the scripted one. */
interface Brain {
	/** What the assistant knows about the asker. It goes in the user turn, never in the system prompt. */
	record Context(java.util.UUID playerId, String player, String where, int fidelity, long purse, String quest, boolean driusActive, String holding,
				   String around, boolean admin) {
		/** Someone with nothing of note in their hand. */
		Context(java.util.UUID playerId, String player, String where, int fidelity, long purse, String quest, boolean driusActive) {
			this(playerId, player, where, fidelity, purse, quest, driusActive, "", "", false);
		}

		/** Someone whose surroundings are not known. */
		Context(java.util.UUID playerId, String player, String where, int fidelity, long purse, String quest, boolean driusActive, String holding) {
			this(playerId, player, where, fidelity, purse, quest, driusActive, holding, "", false);
		}

		/** Standard non-admin player context. */
		Context(java.util.UUID playerId, String player, String where, int fidelity, long purse, String quest, boolean driusActive, String holding,
				String around) {
			this(playerId, player, where, fidelity, purse, quest, driusActive, holding, around, false);
		}
	}

	record Exchange(String user, String reply) {
	}

	/**
	 * One question. {@code recent} is what she said lately by herself, so a question about it has something to stand on, and
	 * {@code state} what she knows of the player beyond the moment: levels, savings, their last death, how long they were away.
	 * {@code notes} are the things the player asked her to remember, and {@code truth} the one true thing she may start to say before
	 * she is cut off, or nothing when there is none for her to say yet. {@code personality} is the one this player's M.I.C.A has, or
	 * nothing for the server's.
	 */
	record Request(Persona persona, Context context, String quirks, List<Exchange> history, String facts, String message, String recent, String state,
				   String notes, String truth, String personality) {
		/** A question to her with the server's personality. */
		Request(Persona persona, Context context, String quirks, List<Exchange> history, String facts, String message, String recent, String state,
				String notes, String truth) {
			this(persona, context, quirks, history, facts, message, recent, state, notes, truth, "");
		}

		/** A question with no true thing for her to let slip. */
		Request(Persona persona, Context context, String quirks, List<Exchange> history, String facts, String message, String recent, String state,
				String notes) {
			this(persona, context, quirks, history, facts, message, recent, state, notes, "");
		}

		/** A question with nothing said lately and nothing known beyond the moment. */
		Request(Persona persona, Context context, String quirks, List<Exchange> history, String facts, String message) {
			this(persona, context, quirks, history, facts, message, "", "", "");
		}

		/** A question with no notes kept. */
		Request(Persona persona, Context context, String quirks, List<Exchange> history, String facts, String message, String recent, String state) {
			this(persona, context, quirks, history, facts, message, recent, state, "");
		}
	}

	CompletableFuture<String> reply(Request request);
}
