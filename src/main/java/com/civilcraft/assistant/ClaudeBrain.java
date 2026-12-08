package com.civilcraft.assistant;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.CacheControlEphemeral;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.TextBlockParam;
import com.civilcraft.CivilCraft;
import com.civilcraft.core.config.Config;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/** Answers through the Anthropic SDK. Any failure falls back to the scripted brain for that message. */
final class ClaudeBrain implements Brain {
	private static final long LOG_EVERY_MILLIS = 60_000;
	private static final ExecutorService POOL = Executors.newFixedThreadPool(2, task -> {
		Thread thread = new Thread(task, "civilcraft-assistant");
		thread.setDaemon(true);
		return thread;
	});

	private final AnthropicClient client = AnthropicOkHttpClient.fromEnv();
	private final String system;
	private final ScriptedBrain fallback = new ScriptedBrain();
	private long lastLog;

	ClaudeBrain() throws IOException {
		try (InputStream in = ClaudeBrain.class.getResourceAsStream("/civilcraft/assistant.txt")) {
			if (in == null) {
				throw new IOException("assistant.txt is missing from the jar");
			}
			this.system = new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("{name}", Assistant.name());
		}
	}

	@Override
	public CompletableFuture<String> reply(Context context, List<Exchange> history, String message) {
		return CompletableFuture.supplyAsync(() -> ask(context, history, message), POOL)
			.exceptionally(error -> {
				logOnce(error);
				return null;
			})
			.thenCompose(text -> text != null ? CompletableFuture.completedFuture(text) : fallback.reply(context, history, message));
	}

	private String ask(Context context, List<Exchange> history, String message) {
		MessageCreateParams.Builder request = MessageCreateParams.builder()
			.model(Config.get().assistantModel)
			.maxTokens(16000L)
			.systemOfTextBlockParams(List.of(TextBlockParam.builder().text(system).cacheControl(CacheControlEphemeral.builder().build()).build()))
			.outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build());
		for (Exchange past : history) {
			request.addUserMessage(past.user());
			request.addAssistantMessage(past.reply());
		}
		request.addUserMessage(context.header() + "\n" + message);
		Message response = client.messages().create(request.build());
		if (response.stopReason().filter(StopReason.REFUSAL::equals).isPresent()) {
			return "I can't help with that one.";
		}
		String text = response.content().stream().flatMap(block -> block.text().stream()).map(block -> block.text()).collect(Collectors.joining(" "));
		if (text.isBlank()) {
			throw new IllegalStateException("The model sent no text");
		}
		return text;
	}

	private synchronized void logOnce(Throwable error) {
		long now = System.currentTimeMillis();
		if (now - lastLog >= LOG_EVERY_MILLIS) {
			lastLog = now;
			Throwable cause = error.getCause() != null ? error.getCause() : error;
			CivilCraft.LOGGER.warn("The assistant could not reach its model, using the scripted answers: {}", cause.toString());
		}
	}
}
