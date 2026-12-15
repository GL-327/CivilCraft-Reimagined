package com.civilcraft.world.copies;

import com.civilcraft.CivilCraft;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * A copy goes back to how it was where nobody has been for a week. Every chunk's file entry carries the time it was last saved,
 * and people keep the ground round them fresh, so an old stamp means nobody came. Those entries are struck out while the copy is
 * closed and the ground is made again when somebody walks there, loot and all. Round the tunnels nothing is ever struck out.
 */
final class Healing {
	static final long AFTER_SECONDS = 7 * 24 * 3600L;
	/** Blocks round a tunnel where people's own building is safe. */
	static final int SAFE = 128;
	private static final Pattern REGION = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");

	private Healing() {
	}

	static void heal(MinecraftServer server, Copy copy, CopySites sites) {
		Path root = server.getWorldPath(LevelResource.ROOT).resolve("dimensions").resolve(CivilCraft.MOD_ID).resolve(copy.path());
		Path regions = root.resolve("region");
		if (!Files.isDirectory(regions)) {
			return;
		}
		List<BlockPos> safe = new java.util.ArrayList<>(List.of(sites.arrival()));
		if (sites.bossPlace() != null && CopyState.world(copy).downRepaired) {
			safe.add(sites.bossPlace().zone("tunnel"));
		}
		long oldest = System.currentTimeMillis() / 1000 - AFTER_SECONDS;
		int healed = 0;
		try (Stream<Path> files = Files.list(regions)) {
			for (Path file : files.toList()) {
				Matcher name = REGION.matcher(file.getFileName().toString());
				if (!name.matches()) {
					continue;
				}
				Set<Integer> old = stale(file, Integer.parseInt(name.group(1)), Integer.parseInt(name.group(2)), oldest, safe);
				if (old.isEmpty()) {
					continue;
				}
				strike(file, old);
				strike(root.resolve("entities").resolve(file.getFileName()), old);
				strike(root.resolve("poi").resolve(file.getFileName()), old);
				healed += old.size();
			}
		} catch (IOException error) {
			CivilCraft.LOGGER.warn("Copy {} could not heal", copy.number, error);
		}
		if (healed > 0) {
			CopyState.world(copy).guarded.values().removeIf(when -> when / 1000 < oldest);
			CopyState.changed();
			CivilCraft.LOGGER.info("Copy {} healed over {} chunks", copy.number, healed);
		}
	}

	/** The entries of a region file that are old enough and far enough from a tunnel. A file starts with a table of where each chunk is and one of when it was saved. */
	static Set<Integer> stale(Path file, int regionX, int regionZ, long oldest, List<BlockPos> safe) throws IOException {
		Set<Integer> old = new HashSet<>();
		try (RandomAccessFile in = new RandomAccessFile(file.toFile(), "r")) {
			if (in.length() < 8192) {
				return old;
			}
			byte[] head = new byte[8192];
			in.readFully(head);
			for (int i = 0; i < 1024; i++) {
				if (word(head, i * 4) == 0 || Integer.toUnsignedLong(word(head, 4096 + i * 4)) > oldest) {
					continue;
				}
				int x = (regionX * 32 + i % 32) * 16 + 8, z = (regionZ * 32 + i / 32) * 16 + 8;
				if (safe.stream().noneMatch(pos -> Math.abs(pos.getX() - x) <= SAFE && Math.abs(pos.getZ() - z) <= SAFE)) {
					old.add(i);
				}
			}
		}
		return old;
	}

	static void strike(Path file, Set<Integer> entries) throws IOException {
		if (!Files.isRegularFile(file)) {
			return;
		}
		try (RandomAccessFile out = new RandomAccessFile(file.toFile(), "rw")) {
			for (int entry : entries) {
				if (out.length() >= 4096) {
					out.seek(entry * 4L);
					out.writeInt(0);
				}
			}
		}
	}

	private static int word(byte[] bytes, int at) {
		return (bytes[at] & 255) << 24 | (bytes[at + 1] & 255) << 16 | (bytes[at + 2] & 255) << 8 | bytes[at + 3] & 255;
	}
}
