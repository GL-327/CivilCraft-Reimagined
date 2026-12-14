package com.civilcraft.core.player;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.data.Json;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Everything saved for one player: a JSON object with one member per {@link ProfileKey}.
 * Members that no key claims (for example from a feature that was removed) are written back untouched.
 */
public final class Profile {
	private static final String NAME_MEMBER = "_name";

	private final UUID id;
	private final JsonObject raw;
	private final Map<ProfileKey<?>, Object> parsed = new HashMap<>();
	private String name;
	private boolean dirty;

	Profile(UUID id, JsonObject raw) {
		this.id = id;
		this.raw = raw;
		JsonElement saved = raw.get(NAME_MEMBER);
		this.name = saved == null ? id.toString() : saved.getAsString();
	}

	public UUID id() {
		return id;
	}

	public String name() {
		return name;
	}

	/** The component for this key, created from the key's supplier the first time a player needs it. */
	@SuppressWarnings("unchecked")
	public <T> T get(ProfileKey<T> key) {
		Object value = parsed.get(key);
		if (value == null) {
			JsonElement saved = raw.get(key.name);
			try {
				value = saved == null || saved.isJsonNull() ? null : Json.GSON.fromJson(saved, key.type);
			} catch (RuntimeException e) {
				// One part that cannot be read must not take the sidebar and the perks of everyone else with it. It is kept beside the new one.
				CivilCraft.LOGGER.error("The {} part of a player's file cannot be read and starts over: {}", key.name, saved, e);
				raw.add(key.name + "_unreadable", saved);
			}
			if (value == null) {
				value = key.fresh.get();
				dirty = true;
			}
			parsed.put(key, value);
		}
		return (T) value;
	}

	public void markDirty() {
		dirty = true;
	}

	boolean isDirty() {
		return dirty;
	}

	void setName(String newName) {
		if (!newName.equals(name)) {
			name = newName;
			dirty = true;
		}
	}

	static Profile read(UUID id, Path file) {
		JsonObject raw = null;
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				raw = Json.GSON.fromJson(reader, JsonObject.class);
			} catch (RuntimeException e) {
				raw = null;
			} catch (IOException e) {
				throw new IllegalStateException("Could not read " + file, e);
			}
			if (raw == null) {
				Json.quarantine(file);
			}
		}
		Profile profile = new Profile(id, raw == null ? new JsonObject() : raw);
		profile.dirty = raw == null;
		return profile;
	}

	void write(Path file) throws IOException {
		JsonObject out = raw.deepCopy();
		out.addProperty(NAME_MEMBER, name);
		for (Map.Entry<ProfileKey<?>, Object> entry : parsed.entrySet()) {
			out.add(entry.getKey().name, Json.GSON.toJsonTree(entry.getValue()));
		}
		Json.writeAtomically(file, Json.GSON.toJson(out));
		dirty = false;
	}
}
