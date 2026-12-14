package com.civilcraft.politics;

import static org.junit.jupiter.api.Assertions.assertNull;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Ledger;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/** A running nation on a controllable clock, with helpers to make citizens and move through the cycle. */
abstract class PoliticsFixture {
	static final long HOUR = Government.HOUR;
	static final long DAY = Government.DAY;
	/** 2027-01-15 08:00 UTC, so midnight is 16 hours away. */
	static final long START = 1_800_000_000_000L;

	@TempDir
	Path dir;

	long now;
	final List<UUID> everyone = new ArrayList<>();

	@BeforeAll
	static void loadClasses() throws ClassNotFoundException {
		// Static stores register themselves when their class initialises.
		Class.forName(Coins.class.getName());
		Class.forName(Treasury.class.getName());
		Class.forName(Ledger.class.getName());
		Class.forName(Government.class.getName());
	}

	@BeforeEach
	void start() {
		Config.get().startingPurse = 0;
		now = START;
		Government.clock = () -> now;
		Perks.zone = ZoneOffset.UTC;
		Parties.reset();
		JsonStore.loadAll(dir);
		Ledger.start(dir);
		if (!foundingElection()) {
			// Most tests are about an established nation: a term has just begun and nominations open in ten days.
			State s = Government.state();
			s.phase = Phase.TERM;
			s.phaseStart = now;
			s.termStart = now;
			s.phaseEnd = now + 10 * DAY;
		}
		Election.advance(now);
	}

	/** True for tests about a brand new server, where nobody holds office and the first election opens at once. */
	boolean foundingElection() {
		return false;
	}

	@AfterEach
	void stop() {
		Ledger.stop();
		JsonStore.unloadAll();
		Government.clock = System::currentTimeMillis;
		Perks.zone = java.time.ZoneId.systemDefault();
		everyone.clear();
	}

	/** An established player: 20 hours played over 30 days, 2 million coins, online now. */
	UUID citizen(String name) {
		UUID id = UUID.randomUUID();
		Citizens.join(id, name, now - 30 * DAY);
		Government.state().citizens.get(id).playMs = 20 * HOUR;
		Citizens.seen(id, now);
		Coins.give(id, 2_000_000, Reason.ADMIN, "test");
		everyone.add(id);
		return id;
	}

	UUID newcomer(String name) {
		UUID id = UUID.randomUUID();
		Citizens.join(id, name, now);
		everyone.add(id);
		return id;
	}

	void playHours(UUID id, long hours) {
		Government.state().citizens.get(id).playMs = hours * HOUR;
	}

	/** Time passes with everyone online. */
	void pass(long ms) {
		now += ms;
		for (UUID id : everyone) {
			Citizens.seen(id, now);
		}
	}

	void fundTreasury(long amount) {
		Treasury.national().give(amount, Reason.ADMIN, "test");
	}

	void nominationOpens() {
		pass(10 * DAY);
		Election.advance(now);
	}

	void votingOpens() {
		pass(48 * HOUR);
		Election.advance(now);
	}

	void votingCloses() {
		pass(48 * HOUR);
		Election.advance(now);
	}

	void file(UUID id, Office office) {
		assertNull(Election.file(id, office, null, now));
	}

	void vote(UUID voter, Office office, UUID candidate) {
		assertNull(Election.vote(voter, office, candidate, now));
	}

	/** Seats people directly, for tests about what the offices do. */
	void seat(UUID chair, UUID vice, UUID judge) {
		State s = Government.state();
		s.chair = chair;
		s.vice = vice;
		s.judge = judge;
	}
}
