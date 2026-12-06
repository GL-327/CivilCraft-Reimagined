package com.civilcraft.core.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import com.civilcraft.CivilCraft;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

public final class Json {
	/** Pretty printed; unknown fields in a file are ignored. UUID is already a plain string in Gson. */
	public static final Gson GSON = new GsonBuilder()
		.setPrettyPrinting()
		.disableHtmlEscaping()
		.registerTypeHierarchyAdapter(BlockPos.class, text(Json::posToString, Json::posFromString))
		.registerTypeAdapter(Identifier.class, text(Identifier::toString, Identifier::parse))
		.registerTypeHierarchyAdapter(ResourceKey.class, text(
			key -> key.identifier().toString(),
			text -> ResourceKey.create(Registries.DIMENSION, Identifier.parse(text))))
		.create();

	private Json() {
	}

	/** Temp file then move, so a crash mid-write never leaves a half-written file. */
	public static void writeAtomically(Path target, String text) throws IOException {
		Files.createDirectories(target.getParent());
		Path temp = target.resolveSibling(target.getFileName() + ".tmp");
		try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
			writer.write(text);
		}
		try {
			Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	/** Renames an unreadable file to {@code *.broken-<epochSeconds>} so its content is kept for a human. */
	public static void quarantine(Path file) {
		Path broken = file.resolveSibling(file.getFileName() + ".broken-" + Instant.now().getEpochSecond());
		CivilCraft.LOGGER.error("!!! {} could not be read. Moving it to {} and starting from fresh state !!!", file, broken);
		try {
			Files.move(file, broken, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			CivilCraft.LOGGER.error("Could not move the broken file aside", e);
		}
	}

	static String posToString(BlockPos pos) {
		return pos.getX() + "," + pos.getY() + "," + pos.getZ();
	}

	static BlockPos posFromString(String text) {
		String[] parts = text.split(",");
		return new BlockPos(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()), Integer.parseInt(parts[2].trim()));
	}

	private static <T> TypeAdapter<T> text(Function<T, String> write, Function<String, T> read) {
		return new TypeAdapter<>() {
			@Override
			public void write(JsonWriter out, T value) throws IOException {
				out.value(value == null ? null : write.apply(value));
			}

			@Override
			public T read(JsonReader in) throws IOException {
				if (in.peek() == JsonToken.NULL) {
					in.nextNull();
					return null;
				}
				return read.apply(in.nextString());
			}
		};
	}
}
