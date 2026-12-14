package com.civilcraft.core.guide;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.minimap.Minimap;
import com.civilcraft.world.tunnel.AnomalyLoot;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.phys.Vec3;

/** The one place that points players at something that has just happened: an arrow, a distance and a short boss bar. */
public final class Cues {
	private static final int ACTION_TICKS = 30;
	private static final List<Cue> ACTIVE = new ArrayList<>();

	private static final class Cue {
		final ServerLevel level;
		final Vec3 at;
		final double radius;
		final String label;
		final long end;
		final long length;
		final ServerBossEvent bar;

		Cue(ServerLevel level, Vec3 at, double radius, String label, int ticks) {
			this.level = level;
			this.at = at;
			this.radius = radius;
			this.label = label;
			this.length = ticks;
			this.end = Tasks.tick() + ticks;
			this.bar = new ServerBossEvent(UUID.randomUUID(), Txt.of("&e" + label), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
		}
	}

	private Cues() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, Cues::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
		Minimap.addMarkers(Cues::markers);
	}

	/** Players within the radius get an arrow and the distance on the action bar and a boss bar, for the given seconds. */
	public static void nearby(ServerLevel level, Vec3 at, double radius, String label, int seconds) {
		Cue cue = new Cue(level, at, radius, label, seconds * 20);
		ACTIVE.add(cue);
		show(cue);
	}

	/** The labels of the cues that are showing now. */
	public static List<String> active() {
		return ACTIVE.stream().map(cue -> cue.label).toList();
	}

	/** Where the cues are, for pins on the minimap. Only the overworld has a map. */
	static List<Minimap.Marker> markers() {
		List<Minimap.Marker> markers = new ArrayList<>();
		for (Cue cue : ACTIVE) {
			if (cue.level.dimension() == net.minecraft.world.level.Level.OVERWORLD) {
				markers.add(new Minimap.Marker(cue.at.x, cue.at.z, cue.label));
			}
		}
		return markers;
	}

	private static void tick() {
		for (Cue cue : List.copyOf(ACTIVE)) {
			if (Tasks.tick() >= cue.end) {
				cue.bar.removeAllPlayers();
				ACTIVE.remove(cue);
			} else {
				show(cue);
			}
		}
	}

	private static void show(Cue cue) {
		cue.bar.setProgress((float) Math.clamp((cue.end - Tasks.tick()) / (double) cue.length, 0, 1));
		List<ServerPlayer> inside = new ArrayList<>();
		for (ServerPlayer player : cue.level.players()) {
			double dx = cue.at.x - player.getX();
			double dz = cue.at.z - player.getZ();
			double distance = Math.hypot(dx, dz);
			if (player.isAlive() && distance <= cue.radius) {
				inside.add(player);
				cue.bar.addPlayer(player);
				Component line = Txt.of("&e" + AnomalyLoot.arrow(dx, dz, player.getYRot()) + " &f" + cue.label + " &7" + Math.round(distance) + "m");
				ActionBar.flash(player, line, ACTION_TICKS);
			}
		}
		for (ServerPlayer shown : List.copyOf(cue.bar.getPlayers())) {
			if (!inside.contains(shown)) {
				cue.bar.removePlayer(shown);
			}
		}
	}
}
