package com.civilcraft.world.copies;

import com.civilcraft.assistant.Reboot;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.CustomItems;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.records.Records;
import com.civilcraft.vfx.Clickable;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.tunnel.CopyDrops;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/**
 * The Way Out: what the system offers anybody who goes looking for one. A team signs on at the Capitol and is taken through four
 * of the copies it has opened, each deeper than the last, and fights what holds the way down in every one. A case fills as they
 * go. After each fight they take it home or risk it on the next. It always ends where it started.
 */
public final class Runs {
	private static final int MAX_TEAM = 4;
	private static final int COUNT_TICKS = 20 * 20;
	/** How far from the boss's place a team is set down. */
	private static final int DROP = 70;
	/** What each step is worth in the case. */
	private static final double[] WORTH = {1, 1.7, 2.8, 4.5};
	private static final int CHOOSE_TICKS = 20 * 60;

	/** What somebody is owed because they were not there to be handed it, and how many routes they have finished. */
	static final class Owed {
		static final ProfileKey<Owed> KEY = ProfileKey.of("way_out", Owed.class, Owed::new);
		Map<String, Integer> items = new LinkedHashMap<>();
		int finished;
	}

	private static final List<RunTrip> RUNS = new ArrayList<>();
	private static final List<UUID> SIGNED = new ArrayList<>();
	private static long signedAt;

	private Runs() {
	}

	static void init() {
		StationTypes.register(StationType.of("tunnel_gate", "&bThe Way Out").block(Blocks.CRYING_OBSIDIAN).prompt("Report")
			.dress((host, station) -> {
				Gateway.build(host, Gateway.OPEN_COLOUR, 0.4f);
				Dressing.label(host, 3.7, List.of(Txt.of("&b&lThe Way Out"), Txt.of("&8Transfers")));
			}).onUse((player, station) -> new Desk(player).open()));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Tasks.every(20, Runs::tick);
			Tasks.every(Config.get().tunnelAnnounceMinutes * 1200, () -> {
				if (!server.getPlayerList().getPlayers().isEmpty()) {
					Sys.broadcast("Extraction route available. Report to Transfers.");
				}
			});
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			RUNS.clear();
			SIGNED.clear();
		});
		ServerPlayerEvents.JOIN.register(player -> Tasks.later(20, () -> settle(player)));
		ServerPlayerEvents.LEAVE.register(player -> {
			if (SIGNED.remove(player.getUUID())) {
				Coins.give(player.getUUID(), Config.get().transferFee, Reason.TUNNEL_RUN, "Transfer fee returned");
			}
			RunTrip run = of(player.getUUID());
			if (run != null) {
				drop(run, player, true);
			}
		});
		// Dying on a run is a recovery: half a share, and home with everything still on you.
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (!(entity instanceof ServerPlayer player) || of(player.getUUID()) == null || Copies.of(player.level()) == null) {
				return true;
			}
			player.setHealth(player.getMaxHealth());
			player.removeAllEffects();
			player.clearFire();
			Reboot.begin(player, true);
			drop(of(player.getUUID()), player, false);
			return false;
		});
		BossFight.ENDED.register((fight, defeated) -> {
			if (defeated && fight instanceof CopyBoss boss) {
				for (RunTrip run : List.copyOf(RUNS)) {
					if (!run.cleared && run.copy() == boss.copy() && run.players().stream().anyMatch(player -> player.level() == boss.level())) {
						cleared(run, boss);
					}
				}
			}
		});
		line(0, (run, player) -> "&b&lThe Way Out &7" + (run.step + 1) + " of " + run.steps.size());
		line(1, (run, player) -> run.cleared ? "&aTake it or go on" : "&7Way down &f" + metres(run, player) + " m");
		line(4, (run, player) -> "&6Case &f" + Txt.num(run.coins) + " &8| &d" + run.samples());
		line(5, (run, player) -> "&7Window &f" + Txt.time(Math.max(0, (run.closes - Tasks.tick()) / 20)));
	}

	private static void line(int order, BiFunction<RunTrip, ServerPlayer, String> text) {
		Sidebar.addLine(order, player -> {
			RunTrip run = of(player.getUUID());
			return run == null || Copies.of(player.level()) != run.copy() ? (Component) null : Txt.of(text.apply(run, player));
		});
	}

	private static long metres(RunTrip run, ServerPlayer player) {
		CopySites.Placed place = CopyWorlds.sites(run.copy()).bossPlace();
		return place == null ? 0 : Math.round(Math.hypot(place.middleX() - player.getX(), place.middleZ() - player.getZ()));
	}

	private static @Nullable RunTrip of(UUID player) {
		for (RunTrip run : RUNS) {
			if (run.team.contains(player)) {
				return run;
			}
		}
		return null;
	}

	/** Whether this person is on a run, where dying and leaving go by the run's own rules. */
	public static boolean on(ServerPlayer player) {
		return of(player.getUUID()) != null;
	}

	// ------------------------------------------------------------------ signing on

	private static int secondsLeft() {
		return (int) Math.max(0, (COUNT_TICKS - (Tasks.tick() - signedAt) + 19) / 20);
	}

	private static void signOn(ServerPlayer player) {
		if (on(player) || SIGNED.contains(player.getUUID())) {
			return;
		}
		if (SIGNED.size() >= MAX_TEAM) {
			Txt.send(player, "&cThis transfer is full.");
			return;
		}
		long fee = Config.get().transferFee;
		if (!Coins.take(player.getUUID(), fee, Reason.TUNNEL_RUN, "Transfer fee")) {
			Txt.send(player, "&cThe fee is " + Txt.num(fee) + " coins.");
			return;
		}
		if (SIGNED.isEmpty()) {
			signedAt = Tasks.tick();
			Tasks.later(COUNT_TICKS, Runs::launch);
		}
		SIGNED.add(player.getUUID());
		for (ServerPlayer member : signed()) {
			Sys.say(member, "Transfer in " + secondsLeft() + " seconds. Team of " + SIGNED.size() + ".");
		}
	}

	private static List<ServerPlayer> signed() {
		return SIGNED.stream().map(id -> Tasks.server().getPlayerList().getPlayer(id)).filter(java.util.Objects::nonNull).toList();
	}

	private static void launch() {
		List<ServerPlayer> team = signed();
		SIGNED.clear();
		if (!team.isEmpty()) {
			start(team);
		}
	}

	static void start(List<ServerPlayer> team) {
		List<Copy> open = Copies.all().stream().filter(copy -> !copy.uncounted() && team.stream().anyMatch(player -> CopyLog.isOpen(player, copy))).toList();
		RunTrip run = new RunTrip(RunTrip.route(open));
		team.forEach(player -> run.team.add(player.getUUID()));
		RUNS.add(run);
		next(run);
	}

	// ------------------------------------------------------------------ the trip

	private static void next(RunTrip run) {
		clear(run);
		run.step++;
		run.cleared = false;
		run.closes = Tasks.tick() + Config.get().tunnelWindowMinutes * 1200L;
		Copy copy = run.copy();
		ServerLevel level = CopyWorlds.level(copy);
		CopySites.Placed place = CopyWorlds.sites(copy).bossPlace();
		if (place == null) {
			finish(run, 1);
			return;
		}
		// Whatever was beaten here a moment ago stands up again for a team that has paid to meet it.
		CopyState.world(copy).bossDown = 0;
		double angle = level.getRandom().nextDouble() * Math.PI * 2, far = DROP + Math.max(place.width(), place.depth()) / 2.0;
		BlockPos spot = CopyWorlds.stand(level, Landing.surface(level, (int) (place.middleX() + Math.cos(angle) * far), (int) (place.middleZ() + Math.sin(angle) * far)));
		for (ServerPlayer player : run.players()) {
			Trips.leaveFrom(player);
			CopyLog.of(player).walked.add(copy.number);
			CopyLog.changed(player);
			player.teleportTo(level, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, Set.of(), player.getYRot(), 0, true);
			player.resetFallDistance();
			Records.tunnelDepth(player, run.step + 1);
			Txt.title(player, copy.tint() + copy.name, "&7Copy " + copy.number + " &8| &7step " + (run.step + 1) + " of " + run.steps.size(), 10, 50, 20);
		}
		run.say("The route continues " + Math.round(far) + " m from here. Something is standing in it.");
	}

	private static void cleared(RunTrip run, CopyBoss boss) {
		run.cleared = true;
		run.closes = Tasks.tick() + CHOOSE_TICKS;
		Copy copy = run.copy();
		double worth = WORTH[Math.min(run.step, WORTH.length - 1)];
		run.coins += Math.round(9_000 * Math.pow(40, copy.depth()) * worth);
		run.items.merge(copy.part(), 1 + run.step, Integer::sum);
		run.items.merge(copy.ores().get(1).pureId(), (int) Math.round(6 * worth), Integer::sum);
		run.items.merge(copy.ores().get(3).pureId(), (int) Math.round(2 * worth), Integer::sum);
		if (run.last()) {
			double chance = CopyDrops.chance(CopyDrops.ECHO_LATTICE, (int) Double.parseDouble(copy.number), Set.of(CopyDrops.Need.RUN_BOSS));
			if (boss.level().getRandom().nextDouble() < chance) {
				run.items.merge(CopyDrops.ECHO_LATTICE.item(), 1, Integer::sum);
			}
			run.say("The route is clear. It comes out where you went in. Please do not be discouraged.");
			Tasks.later(100, () -> arrive(run));
			return;
		}
		run.say("The case holds " + Txt.num(run.coins) + " coins. Take it home or carry on down.");
		Scene scene = Scene.at(boss.level(), boss.centre()).budget(SceneVfx.Kind.ESSENTIAL, 4);
		Dressing.floatingItem(scene, new ItemStack(Items.ENDER_CHEST), 1.1);
		Dressing.label(scene, 2.2, Txt.of("&6&lTHE CASE"));
		Clickable.attach(scene, 1.8f, 2.2f, (player, attack) -> choose(run, player));
		run.prop = scene.start();
		run.players().forEach(player -> Tasks.later(40, () -> choose(run, player)));
	}

	private static void arrive(RunTrip run) {
		if (RUNS.contains(run)) {
			run.players().forEach(player -> {
				Profiles.of(player).get(Owed.KEY).finished++;
				Profiles.of(player).markDirty();
				Records.tunnelEnd(player);
			});
			finish(run, 1);
		}
	}

	private static void choose(RunTrip run, ServerPlayer player) {
		if (run.cleared && of(player.getUUID()) == run) {
			new Choice(player, run).open();
		}
	}

	private static void tick() {
		for (RunTrip run : List.copyOf(RUNS)) {
			if (run.players().isEmpty()) {
				clear(run);
				RUNS.remove(run);
			} else if (Tasks.tick() >= run.closes) {
				run.say(run.cleared ? "No answer was given. You have been recovered." : "The window has closed. You have been recovered with what could be saved.");
				finish(run, run.cleared ? 1 : 0.5);
			} else {
				run.players().stream().filter(player -> Copies.of(player.level()) != run.copy()).forEach(player -> drop(run, player, false));
			}
		}
	}

	private static void clear(RunTrip run) {
		if (run.prop != null) {
			run.prop.stop();
			run.prop = null;
		}
	}

	/** Shares out this much of the case evenly and sends everyone home. */
	private static void finish(RunTrip run, double share) {
		clear(run);
		RUNS.remove(run);
		List<ServerPlayer> players = run.players();
		long coins = Math.round(run.coins * share / players.size());
		for (int i = 0; i < players.size(); i++) {
			// Splitting what is left by how many are left to pay gives the last one the odd piece.
			pay(players.get(i), coins, run.split(share < 1 && i == players.size() - 1 ? share : 1.0 / (players.size() - i)));
			if (Copies.of(players.get(i).level()) != null) {
				Trips.home(players.get(i));
			}
		}
	}

	/** Somebody leaves early, by dying, going or logging out, with half of an even share. The rest stays in the case. */
	private static void drop(RunTrip run, ServerPlayer player, boolean gone) {
		double part = 0.5 / Math.max(1, run.team.size());
		run.team.remove(player.getUUID());
		long coins = Math.round(run.coins * part);
		Map<String, Integer> share = run.split(part);
		if (gone) {
			Owed owed = Profiles.of(player).get(Owed.KEY);
			share.forEach((id, count) -> owed.items.merge(id, count, Integer::sum));
			Profiles.of(player).markDirty();
			if (coins > 0) {
				Coins.give(player.getUUID(), coins, Reason.TUNNEL_RUN, "Sample case");
			}
		} else {
			pay(player, coins, share);
			// The blow that did this may still be being dealt with, so the move waits a moment.
			Tasks.later(1, () -> {
				if (Copies.of(player.level()) != null) {
					Trips.home(player);
				}
			});
		}
		run.say(player.getGameProfile().name() + " has been recovered.");
	}

	private static void pay(ServerPlayer player, long coins, Map<String, Integer> items) {
		if (coins > 0) {
			Coins.give(player.getUUID(), coins, Reason.TUNNEL_RUN, "Sample case");
		}
		give(player, items);
		Sys.say(player, "Case paid: " + Txt.num(coins) + " coins and " + items.values().stream().mapToInt(Integer::intValue).sum() + " samples.");
	}

	private static void give(ServerPlayer player, Map<String, Integer> items) {
		items.forEach((id, count) -> {
			for (int left = count; left > 0; left -= 64) {
				player.getInventory().placeItemBackInInventory(CustomItems.stack(id, Math.min(64, left)), Prediction.SERVER_ONLY);
			}
		});
	}

	/** Hands over what a disconnect left owing. */
	private static void settle(ServerPlayer player) {
		if (player.hasDisconnected()) {
			return;
		}
		Owed owed = Profiles.of(player).get(Owed.KEY);
		if (!owed.items.isEmpty()) {
			give(player, Map.copyOf(owed.items));
			owed.items.clear();
			Profiles.of(player).markDirty();
			Sys.say(player, "The rest of your case has been paid.");
		}
	}

	// ------------------------------------------------------------------ menus

	/** The desk at the Capitol. */
	private static final class Desk extends Menu {
		Desk(ServerPlayer player) {
			super(player, "&bThe Way Out", 3);
			autoRefresh(20);
		}

		@Override
		protected void draw() {
			set(11, Icon.of(Items.GOLD_INGOT).name("&6Transfer fee").lore("&f" + Txt.num(Config.get().transferFee) + " coins each"));
			set(13, Icon.of(Items.ENDER_EYE).name("&bThe route").lore("&7Four of the copies your team has open,", "&7each one further down, with what holds", "&7each of them standing in the way.", "",
				"&7Routes finished: &f" + Profiles.of(player).get(Owed.KEY).finished, "&7Ways out found: &f0"));
			if (SIGNED.contains(player.getUUID())) {
				set(15, Icon.of(Items.CLOCK).name("&aSigned on").lore("&7Transfer in &f" + secondsLeft() + " &7seconds", "&7Team of &f" + SIGNED.size()));
			} else {
				set(15, Icon.of(Items.EMERALD).name("&a&lSign on").lore("&7Up to " + MAX_TEAM + " people", "", "&eClick to sign on"), () -> {
					signOn(player);
					refresh();
				});
			}
		}
	}

	/** Home with the case or on down with it. The first answer is the team's answer. */
	private static final class Choice extends Menu {
		private final RunTrip run;
		private final int step;

		Choice(ServerPlayer player, RunTrip run) {
			super(player, "&6The case", 3);
			this.run = run;
			this.step = run.step;
		}

		private boolean open(Runnable act) {
			player.closeContainer();
			boolean still = run.cleared && run.step == step && RUNS.contains(run);
			if (still) {
				act.run();
			}
			return still;
		}

		@Override
		protected void draw() {
			set(11, Icon.of(Items.BELL).name("&6Take it home").lore("&f" + Txt.num(run.coins) + " &7coins between you,", "&7and everything in the case.", "", "&eClick to leave with it"), () -> open(() -> {
				run.say(player.getGameProfile().name() + " called it.");
				finish(run, 1);
			}));
			if (!run.last()) {
				set(15, Icon.of(Items.ENDER_EYE).name("&bOn down").lore("&7To &f" + run.steps.get(run.step + 1).title(), "&7The case comes with you. Run out of time", "&7and half of it is lost.", "",
					"&eClick to go on"), () -> open(() -> next(run)));
			}
		}
	}
}
