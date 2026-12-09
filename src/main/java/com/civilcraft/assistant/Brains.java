package com.civilcraft.assistant;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Chooses who answers: the endpoint if it is set and answering, else the local model if it is loaded, else the scripted answers. */
final class Brains {
	private static final long LOCAL_GRACE_MILLIS = 15_000;
	/** The endpoint has this long, well inside the deadline, so a slow one still leaves time for the local model. */
	static final long ENDPOINT_MILLIS = 20_000;

	final ScriptedBrain scripted = new ScriptedBrain();
	final LocalBrain local = new LocalBrain();
	final EndpointBrain endpoint = new EndpointBrain();

	/** The name of the brain that would answer now. */
	String which() {
		return endpoint.available() ? "endpoint" : local.ready() ? "local" : "scripted";
	}

	/** An answer, and whether it is a scripted one: those are not hers to remember, as no mind wrote them. */
	record Answer(String text, boolean scripted) {
	}

	/** Never fails: a brain that errors, throws, answers nothing or never answers hands this one message to the next in line. */
	CompletableFuture<String> reply(Brain.Request request) {
		return answer(request).thenApply(Answer::text);
	}

	/** The same, saying which kind of brain answered. */
	CompletableFuture<Answer> answer(Brain.Request request) {
		if (endpoint.available()) {
			return guarded(endpoint, request).orTimeout(ENDPOINT_MILLIS, TimeUnit.MILLISECONDS).handle((text, error) -> good(text, error) ? CompletableFuture.completedFuture(new Answer(text, false)) : viaLocal(request))
				.thenCompose(f -> f);
		}
		return viaLocal(request);
	}

	private CompletableFuture<Answer> viaLocal(Brain.Request request) {
		if (!local.ready()) {
			return viaScript(request);
		}
		// The queue gives up on a question by itself, but only between tokens. This covers a model that hangs inside one.
		return guarded(local, request).orTimeout(ReplyQueue.TIMEOUT_MILLIS + LOCAL_GRACE_MILLIS, TimeUnit.MILLISECONDS)
			.handle((text, error) -> good(text, error) ? CompletableFuture.completedFuture(new Answer(text, false)) : viaScript(request)).thenCompose(f -> f);
	}

	private CompletableFuture<Answer> viaScript(Brain.Request request) {
		return guarded(scripted, request).thenApply(text -> new Answer(text, true));
	}

	private static boolean good(String text, Throwable error) {
		return error == null && text != null && !text.isBlank();
	}

	/** A brain's answer, with anything it throws while starting turned into a failed answer. */
	static CompletableFuture<String> guarded(Brain brain, Brain.Request request) {
		try {
			return brain.reply(request);
		} catch (Throwable error) {
			return CompletableFuture.failedFuture(error);
		}
	}
}
