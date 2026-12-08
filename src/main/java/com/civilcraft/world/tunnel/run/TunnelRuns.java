package com.civilcraft.world.tunnel.run;

import com.civilcraft.assistant.Reboot;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.hud.Sidebar;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import com.civilcraft.world.tunnel.Tunnel;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Tunnel runs: the gate at the Capitol where a team signs on, and the trip through the copies that follows. This class is
 * the front door: it holds the teams forming and the runs under way and wires the game's events to them.
 */
public final class TunnelRuns {
	private static final float GATE_SIZE = 0.4f;
	private static final int JOIN_DELAY_TICKS = 20;
	private static final double HOME_DISTANCE = 2.5;

	private static final List<Run> RUNS = new ArrayList<>();
	private static Signup signup = new Signup();

	private TunnelRuns() {
	}

	public static void init() {
		StationTypes.register(StationType.of("tunnel_gate", "&bThe Way Out")
			.block(Blocks.CRYING_OBSIDIAN)
			.prompt("Report")
			.dress((host, station) -> {
				Gateway.build(host, Gateway.OPEN_COLOUR, GATE_SIZE);
				Dressing.label(host, 7 * GATE_SIZE + 0.9, List.of(Txt.of("&b&lThe Way Out"), Txt.of("&8Transfers")));
			})
			.onUse((player, station) -> new GateMenu(player).open()));
		RunCommand.init();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Tasks.every(20, TunnelRuns::tick);
			Tasks.every(Config.get().tunnelAnnounceMinutes * 1200, () -> {
				if (!server.getPlayerList().getPlayers().isEmpty()) {
					Sys.broadcast("Extraction route available. Report to Transfers.");
				}
			});
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			RUNS.clear();
			signup = new Signup();
		});
		ServerPlayerEvents.JOIN.register(player -> Tasks.later(JOIN_DELAY_TICKS, () -> {
			if (!player.hasDisconnected()) {
				onJoin(player);
			}
		}));
		ServerPlayerEvents.LEAVE.register(TunnelRuns::onLeave);
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !(entity instanceof ServerPlayer player) || !recoverOnDeath(player));
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			Run run = runOf(mob);
			if (run != null) {
				run.killed();
			}
		});
		BossFight.ENDED.register((fight, defeated) -> {
			for (Run run : List.copyOf(RUNS)) {
				run.keeperEnded(fight, defeated);
			}
		});
		sidebar(0, run -> "&b&lCopy " + Txt.roman(run.depth()));
		sidebar(1, run -> "&7Fidelity &f" + Depths.fidelity(run.depth()) + "%");
		sidebarFor(2, (run, player) -> run.phase() == Phase.OPEN ? "&aOrigin open" : "&7Origin &f" + Math.round(run.distanceToOrigin(player)) + " m");
		sidebar(4, run -> "&6Case &f" + Txt.num(run.sample().coins()) + " &8| &d" + run.sample().itemCount());
		sidebar(5, run -> "&7Window &f" + Txt.time(run.windowSeconds()));
	}

	static void add(Run run) {
		RUNS.add(run);
	}

	static void remove(Run run) {
		RUNS.remove(run);
	}

	static @Nullable Run runOf(UUID player) {
		for (Run run : RUNS) {
			if (run.has(player)) {
				return run;
			}
		}
		return null;
	}

	private static @Nullable Run runOf(Entity mob) {
		for (String tag : mob.entityTags()) {
			if (tag.startsWith(Doubles.TAG)) {
				int id = Integer.parseInt(tag.substring(Doubles.TAG.length()));
				return RUNS.stream().filter(run -> run.id == id).findFirst().orElse(null);
			}
		}
		return null;
	}

	private static void tick() {
		for (Run run : List.copyOf(RUNS)) {
			run.tick();
		}
	}

	// The gate.

	static boolean signedOn(UUID player) {
		return signup.contains(player);
	}

	static int signupSeconds() {
		return signup.secondsLeft(Tasks.tick());
	}

	static List<String> signupNames() {
		List<String> names = new ArrayList<>();
		for (UUID id : signup.members()) {
			names.add(Profiles.of(id).name());
		}
		return names;
	}

	/** Takes the fee and puts the contractor in the forming team. The first one in starts the count. */
	static void signOn(ServerPlayer player) {
		if (runOf(player.getUUID()) != null || signup.contains(player.getUUID())) {
			return;
		}
		long fee = Config.get().transferFee;
		if (!Coins.take(player.getUUID(), fee, Reason.TUNNEL_RUN, "Transfer fee")) {
			Txt.send(player, "&cThe fee is " + Txt.num(fee) + " coins.");
			return;
		}
		boolean first = signup.isEmpty();
		if (!signup.join(player.getUUID(), Tasks.tick())) {
			Coins.give(player.getUUID(), fee, Reason.TUNNEL_RUN, "Transfer fee returned");
			Txt.send(player, "&cThis transfer is full.");
			return;
		}
		if (first) {
			Signup forming = signup;
			Tasks.later(Signup.COUNT_TICKS, () -> launch(forming));
		}
		for (UUID id : signup.members()) {
			ServerPlayer member = Tasks.server().getPlayerList().getPlayer(id);
			if (member != null) {
				Sys.say(member, "Transfer in " + signup.secondsLeft(Tasks.tick()) + " seconds. Team: " + String.join(", ", signupNames()) + ".");
			}
		}
	}

	private static void launch(Signup forming) {
		if (forming != signup) {
			return;
		}
		signup = new Signup();
		List<ServerPlayer> team = new ArrayList<>();
		for (UUID id : forming.members()) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
			if (player != null) {
				team.add(player);
			} else {
				Coins.give(id, Config.get().transferFee, Reason.TUNNEL_RUN, "Transfer fee returned");
			}
		}
		if (!team.isEmpty()) {
			Run.launch(team, 1, false);
		}
	}

	/** Admin: a team of one at any depth, with no fee. */
	static @Nullable Run launchSolo(ServerPlayer player, int depth) {
		return runOf(player.getUUID()) == null ? Run.launch(List.of(player), depth, true) : null;
	}

	// Leaving.

	private static void onLeave(ServerPlayer player) {
		if (signup.leave(player.getUUID())) {
			Coins.give(player.getUUID(), Config.get().transferFee, Reason.TUNNEL_RUN, "Transfer fee returned");
		}
		Run run = runOf(player.getUUID());
		if (run != null) {
			run.leaveEarly(player, true);
		}
	}

	/** Dying in a copy is a recovery: no Credit Note, half the share, back at the site. True when the death was handled here. */
	private static boolean recoverOnDeath(ServerPlayer player) {
		Run run = runOf(player.getUUID());
		if (run == null || !Tunnel.isCopy(player.level())) {
			return false;
		}
		player.setHealth(player.getMaxHealth());
		player.removeAllEffects();
		player.clearFire();
		Reboot.begin(player, true);
		run.leaveEarly(player, false);
		return true;
	}

	private static void onJoin(ServerPlayer player) {
		RunData data = Profiles.of(player).get(RunData.KEY);
		if (!data.owed.isEmpty()) {
			SampleCase.Payout owed = new SampleCase.Payout(0, Map.copyOf(data.owed));
			data.owed.clear();
			Profiles.of(player).markDirty();
			Run.give(player, owed.items());
			Sys.say(player, "Case paid: " + owed.describe(Run::itemName) + ".");
		}
		// After a restart or a crash nothing is left of the copy and nobody is running it.
		if (Tunnel.isCopy(player.level()) && runOf(player.getUUID()) == null) {
			home(player);
		}
	}

	/** Puts a contractor back at the site: in front of the gate if there is one, else at the Capitol centre. */
	static void home(ServerPlayer player) {
		ServerLevel overworld = Tasks.server().overworld();
		BlockPos centre = Capitol.center();
		double x = centre.getX() + 0.5;
		double z = centre.getZ() + 0.5;
		float yaw = player.getYRot();
		StationType type = StationTypes.get("tunnel_gate");
		Station gate = type == null ? null : Stations.nearest(overworld, centre, type, Capitol.radius());
		if (gate != null) {
			Vec3 desk = gate.anchor();
			double length = Math.max(1, Math.hypot(x - desk.x, z - desk.z));
			x = desk.x + (x - desk.x) / length * HOME_DISTANCE;
			z = desk.z + (z - desk.z) / length * HOME_DISTANCE;
			yaw = (float) Math.toDegrees(Math.atan2(-(desk.x - x), desk.z - z));
		}
		int blockX = (int) Math.floor(x);
		int blockZ = (int) Math.floor(z);
		// The chunk may be unloaded with nobody at the site: asking a level for the height of one that is not loaded answers with the world floor.
		int y = overworld.getChunk(blockX >> 4, blockZ >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING, blockX, blockZ) + 1;
		player.teleportTo(overworld, x, y, z, Set.of(), yaw, 0, true);
	}

	// The sidebar, only for contractors standing in a copy that belongs to their run.

	private static void sidebar(int order, Function<Run, String> text) {
		sidebarFor(order, (run, player) -> text.apply(run));
	}

	private static void sidebarFor(int order, java.util.function.BiFunction<Run, ServerPlayer, String> text) {
		Sidebar.addLine(order, player -> {
			Run run = Tunnel.isCopy(player.level()) ? runOf(player.getUUID()) : null;
			return run == null || run.depth() == 0 ? (Component) null : Txt.of(text.apply(run, player));
		});
	}
}
