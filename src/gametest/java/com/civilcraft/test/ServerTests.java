package com.civilcraft.test;

import com.civilcraft.core.config.Config;
import com.civilcraft.items.CustomItems;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.station.Stations;
import com.civilcraft.world.tunnel.CopyWorlds;
import com.civilcraft.world.tunnel.Depth;
import com.civilcraft.world.tunnel.Tunnel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;

/**
 * Tests that run on a dedicated server with nobody online ({@code gradlew runGameTest}). Starting at all is half the
 * point: it proves the mod boots without a client. The rest checks the border rules that need a ticking world.
 */
public class ServerTests {
	/** High above the ground, so terrain and the stations of the hub are out of the way. */
	private static final int UP = 40;
	// The test server runs ticks flat out while chunks load on other threads, so a wait counted in ticks has to be generous.
	private static final int WAIT_TICKS = 12_000;
	/** Water moves one block every five ticks; this is several steps. */
	private static final int FLOW_TICKS = 30;

	@GameTest
	public void contentIsRegistered(GameTestHelper helper) {
		helper.assertTrue(CustomItems.all().size() > 200, "Only " + CustomItems.all().size() + " custom items are registered");
		helper.succeed();
	}

	@GameTest
	public void capitolKitPlacesTheStations(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "cca capitol kit");
		helper.assertTrue(Stations.all().size() >= 25, "The kit placed only " + Stations.all().size() + " stations");
		helper.succeed();
	}

	/** Water poured just outside the Capitol runs along a channel toward it and must stop at the edge. */
	@GameTest(maxTicks = WAIT_TICKS)
	public void waterStopsAtTheCapitolEdge(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos edge = edge().above(UP);
		load(level, edge, true);
		boolean[] built = {false};
		boolean[] crossed = {false};
		int[] waited = {0};

		helper.succeedWhen(() -> {
			helper.assertTrue(!crossed[0], "Water flowed from outside into the Capitol");
			helper.assertTrue(level.isPositionEntityTicking(edge), "The chunks at the Capitol edge never started ticking");
			if (!built[0]) {
				built[0] = true;
				for (int dx = -4; dx <= 4; dx++) {
					BlockPos floor = edge.offset(dx, -1, 0);
					level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
					level.setBlockAndUpdate(floor.offset(0, 1, 1), Blocks.GLASS.defaultBlockState());
					level.setBlockAndUpdate(floor.offset(0, 1, -1), Blocks.GLASS.defaultBlockState());
				}
				// Closed on the outer side: water heads for the nearest drop, and the open end of the channel must not be it.
				level.setBlockAndUpdate(edge.offset(3, 0, 0), Blocks.STONE.defaultBlockState());
				level.setBlockAndUpdate(edge.offset(2, 0, 0), Blocks.WATER.defaultBlockState());
			}
			helper.assertTrue(level.getFluidState(edge.offset(1, 0, 0)).is(Fluids.FLOWING_WATER), "The water never flowed, so this test proved nothing");
			// The water stands right at the border now. Give it time for several more steps before looking inside.
			helper.assertTrue(++waited[0] > FLOW_TICKS, "Waiting to see whether the water crosses the edge");
			crossed[0] = !level.getFluidState(edge).isEmpty();
			for (int dx = -4; dx <= 4; dx++) {
				for (int dy = -1; dy <= 0; dy++) {
					for (int dz = -1; dz <= 1; dz++) {
						level.setBlockAndUpdate(edge.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
					}
				}
			}
			load(level, edge, false);
			helper.assertTrue(!crossed[0], "Water flowed from outside into the Capitol");
		});
	}

	/** The same blast breaks an armor stand outside the Capitol and leaves one inside it standing. */
	@GameTest(maxTicks = WAIT_TICKS)
	public void explosionsSpareFurnitureInTheCapitol(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos inside = Capitol.center().above(UP);
		// West of the Capitol, well away from the water test on the east side: both force chunks and neither may release the other's.
		BlockPos outside = Capitol.center().offset(-(Config.get().capitolRadius + 24), UP, 0);
		load(level, inside, true);
		load(level, outside, true);
		String[] verdict = {null};

		helper.succeedWhen(() -> {
			helper.assertTrue(verdict[0] == null, String.valueOf(verdict[0]));
			helper.assertTrue(level.isPositionEntityTicking(inside) && level.isPositionEntityTicking(outside), "The test chunks never started ticking");
			ArmorStand kept = stand(level, inside);
			ArmorStand lost = stand(level, outside);
			level.explode(null, inside.getX() + 0.5, inside.getY() + 1.5, inside.getZ() + 0.5, 4f, Level.ExplosionInteraction.TNT);
			level.explode(null, outside.getX() + 0.5, outside.getY() + 1.5, outside.getZ() + 0.5, 4f, Level.ExplosionInteraction.TNT);
			if (lost.isAlive()) {
				verdict[0] = "The blast did not break the stand outside, so this test proved nothing";
			} else if (!kept.isAlive()) {
				verdict[0] = "A blast broke an armor stand inside the Capitol";
			}
			kept.discard();
			lost.discard();
			load(level, inside, false);
			load(level, outside, false);
			helper.assertTrue(verdict[0] == null, String.valueOf(verdict[0]));
		});
	}

	/** Copies open as worlds when asked for. The first is ordinary ground and the last still has ground at its point of entry. */
	@GameTest
	public void copiesOpenOnDemand(GameTestHelper helper) {
		BlockPos centre = Capitol.center();
		for (int copy : new int[] {1, Depth.COUNT}) {
			ServerLevel level = CopyWorlds.open(copy);
			helper.assertTrue(Tunnel.copyNumber(level) == copy, "Copy " + copy + " opened as " + level.dimension().identifier());
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centre.getX(), centre.getZ());
			helper.assertTrue(y > level.getMinY() + 8, "Copy " + copy + " has no ground at its point of entry");
		}
		helper.assertTrue(CopyWorlds.isOpen(1) && !CopyWorlds.isOpen(2), "Only the copies asked for are open");
		helper.succeed();
	}

	/** The last block inside the Capitol going east from its centre. */
	private static BlockPos edge() {
		return Capitol.center().offset(Config.get().capitolRadius, 0, 0);
	}

	private static ArmorStand stand(ServerLevel level, BlockPos at) {
		ArmorStand stand = new ArmorStand(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		stand.setNoGravity(true);
		level.addFreshEntity(stand);
		return stand;
	}

	/** The test server does not wait for chunks, so they are loaded on the spot and then kept ticking with a forced ticket. */
	private static void load(ServerLevel level, BlockPos around, boolean on) {
		int cx = around.getX() >> 4;
		int cz = around.getZ() >> 4;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (on) {
					level.getChunk(cx + dx, cz + dz);
				}
				if (Math.abs(dx) <= 1 && dz == 0) {
					level.setChunkForced(cx + dx, cz, on);
				}
			}
		}
	}
}
