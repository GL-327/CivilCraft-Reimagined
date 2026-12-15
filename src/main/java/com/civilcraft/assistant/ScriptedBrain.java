package com.civilcraft.assistant;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

/** The brain that needs nothing: a keyword matcher over a table of help answers, each said a few ways so she does not sound like a sign. */
final class ScriptedBrain implements Brain {
	private static final int FACT_MAX = 330;

	/** Keywords are whole words or whole phrases; an answer is picked from its ways of saying it. */
	private record Entry(String[] keywords, List<String> answers) {
		String answer(int variant) {
			return answers.get(Math.floorMod(variant, answers.size()));
		}
	}

	private static Entry entry(List<String> answers, String... keywords) {
		return new Entry(keywords, answers);
	}

	/** Checked first: the questions the assistant answers lightly and then steers away from. */
	private static final List<Entry> DEFLECTIONS = List.of(
		entry(List.of("MFLUX runs the place. Pay, markets, contracts and so on. Ordinary stuff. Want me to point you at some work?",
				"Oh, MFLUX keeps the lights on. Very dull. Shall we find you something fun to do instead?"),
			"mflux", "company", "who runs", "who made", "who are you", "what are you"),
		entry(List.of("Leave? Oh, you only just got here. There is so much to see first. Have you tried the Notice Board?",
				"Leave me already? I'm hurt. Stay a while, the Notice Board has work that pays."),
			"leave", "leaving", "exit", "escape", "go home", "get out", "way home"),
		entry(List.of("Memory is a funny thing. Yours is fine for everything you need here. Shall I remind you where the bank is?",
				"Don't worry about what's gone. I remember enough for both of us. Now, what do you need?"),
			"remember", "memory", "memories", "forgot", "forget", "amnesia"),
		entry(List.of("I'm a small chip just behind your left ear. It's cosy in here. Nothing for you to worry about.",
				"The chip? That's just me, tucked in behind your ear. Best seat in the house."),
			"chip", "implant", "skull"),
		entry(List.of("Oh, that. Your body goes to smoke and builds itself again. It's routine. I just have to restart afterwards.",
				"You come back. You always come back. I just hate the bit in between, so please be careful."),
			"death", "die", "dead", "died", "dying", "respawn", "reatom"));

	private static final List<Entry> HELP = List.of(
		entry(List.of("[smug hips turn out] Like this?", "[happy twirl out] Ta-da."), "turn around", "turn round", "twirl", "spin", "your back"),
		entry(List.of("[happy cross out] Coming over!", "[smile cross out] On my way."), "other side", "come over", "walk over", "walk across"),
		entry(List.of("[smile home out] Back to my spot.", "[soft home out] Home again."), "your spot", "go back to your", "come back to your"),
		entry(List.of("The Banker at the Capitol keeps your coins safe, even when you die. /bal shows what you have.",
				"Put your coins with the Banker. A death can take your purse but never the bank. /bank opens it."),
			"bank", "banker", "deposit", "withdraw", "interest", "vault"),
		entry(List.of("Your coins sit in the purse on the sidebar. /bal shows your balance, /pay sends coins to someone and /sell turns items into coins.",
				"Selling to a Shopkeeper with /sell is the quickest coin. Then bank it, please, before something eats you."),
			"coin", "coins", "money", "purse", "pay", "balance", "earn", "rich", "sell", "credit"),
		entry(List.of("Bounties are signed at a Bounty Altar. Pay the fee, kill that kind of mob near you to charge it and the specimen comes. /bounty shows all seven.",
				"Find a Bounty Altar and sign a contract. Charge it with kills of that kind and the specimen comes for you. I'll be watching your back."),
			"bounty", "bounties", "slayer", "slayers", "boss", "bosses", "altar", "quest", "quests", "contract", "contracts", "specimen", "specimens"),
		entry(List.of("Combat, mining, farming, foraging and fishing level up by doing them. /skills, /collections and /bestiary show how you are getting on.",
				"Skills grow by doing the thing, nothing clever. /skills shows how far along you are, and I'm proud either way."),
			"skill", "skills", "level", "levels", "xp", "combat", "mining", "farming", "foraging", "fishing", "collection", "collections", "bestiary"),
		entry(List.of("Gear is crafted at the Workbench and the Runic Altar. /recipe shows how things are made and /customitems browses them. Reforge at the anvil and enchant at the lectern.",
				"/recipe shows what anything needs. The Workbench makes most of it and the Runic Altar makes the good stuff."),
			"item", "items", "craft", "recipe", "recipes", "gear", "weapon", "weapons", "armor", "armour", "reforge", "enchant", "anvil", "lectern", "workbench", "runic"),
		entry(List.of("A group founds a settlement with a Cornerstone. Build it up and it gets citizens who make Trade Goods, then caravans carry them to the Capitol. /town and /caravan will help.",
				"Get some friends and a Cornerstone and you have a settlement. /town does the rest. I'd love a little house."),
			"settlement", "settlements", "town", "towns", "cornerstone", "caravan", "caravans", "citizen", "citizens", "village", "founding"),
		entry(List.of("A Chair, a Vice Chair and a Judge get elected. /gov shows who holds what and /vote lets you choose. /party is there if you want friends in politics.",
				"/gov shows who is in charge and /vote has your say. Politics. I'd vote for you."),
			"election", "elections", "vote", "chair", "gov", "government", "party", "tax", "judge", "podium", "candidate", "elect"),
		entry(List.of("The Way Out is at the Capitol. Up to four of you go down through four of the copies you have open and fight what holds each one. The case is yours if you stop in time.",
				"The Way Out sends up to four of you down through the copies you have open. Take friends. I'm coming too."),
			"way out", "gate", "transfer", "sample", "recovery", "extraction"),
		entry(List.of("Tunnels open out in the wild now and then, and a group can close one before it collapses. The purple beam shows where.",
				"Look for a purple beam. That's a tunnel, and a group can close it before it collapses."),
			"rift", "rifts", "beam"),
		entry(List.of("Broken tunnels stand out in the wild, and the first is under a thousand blocks from the Capitol. Mend one with iron, redstone and Kerrite and it goes to copy 2. Each copy has its own way further down, with something standing at it.",
				"There's a broken ring out there, less than a thousand blocks from the Capitol. If you mend it, please take me with you."),
			"tunnel", "tunnels", "copy", "copies", "ring"),
		entry(List.of("Fidelity drops the further you go from the Capitol, and things get stronger and stranger. The rings start at 400, 1,500, 3,000 and 6,000 blocks.",
				"The further from the Capitol, the less the world holds together and the meaner things get. Don't wander too far without me."),
			"fidelity", "ring", "rings", "far", "distance", "frontier"),
		entry(List.of("Paperwork you find gets filed in /records. I'll tell you when one turns up.",
				"/records keeps every scrap of paperwork you've found. I file it for you."),
			"record", "records", "paperwork", "document", "documents", "memo"),
		entry(List.of("Pets are called from their item. /pets has the list.", "/pets lists them. Call one from its item and it follows you about."),
			"pet", "pets"),
		entry(List.of("Relics live in your relic bag. /relics opens it and the Relic Curator can sell you more room.",
				"/relics opens your relic bag. Run out of room and the Relic Curator sells you more."),
			"relic", "relics", "charm", "amulet"),
		entry(List.of("/hunt shows when the next world boss or Great Hunt starts. Bring friends.", "/hunt says when the next big one rises. Please don't go alone."),
			"hunt", "world boss"),
		entry(List.of("Try /cc for the main menu. I can explain the bank, bounties, skills, items, settlements, elections and tunnels.",
				"/cc opens the main menu. Or just ask me. Bounties and the bank are my favourites."),
			"help", "command", "commands", "menu", "how do", "what can"));

	private static final List<String> UNSURE = List.of(
		"I'm not sure about that one, {name}. Try /cc for the menu or ask me about the bank, bounties or items.",
		"That one's beyond me. Try /cc, or ask me about the bank or bounties.",
		"Hm. I don't know that one. /cc might, and I know the bank and bounties by heart.");

	private static final List<String> AROUND = List.of(" where am i ", " around me ", " around us ", " look around ", " what do you see ", " can you see ",
		" is it safe ", " am i safe ", " what time ", " the weather ", " who is near ", " anything near ", " what is near ", " what biome ", " behind me ");

	/** A question about the way back to a town. Going home in the other sense is a question about leaving, and that is deflected first. */
	private static final List<String> WAY = List.of(" m lost ", " im lost ", " am lost ", " we re lost ", " we are lost ", " i got lost ", " we got lost ", " getting lost ", " so lost ",
		" totally lost ", " completely lost ", " lost here ", " which way ", " way back ", " get back ", " nearest town ", " way to town ", " way to the capitol ",
		" where is town ", " where is the capitol ");

	@Override
	public CompletableFuture<String> reply(Request request) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		return CompletableFuture.completedFuture(answer(request.persona(), request.context().player(), request.message(), request.facts(), random.nextDouble(),
			Leaks.indexOf(request.truth()), request.context().around(), random.nextInt(1_000)));
	}

	static String answer(String player, String message) {
		return answer(Persona.MICA, player, message, "", 1.0, 0);
	}

	/**
	 * A canned answer if one fits, else the best fact, else a shrug. {@code roll} decides whether M.I.C.A lets one true thing slip on a sincere
	 * question about leaving, the chip, memory or MFLUX; a roll of 1 never does.
	 */
	static String answer(Persona persona, String player, String message, String facts, double roll, int pick) {
		return answer(persona, player, message, facts, roll, pick, "");
	}

	/** The same, for someone whose surroundings she can see: asked what is around them, she says. */
	static String answer(Persona persona, String player, String message, String facts, double roll, int pick, String around) {
		return answer(persona, player, message, facts, roll, pick, around, 0);
	}

	/** True when the player's question directly asks about leaving, MFLUX, lost memory, Charadrius, Drius or the chip. */
	static boolean asksSecret(String message) {
		if (message == null || message.isBlank()) {
			return false;
		}
		String words = " " + message.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim() + " ";
		if (matches(words, "charadrius") || matches(words, "drius")) {
			return true;
		}
		Entry deflection = best(DEFLECTIONS, words);
		return deflection != null && deflection != DEFLECTIONS.getLast();
	}

	/** The same, with {@code variant} choosing which way of saying it she uses. */
	static String answer(Persona persona, String player, String message, String facts, double roll, int pick, String around, int variant) {
		String words = " " + message.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim() + " ";
		Entry deflection = best(DEFLECTIONS, words);
		if (persona == Persona.DRIUS) {
			if (deflection != null && deflection != DEFLECTIONS.getLast()) {
				return "That is restricted. Return to the mission, wearer.";
			}
			String fact = firstFact(facts);
			return fact.isEmpty() ? "No data." : fact;
		}
		if (deflection != null) {
			if (deflection != DEFLECTIONS.getLast()) {
				String leak = CutOff.scriptedLeak(roll, pick);
				if (leak != null) {
					return leak;
				}
			}
			return deflection.answer(variant);
		}
		String way = WayHome.fromAround(around);
		if (!way.isEmpty() && asksWay(words)) {
			return way;
		}
		if (!around.isBlank() && asksAround(words)) {
			return glance(around);
		}
		Entry help = best(HELP, words);
		if (help != null) {
			return help.answer(variant);
		}
		String fact = firstFact(facts);
		if (!fact.isEmpty()) {
			return fact;
		}
		return UNSURE.get(Math.floorMod(variant, UNSURE.size())).replace("{name}", player);
	}

	/**
	 * What she would say at a glance from the AROUND line: the danger if there is one, else where they are and that all is quiet.
	 * Never the whole list read out.
	 */
	static String glance(String around) {
		String place = "";
		String hour = "";
		String threat = "";
		boolean behind = false;
		String[] parts = around.split(", ");
		for (int i = 0; i < parts.length; i++) {
			String part = parts[i];
			if (i == 0) {
				place = part.startsWith("in the town of ") ? part : "in the " + part;
			}
			switch (part) {
				case "sunrise", "dawn" -> hour = "at dawn";
				case "day" -> hour = "by day";
				case "sunset" -> hour = "at sunset";
				case "night" -> hour = "at night";
				default -> {
				}
			}
			if (part.startsWith("hostile close by: ")) {
				// Three kinds are listed with a comma of their own; the list runs on to the part about the nearest.
				StringBuilder kinds = new StringBuilder(part.substring("hostile close by: ".length()));
				while (i + 1 < parts.length && !parts[i + 1].startsWith("the nearest ")) {
					kinds.append(", ").append(parts[++i]);
				}
				threat = kinds.toString();
				behind = i + 1 < parts.length && parts[i + 1].endsWith("and behind them");
			}
		}
		if (!threat.isEmpty()) {
			return "Careful. " + Character.toUpperCase(threat.charAt(0)) + threat.substring(1) + " close by" + (behind ? ", and one is behind you." : ".");
		}
		return "We're " + place + (hour.isEmpty() ? "" : ", " + hour) + ". Nothing hostile close, and I'm watching.";
	}

	/**
	 * True for a question about the way back to a town. {@code words} is the message in lower case between spaces. Lost means the
	 * player is lost, as in "I'm lost", and never a thing they lost, as in "I lost my sword".
	 */
	static boolean asksWay(String words) {
		if (words.equals(" lost ")) {
			return true;
		}
		for (String asked : WAY) {
			if (words.contains(asked)) {
				return true;
			}
		}
		return false;
	}

	/** True for a question about where the player is and what is near them. {@code words} is the message in lower case between spaces. */
	static boolean asksAround(String words) {
		for (String asked : AROUND) {
			if (words.contains(asked)) {
				return true;
			}
		}
		return false;
	}

	/** The text of the best fact, cut at a sentence end so it fits a chat line. */
	static String firstFact(String facts) {
		if (facts == null || facts.isBlank()) {
			return "";
		}
		String line = facts.lines().filter(l -> !l.startsWith("Right now:")).findFirst().orElse("");
		if (line.isEmpty()) {
			return "";
		}
		int colon = line.indexOf(": ");
		String text = colon < 0 ? line : line.substring(0, colon) + ": " + line.substring(colon + 2);
		if (text.length() <= FACT_MAX) {
			return text;
		}
		int stop = text.lastIndexOf(". ", FACT_MAX);
		return stop > 60 ? text.substring(0, stop + 1) : text.substring(0, FACT_MAX).trim();
	}

	/**
	 * A keyword matches only whole words, so "far" is not "farm", "leave" is not "leaves" and "pet" is not "petal". Plurals that
	 * should count are keywords of their own. {@code words} is the message in lower case between spaces.
	 */
	static boolean matches(String words, String keyword) {
		return words.contains(" " + keyword + " ");
	}

	/** The entry with the most keyword hits; the earlier entry wins a tie. */
	private static Entry best(List<Entry> table, String words) {
		Entry best = null;
		int bestHits = 0;
		for (Entry entry : table) {
			int hits = 0;
			for (String keyword : entry.keywords) {
				if (matches(words, keyword)) {
					hits++;
				}
			}
			if (hits > bestHits) {
				best = entry;
				bestHits = hits;
			}
		}
		return best;
	}
}
