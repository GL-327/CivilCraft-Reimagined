package com.civilcraft.test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import com.mojang.blaze3d.platform.InputConstants;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.Stations;
import com.civilcraft.world.station.Workbench;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;

/**
 * Lays out the Capitol with {@code /cca capitol kit}, screenshots it, then walks up to the workbench
 * and right-clicks it like a player would. Run with {@code -Ptests=world}.
 */
public class CapitolTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("world")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			server.runCommand("gamemode creative @a");
			server.runCommand("tp @a 0 -60 0 0 0");
			server.runCommand("execute as @a at @s run cca capitol set");
			server.runCommand("execute as @a at @s run cca capitol kit");
			context.waitTicks(20);

			AtomicReference<BlockPos> workbench = new AtomicReference<>();
			AtomicReference<BlockPos> board = new AtomicReference<>();
			AtomicBoolean opened = new AtomicBoolean();

			server.runOnServer(s -> {
				Workbench.setOpener(player -> opened.set(true));

				for (Station station : Stations.all()) {
					if (station.type.equals("workbench")) workbench.set(station.pos);
					if (station.type.equals("notice_board")) board.set(station.pos);
				}
			});

			if (workbench.get() == null || board.get() == null) {
				throw new AssertionError("The Capitol kit did not place a workbench and a notice board");
			}

			server.runCommand("gamemode spectator @a");
			server.runCommand("tp @a 0 -47 -16 0 38");
			context.waitTicks(20);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("capitol-overview");

			server.runCommand("gamemode creative @a");
			standFacing(context, server, workbench.get());
			context.takeScreenshot("station-workbench");
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
			context.waitTicks(10);
			context.takeScreenshot("station-workbench-used");

			if (!opened.get()) {
				throw new AssertionError("Right-clicking the workbench never reached its use handler");
			}

			standFacing(context, server, board.get());
			context.takeScreenshot("station-notice-board");
		}
	}

	/** Puts the player a few blocks from a station, on the side facing the Capitol centre, looking at it. */
	private static void standFacing(ClientGameTestContext context, TestServerContext server, BlockPos station) {
		double length = Math.max(1, Math.sqrt(station.getX() * station.getX() + station.getZ() * station.getZ()));
		double x = station.getX() + 0.5 - station.getX() / length * 3;
		double z = station.getZ() + 0.5 - station.getZ() / length * 3;
		server.runCommand("tp @a " + x + " " + station.getY() + " " + z);
		context.waitTicks(10);
		context.getInput().lookAt(station);
		context.waitTicks(10);
	}
}
