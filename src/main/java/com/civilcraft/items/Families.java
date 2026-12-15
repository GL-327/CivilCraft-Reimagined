package com.civilcraft.items;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sorts items into the lines they belong to, so a menu can show a set of armour beside the weapon and tools of the same
 * make instead of one long list. Pieces of an armour set go together, and so does anything whose id is the set's name with
 * the kind of piece on the end ({@code andesite_helmet}, {@code andesite_sword}). What belongs to no line is kept apart.
 */
public final class Families {
	/** The ends of an id that only say what kind of piece it is. */
	private static final String[] PIECES = {"_helmet", "_chestplate", "_leggings", "_boots", "_sword", "_axe", "_pickaxe", "_shovel",
		"_hoe", "_bow", "_staff", "_dagger", "_spear", "_rod", "_mace", "_pike", "_crossbow", "_censer", "_harpoon"};

	private Families() {
	}

	/** One line of items. {@code key} is empty for the family of everything that stands alone. */
	public record Family(String key, String name, List<CustomItem> items) {
		public boolean loose() {
			return key.isEmpty();
		}

		/** The piece that stands for the line: its chestplate, or its first item. */
		public CustomItem face() {
			for (CustomItem item : items) {
				if (item.kind() == ItemKind.CHESTPLATE) {
					return item;
				}
			}
			return items.getFirst();
		}

		/** Helmet, chestplate, leggings and boots, in that order. */
		public List<CustomItem> armour() {
			List<CustomItem> out = new ArrayList<>();
			for (CustomItem item : items) {
				if (item.kind().isArmor()) {
					out.add(item);
				}
			}
			out.sort(Comparator.comparingInt(item -> item.kind().ordinal()));
			return out;
		}

		/** Everything that is not armour: weapons first, then tools, then the rest. */
		public List<CustomItem> gear() {
			List<CustomItem> out = new ArrayList<>();
			for (CustomItem item : items) {
				if (!item.kind().isArmor()) {
					out.add(item);
				}
			}
			out.sort(Comparator.comparingInt(item -> item.kind().ordinal()));
			return out;
		}
	}

	/** What line an item is part of: its armour set, or its id without the kind of piece on the end. */
	static String stem(CustomItem item) {
		if (item.set() != null) {
			return item.set();
		}
		for (String piece : PIECES) {
			if (item.id().endsWith(piece)) {
				return item.id().substring(0, item.id().length() - piece.length());
			}
		}
		return item.id();
	}

	/** The lines of two items or more, in the order their first item came, then one family of everything left over. */
	public static List<Family> of(Collection<CustomItem> items) {
		Map<String, List<CustomItem>> byStem = new LinkedHashMap<>();
		for (CustomItem item : items) {
			byStem.computeIfAbsent(stem(item), key -> new ArrayList<>()).add(item);
		}
		List<Family> out = new ArrayList<>();
		List<CustomItem> loose = new ArrayList<>();
		for (Map.Entry<String, List<CustomItem>> entry : byStem.entrySet()) {
			if (entry.getValue().size() >= 2) {
				out.add(new Family(entry.getKey(), title(entry.getKey()), List.copyOf(entry.getValue())));
			} else {
				loose.addAll(entry.getValue());
			}
		}
		if (!loose.isEmpty()) {
			out.add(new Family("", "Everything else", List.copyOf(loose)));
		}
		return out;
	}

	/** "pale_oak" as "Pale Oak". */
	static String title(String key) {
		StringBuilder out = new StringBuilder();
		for (String word : key.split("_")) {
			if (word.isEmpty()) {
				continue;
			}
			if (out.length() > 0) {
				out.append(' ');
			}
			out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}
		return out.toString();
	}
}
