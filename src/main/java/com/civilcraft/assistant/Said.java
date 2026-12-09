package com.civilcraft.assistant;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The last few things she said by herself: tips, worries, her charge, the restart, a record found, a contract taken. They go with
 * the next question, so "what was it?" after "Behind you!" has something to stand on. Not saved: they matter for a few minutes.
 */
final class Said {
	static final int KEEP = 3;
	static final long FRESH_MILLIS = 5 * 60_000L;

	private record Line(String text, long at) {
	}

	private final Map<UUID, Deque<Line>> lines = new ConcurrentHashMap<>();

	void add(UUID player, String text, long nowMillis) {
		String plain = Replies.strip(text);
		if (plain.isEmpty() || plain.equals("...")) {
			return;
		}
		Deque<Line> mine = lines.computeIfAbsent(player, id -> new ArrayDeque<>());
		synchronized (mine) {
			mine.addLast(new Line(plain, nowMillis));
			while (mine.size() > KEEP) {
				mine.removeFirst();
			}
		}
	}

	/** What she said lately, oldest first, each with how long ago: {@code "Behind you, Sam! A zombie." 20 seconds ago}. Nothing if it is all stale. */
	String recent(UUID player, long nowMillis) {
		Deque<Line> mine = lines.get(player);
		if (mine == null) {
			return "";
		}
		List<String> out = new ArrayList<>();
		synchronized (mine) {
			for (Line line : mine) {
				long ago = nowMillis - line.at;
				if (ago <= FRESH_MILLIS) {
					out.add("\"" + line.text + "\" " + State.ago(ago) + " ago");
				}
			}
		}
		return String.join("; ", out);
	}

	void forget(UUID player) {
		lines.remove(player);
	}
}
