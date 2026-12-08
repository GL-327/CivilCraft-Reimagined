package com.civilcraft.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * The assistant on the sidebar: her picture, an answer to a question, and the restart after a death.
 * Run with {@code -Ptests=assistant}.
 */
public class AssistantTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("assistant")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			server.runCommand("gamemode survival @a");
			// The death screen would stop the test; this skips it. Only one of the two names exists in a given version.
			server.runCommand("gamerule immediate_respawn true");
			server.runCommand("gamerule doImmediateRespawn true");
			context.waitTicks(40);
			context.takeScreenshot("assistant-sidebar");

			server.runCommand("execute as @a run ai how does the bank work");
			context.waitTicks(40);
			context.takeScreenshot("assistant-answer");

			server.runCommand("kill @a");
			context.waitTicks(50);
			context.takeScreenshot("assistant-rebooting");
			context.waitTicks(120);
			context.takeScreenshot("assistant-back");
		}
	}
}
