package com.civilcraft.world.copies;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.world.copies.land.Column;
import com.civilcraft.world.copies.land.Ground;
import com.civilcraft.world.copies.land.Land;
import com.civilcraft.world.copies.land.Noise;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/**
 * Counts what the search for a copy's way in asks of its land. The kinds cannot be built here, they need the mod's blocks, so
 * the land is a stub that counts. What one question costs in a real land is for the log line to say.
 */
class OpeningCostTest {
	private static final class Stub extends Land {
		final AtomicInteger surfaces = new AtomicInteger();
		final AtomicInteger biomes = new AtomicInteger();

		Stub() {
			super(7);
		}

		@Override
		public int surface(int x, int z) {
			surfaces.incrementAndGet();
			return 70 + (int) (10 * Math.sin(x / 90.0) * Math.cos(z / 70.0));
		}

		@Override
		public int biome(int x, int z) {
			biomes.incrementAndGet();
			return (int) Math.floorMod(Noise.mix(x / 200 * 31L + z / 200), 4L);
		}

		@Override
		public void column(Column c) {
		}
	}

	private static final Copy COPY = new Copy("99", "Test", 50, 0xffffff) {
		@Override
		protected void content(Kit kit) {
		}

		@Override
		public Land land(long seed, Ground original) {
			return new Stub();
		}

		@Override
		public List<String> biomes() {
			return List.of();
		}

		@Override
		public @Nullable CopyBoss boss(ServerLevel level, Vec3 centre, int participants) {
			return null;
		}

		@Override
		public String bossPlace() {
			return "";
		}

		@Override
		public String arrival() {
			return "";
		}

		@Override
		public List<String> rock() {
			return List.of("stone");
		}
	};

	@Test
	void theSearchForAWayInAsksForThousandsOfSurfacesAndBiomes() {
		Stub land = new Stub();
		long start = System.nanoTime();
		CopySites sites = new CopySites(COPY, land, 99L, land::biome);
		long took = System.nanoTime() - start;
		assertNotNull(sites.arrival());
		System.out.printf("OPENCOST arrival search: %d surface calls, %d biome calls, %d us with a free land%n", land.surfaces.get(), land.biomes.get(), took / 1000);
		assertTrue(land.surfaces.get() + land.biomes.get() > 1000);
	}
}
