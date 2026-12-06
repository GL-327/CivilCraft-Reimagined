package com.civilcraft.core.data;

import com.civilcraft.CivilCraft;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * One Gson-serialised object saved as a single file under {@code <world>/civilcraft/}.
 * Declare stores as static fields; they load when a server starts and save on autosave and stop.
 */
public final class JsonStore<T> {
	private static final List<JsonStore<?>> ALL = new ArrayList<>();
	/** Where stores live for the running server; null while none is running. */
	private static Path directory;

	private final String fileName;
	private final Class<T> type;
	private final Supplier<T> fresh;
	private Path file;
	private T value;
	private boolean dirty;

	JsonStore(String fileName, Class<T> type, Supplier<T> fresh) {
		this.fileName = fileName;
		this.type = type;
		this.fresh = fresh;
	}

	public static <T> JsonStore<T> open(String fileName, Class<T> type, Supplier<T> fresh) {
		JsonStore<T> store = new JsonStore<>(fileName, type, fresh);
		ALL.add(store);
		// A feature class is often first touched once the server is already up, long after loadAll ran.
		if (directory != null) {
			store.load(directory);
		}
		return store;
	}

	public static void loadAll(Path directory) {
		JsonStore.directory = directory;
		for (JsonStore<?> store : ALL) {
			store.load(directory);
		}
	}

	public static void saveAll() {
		for (JsonStore<?> store : ALL) {
			store.save();
		}
	}

	/** Saves everything and forgets the loaded state so the next server starts clean. */
	public static void unloadAll() {
		for (JsonStore<?> store : ALL) {
			store.save();
			store.value = null;
			store.file = null;
		}
		directory = null;
	}

	public T get() {
		if (value == null) {
			throw new IllegalStateException(fileName + " is not loaded, no server is running");
		}
		return value;
	}

	public void markDirty() {
		dirty = true;
	}

	/** Writes the file if something changed since the last save. */
	public void save() {
		if (value == null || !dirty) {
			return;
		}
		dirty = false;
		try {
			Json.writeAtomically(file, Json.GSON.toJson(value));
		} catch (IOException e) {
			dirty = true;
			CivilCraft.LOGGER.error("Could not save {}", file, e);
		}
	}

	void load(Path directory) {
		file = directory.resolve(fileName);
		dirty = false;
		value = null;
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				value = Json.GSON.fromJson(reader, type);
			} catch (JsonParseException e) {
				CivilCraft.LOGGER.error("{} is corrupt: {}", file, e.getMessage());
			} catch (IOException e) {
				throw new IllegalStateException("Could not read " + file, e);
			}
			if (value == null) {
				Json.quarantine(file);
			}
		}
		if (value == null) {
			value = fresh.get();
			dirty = true;
		}
	}
}
