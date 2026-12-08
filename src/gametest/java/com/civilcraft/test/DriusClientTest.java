package com.civilcraft.test;

import com.civilcraft.items.CustomItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * One of the fallen up close, then the Drius helm going on.
 * Run with {@code -Ptests=drius}.
 */
public class DriusClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("drius")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			server.runCommand("gamemode creative @a");
			server.runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 20");
			server.runCommand("execute as @a run cca drius body");
			context.waitTicks(40);
			context.takeScreenshot("drius-body");

			server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
				.setItemSlot(EquipmentSlot.HEAD, CustomItems.stack("drius_helm", 1)));
			context.waitTicks(60);
			server.runCommand("execute as @a run drius status");
			context.waitTicks(40);
			context.takeScreenshot("drius-helm-on");
		}
	}
}
