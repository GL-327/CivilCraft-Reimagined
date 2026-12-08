package com.civilcraft.records;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;
import org.jspecify.annotations.Nullable;

/** Every record of the file, in file order, with the lookups the finders need. */
public final class Catalog {
	public static final Catalog EMPTY = new Catalog(List.of());

	private static final String HEADER = "== ";
	private static final String BREAK = "--";

	private final List<Doc> all;
	private final Map<String, Doc> byId = new LinkedHashMap<>();
	private final Map<String, List<Doc>> bySource = new HashMap<>();

	public Catalog(List<Doc> docs) {
		this.all = List.copyOf(docs);
		for (Doc doc : all) {
			if (byId.put(doc.id(), doc) != null) {
				throw new IllegalArgumentException("Duplicate record id " + doc.id());
			}
			bySource.computeIfAbsent(doc.source(), key -> new ArrayList<>()).add(doc);
		}
	}

	/** Header lines are {@code == id | KIND | title | source} with an optional {@code | hidden}; the body is everything up to the next header. */
	public static Catalog parse(String text) {
		List<Doc> docs = new ArrayList<>();
		String[] header = null;
		int headerLine = 0;
		List<String> body = new ArrayList<>();
		String[] lines = text.split("\\R", -1);
		for (int i = 0; i < lines.length; i++) {
			if (lines[i].startsWith(HEADER)) {
				if (header != null) {
					docs.add(doc(header, body, headerLine));
				}
				header = lines[i].substring(HEADER.length()).split("\\|", -1);
				headerLine = i + 1;
				body = new ArrayList<>();
			} else if (header != null) {
				body.add(lines[i].strip());
			} else if (!lines[i].isBlank()) {
				throw new IllegalArgumentException("Line " + (i + 1) + ": text before the first header");
			}
		}
		if (header != null) {
			docs.add(doc(header, body, headerLine));
		}
		return new Catalog(docs);
	}

	private static Doc doc(String[] parts, List<String> body, int line) {
		for (int i = 0; i < parts.length; i++) {
			parts[i] = parts[i].strip();
		}
		boolean hidden = parts.length == 5 && parts[4].equals("hidden");
		if (parts.length != 4 && !hidden || parts[0].isEmpty() || parts[2].isEmpty() || parts[3].isEmpty()) {
			throw new IllegalArgumentException("Line " + line + ": a header needs id | KIND | title | source and may end with | hidden");
		}
		Doc.Kind kind;
		try {
			kind = Doc.Kind.valueOf(parts[1]);
		} catch (IllegalArgumentException e) {
			throw new IllegalArgumentException("Line " + line + ": unknown kind " + parts[1]);
		}
		int from = 0;
		int to = body.size();
		while (from < to && body.get(from).isEmpty()) {
			from++;
		}
		while (to > from && body.get(to - 1).isEmpty()) {
			to--;
		}
		return new Doc(parts[0], kind, parts[2], parts[3], hidden, List.copyOf(body.subList(from, to)));
	}

	public List<Doc> all() {
		return all;
	}

	public @Nullable Doc get(String id) {
		return byId.get(id);
	}

	public Set<String> sources() {
		return bySource.keySet();
	}

	public List<Doc> forSource(String source) {
		return bySource.getOrDefault(source, List.of());
	}

	/** A record of this source the player does not have yet, chosen at random; null when there is none. */
	public @Nullable Doc pick(String source, Set<String> found, RandomGenerator random) {
		List<Doc> open = forSource(source).stream().filter(doc -> !found.contains(doc.id())).toList();
		return open.isEmpty() ? null : open.get(random.nextInt(open.size()));
	}

	/** Records that count toward the "x of y recovered" total: hidden ones stay out of it. */
	public long countable() {
		return all.stream().filter(doc -> !doc.hidden()).count();
	}

	static boolean isBreak(String line) {
		return line.equals(BREAK);
	}
}
