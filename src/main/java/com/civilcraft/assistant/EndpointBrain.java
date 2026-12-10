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
import java.util.List;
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

	static final int THINK_TOKENS = 1024;

	static String body(Request request, String model) {
		return body(request, model, true, LocalBrain.MAX_TOKENS);
	}

	/** Without thinking, the last turn carries Qwen3's "/no_think" and Ollama is told the same; other servers ignore both. */
	static String body(Request request, String model, boolean think) {
		return body(request, model, think, think ? THINK_TOKENS : LocalBrain.MAX_TOKENS);
	}

	static String body(Request request, String model, boolean think, int maxTokens) {
		JsonArray messages = new JsonArray();
		List<Prompt.Message> turns = Prompt.messages(request);
		for (int i = 0; i < turns.size(); i++) {
			Prompt.Message message = turns.get(i);
			JsonObject json = new JsonObject();
			json.addProperty("role", message.role());
			json.addProperty("content", !think && i == turns.size() - 1 ? message.content() + "\n/no_think" : message.content());
			messages.add(json);
		}
		JsonObject body = new JsonObject();
		body.addProperty("model", model);
		body.add("messages", messages);
		body.addProperty("max_tokens", maxTokens);
		body.addProperty("temperature", 0.8);
		body.addProperty("top_p", LocalBrain.TOP_P);
		body.addProperty("presence_penalty", 0.55);
		body.addProperty("frequency_penalty", 0.4);
		JsonArray stops = new JsonArray();
		Prompt.STOPS.forEach(stops::add);
		body.add("stop", stops);
		body.addProperty("stream", false);
		if (!think) {
			body.addProperty("think", false);
			body.addProperty("reasoning_effort", "none");
		}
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
		return send(body(request, config.assistantEndpointModel, config.assistantEndpointThink), true);
	}

	/**
	 * The system prompt for a line she says by herself. It is short and of its own: under her whole prompt the model hands the line
	 * back word for word.
	 */
	static final String REPHRASE = "You are %s, a warm, playful, slightly smug anime girl AI who lives in the chip in the player's head in a Minecraft world."
		+ " You get a line you are about to say to the player. Rewrite it in your own voice with different wording, the same meaning and about the same"
		+ " length. Keep every name, number, quoted title and /command exactly as written. Keep any internal thinking to one short sentence."
		+ " Reply with the rewritten line only, no quotes and no tags.";

	static String rephraseBody(String line, String name, String personality, String model, boolean think) {
		JsonArray messages = new JsonArray();
		JsonObject system = new JsonObject();
		system.addProperty("role", "system");
		system.addProperty("content", REPHRASE.formatted(name) + (personality.isBlank() ? "" : " Your personality: " + personality));
		messages.add(system);
		JsonObject user = new JsonObject();
		user.addProperty("role", "user");
		user.addProperty("content", think ? line : line + "\n/no_think");
		messages.add(user);
		JsonObject body = new JsonObject();
		body.addProperty("model", model);
		body.add("messages", messages);
		body.addProperty("max_tokens", REPHRASE_TOKENS);
		body.addProperty("temperature", REPHRASE_TEMPERATURE);
		body.addProperty("top_p", 0.95);
		body.addProperty("stream", false);
		if (!think) {
			body.addProperty("think", false);
			body.addProperty("reasoning_effort", "none");
		}
		return body.toString();
	}

	/** Her own words for a line she is about to say by herself. Never disables the endpoint on timeout or blank output. */
	CompletableFuture<String> rephrase(String line, String personality) {
		Config config = Config.get();
		return send(rephraseBody(line, Assistant.name(), personality, config.assistantEndpointModel, false), false);
	}

	private static final int REPHRASE_TOKENS = 200;
	private static final double REPHRASE_TEMPERATURE = 0.85;

	private CompletableFuture<String> send(String body, boolean tripOnFailure) {
		Config config = Config.get();
		HttpRequest http;
		try {
			http = request(config.assistantEndpoint, config.assistantEndpointKey, body);
		} catch (RuntimeException error) {
			// A bad address in the config must fail like a server that is down, not escape into the command.
			if (tripOnFailure) {
				failed(error);
			}
			return CompletableFuture.failedFuture(error);
		}
		return client.sendAsync(http, HttpResponse.BodyHandlers.ofString()).thenApply(response -> {
			if (response.statusCode() != 200) {
				throw new IllegalStateException("The endpoint answered " + response.statusCode());
			}
			String text = parse(response.body());
			if (text.isBlank()) {
				throw new EmptyReplyException();
			}
			return text;
		}).whenComplete((text, error) -> {
			if (error != null) {
				Throwable cause = error.getCause() != null ? error.getCause() : error;
				// A single blank reply does not mean the GPU server is down; only trip cooldown on real transport/HTTP errors.
				if (tripOnFailure && !(cause instanceof EmptyReplyException)) {
					failed(cause);
				}
			} else {
				lastError = "";
			}
		});
	}

	private static final class EmptyReplyException extends IllegalStateException {
		EmptyReplyException() {
			super("The endpoint sent no text");
		}
	}

	/** A one-token request that makes the endpoint load its model, so the first real question does not wait for that. Errors are ignored. */
	void warm() {
		Config config = Config.get();
		if (!configured()) {
			return;
		}
		JsonArray messages = new JsonArray();
		JsonObject hello = new JsonObject();
		hello.addProperty("role", "user");
		hello.addProperty("content", "hi");
		messages.add(hello);
		JsonObject body = new JsonObject();
		body.addProperty("model", config.assistantEndpointModel);
		body.add("messages", messages);
		body.addProperty("max_tokens", 1);
		body.addProperty("stream", false);
		try {
			HttpRequest.Builder http = HttpRequest.newBuilder(URI.create(url(config.assistantEndpoint.strip()))).timeout(Duration.ofMinutes(3))
				.header("Content-Type", "application/json");
			if (!config.assistantEndpointKey.isBlank()) {
				http.header("Authorization", "Bearer " + config.assistantEndpointKey.strip());
			}
			client.sendAsync(http.POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(), HttpResponse.BodyHandlers.discarding());
		} catch (RuntimeException ignored) {
			// A bad address shows up on the first real question instead.
		}
	}

	private void failed(Throwable error) {
		retryAt = System.currentTimeMillis() + RETRY_MILLIS;
		lastError = String.valueOf(error);
		CivilCraft.LOGGER.warn("The assistant's endpoint failed, trying the local model for {} seconds: {}", RETRY_MILLIS / 1000, lastError);
	}
}
