package com.civilcraft.politics;

import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.State.Citizen;
import java.util.List;
import java.util.UUID;

/** Reaches the package-private government state for the client play test (PlayTownTest). */
public final class TownAccess {
	private TownAccess() {
	}

	/** Makes the player a known citizen who has been a member long enough and has played long enough to stand and vote. */
	public static void seed(UUID id, String name, int ageDays, int hoursPlayed) {
		long now = Government.now();
		Citizen citizen = Government.state().citizens.computeIfAbsent(id, key -> new Citizen());
		citizen.name = name;
		citizen.firstSeen = now - ageDays * Government.DAY;
		citizen.playMs = hoursPlayed * Government.HOUR;
		citizen.lastSeen = now;
		Government.save();
	}

	public static String phase() {
		return Government.phase().name();
	}

	public static UUID chair() {
		return Government.state().chair;
	}

	public static UUID vice() {
		return Government.state().vice;
	}

	public static UUID judge() {
		return Government.state().judge;
	}

	public static int candidates() {
		return Government.state().candidates.size();
	}

	public static String chairNote() {
		State.Result result = Government.state().result;
		if (result == null || result.offices.get(Office.CHAIR) == null) {
			return "(no result)";
		}
		return result.offices.get(Office.CHAIR).note + " | tally " + result.offices.get(Office.CHAIR).tally.size();
	}

	public static void seat(UUID chair, UUID vice) {
		if (chair != null) {
			Election.assign(Office.CHAIR, chair);
		}
		if (vice != null) {
			Election.assign(Office.VICE_CHAIR, vice);
		}
	}

	public static int rate(String kind) {
		return Taxes.rate(Taxes.Kind.valueOf(kind));
	}

	public static String setTax(UUID actor, String kind, int value) {
		return Taxes.set(actor, Taxes.Kind.valueOf(kind), value, Government.now());
	}

	public static int vetoable() {
		return Decisions.vetoable(Government.now()).size();
	}

	public static long landDue(int tier) {
		return Taxes.landDue(tier);
	}

	public static long treasury() {
		return Treasury.national().balance();
	}

	public static String grant(UUID actor, String settlementId, long amount) {
		return Powers.grant(actor, settlementId, amount, Government.now());
	}

	public static String foundParty(UUID leader, String name, List<UUID> others) {
		String problem = Parties.startFounding(leader, name, 0, others, Government.now());
		if (problem != null) {
			return problem;
		}
		for (UUID other : others) {
			problem = Parties.acceptFounding(other, Government.now());
			if (problem != null) {
				return problem;
			}
		}
		return null;
	}

	public static String partyOf(UUID player) {
		State.Party party = Parties.of(player);
		return party == null ? null : party.name + " perk=" + party.perk + " members=" + party.members.size();
	}

	public static String donate(UUID player, long amount) {
		return Parties.donate(player, amount);
	}
}
