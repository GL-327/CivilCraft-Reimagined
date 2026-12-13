package com.civilcraft.mobs;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.mixin.EntityAccessor;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

/**
 * Shows a mob's name plate (level, name and health) only to players near it, by sending each player the name visible
 * flag. Each player checks a box around themselves a few times a second, so the cost grows with players and the mobs
 * right next to them, never with every mob in the world.
 */
public final class Nameplates {
	public static class Prefs {
		public NameplateMode mode = NameplateMode.CLOSE;
	}

	private static final ProfileKey<Prefs> PREFS = ProfileKey.of("nameplates", Prefs.class, Prefs::new);
	private static final int PERIOD = 10;
	private static final long RESEND = 200;
	private static final double MAX_SCAN_RADIUS = 64;
	// Per player: entity id to the game time it was last sent as visible.
	private static final Map<UUID, Map<Integer, Long>> SHOWN = new HashMap<>();
	private static final Map<UUID, Object> WORLD = new HashMap<>();

	private Nameplates() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PERIOD, Nameplates::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			SHOWN.clear();
			WORLD.clear();
		});
		ServerPlayerEvents.LEAVE.register(player -> forget(player));
		ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> forget(player));
	}

	private static void forget(ServerPlayer player) {
		SHOWN.remove(player.getUUID());
		WORLD.remove(player.getUUID());
	}

	public static NameplateMode mode(ServerPlayer player) {
		return Profiles.of(player).get(PREFS).mode;
	}

	public static NameplateMode cycle(ServerPlayer player) {
		Prefs prefs = Profiles.of(player).get(PREFS);
		prefs.mode = prefs.mode.next();
		Profiles.of(player).markDirty();
		return prefs.mode;
	}

	private static void tick() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			update(player);
		}
	}

	private static void update(ServerPlayer player) {
		NameplateMode mode = mode(player);
		if (WORLD.put(player.getUUID(), player.level().dimension()) != player.level().dimension()) {
			SHOWN.remove(player.getUUID());
		}
		Map<Integer, Long> shown = SHOWN.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
		if (shown.isEmpty() && mode == NameplateMode.OFF) {
			return;
		}
		long now = player.level().getGameTime();
		Set<Integer> near = new HashSet<>();
		if (mode != NameplateMode.OFF) {
			double scanRadius = Math.min(MAX_SCAN_RADIUS, mode.radius());
			List<Mob> mobs = player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(scanRadius), Mobs::wantsPlate);
			for (Mob mob : mobs) {
				if (mode.shows(mob.distanceToSqr(player))) {
					near.add(mob.getId());
					Long sent = shown.get(mob.getId());
					if (sent == null || now - sent >= RESEND) {
						send(player, mob.getId(), true);
						shown.put(mob.getId(), now);
					}
				}
			}
		}
		shown.keySet().removeIf(id -> {
			if (near.contains(id)) {
				return false;
			}
			send(player, id, false);
			return true;
		});
	}

	/** Immediately reveals {@code mob}'s nameplate to nearby players whose mode includes it (e.g. right after applying a Name Tag). */
	static void showNow(Mob mob) {
		if (!Mobs.wantsPlate(mob) || !(mob.level() instanceof net.minecraft.server.level.ServerLevel level)) {
			return;
		}
		long now = level.getGameTime();
		for (ServerPlayer player : level.players()) {
			NameplateMode mode = mode(player);
			if (mode != NameplateMode.OFF && mode.shows(mob.distanceToSqr(player))) {
				Map<Integer, Long> shown = SHOWN.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
				send(player, mob.getId(), true);
				shown.put(mob.getId(), now);
			}
		}
	}

	private static void send(ServerPlayer player, int id, boolean visible) {
		player.connection.send(new ClientboundSetEntityDataPacket(id, List.of(SynchedEntityData.DataValue.create(EntityAccessor.civilcraft$nameVisible(), visible))));
	}
}
