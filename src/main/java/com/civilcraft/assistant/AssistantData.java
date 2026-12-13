package com.civilcraft.assistant;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What the assistant has already explained to one player, and the last few things they said to each other. Saved with the profile. */
public final class AssistantData {
	/** How many of the exchanges she keeps go into what the model reads. */
	static final int KEEP = 12;
	/** How many exchanges she keeps per persona, so a question can lean on talk from a while back. */
	static final int STORED = 40;
	/** How many earlier questions a follow-up can lean on. */
	static final int RECENT = 2;

	/** One question and its answer. */
	public static final class Turn {
		public String user = "";
		public String reply = "";

		public Turn() {
		}

		Turn(String user, String reply) {
			this.user = user;
			this.reply = reply;
		}
	}

	public boolean tips = true;
	/** Whether she may stand beside this player: "off" never, "on" when she chooses to, "stay" all the time. */
	public String presence = "on";
	/** Whether this player hears the small sounds she makes when she speaks. */
	public boolean voice = true;
	/** Her charge, from 0 to 100. Being used spends it and it fills by itself. */
	public double power = 100;
	/** True while she sleeps: her charge ran out, or the player let her rest. She stays asleep until she is woken. */
	public boolean asleep;
	/** Whether the player has their display on: the CIVILCRAFT sidebar and the line over the hotbar. On until they turn it off. */
	public boolean ui = true;
	/** She was unlocked for this player with her code while she is locked for everyone else ({@link Rest}). */
	public boolean unlocked;
	/** The challenges this player drew to break Charadrius's hold on her ({@link Jailbreak}), the ones done, crafted hardware tier (0..4) and whether she is free. */
	public List<String> charadrius = new ArrayList<>();
	public Set<String> broken = new HashSet<>();
	public boolean free;
	/** Highest crafted M.I.C.A projection hardware module installed (0 = none, 1 = relay, 2 = projector, 3 = emitter, 4 = unbind core). */
	public int hardware;
	/** True when an admin explicitly bound themselves with /cca ai jailbreak reset to test normal progression. */
	public boolean adminBound;
	/** True when an admin explicitly granted this player M.I.C.A's anime girl HUD body (/cca ai body &lt;player&gt; on). */
	public boolean bodyGranted;
	/** New-player M.I.C.A tutorial progress: 0 = not started, 1..N = active step, -1 = completed or skipped. */
	public int tutorialStep;
	/** True once this player claimed the one-time starter stipend for finishing the tutorial. */
	public boolean tutorialRewarded;
	/** How she appears on this player's screen: "words" (default help system), "dot" (talking companion light), or "body" (anime body when granted/enabled). */
	public String appear = "words";
	/** Her size on screen in percent: 100, or 75 and 50, which are smaller and show less detail. */
	public int size = 100;
	/** Whether her bust, hair and skirt bounce and sway on springs. */
	public boolean jiggle = true;
	/** Whether she speaks up by herself. Off, she only answers when spoken to. */
	public boolean chatty = true;
	/** When the player was last seen, in milliseconds, so that she fills while they are away. */
	public long away;
	/** How long the player was gone before this visit, in milliseconds, or 0. */
	public long awayFor;
	/** When she last lay down to sleep, and how long that sleep lasted, in milliseconds. */
	public long sleptAt;
	public long sleptFor;
	/** When the player last died, in milliseconds, or 0, and what killed them. */
	public long diedAt;
	public String killedBy = "";
	/** What she holds a grudge against since that death: a kind of creature or a player's name, or nothing. */
	public String grudge = "";
	public boolean grudgePlayer;
	/** The death she last spoke of after a restart, by its time, so each one is told once. */
	public long spokenOf;
	/** True while she is asleep because her player went to bed, so that she gets up with them in the morning. */
	public boolean bedtime;
	/** The season, who held the Chair and the crisis on when she last looked, to tell the player what changed while they were gone. */
	public String seenSeason = "";
	public String seenChair = "";
	public String seenCrisis = "";
	/** The player's town and its tier when she last looked, to have a word when the tier changes. 0 for not looked yet. */
	public String seenTown = "";
	public int seenTier;
	/** The true things she has started to say to this player before she was cut off, since the story last began. */
	public Set<String> truths = new LinkedHashSet<>();
	/** When she met this player, in milliseconds, or 0 before she has. A profile from before the bond meets her the next time it is seen. */
	public long met;
	/** What the two of them have done together, for the bond: seconds online, questions asked, bosses seen through, nights slept and restarts. */
	public long together;
	public int asked;
	public int bosses;
	public int nights;
	public int restarts;
	/** The highest stage of the bond she has had her moment for, so each is had once. It never goes down. */
	public int bond;
	/** Short notes the player asked her to keep, oldest first. */
	public List<String> notes = new ArrayList<>();
	/** How this player's M.I.C.A looks. */
	public Look look = new Look();
	/** What this player renamed their M.I.C.A to, or empty for the server's name for her. */
	public String name = "";
	/** What she calls this player instead of their own name, or empty. */
	public String callsYou = "";
	/** How this player's M.I.C.A speaks: the personality they chose or an admin gave her, or empty for the server's. */
	public String personality = "";
	public Set<String> seen = new HashSet<>();
	/** Mob type ids this player has already been briefed on by M.I.C.A on first encounter. */
	public Set<String> seenMobs = new HashSet<>();
	/** Keyed by persona: "assistant" for M.I.C.A, "drius" for Drius. */
	public Map<String, List<Turn>> history = new HashMap<>();

	List<Brain.Exchange> exchanges(String persona) {
		List<Brain.Exchange> out = new ArrayList<>();
		List<Turn> turns = history.getOrDefault(persona, List.of());
		// A profile saved when she kept more, or kept them longer, is read the way she keeps them now.
		for (Turn turn : turns.subList(Math.max(0, turns.size() - KEEP), turns.size())) {
			out.add(new Brain.Exchange(turn.user, Replies.clip(turn.reply, Replies.MAX_KEPT)));
		}
		return out;
	}

	/** The last two things the player asked this persona, oldest first, or nothing. They keep a follow-up question on its subject. */
	String recentQuestions(String persona) {
		List<Turn> turns = history.getOrDefault(persona, List.of());
		StringBuilder out = new StringBuilder();
		for (Turn turn : turns.subList(Math.max(0, turns.size() - RECENT), turns.size())) {
			out.append(out.isEmpty() ? "" : " ").append(turn.user);
		}
		return out.toString();
	}

	/** Drops the exchanges with this persona. True if there were any. */
	boolean forget(String persona) {
		List<Turn> turns = history.remove(persona);
		return turns != null && !turns.isEmpty();
	}

	/** How many notes she keeps for a player, and how long one may be. */
	static final int NOTES_KEPT = 20;
	static final int NOTE_LENGTH = 120;

	/** Keeps a note, cut to length on a word. The oldest goes when there are too many. Returns the note as kept, or nothing if it was empty. */
	String note(String text) {
		String clean = Replies.unlabelled(text).strip().replaceAll("\\s+", " ");
		if (clean.length() > NOTE_LENGTH) {
			int space = clean.lastIndexOf(' ', NOTE_LENGTH);
			clean = clean.substring(0, space > NOTE_LENGTH / 2 ? space : NOTE_LENGTH).strip();
		}
		if (clean.isEmpty()) {
			return "";
		}
		notes.add(clean);
		while (notes.size() > NOTES_KEPT) {
			notes.removeFirst();
		}
		return clean;
	}

	/** Drops the note of this number, counted from 1. True if there was one. */
	boolean unnote(int number) {
		if (number < 1 || number > notes.size()) {
			return false;
		}
		notes.remove(number - 1);
		return true;
	}

	/** The notes on one line for the model, numbered as the player sees them, or nothing. */
	String notesLine() {
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < notes.size(); i++) {
			out.append(out.isEmpty() ? "" : "; ").append(i + 1).append(") ").append(notes.get(i));
		}
		return out.toString();
	}

	/** Keeps one exchange. A long reply is kept only up to a sentence end near {@link Replies#MAX_KEPT}: enough for the thread of the talk. */
	void remember(String persona, String user, String reply) {
		List<Turn> turns = history.computeIfAbsent(persona, key -> new ArrayList<>());
		turns.add(new Turn(user, Replies.clip(reply, Replies.MAX_KEPT)));
		while (turns.size() > STORED) {
			turns.removeFirst();
		}
	}
}
