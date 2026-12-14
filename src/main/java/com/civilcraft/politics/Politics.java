package com.civilcraft.politics;

import com.civilcraft.assistant.Assistant;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.text.Txt;
import com.civilcraft.politics.State.OfficeResult;
import com.civilcraft.politics.crisis.Crises;
import com.civilcraft.politics.State.Poll;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.station.NoticeBoard;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The national government: elections, offices, taxes, perks, impeachment, coups and parties.
 * Other features call {@link Taxes}, {@link Perks}, {@link Government} and {@link Parties}.
 */
public final class Politics {
	private static final int CITIZEN_TICK_SECONDS = 30;
	private static int seconds;

	private Politics() {
	}

	public static void init() {
		ActLog.broadcaster = Sys::broadcast;
		StationTypes.register(Podium.type());
		StationTypes.register(Monument.type());
		PlayerStats.addSource((player, out) -> {
			Perks.addStats(out);
			Parties.addStats(player.getUUID(), out);
		});
		// Ahead of the Capitol's own rule, which would refuse every fight inside it.
		Protection.addRule(Protection.FIRST + 50, CoupEvent::pvpRule);
		addHud();
		MainMenu.add(30, Icon.of(Items.GOLDEN_HELMET).name("&6Government").lore("&7Offices, taxes, perks,", "&7votes and parties"),
			player -> new GovMenu(player).open());

		ServerPlayerEvents.JOIN.register(Politics::joined);
		ServerPlayerEvents.LEAVE.register(player -> {
			Citizens.seen(player.getUUID(), Government.now());
			CoupEvent.left(player);
			Titles.left(player);
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Government.state().lastCitizenTick = 0;
			Lockup.ensureHolding();
			Titles.clearAll(server);
			seconds = 0;
			Tasks.every(20, Politics::tick);
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(Titles::clearAll);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			CoupEvent.reset();
			Parties.reset();
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> GovCommand.register(dispatcher));
		Crises.init();
	}

	/** True on the Capitol plaza while a coup is under way: fighting is allowed there and the Capitol's death protection should not apply. */
	public static boolean coupZone(ServerLevel level, BlockPos pos) {
		return CoupEvent.inPvpZone(level, pos);
	}

	private static void joined(ServerPlayer player) {
		long now = Government.now();
		boolean first = !Government.state().citizens.containsKey(player.getUUID());
		Citizens.join(player.getUUID(), player.getPlainTextName(), now);
		if (first) {
			Tasks.later(40, () -> Assistant.say(player, "Oh, you're awake. Hi " + player.getPlainTextName() + ". I'm " + Assistant.name() + ". I live just behind your left ear. Type /ai and ask me anything."));
		}
		CoupEvent.joined(player);
		Lockup.jailNow(player);
		String title = Government.title(player.getUUID());
		if (title != null) {
			Txt.send(player, "&6Welcome back, " + title + ". Open /gov to act.");
		}
	}

	private static void tick() {
		long now = Government.now();
		if (seconds++ % CITIZEN_TICK_SECONDS == 0) {
			List<UUID> online = new ArrayList<>();
			for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
				online.add(player.getUUID());
			}
			Citizens.tick(online, now);
		}
		announce(Election.advance(now));
		if (seconds % CITIZEN_TICK_SECONDS == 1) {
			Vacancies.tick(now);
		}
		String reminder = Election.reminder(now);
		if (reminder != null) {
			ActLog.notice(reminder);
		}
		Election.payRefunds();
		Impeachment.expire(now);
		Polls.tick(now);
		Decisions.prune(now);
		Court.prune(now);
		Perks.dailyUpkeep(now);
		Parties.tick(now);
		Coup.checkDictator(now);
		CoupEvent.tick(now);
		Lockup.tick(now);
		Titles.refresh();
	}

	static void announce(List<Election.Transition> transitions) {
		for (Election.Transition transition : transitions) {
			switch (transition.entered()) {
				case NOMINATION -> {
					Config config = Config.get();
					ActLog.announce("Site election cycle open. Nominations run for " + config.electionNominationHours + " hours. Standing needs "
						+ Citizens.CANDIDATE_PLAY_MS / Government.HOUR + " hours played and " + Citizens.CANDIDATE_MEMBER_MS / Government.DAY + " days as a member. File in /gov: "
						+ Txt.num(Election.CHAIR_FEE) + " coins for Chair, " + Txt.num(Election.JUDGE_FEE) + " for Judge.");
				}
				case VOTING -> ActLog.announce("Nominations closed. Voting is open for " + Config.get().electionVotingHours + " hours. Vote with /vote. You need "
					+ Citizens.VOTER_PLAY_MS / Government.HOUR + " hours played and " + Citizens.VOTER_MEMBER_MS / Government.DAY + " days as a member.");
				case TERM -> {
					if (transition.result() == null) {
						ActLog.announce("New term logged.");
					} else {
						ceremony(transition.result());
					}
				}
			}
		}
	}

	/** The count: every office in chat, a title for everyone and a beam over the podium. */
	private static void ceremony(State.Result result) {
		for (Office office : new Office[] {Office.CHAIR, Office.JUDGE}) {
			OfficeResult outcome = result.offices.get(office);
			if (outcome == null) {
				continue;
			}
			List<String> parts = new ArrayList<>();
			for (State.Tally tally : outcome.tally) {
				parts.add(Citizens.name(tally.candidate) + " " + tally.votes);
			}
			if (outcome.winner == null) {
				ActLog.announce(office.title + (parts.isEmpty() ? "" : " (" + String.join(", ", parts) + ")") + ": " + outcome.note);
			} else {
				ActLog.announce(Citizens.name(outcome.winner) + " is seated as " + office.title + "." + (Clerk.How.ELECTED.note.equals(outcome.note) ? "" : " " + outcome.note) + (office == Office.CHAIR ? " Budget authority transferred." : ""));
				ActLog.log(office.title + " count: " + String.join(", ", parts) + ".");
			}
		}
		UUID chair = Government.chair();
		String headline = chair == null ? "&6&lThe Chair stays empty" : "&6&lChair " + Citizens.name(chair);
		String sub = "&7Vice Chair &f" + name(Government.viceChair()) + " &8| &7Judge &f" + name(Government.judge());
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			Txt.title(player, headline, sub, 10, 100, 30);
		}
		StationType type = StationTypes.get("election_podium");
		Station podium = type == null ? null : Stations.ofType(type).stream().findFirst().orElse(null);
		ServerLevel level = podium == null ? null : Tasks.server().getLevel(podium.dimension);
		if (podium != null && level != null) {
			Vec3 at = Vec3.atBottomCenterOf(podium.pos);
			Beam.sky(level, at, 200, 0xFFD700);
			Sfx.risingChime(level, at, 6, 3, 0.8f);
		}
	}

	static String name(@Nullable UUID id) {
		return id == null ? "vacant" : Citizens.name(id);
	}

	/** Tells the player what happened: the problem in red, or the done message in green. */
	static boolean tell(ServerPlayer player, @Nullable String problem, String done) {
		Txt.send(player, problem != null ? "&c" + problem : "&a" + done);
		return problem == null;
	}

	private static void addHud() {
		NoticeBoard.addLine(10, () -> {
			State s = Government.state();
			if (s.dictator != null) {
				return Txt.of("&7Ruler &cDictator " + Citizens.name(s.dictator));
			}
			return Txt.of("&7Chair &f" + name(Government.chair()));
		});
		NoticeBoard.addLine(11, () -> {
			StringBuilder line = new StringBuilder("&7Taxes ");
			for (Taxes.Kind kind : Taxes.Kind.values()) {
				line.append("&8").append(kind.label.split(" ")[0]).append(" &f").append(kind.format(Taxes.rate(kind))).append("  ");
			}
			return Txt.of(line.toString().stripTrailing());
		});
		NoticeBoard.addLine(12, () -> {
			List<String> names = Perks.active().stream().map(perk -> perk.label).toList();
			return Txt.of("&7Perks &f" + (names.isEmpty() ? "none" : String.join("&7, &f", names)));
		});
		NoticeBoard.addLine(13, () -> {
			State s = Government.state();
			String what = switch (s.phase) {
				case TERM -> "Nominations open in";
				case NOMINATION -> "Nominations close in";
				case VOTING -> "Voting closes in";
			};
			return Txt.of("&7" + what + " &f" + Txt.time(Election.timeLeft(Government.now()) / 1000));
		});

		Sidebar.addLine(5, player -> {
			if (!Government.electionRunning()) {
				State s = Government.state();
				if (s.dictator != null) {
					return null;
				}
				if (s.chair == null) {
					return Txt.of("&6Chair seat open &7next vote &f" + Txt.time(Election.timeLeft(Government.now()) / 1000));
				}
				long left = Election.timeLeft(Government.now());
				return left <= Schedule.OPENING_REMINDER_MS ? Txt.of("&6Nominations in &f" + Txt.time(left / 1000)) : null;
			}
			return Txt.of("&6" + Government.phase().label + " &f" + Txt.time(Election.timeLeft(Government.now()) / 1000));
		});
		Sidebar.addLine(6, player -> {
			State s = Government.state();
			long now = Government.now();
			if (!s.polls.isEmpty()) {
				Poll poll = s.polls.get(0);
				return Txt.of("&eVote &f" + Txt.time((poll.end - now) / 1000));
			}
			if (!s.petitions.isEmpty()) {
				State.Petition petition = s.petitions.get(0);
				return Txt.of("&ePetition &f" + Impeachment.count(petition, now) + "&7/&f" + Impeachment.needed(petition.office, now));
			}
			return null;
		});
		Sidebar.addLine(7, player -> {
			State.Attempt attempt = Coup.current();
			return attempt == null ? null : Txt.of("&c" + (attempt.revolution ? "Revolution " : "Coup ") + "&f" + Txt.time(attempt.heldMs / 1000) + "&7/&f" + Txt.time(Coup.HOLD_MS / 1000));
		});
	}


}
