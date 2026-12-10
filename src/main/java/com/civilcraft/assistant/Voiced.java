package com.civilcraft.assistant;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.Profiles;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.server.level.ServerPlayer;

/**
 * The lines she says by herself. Each scripted line is what she means to say: the model puts it in her own words when it can do
 * that quickly, so no two times sound the same, and when it cannot she says it as written. A player's lines keep their order.
 */
final class Voiced {
	/** Words of a line that must come through unchanged: commands, quoted titles and numbers. */
	private static final Pattern KEPT = Pattern.compile("/[a-z][a-z0-9_]*|\"[^\"]+\"|\\d[\\d,.]*");
	/** A line that comes back much longer than it went out has wandered off. */
	private static final int MAX_GROWTH = 3;
	private static final int MAX_EXTRA = 80;
	private static final Map<UUID, CompletableFuture<Void>> ORDER = new ConcurrentHashMap<>();

	private Voiced() {
	}

	/** Says the line now, or as soon as the model has put it in her words and the lines before it are out. Server thread. */
	static void say(ServerPlayer player, String text, Direction direction) {
		UUID who = player.getUUID();
		CompletableFuture<String> words = phrase(player, text);
		// Only the server thread adds to a player's chain, so reading and replacing it needs no lock.
		CompletableFuture<Void> before = ORDER.getOrDefault(who, CompletableFuture.completedFuture(null)).exceptionally(error -> null);
		CompletableFuture<Void> next = before.thenCombine(words, (ignored, line) -> line)
			.thenAccept(line -> Tasks.server().execute(() -> out(who, line, direction)));
		ORDER.put(who, next);
		next.whenComplete((ignored, error) -> ORDER.remove(who, next));
	}

	private static void out(UUID who, String line, Direction direction) {
		ServerPlayer player = Tasks.server().getPlayerList().getPlayer(who);
		if (player != null) {
			Assistant.spoken(player, line, direction);
		}
	}

	/** Her own words for the line, or the line itself when there is no quick model, she is asleep or the model takes too long. */
	private static CompletableFuture<String> phrase(ServerPlayer player, String text) {
		Config config = Config.get();
		EndpointBrain endpoint = AiCommand.BRAINS.endpoint;
		if (!config.assistantVoiceLines || !endpoint.available() || text.isBlank() || Power.asleep(player) || Reboot.active(player) || Assistant.silenced(player)) {
			return CompletableFuture.completedFuture(text);
		}
		String personality = Profiles.of(player).get(Assistant.DATA).personality;
		return endpoint.rephrase(text, personality == null ? "" : personality).orTimeout(config.assistantLineMillis, TimeUnit.MILLISECONDS)
			.handle((answer, error) -> error == null && answer != null ? kept(text, answer) : text);
	}

	/** The model's line if it is clean and kept everything that had to stay, otherwise the line as written. */
	static String kept(String text, String answer) {
		String line = Replies.parse(Direction.parse(Replies.remembered(answer).text()).text(), Assistant.name()).text();
		if (line.isBlank() || line.length() > text.length() * MAX_GROWTH + MAX_EXTRA || line.contains("\"" + text + "\"")) {
			return text;
		}
		Matcher must = KEPT.matcher(text);
		while (must.find()) {
			if (!line.contains(must.group())) {
				return text;
			}
		}
		return line;
	}
}
