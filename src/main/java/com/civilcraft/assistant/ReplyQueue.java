package com.civilcraft.assistant;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The line of questions waiting for the one model. Twelve may wait, a player has at most one question in it (waiting or being
 * answered) besides one given up on, a player who leaves loses theirs and anything that waits two minutes is given up on.
 */
final class ReplyQueue<T> {
	static final int MAX_WAITING = 12;
	static final long TIMEOUT_MILLIS = 120_000;

	record Entry<T>(UUID player, T job, long queuedAt) {
	}

	enum Offer {
		ACCEPTED, FULL, BUSY
	}

	private final Deque<Entry<T>> waiting = new ArrayDeque<>();
	private final Set<UUID> pending = new HashSet<>();
	private final Set<UUID> abandoned = new HashSet<>();
	private UUID running;

	synchronized Offer offer(UUID player, T job, long nowMillis) {
		// A question given up on while it runs only holds its place until the worker notices: a new one may wait behind it.
		if (pending.contains(player) && !(player.equals(running) && abandoned.contains(player) && !waits(player))) {
			return Offer.BUSY;
		}
		if (waiting.size() >= MAX_WAITING) {
			return Offer.FULL;
		}
		waiting.addLast(new Entry<>(player, job, nowMillis));
		pending.add(player);
		notifyAll();
		return Offer.ACCEPTED;
	}

	/** The next job still worth answering, which now counts as running. Jobs that waited too long go into {@code expired}. */
	synchronized Entry<T> poll(long nowMillis, List<Entry<T>> expired) {
		while (!waiting.isEmpty()) {
			Entry<T> next = waiting.pollFirst();
			if (nowMillis - next.queuedAt >= TIMEOUT_MILLIS) {
				pending.remove(next.player);
				expired.add(next);
				continue;
			}
			running = next.player;
			return next;
		}
		return null;
	}

	/** Waits for a job to arrive, at most this long. */
	synchronized void await(long millis) throws InterruptedException {
		if (waiting.isEmpty()) {
			wait(millis);
		}
	}

	synchronized void finish(UUID player) {
		if (!waits(player)) {
			pending.remove(player);
		}
		abandoned.remove(player);
		if (player.equals(running)) {
			running = null;
		}
	}

	private boolean waits(UUID player) {
		for (Entry<T> entry : waiting) {
			if (entry.player.equals(player)) {
				return true;
			}
		}
		return false;
	}

	/** The player left. A waiting question is removed and returned; a running one is flagged so the worker stops. */
	synchronized Entry<T> drop(UUID player) {
		for (Entry<T> entry : waiting) {
			if (entry.player.equals(player)) {
				waiting.remove(entry);
				pending.remove(player);
				return entry;
			}
		}
		if (player.equals(running)) {
			abandoned.add(player);
		}
		return null;
	}

	synchronized boolean abandoned(UUID player) {
		return abandoned.contains(player);
	}

	synchronized boolean has(UUID player) {
		return pending.contains(player);
	}

	synchronized int waiting() {
		return waiting.size();
	}

	synchronized List<Entry<T>> drain() {
		List<Entry<T>> all = new ArrayList<>(waiting);
		waiting.clear();
		pending.clear();
		abandoned.clear();
		running = null;
		return all;
	}
}
