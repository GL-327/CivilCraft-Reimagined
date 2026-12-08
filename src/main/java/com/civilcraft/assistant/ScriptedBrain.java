package com.civilcraft.assistant;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/** The brain that needs nothing: a keyword matcher over a table of help answers. */
final class ScriptedBrain implements Brain {
	private record Entry(String[] keywords, String answer) {
	}

	private static Entry entry(String answer, String... keywords) {
		return new Entry(keywords, answer);
	}

	/** Checked first: the questions the assistant answers lightly and then steers away from. */
	private static final List<Entry> DEFLECTIONS = List.of(
		entry("MFLUX runs the place. Pay, markets, contracts and so on. Ordinary stuff. Want me to point you at some work?",
			"mflux", "company", "who runs", "who made", "who are you", "what are you"),
		entry("Leave? Oh, you only just got here. There is so much to see first. Have you tried the Notice Board?",
			"leave", "leaving", "exit", "escape", "go home", "get out", "way home"),
		entry("Memory is a funny thing. Yours is fine for everything you need here. Shall I remind you where the bank is?",
			"remember", "memory", "memories", "forgot", "forget", "amnesia"),
		entry("I'm a small chip just behind your left ear. It's cosy in here. Nothing for you to worry about.",
			"chip", "implant", "skull"),
		entry("Oh, that. Your body goes to smoke and builds itself again. It's routine. I just have to restart afterwards.",
			"death", "die", "dead", "died", "dying", "respawn", "reatom"));

	private static final List<Entry> HELP = List.of(
		entry("The Banker at the Capitol keeps your coins safe, even when you die. /bal shows what you have.",
			"bank", "banker", "deposit", "withdraw", "interest", "vault"),
		entry("Your coins sit in the purse on the sidebar. /bal shows your balance, /pay sends coins to someone and /sell turns items into coins.",
			"coin", "money", "purse", "pay", "balance", "earn", "rich", "sell", "credit"),
		entry("Slayer quests start at a Slayer Altar. Pay the fee, kill that kind of mob to charge the altar and then the boss comes. /slayer lists the seven kinds.",
			"slayer", "boss", "altar", "quest", "contract"),
		entry("Combat, mining, farming, foraging and fishing level up by doing them. /skills, /collections and /bestiary show how you are getting on.",
			"skill", "level", "xp", "combat", "mining", "farming", "foraging", "fishing", "collection", "bestiary"),
		entry("Gear is crafted at the Workbench and the Runic Altar. /recipe shows how things are made and /customitems browses them. Reforge at the anvil and enchant at the lectern.",
			"item", "craft", "recipe", "gear", "weapon", "armor", "armour", "reforge", "enchant", "anvil", "lectern", "workbench", "runic"),
		entry("A group founds a settlement with a Cornerstone. Build it up and it gets citizens who make Trade Goods, then caravans carry them to the Capitol. /town and /caravan will help.",
			"settlement", "town", "cornerstone", "caravan", "citizen", "village", "found"),
		entry("A Chair, a Vice Chair and a Judge get elected. /gov shows who holds what and /vote lets you choose. /party is there if you want friends in politics.",
			"election", "vote", "chair", "gov", "government", "party", "tax", "judge", "podium", "candidate", "elect"),
		entry("The Way Out is at the Capitol. Up to four of you go on a transfer through copies of the Capitol, collect a sample case and can signal for recovery at any tunnel.",
			"way out", "gate", "transfer", "sample", "recovery", "extraction"),
		entry("Tunnels open out in the wild now and then, and a group can close one before it collapses. The purple beam shows where.",
			"tunnel", "rift", "copy", "copies", "beam"),
		entry("Fidelity drops the further you go from the Capitol, and things get stronger and stranger. The rings start at 400, 1,500, 3,000 and 6,000 blocks.",
			"fidelity", "ring", "far", "distance", "frontier"),
		entry("Paperwork you find gets filed in /records. I'll tell you when one turns up.",
			"record", "paperwork", "document", "memo"),
		entry("Pets are called from their item. /pets has the list.",
			"pet"),
		entry("Relics live in your relic bag. /relics opens it and the Relic Curator can sell you more room.",
			"relic", "charm", "amulet"),
		entry("/hunt shows when the next world boss or Great Hunt starts. Bring friends.",
			"hunt", "world boss"),
		entry("Try /cc for the main menu. I can explain the bank, slayers, skills, items, settlements, elections and tunnels.",
			"help", "command", "menu", "how do", "what can"));

	@Override
	public CompletableFuture<String> reply(Context context, List<Exchange> history, String message) {
		return CompletableFuture.completedFuture(answer(context.player(), message));
	}

	static String answer(String player, String message) {
		String words = " " + message.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim() + " ";
		Entry deflection = best(DEFLECTIONS, words);
		if (deflection != null) {
			return deflection.answer;
		}
		Entry help = best(HELP, words);
		if (help != null) {
			return help.answer;
		}
		return "I'm not sure about that one, " + player + ". Try /cc for the menu or ask me about the bank, slayers or items.";
	}

	/** A keyword matches a word that starts with it and runs on for at most three letters, so "coins" and "elections" count but "farming" is not "far". */
	static boolean matches(String words, String keyword) {
		int from = 0;
		while (true) {
			int at = words.indexOf(" " + keyword, from);
			if (at < 0) {
				return false;
			}
			int after = at + 1 + keyword.length();
			if (words.indexOf(' ', after) - after <= 3) {
				return true;
			}
			from = at + 1;
		}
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
