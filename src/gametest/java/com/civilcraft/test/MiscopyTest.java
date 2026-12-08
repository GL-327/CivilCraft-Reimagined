package com.civilcraft.test;

import com.civilcraft.world.capitol.Capitol;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Walks out from the Capitol on a flat world, where nothing hides them, and photographs what gets less right with distance: the survey pegs,
 * animals of the wrong size, pieces of ground hanging in the air and the second sunrise.
 * Run with {@code -Ptests=miscopy}.
 */
public class MiscopyTest implements FabricClientGameTest {
	private static final int[] DISTANCES = {400, 3_000, 6_000};

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("miscopy")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			server.runCommand("execute as @a at @s run cca capitol set");
			server.runCommand("gamemode creative @a");
			int[] centre = new int[2];
			server.runOnServer(s -> {
				centre[0] = Capitol.center().getX();
				centre[1] = Capitol.center().getZ();
			});

			for (int distance : DISTANCES) {
				// Pegs stand due east of the Capitol at each ring's edge, so this lands the player beside one.
				server.runCommand("execute as @a at @s run spreadplayers ~" + distance + " ~ 0 2 false @s");
				context.waitTicks(60);
				world.getConnection().waitForChunksRender();
				for (int i = 0; i < 6; i++) {
					server.runCommand("execute at @a run summon cow ~" + (3 + i) + " ~1 ~4");
				}
				server.runCommand("execute as @a run cca miscopy here");
				// Step back from the peg and look at it.
				server.runCommand("execute as @a at @s run tp @s " + (centre[0] + distance - 5) + " ~ " + centre[1] + " facing " + (centre[0] + distance) + " ~1 " + centre[1]);
				context.waitTicks(60);
				context.takeScreenshot("miscopy-" + distance + "-ground");
				// Spectators hang where they are put, which makes a steady camera above the ground.
				server.runCommand("gamemode spectator @a");
				server.runCommand("execute as @a at @s run tp @s ~ ~25 ~ 0 35");
				context.waitTicks(40);
				context.takeScreenshot("miscopy-" + distance + "-above");
				server.runCommand("gamemode creative @a");
				server.runCommand("execute as @a at @s run spreadplayers ~-" + distance + " ~ 0 2 false @s");
				context.waitTicks(20);
			}

			server.runCommand("execute as @a at @s run spreadplayers ~6200 ~ 0 2 false @s");
			context.waitTicks(60);
			world.getConnection().waitForChunksRender();
			// Just before dawn, facing east, so the sun is in the picture when it comes up twice.
			server.runCommand("time set 23200");
			server.runCommand("execute as @a at @s run tp @s ~ ~ ~ -90 -15");
			context.waitTicks(20);
			server.runCommand("execute as @a run cca miscopy sunrise");
			for (int shot = 1; shot <= 4; shot++) {
				context.waitTicks(55);
				context.takeScreenshot("miscopy-sunrise-" + shot);
			}
		}
	}
}
