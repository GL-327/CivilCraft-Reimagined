package com.civilcraft.core.data;

import com.civilcraft.CivilCraft;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * One Gson-serialised object saved as a single file under {@code <world>/civilcraft/}.
 * Declare stores as static fields; they load when a server starts and save on autosave and stop.
 */
public final class JsonStore<T> {
	private static final List<JsonStore<?>> ALL = new ArrayList<>();
	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "civilcraft-io");
		t.setDaemon(true);
		return t;
	});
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
		flushIo();
		JsonStore.directory = directory;
		for (JsonStore<?> store : ALL) {
			store.load(directory);
		}
	}

	public static void saveAll() {
		saveAll(false);
	}

	/** Saves dirty stores. When {@code async} is true, JSON is serialized on the server thread and written on the IO thread. */
	public static void saveAll(boolean async) {
		for (JsonStore<?> store : ALL) {
			store.save(async);
		}
	}

	/** Saves everything synchronously, flushes pending async writes and forgets loaded state. */
	public static void unloadAll() {
		for (JsonStore<?> store : ALL) {
			store.save(false);
			store.value = null;
			store.file = null;
		}
		flushIo();
		directory = null;
	}

	private static void flushIo() {
		try {
			IO.submit(() -> {
			}).get(5, TimeUnit.SECONDS);
		} catch (Exception ignored) {
		}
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

	/** Writes the file synchronously if something changed since the last save. */
	public void save() {
		save(false);
	}

	void save(boolean async) {
		if (value == null || !dirty) {
			return;
		}
		dirty = false;
		Path target = file;
		String json = Json.GSON.toJson(value);
		if (async) {
			IO.execute(() -> writeSafe(target, json));
		} else {
			writeSafe(target, json);
		}
	}

	private void writeSafe(Path target, String json) {
		try {
			Json.writeAtomically(target, json);
		} catch (IOException e) {
			dirty = true;
			CivilCraft.LOGGER.error("Could not save {}", target, e);
		}
	}

	void load(Path directory) {
		file = directory.resolve(fileName);
		dirty = false;
		value = null;
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				value = Json.GSON.fromJson(reader, type);
			} catch (RuntimeException e) {
				// Not only bad JSON: a damaged position or name inside good JSON throws something else.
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
