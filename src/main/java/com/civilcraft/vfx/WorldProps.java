package com.civilcraft.vfx;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/**
 * Long-lived displays bound to a block position (stations, boards, altars). A prop's scene is built when its
 * chunk is loaded and rebuilt every time the chunk loads again, because polymer drops chunk attachments on
 * unload. Which props exist is the caller's to persist; register them again after a restart.
 */
public final class WorldProps {
	private static final class Prop {
		final BlockPos pos;
		final String key;
		final Supplier<Scene> factory;
		Scene scene;

		Prop(BlockPos pos, String key, Supplier<Scene> factory) {
			this.pos = pos;
			this.key = key;
			this.factory = factory;
		}
	}

	private static final Map<ResourceKey<Level>, Map<Long, List<Prop>>> PROPS = new HashMap<>();
	private static final List<LevelChunkRef> PENDING = new ArrayList<>();

	private record LevelChunkRef(ServerLevel level, ChunkPos pos) {
	}

	private WorldProps() {
	}

	/**
	 * Registers (or replaces) the prop and builds it now if its chunk is loaded. The factory must return a
	 * started scene anchored at this block, e.g. {@code () -> FloatingItem.levitate(...).scene()}.
	 */
	public static void put(ServerLevel level, BlockPos pos, String key, Supplier<Scene> factory) {
		remove(level, pos, key);
		BlockPos at = pos.immutable();
		Prop prop = new Prop(at, key, factory);
		PROPS.computeIfAbsent(level.dimension(), k -> new HashMap<>())
			.computeIfAbsent(ChunkPos.pack(at.getX() >> 4, at.getZ() >> 4), k -> new ArrayList<>(2))
			.add(prop);
		build(level, prop);
	}

	public static void remove(ServerLevel level, BlockPos pos, String key) {
		Map<Long, List<Prop>> byChunk = PROPS.get(level.dimension());
		if (byChunk == null) {
			return;
		}
		long chunk = ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4);
		List<Prop> props = byChunk.get(chunk);
		if (props == null) {
			return;
		}
		props.removeIf(p -> {
			if (p.pos.equals(pos) && p.key.equals(key)) {
				if (p.scene != null) {
					p.scene.stop();
				}
				return true;
			}
			return false;
		});
		if (props.isEmpty()) {
			byChunk.remove(chunk);
		}
	}

	/** The prop's live scene, or null while its chunk is unloaded. */
	public static @Nullable Scene get(ServerLevel level, BlockPos pos, String key) {
		Map<Long, List<Prop>> byChunk = PROPS.get(level.dimension());
		List<Prop> props = byChunk == null ? null : byChunk.get(ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4));
		if (props != null) {
			for (Prop p : props) {
				if (p.pos.equals(pos) && p.key.equals(key) && p.scene != null && !p.scene.isEnded()) {
					return p.scene;
				}
			}
		}
		return null;
	}

	static void chunkLoaded(ServerLevel level, ChunkPos pos) {
		Map<Long, List<Prop>> byChunk = PROPS.get(level.dimension());
		if (byChunk != null && byChunk.containsKey(pos.pack())) {
			// Polymer finishes marking the chunk as loaded after this event, so build on the next tick.
			PENDING.add(new LevelChunkRef(level, pos));
		}
	}

	static void tick() {
		if (PENDING.isEmpty()) {
			return;
		}
		List<LevelChunkRef> now = new ArrayList<>(PENDING);
		PENDING.clear();
		for (LevelChunkRef ref : now) {
			Map<Long, List<Prop>> byChunk = PROPS.get(ref.level.dimension());
			List<Prop> props = byChunk == null ? null : byChunk.get(ref.pos.pack());
			if (props != null) {
				for (Prop p : new ArrayList<>(props)) {
					build(ref.level, p);
				}
			}
		}
	}

	static void reset() {
		PROPS.clear();
		PENDING.clear();
	}

	private static void build(ServerLevel level, Prop prop) {
		if (prop.scene != null && !prop.scene.isEnded()) {
			return;
		}
		LevelChunk chunk = level.getChunkSource().getChunkNow(prop.pos.getX() >> 4, prop.pos.getZ() >> 4);
		prop.scene = chunk == null ? null : prop.factory.get();
		if (prop.scene != null && prop.scene.isSkipped()) {
			// Over budget or not attachable right now; the next chunk load tries again.
			prop.scene.stop();
			prop.scene = null;
		}
	}
}
