package com.civilcraft.assistant;

import java.util.concurrent.CompletableFuture;

/** Chooses who answers: the endpoint if it is set and answering, else the local model if it is loaded, else the scripted answers. */
final class Brains {
	final ScriptedBrain scripted = new ScriptedBrain();
	final LocalBrain local = new LocalBrain();
	final EndpointBrain endpoint = new EndpointBrain();

	/** The name of the brain that would answer now. */
	String which() {
		return endpoint.available() ? "endpoint" : local.ready() ? "local" : "scripted";
	}

	/** Never fails: a brain that errors hands this one message to the next in line. */
	CompletableFuture<String> reply(Brain.Request request) {
		if (endpoint.available()) {
			return endpoint.reply(request).handle((text, error) -> error == null ? CompletableFuture.completedFuture(text) : viaLocal(request)).thenCompose(f -> f);
		}
		return viaLocal(request);
	}

	private CompletableFuture<String> viaLocal(Brain.Request request) {
		if (!local.ready()) {
			return scripted.reply(request);
		}
		return local.reply(request).handle((text, error) -> error == null && text != null && !text.isBlank()
			? CompletableFuture.completedFuture(text) : scripted.reply(request)).thenCompose(f -> f);
	}
}
