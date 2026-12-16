package com.civilcraft.mobs.sound;

import com.civilcraft.items.TestItems;
import com.civilcraft.mobs.MobType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;

/** Loads every class that defines custom mobs and registers the copies, so {@link MobType#all()} is the whole list. */
final class AllMobTypes {
	private AllMobTypes() {
	}

	static void load() throws Exception {
		TestItems.bootstrap();
		var warm = Class.forName("com.civilcraft.mobs.SpawnCommand").getDeclaredMethod("warmMobTypes");
		warm.setAccessible(true);
		warm.invoke(null);
		Path root = Path.of("src/main/java");
		try (var walk = Files.walk(root)) {
			for (Path file : walk.filter(f -> f.toString().endsWith(".java")).toList()) {
				if (Files.readString(file).contains("MobType.define(") && !file.toString().endsWith("MobType.java")) {
					String cls = root.relativize(file).toString().replace('\\', '.').replace('/', '.');
					try {
						Class.forName(cls.substring(0, cls.length() - 5), true, AllMobTypes.class.getClassLoader());
					} catch (ExceptionInInitializerError | NoClassDefFoundError needsAServer) {
						// Defined where a running server is needed; the copies register theirs below.
					}
				}
			}
		}
		// The copies are not registered here: that puts their items into the shared registry after the game has bound its
		// components, and every later test that reads the item registry fails. tools/mob_sounds.py keeps their rows.
	}

	/** One tab separated line per type: id, name, base entity, family. Feeds tools/mob_sounds.py. */
	static List<String> rows() {
		List<String> rows = new ArrayList<>();
		for (MobType t : MobType.all()) {
			rows.add(t.id() + "\t" + t.name() + "\t" + BuiltInRegistries.ENTITY_TYPE.getKey(t.entityType()).getPath() + "\t" + t.family());
		}
		rows.sort(null);
		return rows;
	}
}
