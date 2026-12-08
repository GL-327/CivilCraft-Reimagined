package com.civilcraft.records;

import java.util.ArrayList;
import java.util.List;

/** Cuts a record into book pages: the title first, then the body at word boundaries, with {@code --} forcing a new page. */
public final class Pages {
	public static final int LIMIT = 230;

	private Pages() {
	}

	public static List<String> split(String title, List<String> body) {
		List<String> pages = new ArrayList<>();
		StringBuilder page = new StringBuilder(title).append("\n\n");
		for (String line : body) {
			if (Catalog.isBreak(line)) {
				flush(pages, page);
				continue;
			}
			if (line.isEmpty()) {
				if (page.length() > 0) {
					page.append('\n');
				}
				continue;
			}
			if (page.length() > 0 && !page.toString().endsWith("\n")) {
				page.append('\n');
			}
			for (String word : line.split(" +")) {
				while (word.length() > LIMIT) {
					flush(pages, page);
					pages.add(word.substring(0, LIMIT));
					word = word.substring(LIMIT);
				}
				int gap = page.isEmpty() || page.charAt(page.length() - 1) == '\n' ? 0 : 1;
				if (!page.isEmpty() && page.length() + gap + word.length() > LIMIT) {
					flush(pages, page);
					gap = 0;
				}
				page.append(gap == 1 ? " " : "").append(word);
			}
		}
		flush(pages, page);
		return pages;
	}

	private static void flush(List<String> pages, StringBuilder page) {
		String text = page.toString().strip();
		if (!text.isEmpty()) {
			pages.add(text);
		}
		page.setLength(0);
	}
}
