package com.civilcraft.core.player;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.server.level.ServerPlayer;

/** Per-player persisted data at {@code <world>/civilcraft/players/<uuid>.json}. */
public final class Profiles {
	private static final int OFFLINE_KEEP_TICKS = 20 * 60 * 5;

	private record Cached(Profile profile, long lastUsed) {
	}

	private static final Map<UUID, Profile> ONLINE = new HashMap<>();
	private static final Map<UUID, Cached> OFFLINE = new HashMap<>();
	private static Path directory;

	private Profiles() {
	}

	public static void init() {
		ServerPlayerEvents.JOIN.register(player -> of(player).setName(player.getPlainTextName()));
		ServerPlayerEvents.LEAVE.register(Profiles::release);
	}

	/** Called when a server starts, with {@code <world>/civilcraft}. */
	public static void start(Path rootDirectory) {
		directory = rootDirectory.resolve("players");
		ONLINE.clear();
		OFFLINE.clear();
	}

	public static void stop() {
		saveAll();
		ONLINE.clear();
		OFFLINE.clear();
		directory = null;
	}

	public static Profile of(ServerPlayer player) {
		Profile profile = ONLINE.get(player.getUUID());
		if (profile == null) {
			profile = take(player.getUUID());
			ONLINE.put(player.getUUID(), profile);
		}
		return profile;
	}

	/** Online players share one instance with {@link #of(ServerPlayer)}; anyone else is loaded from disk and cached for a few minutes. */
	public static Profile of(UUID id) {
		Profile online = ONLINE.get(id);
		if (online != null) {
			return online;
		}
		Cached cached = OFFLINE.get(id);
		Profile profile = cached != null ? cached.profile : load(id);
		OFFLINE.put(id, new Cached(profile, Tasks.tick()));
		return profile;
	}

	public static Collection<Profile> online() {
		return List.copyOf(ONLINE.values());
	}

	/** Writes every profile that changed; also drops offline profiles nobody has asked for lately. */
	public static void saveAll() {
		for (Profile profile : ONLINE.values()) {
			save(profile);
		}
		List<UUID> expired = new ArrayList<>();
		long now = Tasks.tick();
		for (Map.Entry<UUID, Cached> entry : OFFLINE.entrySet()) {
			save(entry.getValue().profile);
			if (now - entry.getValue().lastUsed > OFFLINE_KEEP_TICKS) {
				expired.add(entry.getKey());
			}
		}
		expired.forEach(OFFLINE::remove);
	}

	private static void release(ServerPlayer player) {
		Profile profile = ONLINE.remove(player.getUUID());
		if (profile != null) {
			save(profile);
			OFFLINE.put(player.getUUID(), new Cached(profile, Tasks.tick()));
		}
	}

	private static Profile take(UUID id) {
		Cached cached = OFFLINE.remove(id);
		return cached != null ? cached.profile : load(id);
	}

	private static Profile load(UUID id) {
		return Profile.read(id, fileOf(id));
	}

	private static void save(Profile profile) {
		if (!profile.isDirty()) {
			return;
		}
		try {
			profile.write(fileOf(profile.id()));
		} catch (IOException e) {
			CivilCraft.LOGGER.error("Could not save profile of {}", profile.name(), e);
		}
	}

	private static Path fileOf(UUID id) {
		if (directory == null) {
			throw new IllegalStateException("No server is running");
		}
		return directory.resolve(id + ".json");
	}
}
