package com.civilcraft.world.miscopy;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.ChunkAttachment;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Pieces of ground hanging in the air. Packet-only: which chunk has one is a hash of the chunk coordinates, so
 * nothing is stored. A floater exists only while a player is within a few chunks and only that player's range sees it.
 */
final class Floaters {
	private static final int PERIOD = 40;

	/** Sends its elements only to players inside the range. */
	private static final class FloaterHolder extends ElementHolder {
		final int chunkX, chunkZ;

		FloaterHolder(int chunkX, int chunkZ) {
			this.chunkX = chunkX;
			this.chunkZ = chunkZ;
		}

		boolean inRange(ServerPlayer player) {
			ChunkPos at = player.chunkPosition();
			int range = Config.get().miscopyFloaterChunks;
			return Math.abs(at.x() - chunkX) <= range && Math.abs(at.z() - chunkZ) <= range;
		}

		@Override
		public boolean startWatching(ServerGamePacketListenerImpl listener) {
			return inRange(listener.getPlayer()) && super.startWatching(listener);
		}
	}

	private record Live(FloaterHolder holder, ChunkAttachment attachment) {
	}

	private static final Map<Long, Live> LIVE = new HashMap<>();

	private Floaters() {
	}

	static void init() {
		Tasks.every(PERIOD, Floaters::tick);
	}

	static void reset() {
		LIVE.values().forEach(live -> live.holder.destroy());
		LIVE.clear();
	}

	private static void tick() {
		ServerLevel level = Tasks.server().overworld();
		List<ServerPlayer> players = level.players().stream().filter(p -> !p.isSpectator()).toList();
		if (players.isEmpty() && LIVE.isEmpty()) {
			return;
		}
		Set<Long> wanted = new HashSet<>();
		for (ServerPlayer player : players) {
			wanted.addAll(nearFloaters(level, player));
		}
		LIVE.entrySet().removeIf(entry -> {
			Live live = entry.getValue();
			if (wanted.contains(entry.getKey()) && !live.attachment.isRemoved()) {
				return false;
			}
			live.holder.destroy();
			return true;
		});
		for (long key : wanted) {
			if (!LIVE.containsKey(key)) {
				build(level, ChunkPos.unpack(key));
			}
		}
		for (Live live : LIVE.values()) {
			for (ServerPlayer player : players) {
				boolean near = live.holder.inRange(player);
				if (near) {
					live.holder.startWatching(player);
				} else if (live.holder.getWatchingPlayers().contains(player.connection)) {
					live.holder.stopWatching(player);
				}
			}
		}
	}

	/** The closest chunks around the player that have a floater, up to the cap. Costs a hash per chunk. */
	private static List<Long> nearFloaters(ServerLevel level, ServerPlayer player) {
		Config config = Config.get();
		int range = config.miscopyFloaterChunks;
		ChunkPos at = player.chunkPosition();
		List<Long> found = new ArrayList<>();
		for (int ring = 0; ring <= range && found.size() < config.miscopyFloaterCapPerPlayer; ring++) {
			for (int dx = -ring; dx <= ring; dx++) {
				for (int dz = -ring; dz <= ring; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != ring || found.size() >= config.miscopyFloaterCapPerPlayer) {
						continue;
					}
					int cx = at.x() + dx, cz = at.z() + dz;
					int fidelity = Miscopy.fidelityIgnoringClaims(level, new BlockPos(cx * 16 + 8, 64, cz * 16 + 8));
					if (MiscopyRules.floater(cx, cz, fidelity, config.miscopyFloaterChance) != null) {
						found.add(ChunkPos.pack(cx, cz));
					}
				}
			}
		}
		return found;
	}

	private static void build(ServerLevel level, ChunkPos pos) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x(), pos.z());
		if (chunk == null) {
			return;
		}
		BlockPos centre = new BlockPos(pos.x() * 16 + 8, 64, pos.z() * 16 + 8);
		int fidelity = Miscopy.fidelityIgnoringClaims(level, centre);
		MiscopyRules.Floater floater = MiscopyRules.floater(pos.x(), pos.z(), fidelity, Config.get().miscopyFloaterChance);
		if (floater == null) {
			return;
		}
		int x = pos.x() * 16 + floater.localX(), z = pos.z() * 16 + floater.localZ();
		int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, floater.localX(), floater.localZ()) - 1;
		BlockState state = chunk.getBlockState(new BlockPos(x, top, z));
		if (state.isAir() || !state.getFluidState().isEmpty() || state.is(BlockTags.LEAVES) || Settlements.at(level, new BlockPos(x, top, z)) != null) {
			return;
		}
		FloaterHolder holder = new FloaterHolder(pos.x(), pos.z());
		for (MiscopyRules.Piece piece : floater.pieces()) {
			Xf xf = Xf.at(piece.dx() + 0.5, floater.lift() + piece.dy() + 0.5, piece.dz() + 0.5).centered().rotX(floater.tiltX()).rotZ(floater.tiltZ());
			holder.addElement(Displays.skyLit(Displays.block(state.getBlock().defaultBlockState(), xf)));
		}
		ChunkAttachment attachment = new ChunkAttachment(holder, chunk, new Vec3(x, top + 1, z), false);
		LIVE.put(pos.pack(), new Live(holder, attachment));
	}
}
