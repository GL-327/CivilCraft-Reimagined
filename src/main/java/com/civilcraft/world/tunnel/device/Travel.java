package com.civilcraft.world.tunnel.device;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.tunnel.Copies;
import com.civilcraft.world.tunnel.CopyWorlds;
import com.civilcraft.world.tunnel.Tunnel;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Trips with the device: the warm-up that damage breaks, the cooldown, the spot a player left the server world from and the
 * way back to it. Nothing here touches a player's items, so nothing can be lost or copied by travelling.
 */
public final class Travel {
	private static final int TICK = 5;
	private static final int FIND_RADIUS = 6;

	private record Pending(int target, long started) {
	}

	private static final Map<UUID, Pending> PENDING = new HashMap<>();
	private static final Map<UUID, Long> HURT = new HashMap<>();
	private static final Map<UUID, Long> TRIPS = new HashMap<>();

	private Travel() {
	}

	static void init() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof ServerPlayer player && taken > 0) {
				HURT.put(player.getUUID(), Tasks.tick());
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(TICK, Travel::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			PENDING.clear();
			HURT.clear();
			TRIPS.clear();
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			UUID id = handler.player.getUUID();
			PENDING.remove(id);
			HURT.remove(id);
			TRIPS.remove(id);
		});
		// Copies are wiped when the server starts, so a player saved inside one wakes in the server world at the copy's old
		// coordinates. Put them back where they left from.
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.player;
			if (data(player).inside && Tunnel.copyNumber(player.level()) == 0) {
				Tasks.later(1, () -> restore(player));
			}
		});
		// A player who walks or warps out of the copies by some other way has left too, so there is nothing to bring them back from.
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> {
			DeviceData data = data(player);
			if (data.inside && Tunnel.isCopy(from) && !Tunnel.isCopy(to)) {
				data.inside = false;
				data.dimension = null;
				Profiles.of(player).markDirty();
			}
		});
		// Dying in a copy sends a player to their respawn point, so the saved spot no longer means anything.
		ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> {
			PENDING.remove(player.getUUID());
			DeviceData data = data(player);
			if (data.inside || data.dimension != null) {
				data.inside = false;
				data.dimension = null;
				Profiles.of(player).markDirty();
			}
		});
	}

	static DeviceData data(ServerPlayer player) {
		return Profiles.of(player).get(DeviceData.KEY);
	}

	public static int guards(ServerPlayer player) {
		return data(player).guards;
	}

	/** Why the device will not take {@code player} to {@code target} (a copy, or 0 for back to the server world) now, or null. */
	static @Nullable String refusal(ServerPlayer player, int target) {
		if (!Config.get().tunnelDevice) {
			return "The device is dormant.";
		}
		ServerLevel level = player.level();
		int here = Tunnel.copyNumber(level);
		if (Copies.inPlot(level, player.blockPosition())) {
			return "A contract holds you here. Finish it first.";
		}
		if (PENDING.containsKey(player.getUUID())) {
			return "The device is already warming.";
		}
		if (target == 0 && here == 0) {
			return "You are in the server world already.";
		}
		if (target > 0) {
			if (target == here) {
				return "You are in copy " + target + " already.";
			}
			String closed = DeviceRules.refusal(target, data(player).guards);
			if (closed != null) {
				return closed;
			}
		}
		return Timing.refusal(Tasks.tick(), HURT.getOrDefault(player.getUUID(), Timing.NEVER), TRIPS.getOrDefault(player.getUUID(), Timing.NEVER));
	}

	/** Starts the warm-up for a trip. {@code target} is a copy, or 0 to go back. */
	static void request(ServerPlayer player, int target) {
		String why = refusal(player, target);
		if (why != null) {
			Txt.actionBar(player, "&c" + why);
			return;
		}
		PENDING.put(player.getUUID(), new Pending(target, Tasks.tick()));
		Txt.actionBar(player, "&bThe device is warming. Taking a hit stops it.");
	}

	private static void tick() {
		long now = Tasks.tick();
		for (Iterator<Map.Entry<UUID, Pending>> it = PENDING.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<UUID, Pending> entry = it.next();
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(entry.getKey());
			Pending pending = entry.getValue();
			if (player == null || !player.isAlive()) {
				it.remove();
				continue;
			}
			if (Timing.interrupted(pending.started, HURT.getOrDefault(entry.getKey(), Timing.NEVER))) {
				it.remove();
				Txt.actionBar(player, "&cThe device went dark. You were hit.");
				continue;
			}
			if (!Timing.warmedUp(now, pending.started)) {
				player.level().sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1, player.getZ(), 8, 0.4, 0.7, 0.4, 0.05);
				Txt.actionBar(player, "&bThe device is warming &7" + Timing.seconds(Timing.WARMUP_TICKS - (now - pending.started)) + "s");
				continue;
			}
			it.remove();
			arrive(player, pending.target);
		}
	}

	private static void arrive(ServerPlayer player, int target) {
		String why = target > 0 && !Config.get().tunnelDevice ? "The device is dormant." : target > 0 ? DeviceRules.refusal(target, data(player).guards) : null;
		if (why != null || Copies.inPlot(player.level(), player.blockPosition())) {
			Txt.actionBar(player, "&c" + (why == null ? "A contract holds you here." : why));
			return;
		}
		TRIPS.put(player.getUUID(), Tasks.tick());
		if (target == 0) {
			returnHome(player);
			return;
		}
		DeviceData data = data(player);
		if (Tunnel.copyNumber(player.level()) == 0) {
			BlockPos at = player.blockPosition();
			data.dimension = player.level().dimension().identifier().toString();
			data.x = at.getX();
			data.y = at.getY();
			data.z = at.getZ();
			data.yaw = player.getYRot();
		}
		data.inside = true;
		Profiles.of(player).markDirty();
		CopyWorlds.send(player, target);
	}

	/**
	 * Back to where the player left the server world. If that spot is gone, closed off or no longer safe they come out at the
	 * Capitol instead and are told so.
	 */
	public static void returnHome(ServerPlayer player) {
		DeviceData data = data(player);
		ServerLevel level = null;
		if (data.dimension != null) {
			Identifier id = Identifier.tryParse(data.dimension);
			level = id == null ? null : Tasks.server().getLevel(ResourceKey.create(Registries.DIMENSION, id));
		}
		boolean saved = data.dimension != null;
		BlockPos found = null;
		if (level != null && !Tunnel.isCopy(level)) {
			ServerLevel there = level;
			found = Landing.around(there, new BlockPos(data.x, data.y, data.z), FIND_RADIUS,
				pos -> Capitol.contains(there, pos) || Protection.allow(player, Protection.Action.BREAK, pos));
		}
		float yaw = data.yaw;
		data.dimension = null;
		data.inside = false;
		Profiles.of(player).markDirty();
		if (found != null) {
			player.teleportTo(level, found.getX() + 0.5, found.getY(), found.getZ() + 0.5, Set.of(), yaw, 0, true);
			Txt.actionBar(player, "&aYou are back where you left.");
			return;
		}
		CopyWorlds.capitol(player);
		if (saved) {
			Txt.actionBar(player, "&6The place you left is gone or no longer safe. You are at the Capitol.");
		}
	}

	/** Brings back a player the device took into a copy, on disconnect, a restart or a call to go home. False when it did not. */
	public static boolean restore(ServerPlayer player) {
		if (!data(player).inside) {
			return false;
		}
		returnHome(player);
		return true;
	}
}
