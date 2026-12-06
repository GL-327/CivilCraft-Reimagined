package com.civilcraft.world.station;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.data.JsonStore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StationStoreTest {
	private static StationType BLOCK;

	@TempDir
	Path dir;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		BLOCK = StationType.of("test_block", "Test").block(Blocks.LECTERN).onUse((p, s) -> {
		});
		// Declares the store, as Stations.init() does at mod start-up, before any world loads.
		assertNotNull(Stations.STORE);
	}

	@AfterEach
	void unload() {
		JsonStore.unloadAll();
	}

	@Test
	void stationsSurviveARestart() {
		JsonStore.loadAll(dir);
		UUID owner = UUID.randomUUID();
		Station placed = new Station(BLOCK, Level.OVERWORLD, new BlockPos(12, 64, -300), Direction.WEST, owner);
		placed.level = 3;
		placed.data.put("charges", "7");
		Stations.STORE.get().add(placed);
		Stations.STORE.get().add(new Station(BLOCK, Level.NETHER, new BlockPos(12, 64, -300), Direction.NORTH, null));
		Stations.markDirty();
		JsonStore.saveAll();
		JsonStore.unloadAll();

		JsonStore.loadAll(dir);
		StationData data = Stations.STORE.get();
		assertEquals(2, data.all().size());
		Station loaded = data.at(Level.OVERWORLD, new BlockPos(12, 64, -300));
		assertNotNull(loaded);
		assertEquals(placed.id, loaded.id);
		assertEquals("test_block", loaded.type);
		assertEquals(Direction.WEST, loaded.facing);
		assertEquals(3, loaded.level);
		assertEquals(owner, loaded.owner);
		assertEquals("7", loaded.get("charges"));
		// Same coordinates in another dimension are a different station.
		Station nether = data.at(Level.NETHER, new BlockPos(12, 64, -300));
		assertNotNull(nether);
		assertNull(nether.owner);
		assertNull(data.at(Level.END, new BlockPos(12, 64, -300)));
	}

	@Test
	void removedStationsStayGoneAndTheIndexFollows() {
		JsonStore.loadAll(dir);
		StationData data = Stations.STORE.get();
		Station a = new Station(BLOCK, Level.OVERWORLD, new BlockPos(1, 70, 1), Direction.SOUTH, null);
		Station b = new Station(BLOCK, Level.OVERWORLD, new BlockPos(2, 70, 1), Direction.SOUTH, null);
		data.add(a);
		data.add(b);
		data.remove(a);
		assertNull(data.at(Level.OVERWORLD, a.pos));
		assertSame(b, data.at(Level.OVERWORLD, b.pos));
		Stations.markDirty();
		JsonStore.saveAll();
		JsonStore.unloadAll();

		JsonStore.loadAll(dir);
		assertEquals(1, Stations.STORE.get().all().size());
	}

	@Test
	void twoStationsOnOneSpotInAHandEditedFileKeepTheFirst() throws IOException {
		Station first = new Station(BLOCK, Level.OVERWORLD, new BlockPos(5, 65, 5), Direction.EAST, null);
		Station second = new Station(BLOCK, Level.OVERWORLD, new BlockPos(5, 65, 5), Direction.WEST, null);
		StationData written = new StationData();
		written.stations.add(first);
		written.stations.add(second);
		Files.writeString(dir.resolve("stations.json"), com.civilcraft.core.data.Json.GSON.toJson(written));

		JsonStore.loadAll(dir);
		StationData data = Stations.STORE.get();
		assertEquals(1, data.all().size());
		assertEquals(first.id, data.at(Level.OVERWORLD, first.pos).id);
	}

	@Test
	void unknownTypesStayInTheFile() {
		JsonStore.loadAll(dir);
		Station orphan = new Station(StationType.of("removed_in_a_later_version", "Gone"), Level.OVERWORLD, BlockPos.ZERO, Direction.SOUTH, null);
		Stations.STORE.get().add(orphan);
		assertNull(orphan.type());
		assertEquals(1, Stations.STORE.get().all().size());
	}

	@Test
	void typesMustBeEitherABlockOrAnNpcAndHaveAHandler() {
		assertThrows(IllegalStateException.class, () -> StationTypes.register(StationType.of("no_handler", "x").block(Blocks.LECTERN)));
		assertThrows(IllegalStateException.class, () -> StationTypes.register(StationType.of("neither", "x").onUse((p, s) -> {
		})));
		assertThrows(IllegalStateException.class, () -> StationTypes.register(StationType.of("both", "x").block(Blocks.LECTERN).npc(EntityTypes.PIGLIN).onUse((p, s) -> {
		})));
		StationType ok = StationTypes.register(StationType.of("registry_test", "Ok").npc(EntityTypes.WANDERING_TRADER).onUse((p, s) -> {
		}));
		assertSame(ok, StationTypes.get("registry_test"));
		assertTrue(StationTypes.all().contains(ok));
		assertThrows(IllegalStateException.class, () -> StationTypes.register(ok));
	}
}
