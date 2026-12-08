package com.civilcraft.assistant;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.config.Config;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/** For owners with a GPU: any OpenAI compatible server, such as a local Ollama at http://localhost:11434/v1. Same prompt as the local model. */
final class EndpointBrain implements Brain {
	static final long RETRY_MILLIS = 60_000;
	private static final Duration TIMEOUT = Duration.ofSeconds(120);

	private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
	private volatile long retryAt;
	private volatile String lastError = "";

	boolean configured() {
		return !Config.get().assistantEndpoint.isBlank();
	}

	/** Set and not recently failing. */
	boolean available() {
		return configured() && System.currentTimeMillis() >= retryAt;
	}

	String lastError() {
		return lastError;
	}

	static String url(String base) {
		return (base.endsWith("/") ? base.substring(0, base.length() - 1) : base) + "/chat/completions";
	}

	static String body(Request request, String model) {
		JsonArray messages = new JsonArray();
		for (Prompt.Message message : Prompt.messages(request)) {
			JsonObject json = new JsonObject();
			json.addProperty("role", message.role());
			json.addProperty("content", message.content());
			messages.add(json);
		}
		JsonObject body = new JsonObject();
		body.addProperty("model", model);
		body.add("messages", messages);
		body.addProperty("max_tokens", LocalBrain.MAX_TOKENS);
		body.addProperty("temperature", LocalBrain.TEMPERATURE);
		body.addProperty("stream", false);
		return body.toString();
	}

	static String parse(String json) {
		JsonObject root = JsonParser.parseString(json).getAsJsonObject();
		return root.getAsJsonArray("choices").get(0).getAsJsonObject().getAsJsonObject("message").get("content").getAsString().strip();
	}

	@Override
	public CompletableFuture<String> reply(Request request) {
		Config config = Config.get();
		HttpRequest http = HttpRequest.newBuilder(URI.create(url(config.assistantEndpoint))).timeout(TIMEOUT).header("Content-Type", "application/json")
			.POST(HttpRequest.BodyPublishers.ofString(body(request, config.assistantEndpointModel))).build();
		return client.sendAsync(http, HttpResponse.BodyHandlers.ofString()).thenApply(response -> {
			if (response.statusCode() != 200) {
				throw new IllegalStateException("The endpoint answered " + response.statusCode());
			}
			String text = parse(response.body());
			if (text.isBlank()) {
				throw new IllegalStateException("The endpoint sent no text");
			}
			return text;
		}).whenComplete((text, error) -> {
			if (error != null) {
				retryAt = System.currentTimeMillis() + RETRY_MILLIS;
				lastError = String.valueOf(error.getCause() != null ? error.getCause() : error);
				CivilCraft.LOGGER.warn("The assistant's endpoint failed, trying the local model for {} seconds: {}", RETRY_MILLIS / 1000, lastError);
			} else {
				lastError = "";
			}
		});
	}
}
