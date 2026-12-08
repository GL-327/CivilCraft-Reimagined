package com.civilcraft.politics;

import com.civilcraft.core.text.Txt;
import com.civilcraft.politics.State.Candidate;
import com.civilcraft.politics.State.OfficeResult;
import com.civilcraft.politics.State.Poll;
import com.civilcraft.politics.State.Tally;
import com.civilcraft.vfx.Billboard;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.StationType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** The election podium: shows the phase, candidates and results, and opens the ballot, the nomination form or the overview. */
final class Podium {
	private static final int REFRESH_TICKS = 100;

	private Podium() {
	}

	static StationType type() {
		return StationType.of("election_podium", "&6Election Podium")
			.block(Blocks.CHISELED_QUARTZ_BLOCK)
			.prompt("Vote")
			.dress((host, station) -> {
				Dressing.floatingItem(host, new ItemStack(Items.WRITABLE_BOOK), 1.0);
				Billboard board = Dressing.label(host, 2.6, lines()).background(0x66000000);
				host.every(REFRESH_TICKS, () -> board.setLines(lines()));
			})
			.onUse((player, station) -> use(player));
	}

	static void use(ServerPlayer player) {
		switch (Government.phase()) {
			case NOMINATION -> new NominationMenu(player).open();
			case VOTING -> new BallotMenu(player).open();
			case TERM -> new GovMenu(player).open();
		}
	}

	static List<Component> lines() {
		State s = Government.state();
		long now = Government.now();
		List<Component> out = new ArrayList<>();
		out.add(Txt.of("&6&lElection Podium"));
		out.add(Txt.of("&8Site Administration"));
		out.add(Txt.of("&7" + s.phase.label + " &8| &f" + Txt.time(Election.timeLeft(now) / 1000) + " &7left"));
		switch (s.phase) {
			case NOMINATION, VOTING -> {
				addCandidates(out, Office.CHAIR);
				addCandidates(out, Office.JUDGE);
				if (s.phase == Phase.VOTING) {
					out.add(Txt.of("&7Votes cast &f" + Election.turnout() + " &7of &f" + Citizens.eligibleVoters(now) + " &7eligible"));
				}
			}
			case TERM -> {
				addHolder(out, "Chair", Government.chair());
				addHolder(out, "Vice Chair", Government.viceChair());
				addHolder(out, "Judge", Government.judge());
				if (s.dictator != null) {
					addHolder(out, "&cDictator", s.dictator);
				}
				addResult(out, s);
			}
		}
		for (Poll poll : s.polls) {
			out.add(Txt.of("&eVote: &f" + Polls.describe(poll) + " &7(" + Txt.time((poll.end - now) / 1000) + ")"));
		}
		if (Coup.current() != null) {
			out.add(Txt.of("&c&lThe Capitol is under attack"));
		}
		return out;
	}

	private static void addCandidates(List<Component> out, Office office) {
		List<String> names = new ArrayList<>();
		for (Candidate candidate : Election.candidates(office)) {
			names.add(Citizens.name(candidate.id));
		}
		out.add(Txt.of("&e" + office.title + ": &f" + (names.isEmpty() ? "&7none yet" : String.join("&7, &f", names))));
	}

	private static void addHolder(List<Component> out, String label, java.util.UUID holder) {
		out.add(Txt.of("&e" + label + ": &f" + (holder == null ? "&7vacant" : Citizens.name(holder))));
	}

	/** The count from the last election, kept on the podium until the next nominations open. */
	private static void addResult(List<Component> out, State s) {
		if (s.result == null) {
			return;
		}
		for (Office office : new Office[] {Office.CHAIR, Office.JUDGE}) {
			OfficeResult result = s.result.offices.get(office);
			if (result == null || result.tally.isEmpty()) {
				continue;
			}
			List<String> parts = new ArrayList<>();
			for (Tally tally : result.tally) {
				parts.add(Citizens.name(tally.candidate) + " " + tally.votes);
			}
			out.add(Txt.of("&8Last " + office.title + " vote: &7" + String.join(", ", parts)));
		}
	}
}
