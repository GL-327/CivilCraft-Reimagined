package com.civilcraft.core.admin;

import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The common words of a command. Each kind has an icon for its button. The words that end or remove something are
 * known too, so the player is asked before such a command runs.
 */
enum Verb {
	START(() -> Items.DYE.lime(), "start", "begin", "open", "launch", "resume", "run", "wake", "enable", "on"),
	STOP(() -> Items.DYE.red(), "stop", "end", "close", "cancel", "halt", "pause", "sleep", "disable", "off"),
	LIST(() -> Items.BOOK, "list", "status", "info", "stats", "show", "view", "history", "notes", "top"),
	SET(() -> Items.COMPARATOR, "set", "edit", "change", "rename"),
	GIVE(() -> Items.CHEST, "give", "add", "grant", "pay", "deposit"),
	TAKE(() -> Items.HOPPER, "take", "withdraw"),
	REMOVE(() -> Items.LAVA_BUCKET, "remove", "clear", "reset", "delete", "wipe", "purge", "erase", "destroy", "forget", "disband",
		"revoke", "drop", "unset"),
	SPAWN(() -> Items.EGG, "spawn", "summon", "create"),
	RELOAD(() -> Items.CLOCK, "reload", "refresh", "sync", "save", "load"),
	TEST(() -> Items.ENDER_EYE, "test", "preview", "try", "check", "debug", "demo"),
	PLACE(() -> Items.LODESTONE, "place", "here", "move", "tp", "teleport", "home"),
	LEAVE(() -> Items.OAK_DOOR, "leave", "exit", "quit"),
	STEP(() -> Items.REPEATER, "step", "skip", "next", "advance", "tick"),
	STRIKE(() -> Items.TNT, "kill", "shock", "slay", "strike", "explode"),
	LEVEL(() -> Items.EXPERIENCE_BOTTLE, "level", "tier", "xp", "rank"),
	JAIL(() -> Items.IRON_BARS, "jail", "ban", "kick", "mute", "exile", "pardon"),
	/** Any word that is not listed. */
	OTHER(() -> Items.PAPER);

	private static final Map<String, Verb> BY_WORD = new HashMap<>();
	private static final Set<String> DESTRUCTIVE = Set.of("reset", "clear", "remove", "stop", "end", "wipe", "delete", "kill", "shock",
		"purge", "erase", "destroy", "disband", "cancel", "close", "take", "revoke", "forget", "kick", "ban", "drop", "unset", "exile",
		"slay", "explode");
	/** A shorter word than this is too easily the start of some other word. */
	private static final int SHORTEST_START = 3;

	static {
		for (Verb verb : values()) {
			for (String word : verb.words) {
				BY_WORD.put(word, verb);
			}
		}
	}

	// A supplier, so that looking a word up never needs the game's items to be loaded.
	private final Supplier<Item> item;
	private final String[] words;

	Verb(Supplier<Item> item, String... words) {
		this.item = item;
		this.words = words;
	}

	Item item() {
		return item.get();
	}

	/**
	 * The kind of word a command word is. A word made of several, such as "kill_all", counts as the first of them that
	 * is known. Failing that, a word that starts with a known one counts as it, so "settier" reads as "set".
	 */
	static Verb of(String word) {
		String lower = word.toLowerCase(Locale.ROOT);
		Verb whole = BY_WORD.get(lower);
		if (whole != null) {
			return whole;
		}
		for (String part : parts(word)) {
			Verb known = BY_WORD.get(part);
			if (known != null) {
				return known;
			}
		}
		String start = "";
		for (String known : BY_WORD.keySet()) {
			if (known.length() >= SHORTEST_START && known.length() > start.length() && lower.startsWith(known)) {
				start = known;
			}
		}
		return BY_WORD.getOrDefault(start, OTHER);
	}

	/**
	 * Whether a command word ends or removes something. Stricter than {@link #of}: the word itself or one of the words
	 * it is made of has to be such a word exactly, with "all" allowed on the end. "bank" starts like "ban" and is left alone.
	 */
	static boolean destructive(String word) {
		if (ends(word.toLowerCase(Locale.ROOT))) {
			return true;
		}
		for (String part : parts(word)) {
			if (ends(part)) {
				return true;
			}
		}
		return false;
	}

	/** Whether any of the words is destructive. */
	static boolean destructive(Collection<String> words) {
		return words.stream().anyMatch(Verb::destructive);
	}

	private static boolean ends(String lower) {
		return DESTRUCTIVE.contains(lower) || lower.endsWith("all") && DESTRUCTIVE.contains(lower.substring(0, lower.length() - 3));
	}

	/** "kill_all", "kill-all" and "killAll" are all "kill" and "all". */
	private static String[] parts(String word) {
		return word.replaceAll("([a-z0-9])([A-Z])", "$1 $2").toLowerCase(Locale.ROOT).split("[^a-z0-9]+");
	}
}
