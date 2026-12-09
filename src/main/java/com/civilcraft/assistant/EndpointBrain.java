package com.civilcraft.assistant;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.config.Config;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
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
	/** A server that has not answered by then counts as down for a while, like one that refused. */
	static final Duration TIMEOUT = Duration.ofMillis(Brains.ENDPOINT_MILLIS);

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
		body.addProperty("top_p", LocalBrain.TOP_P);
		JsonArray stops = new JsonArray();
		Prompt.STOPS.forEach(stops::add);
		body.add("stop", stops);
		body.addProperty("stream", false);
		return body.toString();
	}

	/** The reply text. One that ran out of tokens is cut back to its last whole sentence. */
	static String parse(String json) {
		JsonObject choice = JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("choices").get(0).getAsJsonObject();
		String text = choice.getAsJsonObject("message").get("content").getAsString().strip();
		JsonElement reason = choice.get("finish_reason");
		boolean ranOut = reason != null && reason.isJsonPrimitive() && "length".equals(reason.getAsString());
		return ranOut && CutOff.markerAt(text) < 0 ? Replies.wholeSentences(text) : text;
	}

	/** The request for one question. Throws on an address that is not a http or https URL. */
	static HttpRequest request(String base, String key, String body) {
		HttpRequest.Builder http = HttpRequest.newBuilder(URI.create(url(base.strip()))).timeout(TIMEOUT).header("Content-Type", "application/json");
		if (key != null && !key.isBlank()) {
			http.header("Authorization", "Bearer " + key.strip());
		}
		return http.POST(HttpRequest.BodyPublishers.ofString(body)).build();
	}

	@Override
	public CompletableFuture<String> reply(Request request) {
		Config config = Config.get();
		HttpRequest http;
		try {
			http = request(config.assistantEndpoint, config.assistantEndpointKey, body(request, config.assistantEndpointModel));
		} catch (RuntimeException error) {
			// A bad address in the config must fail like a server that is down, not escape into the command.
			failed(error);
			return CompletableFuture.failedFuture(error);
		}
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
				failed(error.getCause() != null ? error.getCause() : error);
			} else {
				lastError = "";
			}
		});
	}

	private void failed(Throwable error) {
		retryAt = System.currentTimeMillis() + RETRY_MILLIS;
		lastError = String.valueOf(error);
		CivilCraft.LOGGER.warn("The assistant's endpoint failed, trying the local model for {} seconds: {}", RETRY_MILLIS / 1000, lastError);
	}
}
