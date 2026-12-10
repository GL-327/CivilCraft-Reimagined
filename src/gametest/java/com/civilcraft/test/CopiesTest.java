package com.civilcraft.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Walks into copies 1, 62 and 124 and photographs each from above and from the ground. Run with {@code -Ptests=copies}. */
public class CopiesTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("copies")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false)
			.adjustSettings(settings -> settings.setSeed("civilcraft-bot")).create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			for (String rule : new String[] {"spawn_mobs false", "advance_time false", "advance_weather false"}) {
				server.runCommand("gamerule " + rule);
			}
			server.runCommand("time set noon");
			server.runCommand("gamemode spectator @a");
			for (int copy : new int[] {1, 62, 124}) {
				server.runCommand("execute as @a run cca tunnel copy " + copy);
				context.waitTicks(40);
				server.runCommand("execute as @a at @s run tp @s ~ ~60 ~-50 0 35");
				context.waitTicks(30);
				world.getConnection().waitForChunksRender();
				context.takeScreenshot("copy-" + copy + "-above");
				server.runCommand("execute as @a at @s run tp @s ~ ~-58 ~40 180 5");
				context.waitTicks(30);
				world.getConnection().waitForChunksRender();
				context.takeScreenshot("copy-" + copy + "-ground");
			}
		}
	}
}
