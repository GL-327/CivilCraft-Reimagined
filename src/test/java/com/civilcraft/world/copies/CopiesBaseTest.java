package com.civilcraft.world.copies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.world.copies.land.Noise;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The parts of the copies that need no game running: routes, healing and the noise the ground is made of. */
class CopiesBaseTest {
	@Test
	void aRouteTakesEverythingWhenThereIsLittleAndSpreadsDownWhenThereIsMuch() {
		assertEquals(List.of(1, 2), RunTrip.route(List.of(1, 2)));
		List<Integer> open = IntStream.rangeClosed(1, 31).boxed().toList();
		List<Integer> route = RunTrip.route(open);
		assertEquals(4, route.size());
		assertEquals(31, route.getLast(), "a run ends in the deepest copy that is open");
		for (int i = 1; i < route.size(); i++) {
			assertTrue(route.get(i) > route.get(i - 1), "every step goes down: " + route);
		}
		assertEquals(5, RunTrip.route(List.of(1, 2, 3, 4, 5)).getLast());
	}

	@Test
	void onlyOldChunksAwayFromATunnelAreStruckOut(@TempDir Path folder) throws IOException {
		Path file = folder.resolve("r.0.0.mca");
		try (RandomAccessFile out = new RandomAccessFile(file.toFile(), "rw")) {
			out.setLength(8192);
			// Entry 0 is beside the tunnel and old, 500 is far and old, 501 is far and fresh and 502 was never made.
			for (int[] entry : new int[][] {{0, 100}, {500, 100}, {501, 9_000}}) {
				out.seek(entry[0] * 4L);
				out.writeInt(0x0201);
				out.seek(4096 + entry[0] * 4L);
				out.writeInt(entry[1]);
			}
		}
		Set<Integer> old = Healing.stale(file, 0, 0, 5_000, List.of(new BlockPos(20, 70, 20)));
		assertEquals(Set.of(500), old);
		Healing.strike(file, old);
		try (RandomAccessFile in = new RandomAccessFile(file.toFile(), "r")) {
			in.seek(500 * 4L);
			assertEquals(0, in.readInt(), "the old chunk is gone from the table");
			in.seek(501 * 4L);
			assertEquals(0x0201, in.readInt(), "the fresh one is not");
			in.seek(0);
			assertEquals(0x0201, in.readInt(), "nor the one beside the tunnel");
		}
		assertEquals(Set.of(), Healing.stale(file, 0, 0, 5_000, List.of(new BlockPos(20, 70, 20))), "nothing is struck out twice");
	}

	@Test
	void noiseIsTheSameEveryTimeAndStaysInItsRange() {
		double low = 9, high = -9;
		for (int x = -2_000; x < 2_000; x += 37) {
			for (int z = -2_000; z < 2_000; z += 41) {
				double value = Noise.at(7, x, z, 130);
				assertEquals(value, Noise.at(7, x, z, 130));
				low = Math.min(low, value);
				high = Math.max(high, value);
			}
		}
		assertTrue(low < -0.6 && low >= -1.1, "the low end is " + low);
		assertTrue(high > 0.6 && high <= 1.1, "the high end is " + high);
		assertNotEquals(Noise.at(7, 12, 12, 130), Noise.at(8, 12, 12, 130));
	}

	@Test
	void everySpotBelongsToTheCellWhosePointIsNearest() {
		for (int x = -400; x < 400; x += 23) {
			for (int z = -400; z < 400; z += 29) {
				Noise.Cell cell = Noise.cell(3, x, z, 90);
				assertEquals(Math.hypot(cell.x() - x, cell.z() - z), cell.distance(), 1e-9);
				assertTrue(cell.edge() >= 0);
				assertEquals(cell.id(), Noise.cell(3, cell.x(), cell.z(), 90).id(), "the point of a cell is in it");
			}
		}
	}
}
