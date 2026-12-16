package com.civilcraft.world.copies;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.capitol.Capitol;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.Nullable;

/** Takes people into the copies, between them and home again. */
public final class Trips {
	/** After somebody goes through, others beside them may follow for this long. */
	private static final int FOLLOW_TICKS = 20 * 30;
	private static final double FOLLOW_RANGE = 10;
	/** How many copies' ores a pack has to hold before the tunnel to 104 can slip. */
	static final int SLIP_ORES = 10;
	private static final double SLIP_CHANCE = 0.35;

	private record Wake(Copy copy, String name, ServerLevel from, BlockPos at, long until) {
	}

	private static final Map<UUID, Wake> WAKES = new HashMap<>();
	/** Who has set out for a copy and is waiting for it to open. */
	private static final Set<UUID> ARRIVING = new HashSet<>();
	/** Chunks round the way in that are made before somebody is put down. */
	private static final int LOAD_RADIUS = 3;

	private Trips() {
	}

	static void init() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			ServerPlayer player = handler.player;
			WAKES.remove(player.getUUID());
			ARRIVING.remove(player.getUUID());
			Copy copy = player.level() instanceof ServerLevel level ? Copies.of(level) : null;
			CopyLog log = CopyLog.of(player);
			log.away = copy == null ? null : copy.number;
			log.awayX = player.getX();
			log.awayY = player.getY();
			log.awayZ = player.getZ();
			CopyLog.changed(player);
		});
		// A copy is not loaded when the server starts, so whoever logged out in one would wake in the server world instead.
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Tasks.later(2, () -> {
			ServerPlayer player = handler.player;
			CopyLog log = CopyLog.of(player);
			Copy copy = log.away == null ? null : Copies.byNumber(log.away);
			log.away = null;
			CopyLog.changed(player);
			if (copy != null && player.isAlive() && Copies.of(player.level()) != copy && ARRIVING.add(player.getUUID())) {
				ServerLevel from = player.level();
				BlockPos saved = BlockPos.containing(log.awayX, log.awayY, log.awayZ);
				UUID id = player.getUUID();
				CopyWorlds.whenOpen(copy, () -> arrive(player, copy, from, id, copy_ -> saved, false), () -> ARRIVING.remove(id));
			}
		}));
	}

	/** Sends somebody through, if it is open to them. {@code walked} is false for the device, which has no tunnel for others to follow through. */
	static boolean go(ServerPlayer player, Copy copy, boolean walked) {
		if (!CopyLog.isOpen(player, copy) && !player.isCreative() && (!walked || following(player, copy) == null)) {
			Txt.actionBar(player, "&cCopy " + copy.number + " is not open to you yet.");
			return false;
		}
		Copy to = copy;
		Copy uncounted = Copies.uncounted();
		if (walked && uncounted != null && copy.index() == uncounted.index() + 1 && Copies.of(player.level()) == Copies.before(copy)
			&& oresCarried(player) >= SLIP_ORES && player.getRandom().nextDouble() < SLIP_CHANCE) {
			to = uncounted;
			CopyLog.open(player, uncounted);
		}
		if (walked) {
			WAKES.put(player.getUUID(), new Wake(to, player.getGameProfile().name(), player.level(), player.blockPosition(), Tasks.tick() + FOLLOW_TICKS));
		}
		enter(player, to);
		return true;
	}

	/** Notes where somebody is leaving the server world from. Does nothing when they are in a copy already. */
	static void leaveFrom(ServerPlayer player) {
		if (Copies.of(player.level()) == null) {
			CopyLog log = CopyLog.of(player);
			log.homeWorld = player.level().dimension().identifier().toString();
			log.homeX = player.getX();
			log.homeY = player.getY();
			log.homeZ = player.getZ();
			CopyLog.changed(player);
		}
	}

	/** Puts somebody at a copy's way in, open to them or not. The copy is opened and its ground made without holding the server up. */
	public static void enter(ServerPlayer player, Copy copy) {
		enter(player, copy, true);
	}

	/** Puts somebody who died in a copy back at its way in. Where they left the server world from is kept, so home still means the same place. */
	static void restart(ServerPlayer player, Copy copy) {
		enter(player, copy, false);
	}

	private static void enter(ServerPlayer player, Copy copy, boolean noteHome) {
		UUID id = player.getUUID();
		if (!ARRIVING.add(id)) {
			Txt.actionBar(player, "&7You are already on your way.");
			return;
		}
		if (noteHome) {
			leaveFrom(player);
		}
		ServerLevel from = player.level();
		if (!CopyWorlds.isOpen(copy)) {
			Txt.actionBar(player, "&7The way there is being found.");
		}
		CopyWorlds.whenOpen(copy, () -> arrive(player, copy, from, id, copy_ -> CopyWorlds.sites(copy_).arrival().offset(0, 0, 4), true), () -> {
			ARRIVING.remove(id);
			Txt.actionBar(player, "&cThe way to copy " + copy.number + " would not open.");
		});
	}

	/** Whether somebody is still where they were when they set out and can be moved. */
	private static boolean waiting(ServerPlayer player, ServerLevel from) {
		return player.isAlive() && !player.isRemoved() && player.level() == from && Tasks.server().getPlayerList().getPlayer(player.getUUID()) == player;
	}

	/** Loads the ground round the spot with a ticket, so nothing blocks, and sets the player down when it is there. */
	private static void arrive(ServerPlayer player, Copy copy, ServerLevel from, UUID id, Function<Copy, BlockPos> where, boolean announce) {
		if (!waiting(player, from)) {
			ARRIVING.remove(id);
			return;
		}
		ServerLevel level = CopyWorlds.level(copy);
		BlockPos target = where.apply(copy);
		ChunkPos chunk = new ChunkPos(target.getX() >> 4, target.getZ() >> 4);
		if (level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) == null) {
			Txt.actionBar(player, "&7The ground there is being made.");
		}
		level.getChunkSource().addTicketAndLoadWithRadius(TicketType.PLAYER_SPAWN, chunk, LOAD_RADIUS).whenCompleteAsync((loaded, error) -> {
			ARRIVING.remove(id);
			if (error != null) {
				CivilCraft.LOGGER.error("The ground of copy {} could not be made for {}", copy.number, player.getGameProfile().name(), error);
				Txt.actionBar(player, "&cThe way to copy " + copy.number + " would not open.");
				return;
			}
			if (waiting(player, from)) {
				land(player, copy, level, CopyWorlds.stand(level, target), announce);
			}
		}, command -> Tasks.server().execute(command));
	}

	private static void land(ServerPlayer player, Copy copy, ServerLevel level, BlockPos spot, boolean announce) {
		long began = System.nanoTime();
		if (announce) {
			CopyLog log = CopyLog.of(player);
			boolean first = log.walked.add(copy.number);
			CopyLog.changed(player);
			player.teleportTo(level, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, Set.of(), 180, 0, true);
			player.resetFallDistance();
			Sfx.playTo(player, SoundEvents.PORTAL_TRAVEL, 0.35f, 1.4f);
			Txt.title(player, copy.tint() + copy.name, copy.uncounted() ? "&7The system has no number for this" : "&7Copy " + copy.number + " &8| &7fidelity &f" + copy.fidelity + "%", 10, 60, 20);
			if (first) {
				Tasks.later(80, () -> Txt.send(player, "&7" + copy.arrival()));
			}
		} else {
			player.teleportTo(level, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
		}
		CivilCraft.LOGGER.info("Set {} down in copy {} in {} ms on the server thread", player.getGameProfile().name(), copy.number, (System.nanoTime() - began) / 1_000_000);
	}

	/** Back to where they left the server world, or to the Capitol when that spot is gone. */
	public static void home(ServerPlayer player) {
		CopyLog log = CopyLog.of(player);
		Identifier id = log.homeWorld == null ? null : Identifier.tryParse(log.homeWorld);
		ServerLevel level = id == null ? null : Tasks.server().getLevel(ResourceKey.create(Registries.DIMENSION, id));
		BlockPos found = level == null || Copies.of(level) != null ? null
			: Landing.around(level, BlockPos.containing(log.homeX, log.homeY, log.homeZ), 12, pos -> true);
		if (found == null) {
			level = Tasks.server().overworld();
			BlockPos centre = Capitol.center();
			found = Landing.near(level, centre.getX(), centre.getZ(), 12, pos -> true);
			if (found == null) {
				found = Landing.surface(level, centre.getX(), centre.getZ());
			}
		}
		player.teleportTo(level, found.getX() + 0.5, found.getY(), found.getZ() + 0.5, Set.of(), player.getYRot(), 0, true);
		player.resetFallDistance();
	}

	/** Whoever just went to {@code copy} from beside this person, or null. */
	private static @Nullable Wake following(ServerPlayer player, Copy copy) {
		for (Wake wake : WAKES.values()) {
			if (wake.copy == copy && wake.until >= Tasks.tick() && wake.from == player.level() && wake.at.closerToCenterThan(player.position(), FOLLOW_RANGE)) {
				return wake;
			}
		}
		return null;
	}

	/** Copies somebody beside this person has just gone to, and who it was. */
	static Map<Copy, String> wakesNear(ServerPlayer player) {
		Map<Copy, String> near = new HashMap<>();
		for (Wake wake : WAKES.values()) {
			if (following(player, wake.copy) != null) {
				near.put(wake.copy, wake.name);
			}
		}
		return near;
	}

	/** From how many different copies this person is carrying ore. */
	static int oresCarried(ServerPlayer player) {
		Set<Copy> from = new HashSet<>();
		for (Copy copy : Copies.ALL) {
			for (Copy.Ore ore : copy.ores()) {
				if (Cost.count(player, ore.rawId()) > 0 || Cost.count(player, ore.pureId()) > 0) {
					from.add(copy);
					break;
				}
			}
		}
		return from.size();
	}

	/** A piece of the copy's ore this person carries, the commonest first, or null. */
	static @Nullable String ticket(ServerPlayer player, Copy copy) {
		for (Copy.Ore ore : copy.ores()) {
			if (Cost.count(player, ore.rawId()) > 0) {
				return ore.rawId();
			}
			if (Cost.count(player, ore.pureId()) > 0) {
				return ore.pureId();
			}
		}
		return null;
	}
}
