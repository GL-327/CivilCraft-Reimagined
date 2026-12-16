package com.civilcraft.world.copies;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.LevelResource;
import xyz.nucleoid.fantasy.Fantasy;
import xyz.nucleoid.fantasy.RuntimeLevelConfig;
import xyz.nucleoid.fantasy.RuntimeLevelHandle;

/**
 * The copies as worlds people walk into. One is opened when somebody goes there and closed a couple of minutes after the last
 * person leaves, so only those in use are loaded. What people do in them is kept; see {@link Healing} for what is not.
 */
public final class CopyWorlds {
	private static final int SWEEP_TICKS = 100;
	private static final int IDLE_TICKS = 20 * 120;
	/** Chunks this near a player are stamped as visited now and then, which is what healing goes by. */
	private static final int STAMP_RADIUS = 4;
	private static final int STAMP_TICKS = 20 * 60;

	static final class Open {
		final RuntimeLevelHandle handle;
		final CopyGen generator;
		int idle;

		Open(RuntimeLevelHandle handle, CopyGen generator) {
			this.handle = handle;
			this.generator = generator;
		}
	}

	private static final Map<Copy, Open> OPEN = new HashMap<>();

	private CopyWorlds() {
	}

	static void init() {
		CopyPrep.init();
		ServerLifecycleEvents.SERVER_STARTING.register(CopyWorlds::clearOld);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Tasks.every(SWEEP_TICKS, CopyWorlds::sweep);
			Tasks.every(STAMP_TICKS, CopyWorlds::stamp);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> OPEN.clear());
	}

	/** The copies used to be made anew at every start. Their files mean nothing to the ones that took their place. */
	private static void clearOld(MinecraftServer server) {
		Path root = server.getWorldPath(LevelResource.ROOT).resolve("dimensions").resolve(CivilCraft.MOD_ID);
		Path marker = root.resolve("copies_rebuilt");
		if (Files.exists(marker)) {
			return;
		}
		try {
			if (Files.exists(root)) {
				try (Stream<Path> folders = Files.list(root)) {
					for (Path folder : folders.filter(path -> path.getFileName().toString().startsWith("copy_")).toList()) {
						try (Stream<Path> files = Files.walk(folder)) {
							for (Path path : files.sorted(Comparator.reverseOrder()).toList()) {
								Files.delete(path);
							}
						}
					}
				}
			}
			Files.createDirectories(root);
			Files.writeString(marker, "The copies of before this were cleared once.");
		} catch (IOException error) {
			CivilCraft.LOGGER.warn("Could not clear the old copies", error);
		}
	}

	public static boolean isOpen(Copy copy) {
		return OPEN.containsKey(copy);
	}

	/** The copies loaded right now, shallowest first. */
	public static List<Copy> loaded() {
		return OPEN.keySet().stream().sorted(Comparator.comparingInt(Copy::index)).toList();
	}

	/** The world of a copy, opened now if nobody is in it. */
	public static ServerLevel level(Copy copy) {
		return opened(copy).handle.asLevel();
	}

	/** Where its structures, its way in and its way down are. */
	public static CopySites sites(Copy copy) {
		return opened(copy).generator.sites();
	}

	/**
	 * The top solid block of open ground in an open copy's own land at a column, or empty when this is no open copy. It is the
	 * land's word and not a look at the blocks, so a lid or a country hung over the ground is never taken for it.
	 */
	public static java.util.OptionalInt groundHeight(ServerLevel level, int x, int z) {
		Copy copy = Copies.of(level);
		Open open = copy == null ? null : OPEN.get(copy);
		return open == null ? java.util.OptionalInt.empty() : java.util.OptionalInt.of(open.generator.land().surface(x, z));
	}

	private static Open opened(Copy copy) {
		Open open = OPEN.get(copy);
		if (open != null) {
			return open;
		}
		return open(copy, CopyPrep.now(copy));
	}

	/**
	 * Opens a copy once its preparation is done and then calls {@code then} on the server thread, or {@code failed} when it could
	 * not be done. Nothing waits: a copy that is not ready yet is prepared on another thread meanwhile.
	 */
	static void whenOpen(Copy copy, Runnable then, Runnable failed) {
		if (OPEN.containsKey(copy)) {
			then.run();
			return;
		}
		CopyPrep.future(copy).whenCompleteAsync((prepared, error) -> {
			if (error != null) {
				failed.run();
				return;
			}
			try {
				opened(copy);
			} catch (RuntimeException opening) {
				CivilCraft.LOGGER.error("Could not open copy {}", copy.number, opening);
				failed.run();
				return;
			}
			then.run();
		}, command -> Tasks.server().execute(command));
	}

	/** The part of opening a copy that has to be on the server thread. */
	private static Open open(Copy copy, CopyPrep.Prepared prepared) {
		long began = System.nanoTime();
		MinecraftServer server = Tasks.server();
		CopySites sites = prepared.sites();
		Healing.heal(server, copy, sites);
		long healed = System.nanoTime();
		RuntimeLevelConfig config = new RuntimeLevelConfig().setDimensionType(prepared.type()).setGenerator(prepared.generator())
			.setSeed(prepared.generator().land().echo() ? prepared.worldSeed() : prepared.seed()).mirrorOverworldGameState();
		RuntimeLevelHandle handle = Fantasy.get(server).getOrOpenPersistentLevel(Ids.of(copy.path()), config);
		Open open = new Open(handle, prepared.generator());
		OPEN.put(copy, open);
		long levelled = System.nanoTime();
		Gates.opened(copy, handle.asLevel(), sites);
		long done = System.nanoTime();
		CivilCraft.LOGGER.info("Opened copy {} with its tunnel at {}. It held the server thread {} ms: healing {}, level {}, gates {}. Preparing it took {} ms elsewhere",
			copy.number, sites.arrival().toShortString(), (done - began) / 1_000_000, (healed - began) / 1_000_000, (levelled - healed) / 1_000_000,
			(done - levelled) / 1_000_000, prepared.millis());
		return open;
	}

	private static void sweep() {
		for (Iterator<Map.Entry<Copy, Open>> it = OPEN.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<Copy, Open> entry = it.next();
			Open open = entry.getValue();
			if (!open.handle.asLevel().players().isEmpty()) {
				open.idle = 0;
				continue;
			}
			open.idle += SWEEP_TICKS;
			if (open.idle >= IDLE_TICKS) {
				Gates.closed(entry.getKey());
				open.handle.unload();
				it.remove();
				CivilCraft.LOGGER.info("Closed copy {}", entry.getKey().number);
			}
		}
	}

	/** Has the ground round each person saved again, so its file says somebody was there. */
	private static void stamp() {
		for (Open open : OPEN.values()) {
			ServerLevel level = open.handle.asLevel();
			for (ServerPlayer player : level.players()) {
				ChunkPos at = player.chunkPosition();
				for (int dx = -STAMP_RADIUS; dx <= STAMP_RADIUS; dx++) {
					for (int dz = -STAMP_RADIUS; dz <= STAMP_RADIUS; dz++) {
						var chunk = level.getChunkSource().getChunkNow(at.x() + dx, at.z() + dz);
						if (chunk != null) {
							chunk.markUnsaved();
						}
					}
				}
			}
		}
	}

	/** The ground a person would stand on at a spot of an open copy, or null when there is none. */
	static BlockPos stand(ServerLevel level, BlockPos near) {
		BlockPos found = Landing.around(level, near, 16, pos -> true);
		if (found != null) {
			return found;
		}
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				level.setBlock(near.offset(dx, -1, dz), Blk.of("stone"), 2);
				level.setBlock(near.offset(dx, 0, dz), Blk.of("air"), 2);
				level.setBlock(near.offset(dx, 1, dz), Blk.of("air"), 2);
			}
		}
		return near;
	}
}
