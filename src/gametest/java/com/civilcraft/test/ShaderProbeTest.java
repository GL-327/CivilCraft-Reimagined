package com.civilcraft.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;

/**
 * The text shader that draws M.I.C.A in pieces: a plain magenta square beside one marked to rise 100 GUI pixels, then her at each
 * size from half to three times hers. Run with {@code -Ptests=shaderprobe}.
 */
public class ShaderProbeTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("shaderprobe")) return;
		TestClient.quiet(context);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			// She rests unless an admin wakes her.
			server.runCommand("execute as @a run mica");
			server.runCommand("time set noon");
			context.waitTicks(200);
			server.runOnServer(s -> s.getPlayerList().getPlayers().forEach(ServerPlayer::closeContainer));
			server.runCommand("execute as @a run ai ui off");
			server.runCommand("title @a times 0 400 0");
			server.runCommand("title @a actionbar [{\"text\":\"\\ue001\",\"font\":\"civilcraft:mica_probe\"},{\"text\":\"      \"},"
				+ "{\"text\":\"\\ue000\",\"font\":\"civilcraft:mica_probe\"}]");
			context.waitTicks(10);
			context.takeScreenshot("shader-probe");
			server.runCommand("cca ai jailbreak @p free");
			server.runCommand("execute as @a run ai body stay");
			server.runCommand("execute as @a run ai ui on");
			for (int size : new int[] {100, 50, 150, 200, 300}) {
				server.runCommand("execute as @a run ai size " + size);
				context.waitTicks(60);
				context.takeScreenshot("mica-size-" + size);
			}
		}
	}
}
