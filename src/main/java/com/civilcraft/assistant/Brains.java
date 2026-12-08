package com.civilcraft.assistant;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Chooses who answers: the endpoint if it is set and answering, else the local model if it is loaded, else the scripted answers. */
final class Brains {
	private static final long LOCAL_GRACE_MILLIS = 15_000;

	final ScriptedBrain scripted = new ScriptedBrain();
	final LocalBrain local = new LocalBrain();
	final EndpointBrain endpoint = new EndpointBrain();

	/** The name of the brain that would answer now. */
	String which() {
		return endpoint.available() ? "endpoint" : local.ready() ? "local" : "scripted";
	}

	/** Never fails: a brain that errors, throws, answers nothing or never answers hands this one message to the next in line. */
	CompletableFuture<String> reply(Brain.Request request) {
		if (endpoint.available()) {
			return guarded(endpoint, request).handle((text, error) -> good(text, error) ? CompletableFuture.completedFuture(text) : viaLocal(request)).thenCompose(f -> f);
		}
		return viaLocal(request);
	}

	private CompletableFuture<String> viaLocal(Brain.Request request) {
		if (!local.ready()) {
			return scripted.reply(request);
		}
		// The queue gives up on a question by itself, but only between tokens. This covers a model that hangs inside one.
		return guarded(local, request).orTimeout(ReplyQueue.TIMEOUT_MILLIS + LOCAL_GRACE_MILLIS, TimeUnit.MILLISECONDS)
			.handle((text, error) -> good(text, error) ? CompletableFuture.completedFuture(text) : scripted.reply(request)).thenCompose(f -> f);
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
