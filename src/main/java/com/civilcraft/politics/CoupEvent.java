package com.civilcraft.politics;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Sys;
import com.civilcraft.core.text.Txt;
import com.civilcraft.politics.State.Attempt;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.world.protect.Protection.Action;
import com.civilcraft.world.protect.Protection.Query;
import com.civilcraft.world.protect.Protection.Verdict;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What a coup looks like in the world: a sky beam, a ring on the ground, a boss bar for everyone, and the hold count each second. */
final class CoupEvent {
	static final double HOLD_RADIUS = 12;
	static final double PVP_RADIUS = 24;
	private static final double HOLD_HEIGHT = 24;
	private static final int COLOUR = 0xFF3030;

	private static @Nullable ServerBossEvent bar;
	private static @Nullable Beam beam;
	private static @Nullable Telegraph ring;

	private CoupEvent() {
	}

	static boolean active() {
		return Coup.current() != null;
	}

	/** Builds the visuals for the attempt that is running, now or after a restart. */
	private static void build(Attempt attempt, long now) {
		ServerLevel level = Tasks.server().overworld();
		Vec3 centre = Vec3.atBottomCenterOf(attempt.seat);
		int ticks = (int) Math.max(20, (attempt.end - now) / 50);
		beam = Beam.sky(level, centre, ticks, COLOUR);
		ring = Telegraph.ring(level, centre, HOLD_RADIUS - 1, HOLD_RADIUS, ticks, COLOUR);
		bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
		bar.setDarkenScreen(false);
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			bar.addPlayer(player);
		}
	}

	/** The announcement: everyone is told, with a title, the moment the coup starts. */
	static void announceStart(Attempt attempt) {
		String name = Citizens.name(attempt.leader);
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			Txt.title(player, "&c&l" + (attempt.revolution ? "REVOLUTION" : "COUP"), "&f" + name + " &7is seizing the Capitol Monument", 10, 80, 20);
		}
		Sys.broadcast("Combat is permitted within " + (int) PVP_RADIUS + " blocks of the monument for 30 minutes.");
		Txt.broadcast("&cDefenders: right-click the monument and stand in the ring.");
	}

	static void joined(ServerPlayer player) {
		if (bar != null) {
			bar.addPlayer(player);
		}
	}

	static void left(ServerPlayer player) {
		if (bar != null) {
			bar.removePlayer(player);
		}
	}

	/** Once a second while an attempt runs. */
	static void tick(long now) {
		Attempt attempt = Coup.current();
		if (attempt == null) {
			if (bar != null) {
				teardown();
			}
			return;
		}
		if (bar == null) {
			build(attempt, now);
		}
		ServerLevel level = Tasks.server().overworld();
		Vec3 centre = Vec3.atBottomCenterOf(attempt.seat);
		int members = 0;
		int defenders = 0;
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!player.isAlive() || player.level() != level || !inHoldZone(centre, player.position())) {
				continue;
			}
			if (attempt.members.contains(player.getUUID())) {
				members++;
			} else if (attempt.defenders.contains(player.getUUID())) {
				defenders++;
			}
		}
		Coup.Outcome outcome = Coup.tick(now, members, defenders);
		if (outcome != Coup.Outcome.ONGOING) {
			teardown();
			for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
				if (outcome == Coup.Outcome.SUCCESS) {
					Txt.title(player, "&6&lNEW DICTATOR", "&f" + Citizens.name(attempt.leader) + " &7holds the Capitol", 10, 80, 20);
				} else {
					Txt.title(player, "&a&lThe Capitol holds", "&7The " + (attempt.revolution ? "Revolution" : "coup") + " has failed", 10, 60, 20);
				}
			}
			return;
		}
		update(attempt, members, defenders);
	}

	private static void update(Attempt attempt, int members, int defenders) {
		if (bar == null) {
			return;
		}
		String state = defenders > 0 ? "&eCONTESTED" : members >= 2 ? "&cHolding" : "&7Not held";
		bar.setProgress((float) Math.min(1, attempt.heldMs / (double) Coup.HOLD_MS));
		bar.setColor(defenders > 0 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED);
		bar.setName(Txt.of("&c" + (attempt.revolution ? "Revolution" : "Coup") + " &7" + Citizens.name(attempt.leader)
			+ " &8| " + state + " &f" + Txt.time(attempt.heldMs / 1000) + "&7/" + Txt.time(Coup.HOLD_MS / 1000)));
	}

	private static void teardown() {
		if (ring != null) {
			ring.cancel();
			ring = null;
		}
		if (beam != null) {
			beam.stop();
			beam = null;
		}
		if (bar != null) {
			bar.removeAllPlayers();
			bar = null;
		}
	}

	/** Forgets the visuals when a server stops; the attempt itself is saved and resumes on the next start. */
	static void reset() {
		ring = null;
		beam = null;
		bar = null;
	}

	static boolean inHoldZone(Vec3 centre, Vec3 pos) {
		double dx = pos.x - centre.x;
		double dz = pos.z - centre.z;
		return dx * dx + dz * dz <= HOLD_RADIUS * HOLD_RADIUS && Math.abs(pos.y - centre.y) <= HOLD_HEIGHT;
	}

	/** True on the plaza around the monument while an attempt runs: fighting is allowed and death protection is off. */
	static boolean inPvpZone(ServerLevel level, BlockPos pos) {
		Attempt attempt = Coup.current();
		if (attempt == null || level.dimension() != Level.OVERWORLD) {
			return false;
		}
		long dx = pos.getX() - attempt.seat.getX();
		long dz = pos.getZ() - attempt.seat.getZ();
		return dx * dx + dz * dz <= (long) (PVP_RADIUS * PVP_RADIUS);
	}

	/** Ahead of the Capitol's own rule: during an attempt two players on the plaza may fight. */
	static Verdict pvpRule(Query query) {
		if (query.action() != Action.PVP || query.player() == null || query.victim() == null) {
			return Verdict.PASS;
		}
		return inPvpZone(query.level(), query.player().blockPosition()) && inPvpZone(query.level(), query.victim().blockPosition())
			? Verdict.ALLOW : Verdict.PASS;
	}
}
