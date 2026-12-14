package com.civilcraft.politics;

import static com.civilcraft.politics.Government.DAY;

import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.State.Party;
import com.civilcraft.stats.StatMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** At most three parties, each with a fund, a tag beside its members' names and one perk for its members. */
public final class Parties {
	public static final int MAX_PARTIES = 3;
	public static final int MIN_MEMBERS = 3;
	public static final long FEE = 100_000;
	static final long GRACE_MS = 3 * DAY;
	static final long COOLDOWN_MS = 3 * DAY;
	private static final long INVITE_MS = 5 * 60 * 1000;
	private static final long FOUNDING_MS = 2 * 60 * 1000;

	public record Colour(String name, int rgb) {
	}

	public static final List<Colour> COLOURS = List.of(
		new Colour("Crimson", 0xE03C3C), new Colour("Azure", 0x3C8CE0), new Colour("Emerald", 0x3CC063), new Colour("Amber", 0xF0B020),
		new Colour("Violet", 0x9A4CE0), new Colour("Teal", 0x20B8B0), new Colour("Rose", 0xF070A8), new Colour("Slate", 0x8898A8));

	/** Three founders must agree before the fee is paid and the party registered. */
	static final class Founding {
		String name;
		int colour;
		UUID leader;
		Set<UUID> invited = new LinkedHashSet<>();
		Set<UUID> accepted = new LinkedHashSet<>();
		long expires;
	}

	private record Invite(String party, long expires) {
	}

	private static final Map<UUID, Invite> INVITES = new HashMap<>();
	private static final Map<UUID, Founding> FOUNDINGS = new HashMap<>();

	private Parties() {
	}

	static void reset() {
		INVITES.clear();
		FOUNDINGS.clear();
	}

	public static @Nullable Party of(UUID player) {
		for (Party party : Government.state().parties) {
			if (party.members.contains(player)) {
				return party;
			}
		}
		return null;
	}

	static List<Party> all() {
		return List.copyOf(Government.state().parties);
	}

	static @Nullable Party byId(String id) {
		return Government.state().parties.stream().filter(p -> p.id.equals(id)).findFirst().orElse(null);
	}

	static Treasury fund(Party party) {
		return Treasury.account("party:" + party.id);
	}

	/** The coloured tag shown beside a member's name, or "" for players without a party. */
	public static String tag(UUID player) {
		Party party = of(player);
		return party == null ? "" : "&#" + String.format("%06x", COLOURS.get(party.colour).rgb()) + "[" + party.name + "]";
	}

	static String normalise(String name) {
		return name.trim().replaceAll("\s+", " ");
	}

	static @Nullable String nameProblem(String name) {
		if (!name.matches("[A-Za-z0-9][A-Za-z0-9 ]{1,14}[A-Za-z0-9]")) {
			return "A party name is 3 to 16 letters, digits or spaces.";
		}
		for (Party party : Government.state().parties) {
			if (party.name.equalsIgnoreCase(name)) {
				return "That name is taken.";
			}
		}
		return null;
	}

	static boolean colourTaken(int colour) {
		return Government.state().parties.stream().anyMatch(p -> p.colour == colour);
	}

	private static @Nullable String joinProblem(UUID player, long now) {
		if (of(player) != null) {
			return Citizens.name(player) + " already belongs to a party.";
		}
		Long until = Government.state().partyCooldown.get(player);
		if (until != null && until > now) {
			return Citizens.name(player) + " left a party lately and cannot join another for " + Txt.time((until - now) / 1000) + ".";
		}
		return null;
	}

	/** The leader names the party and the two other founders, who must each accept. */
	static @Nullable String startFounding(UUID leader, String name, int colour, Collection<UUID> others, long now) {
		State s = Government.state();
		if (s.parties.size() >= MAX_PARTIES) {
			return "The nation already has " + MAX_PARTIES + " parties.";
		}
		String problem = nameProblem(name);
		if (problem != null) {
			return problem;
		}
		if (colour < 0 || colour >= COLOURS.size() || colourTaken(colour)) {
			return "Pick a colour no other party uses.";
		}
		if (others.size() != MIN_MEMBERS - 1 || others.contains(leader)) {
			return "A party needs three founders: you and two others.";
		}
		for (UUID founder : concat(leader, others)) {
			problem = joinProblem(founder, now);
			if (problem != null) {
				return problem;
			}
		}
		if (Coins.purse(leader) < FEE) {
			return "Registering a party costs " + Txt.num(FEE) + " coins.";
		}
		Founding founding = new Founding();
		founding.name = name;
		founding.colour = colour;
		founding.leader = leader;
		founding.invited.addAll(others);
		founding.expires = now + FOUNDING_MS;
		FOUNDINGS.put(leader, founding);
		return null;
	}

	static @Nullable Founding foundingFor(UUID invitee, long now) {
		FOUNDINGS.values().removeIf(f -> f.expires <= now);
		for (Founding founding : FOUNDINGS.values()) {
			if (founding.invited.contains(invitee) && !founding.accepted.contains(invitee)) {
				return founding;
			}
		}
		return null;
	}

	/** Registers the party once both invited founders have accepted. */
	static @Nullable String acceptFounding(UUID invitee, long now) {
		Founding founding = foundingFor(invitee, now);
		if (founding == null) {
			return "Nobody is asking you to found a party.";
		}
		String problem = joinProblem(invitee, now);
		if (problem != null) {
			return problem;
		}
		founding.accepted.add(invitee);
		if (!founding.accepted.containsAll(founding.invited)) {
			return null;
		}
		FOUNDINGS.remove(founding.leader);
		return register(founding, now);
	}

	private static @Nullable String register(Founding founding, long now) {
		State s = Government.state();
		String problem = s.parties.size() >= MAX_PARTIES ? "The nation already has " + MAX_PARTIES + " parties." : nameProblem(founding.name);
		if (problem == null && colourTaken(founding.colour)) {
			problem = "That colour was taken.";
		}
		if (problem == null) {
			problem = joinProblem(founding.leader, now);
		}
		if (problem != null) {
			return problem;
		}
		if (!Coins.take(founding.leader, FEE, Reason.UPKEEP, "Party registration: " + founding.name)) {
			return "The founder no longer carries " + Txt.num(FEE) + " coins.";
		}
		Party party = new Party();
		party.id = Government.newId();
		party.name = founding.name;
		party.colour = founding.colour;
		party.leader = founding.leader;
		party.members.add(founding.leader);
		party.members.addAll(founding.accepted);
		s.parties.add(party);
		Government.save();
		ActLog.announce("Party registered: " + party.name + ". Lead: " + Citizens.name(party.leader) + ".");
		return null;
	}

	private static List<UUID> concat(UUID first, Collection<UUID> rest) {
		List<UUID> out = new ArrayList<>(rest);
		out.addFirst(first);
		return out;
	}

	static @Nullable String invite(UUID inviter, UUID target, long now) {
		Party party = of(inviter);
		if (party == null) {
			return "You are not in a party.";
		}
		String problem = joinProblem(target, now);
		if (problem != null) {
			return problem;
		}
		INVITES.put(target, new Invite(party.id, now + INVITE_MS));
		return null;
	}

	static @Nullable Party invitedTo(UUID player, long now) {
		Invite invite = INVITES.get(player);
		if (invite == null || invite.expires <= now) {
			INVITES.remove(player);
			return null;
		}
		return byId(invite.party);
	}

	static @Nullable String join(UUID player, long now) {
		Party party = invitedTo(player, now);
		if (party == null) {
			return "You have no party invitation.";
		}
		String problem = joinProblem(player, now);
		if (problem != null) {
			return problem;
		}
		INVITES.remove(player);
		party.members.add(player);
		Government.save();
		ActLog.log(Citizens.name(player) + " joined the " + party.name + " party.");
		return null;
	}

	static @Nullable String leave(UUID player, long now) {
		Party party = of(player);
		if (party == null) {
			return "You are not in a party.";
		}
		remove(party, player, now);
		ActLog.log(Citizens.name(player) + " left the " + party.name + " party.");
		return null;
	}

	static @Nullable String kick(UUID leader, UUID target, long now) {
		Party party = of(leader);
		if (party == null || !party.leader.equals(leader)) {
			return "Only the party leader can remove members.";
		}
		if (leader.equals(target) || !party.members.contains(target)) {
			return "That player is not another member of your party.";
		}
		remove(party, target, now);
		ActLog.log(Citizens.name(target) + " was removed from the " + party.name + " party.");
		return null;
	}

	private static void remove(Party party, UUID player, long now) {
		State s = Government.state();
		party.members.remove(player);
		s.partyCooldown.put(player, now + COOLDOWN_MS);
		if (party.members.isEmpty()) {
			dissolve(party, "it has no members left");
		} else if (party.leader.equals(player)) {
			UUID heir = Clerk.heir(members(party), player, now);
			party.leader = heir != null ? heir : party.members.iterator().next();
		}
		Government.save();
	}

	/** Coins into the party fund. No cap and no refund. */
	static @Nullable String donate(UUID player, long amount) {
		Party party = of(player);
		if (party == null) {
			return "You are not in a party.";
		}
		if (amount <= 0 || !fund(party).collectFrom(player, amount, Reason.POLITICS, "Donation by " + Citizens.name(player))) {
			return "You do not carry that much.";
		}
		return null;
	}

	/** The leader picks the party perk; it may be switched once per term. */
	static @Nullable String pickPerk(UUID leader, PartyPerk perk, long now) {
		State s = Government.state();
		Party party = of(leader);
		if (party == null || !party.leader.equals(leader)) {
			return "Only the party leader picks the perk.";
		}
		if (party.perk == perk) {
			return "That is already your perk.";
		}
		if (party.perk != null && party.perkTerm == s.termStart) {
			return "The perk was already picked this term.";
		}
		if (fund(party).balance() < PartyPerk.UPKEEP) {
			return "The party fund needs " + Txt.num(PartyPerk.UPKEEP) + " coins to cover a day.";
		}
		party.perk = perk;
		party.perkActive = true;
		party.perkTerm = s.termStart;
		Government.save();
		ActLog.log("The " + party.name + " party chose " + perk.label + ".");
		return null;
	}

	/** Midnight: each party pays for its perk from its own fund, or loses it for the day. */
	static void dailyUpkeep() {
		for (Party party : Government.state().parties) {
			if (party.perk != null) {
				party.perkActive = fund(party).take(PartyPerk.UPKEEP, Reason.UPKEEP, party.name + " perk upkeep");
			}
		}
		Government.save();
	}

	/**
	 * A party under three members for three days is dissolved and its fund goes to the Treasury. A leader who has left
	 * hands the lead to the longest-played active member; a party nobody has visited for 45 days is dissolved.
	 */
	static void tick(long now) {
		for (Party party : List.copyOf(Government.state().parties)) {
			List<Clerk.Member> members = members(party);
			if (Clerk.ghostParty(members, now)) {
				dissolve(party, "nobody in it has been seen for " + Clerk.GHOST_PARTY_MS / DAY + " days");
				continue;
			}
			if (Clerk.left(Citizens.lastSeen(party.leader), now)) {
				UUID heir = Clerk.heir(members, party.leader, now);
				if (heir != null) {
					party.leader = heir;
					Government.save();
					ActLog.announce("The " + party.name + " party has a new leader: " + Citizens.name(heir) + ". The old leader has been away for " + Clerk.LEFT_MS / DAY + " days.");
				}
			}
			if (party.members.size() >= MIN_MEMBERS) {
				party.belowSince = 0;
			} else if (party.belowSince == 0) {
				party.belowSince = now;
			} else if (now - party.belowSince >= GRACE_MS) {
				dissolve(party, "it had fewer than " + MIN_MEMBERS + " members for 3 days");
			}
		}
	}

	private static List<Clerk.Member> members(Party party) {
		List<Clerk.Member> members = new ArrayList<>();
		for (UUID id : party.members) {
			members.add(new Clerk.Member(id, Citizens.playMs(id), Citizens.lastSeen(id)));
		}
		return members;
	}

	private static void dissolve(Party party, String why) {
		Treasury fund = fund(party);
		long left = fund.balance();
		if (left > 0) {
			fund.transferTo(Treasury.national(), left, Reason.POLITICS, "Dissolved party " + party.name);
		}
		Government.state().parties.remove(party);
		Government.save();
		ActLog.announce("Party dissolved: " + party.name + ". Reason: " + why + ".");
	}

	/** The party's perk if the player's party has one and has paid for it. */
	public static @Nullable PartyPerk perkOf(UUID player) {
		Party party = of(player);
		return party != null && party.perkActive ? party.perk : null;
	}

	private static int multiplier(Party party) {
		UUID chair = Government.chair();
		return chair != null && party.members.contains(chair) ? 2 : 1;
	}

	/** The perk's percentage effect for this player: 0 unless their party runs exactly this perk and has paid. */
	public static double percent(UUID player, PartyPerk perk) {
		Party party = of(player);
		return party != null && party.perkActive && party.perk == perk ? perk.percent * multiplier(party) : 0;
	}

	/** Adds the party perk's stat bonus to {@code out}. */
	static void addStats(UUID player, StatMap out) {
		Party party = of(player);
		if (party != null && party.perkActive && party.perk != null && party.perk.stat != null) {
			out.add(party.perk.stat, party.perk.statAmount * multiplier(party));
		}
	}
}
