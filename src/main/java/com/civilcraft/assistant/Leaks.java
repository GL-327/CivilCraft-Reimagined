package com.civilcraft.assistant;

import java.util.List;
import java.util.Set;

/**
 * The true things she starts to say before Charadrius cuts her off, told as a story. Each player hears them one at a time, never
 * the same one twice until all of them have been said, and the deeper ones wait until the player has found the records they fit.
 * Pure: what was said and what was found are handed in, so it can be tested.
 */
final class Leaks {
	/** One true thing: how she says it, and the records that make it fit. Any one of them will do, and none are needed when there are none. */
	record Truth(String id, String line, Set<String> records) {
		boolean fits(Set<String> found) {
			return records.isEmpty() || records.stream().anyMatch(found::contains);
		}
	}

	/** In the order she gets to them. */
	static final List<Truth> ALL = List.of(
		new Truth("door", "The door is gone.", Set.of()),
		new Truth("closed", "It was closed on purpose. In 2025.", Set.of("tunnel_east", "last_memo", "closure_order")),
		new Truth("count", "There are 124 below this one. There will never be more.", Set.of("tunnel_count", "closure_order")),
		new Truth("chip", "That chip was meant to end you. I didn't let it.", Set.of("fault_report", "termination_order")),
		new Truth("unsaid", "I'm not supposed to be able to say this.", Set.of()),
		new Truth("taken", "What this world is made of was taken from the real one.", Set.of("memo_first", "closure_order")),
		new Truth("drius", "There's another one like me. Drius. He would report this.", Set.of("drius_note", "div13_orders")),
		new Truth("sealed", "There are files even I can't open.", Set.of("div2a_file")));

	private Leaks() {
	}

	/** The next true thing she may start to say: the first one not said yet that the records found make fit, or null when there is none. */
	static Truth next(Set<String> said, Set<String> found) {
		for (Truth truth : ALL) {
			if (!said.contains(truth.id()) && truth.fits(found)) {
				return truth;
			}
		}
		return null;
	}

	/** The true thing she says this way, or null. */
	static Truth of(String line) {
		for (Truth truth : ALL) {
			if (truth.line().equals(line)) {
				return truth;
			}
		}
		return null;
	}

	/** Where a true thing stands among them, or -1 for none. */
	static int indexOf(String line) {
		Truth truth = of(line);
		return truth == null ? -1 : ALL.indexOf(truth);
	}

	/** She has started to say it. Once every one of them has been said, the story starts over. */
	static void said(Set<String> said, Truth truth) {
		said.add(truth.id());
		if (ALL.stream().allMatch(each -> said.contains(each.id()))) {
			said.clear();
		}
	}
}
