package com.civilcraft.core;

import com.civilcraft.CivilCraft;
import java.util.PriorityQueue;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

/** Server-thread scheduler driven by the end of every server tick. Only call it from the server thread. */
public final class Tasks {
	public interface Handle {
		void cancel();
	}

	private static final class Entry implements Handle, Comparable<Entry> {
		final Runnable action;
		final int period;
		final long order;
		long due;
		boolean cancelled;

		Entry(Runnable action, long due, int period, long order) {
			this.action = action;
			this.due = due;
			this.period = period;
			this.order = order;
		}

		@Override
		public void cancel() {
			cancelled = true;
		}

		@Override
		public int compareTo(Entry other) {
			int byTime = Long.compare(due, other.due);
			return byTime != 0 ? byTime : Long.compare(order, other.order);
		}
	}

	private static final PriorityQueue<Entry> QUEUE = new PriorityQueue<>();
	private static MinecraftServer server;
	private static long tick;
	private static long created;

	private Tasks() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTING.register(started -> {
			server = started;
			tick = 0;
		});
		ServerTickEvents.END_SERVER_TICK.register(ticking -> advance());
		ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> {
			server = null;
			clear();
		});
	}

	public static MinecraftServer server() {
		if (server == null) {
			throw new IllegalStateException("No server is running");
		}
		return server;
	}

	public static long tick() {
		return tick;
	}

	public static Handle later(int ticks, Runnable action) {
		Entry entry = new Entry(action, tick + Math.max(1, ticks), 0, created++);
		QUEUE.add(entry);
		return entry;
	}

	public static Handle every(int periodTicks, Runnable action) {
		int period = Math.max(1, periodTicks);
		// Phase-stagger periodic tasks on live servers so 50+ listeners never fire in one thundering-herd spike.
		long stagger = (server != null && period >= 10) ? Math.floorMod(created * 7L, period) : 0;
		Entry entry = new Entry(action, tick + period + stagger, period, created++);
		QUEUE.add(entry);
		return entry;
	}

	static void clear() {
		QUEUE.clear();
	}

	static void advance() {
		tick++;
		// Polled before running so a task may schedule or cancel others while it runs.
		while (!QUEUE.isEmpty() && QUEUE.peek().due <= tick) {
			Entry entry = QUEUE.poll();
			if (entry.cancelled) {
				continue;
			}
			try {
				entry.action.run();
			} catch (Throwable t) {
				CivilCraft.LOGGER.error("Scheduled task failed", t);
			}
			if (entry.period > 0 && !entry.cancelled) {
				entry.due = tick + entry.period;
				QUEUE.add(entry);
			}
		}
	}
}
