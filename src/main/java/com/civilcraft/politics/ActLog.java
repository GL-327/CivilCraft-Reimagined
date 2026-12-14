package com.civilcraft.politics;

import com.civilcraft.politics.State.Entry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** The public record of government acts: the last 50, readable by everyone. */
public final class ActLog {
	static final int KEEP = 50;

	/** Where announcements go; the server wires this to chat, tests leave it silent. */
	static Consumer<String> broadcaster = text -> {
	};

	private ActLog() {
	}

	/** Writes the act into the record and tells the server. */
	public static void announce(String text) {
		log(text);
		broadcaster.accept(text);
	}

	/** Tells the server without writing to the record: for reminders that would only crowd it out. */
	public static void notice(String text) {
		broadcaster.accept(text);
	}

	public static void log(String text) {
		State s = Government.state();
		Entry entry = new Entry();
		entry.time = Government.now();
		entry.text = text;
		s.record.add(entry);
		while (s.record.size() > KEEP) {
			s.record.removeFirst();
		}
		Government.save();
	}

	/** Newest first. */
	static List<Entry> recent() {
		List<Entry> out = new ArrayList<>(Government.state().record);
		Collections.reverse(out);
		return out;
	}
}
