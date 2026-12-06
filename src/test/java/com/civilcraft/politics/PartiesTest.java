package com.civilcraft.politics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.State.Party;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PartiesTest extends PoliticsFixture {
	UUID a;
	UUID b;
	UUID c;
	UUID d;

	@BeforeEach
	void people() {
		a = citizen("Ann");
		b = citizen("Ben");
		c = citizen("Cat");
		d = citizen("Dan");
	}

	private Party found(UUID leader, String name, int colour, UUID second, UUID third) {
		assertNull(Parties.startFounding(leader, name, colour, List.of(second, third), now));
		assertNull(Parties.acceptFounding(second, now));
		assertNull(Parties.acceptFounding(third, now));
		return Parties.of(leader);
	}

	@Test
	void threeFoundersAcceptAndTheLeaderPaysTheFee() {
		long purse = Coins.purse(a);
		assertNull(Parties.startFounding(a, "Lodge Folk", 0, List.of(b, c), now));
		assertNull(Parties.of(a));
		assertNull(Parties.acceptFounding(b, now));
		assertNull(Parties.of(a));
		assertNull(Parties.acceptFounding(c, now));
		Party party = Parties.of(a);
		assertEquals("Lodge Folk", party.name);
		assertEquals(members(a, b, c), party.members);
		assertEquals(a, party.leader);
		assertEquals(purse - 100_000, Coins.purse(a));
		assertEquals(party, Parties.of(c));
		assertTrue(Parties.tag(b).endsWith("[Lodge Folk]"));
		assertEquals("", Parties.tag(d));
	}

	private static java.util.Set<UUID> members(UUID x, UUID y, UUID z) {
		return new java.util.LinkedHashSet<>(List.of(x, y, z));
	}

	@Test
	void foundingRules() {
		assertNotNull(Parties.startFounding(a, "X", 0, List.of(b, c), now));
		assertNotNull(Parties.startFounding(a, "Fine Name", 0, List.of(b), now));
		assertNotNull(Parties.startFounding(a, "Fine Name", 9, List.of(b, c), now));
		assertNotNull(Parties.startFounding(a, "Fine Name", 0, List.of(a, b), now));
		Coins.take(d, Coins.purse(d), com.civilcraft.economy.Reason.ADMIN, "test");
		assertNotNull(Parties.startFounding(d, "Fine Name", 0, List.of(b, c), now));
		assertNotNull(Parties.acceptFounding(a, now));
	}

	@Test
	void nameAndColourAreUniqueAndThereAreAtMostThreeParties() {
		found(a, "Alpha", 0, b, c);
		UUID e = citizen("Eve");
		UUID f = citizen("Fay");
		UUID g = citizen("Gus");
		assertNotNull(Parties.startFounding(d, "alpha", 1, List.of(e, f), now));
		assertNotNull(Parties.startFounding(d, "Delta", 0, List.of(e, f), now));
		found(d, "Delta", 1, e, f);
		UUID h = citizen("Hal");
		UUID i = citizen("Ian");
		UUID j = citizen("Joy");
		found(g, "Gamma", 2, h, i);
		UUID k = citizen("Kit");
		UUID l = citizen("Lou");
		assertNotNull(Parties.startFounding(j, "Zeta", 3, List.of(k, l), now));
		assertEquals(3, Parties.all().size());
	}

	@Test
	void aMemberIsInAtMostOnePartyAndInvitesBringPeopleIn() {
		found(a, "Alpha", 0, b, c);
		assertNotNull(Parties.startFounding(d, "Beta", 1, List.of(a, c), now));
		assertNull(Parties.invite(b, d, now));
		assertNull(Parties.join(d, now));
		assertEquals(4, Parties.of(a).members.size());
		assertNotNull(Parties.join(d, now));
		assertNotNull(Parties.invite(d, a, now));
		assertNotNull(Parties.invite(citizen("Out"), citizen("Other"), now));
	}

	@Test
	void anInviteLapsesAfterFiveMinutes() {
		found(a, "Alpha", 0, b, c);
		Parties.invite(a, d, now);
		pass(6 * 60 * 1000);
		assertNotNull(Parties.join(d, now));
	}

	@Test
	void leavingStartsAThreeDayCooldownBeforeJoiningAnother() {
		found(a, "Alpha", 0, b, c);
		UUID e = citizen("Eve");
		UUID f = citizen("Fay");
		found(d, "Delta", 1, e, f);
		assertNull(Parties.leave(c, now));
		assertNull(Parties.of(c));
		assertNotNull(Parties.invite(d, c, now));
		pass(3 * DAY - 1);
		assertNotNull(Parties.invite(d, c, now));
		pass(1);
		assertNull(Parties.invite(d, c, now));
		assertNull(Parties.join(c, now));
		assertEquals(d, Parties.of(c).leader);
	}

	@Test
	void onlyTheLeaderKicksAndLeadershipPassesOn() {
		found(a, "Alpha", 0, b, c);
		assertNotNull(Parties.kick(b, c, now));
		assertNull(Parties.kick(a, c, now));
		assertNotNull(Parties.kick(a, a, now));
		assertNull(Parties.leave(a, now));
		assertEquals(b, Parties.of(b).leader);
	}

	@Test
	void donationsFillTheFundAndNothingComesBack() {
		found(a, "Alpha", 0, b, c);
		assertNull(Parties.donate(b, 50_000));
		assertEquals(50_000, Treasury.account("party:" + Parties.of(a).id).balance());
		assertNotNull(Parties.donate(d, 10));
		assertNotNull(Parties.donate(b, 100_000_000));
	}

	@Test
	void aPartyBelowThreeMembersForThreeDaysIsDissolvedIntoTheTreasury() {
		found(a, "Alpha", 0, b, c);
		Parties.donate(a, 30_000);
		Parties.leave(c, now);
		Parties.tick(now);
		pass(3 * DAY - 1);
		Parties.tick(now);
		assertNotNull(Parties.of(a));
		Parties.invite(a, d, now);
		pass(1);
		Parties.tick(now);
		assertNull(Parties.of(a));
		assertEquals(30_000, Treasury.national().balance());
		assertTrue(Parties.all().isEmpty());
	}

	@Test
	void backToThreeMembersResetsTheGrace() {
		found(a, "Alpha", 0, b, c);
		Parties.leave(c, now);
		Parties.tick(now);
		pass(2 * DAY);
		Parties.invite(a, d, now);
		Parties.join(d, now);
		Parties.tick(now);
		pass(2 * DAY);
		Parties.tick(now);
		assertNotNull(Parties.of(a));
		assertEquals(0, Parties.of(a).belowSince);
	}

	@Test
	void theLeaderPicksOnePerkPerTermPaidFromTheFund() {
		found(a, "Alpha", 0, b, c);
		assertNotNull(Parties.pickPerk(a, PartyPerk.IRON_PACT, now));
		Parties.donate(a, 60_000);
		assertNotNull(Parties.pickPerk(b, PartyPerk.IRON_PACT, now));
		assertNull(Parties.pickPerk(a, PartyPerk.IRON_PACT, now));
		assertNotNull(Parties.pickPerk(a, PartyPerk.DIGGERS_GUILD, now));
		assertEquals(PartyPerk.IRON_PACT, Parties.perkOf(c));
		assertNull(Parties.perkOf(d));
		StatMap stats = new StatMap();
		Parties.addStats(b, stats);
		assertEquals(10, stats.get(Stat.DEFENSE));
		assertEquals(5, Parties.percent(b, PartyPerk.IRON_PACT));
		assertEquals(0, Parties.percent(b, PartyPerk.WARDENS_LODGE));
		assertEquals(0, Parties.percent(d, PartyPerk.IRON_PACT));
	}

	@Test
	void theFundPaysUpkeepAtMidnightAndTheNextTermAllowsASwitch() {
		found(a, "Alpha", 0, b, c);
		Parties.donate(a, 50_000);
		Perks.dailyUpkeep(now);
		Parties.pickPerk(a, PartyPerk.DIGGERS_GUILD, now);
		pass(17 * HOUR);
		Perks.dailyUpkeep(now);
		assertEquals(30_000, Treasury.account("party:" + Parties.of(a).id).balance());
		assertNotNull(Parties.perkOf(a));
		pass(DAY);
		Perks.dailyUpkeep(now);
		assertEquals(10_000, Treasury.account("party:" + Parties.of(a).id).balance());
		pass(DAY);
		Perks.dailyUpkeep(now);
		assertNull(Parties.perkOf(a));
		assertEquals(10_000, Treasury.account("party:" + Parties.of(a).id).balance());
		Government.state().termStart = now;
		Parties.donate(a, 50_000);
		assertNull(Parties.pickPerk(a, PartyPerk.FARMERS_LEAGUE, now));
		assertEquals(PartyPerk.FARMERS_LEAGUE, Parties.perkOf(a));
	}

	@Test
	void perksDoubleWhileAMemberIsChair() {
		found(a, "Alpha", 0, b, c);
		Parties.donate(a, 60_000);
		Parties.pickPerk(a, PartyPerk.MERCHANTS_UNION, now);
		UUID chair = citizen("Chair");
		seat(chair, null, null);
		assertEquals(0.5, Parties.percent(b, PartyPerk.MERCHANTS_UNION));
		assertEquals(150, rate(b));
		seat(c, null, null);
		assertEquals(1.0, Parties.percent(b, PartyPerk.MERCHANTS_UNION));
		assertEquals(100, rate(b));
		assertEquals(200, rate(d));
	}

	private long rate(UUID payer) {
		// Sales tax in basis points as the payer sees it: tax on 10,000 coins.
		return Taxes.amount(payer, 10_000, Taxes.Kind.SALES);
	}
}
