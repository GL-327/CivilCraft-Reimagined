package com.civilcraft.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;

/**
 * The assistant: in person beside the hotbar by day and by night, the display switched on, in other colours and clothes, her
 * wardrobe, her portrait on the sidebar, an answer to a question, her back, walking across the hotbar, her skirt lifted by a fall, asleep and woken again, and the restart after a death. Run
 * with {@code -Ptests=assistant}.
 */
public class AssistantTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("assistant")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			// She rests unless an admin wakes her.
			server.runCommand("execute as @a run mica");
			server.runCommand("time set noon");
			server.runCommand("gamemode survival @a");
			// The death screen would stop the test; this skips it. Only one of the two names exists in a given version.
			server.runCommand("gamerule immediate_respawn true");
			server.runCommand("gamerule doImmediateRespawn true");

			// The first time she meets a player her wardrobe opens by itself, and she steps out to be looked at.
			context.waitTicks(200);
			context.takeScreenshot("assistant-first-meeting");
			server.runOnServer(s -> s.getPlayerList().getPlayers().forEach(ServerPlayer::closeContainer));
			context.waitTicks(20);
			// The display is off until it is asked for: she is there, and nothing else is.
			context.takeScreenshot("assistant-in-person");

			server.runCommand("execute as @a run ai ui on");
			context.waitTicks(50);
			context.takeScreenshot("assistant-display-on");

			// She takes the light of the place the player stands in: by night she is dimmer and colder than by day.
			server.runCommand("execute as @a run ai body stay");
			server.runCommand("time set midnight");
			context.waitTicks(80);
			context.takeScreenshot("assistant-at-night");
			server.runCommand("time set noon");
			server.runCommand("execute as @a run ai body on");
			context.waitTicks(40);

			server.runCommand("execute as @a run ai look hair mint");
			server.runCommand("execute as @a run ai look eyes blue");
			context.waitTicks(30);
			context.takeScreenshot("assistant-recoloured");

			server.runCommand("execute as @a run ai look");
			context.waitTicks(20);
			context.takeScreenshot("assistant-wardrobe");
			server.runOnServer(s -> s.getPlayerList().getPlayers().forEach(ServerPlayer::closeContainer));

			server.runCommand("execute as @a run ai body off");
			context.waitTicks(40);
			context.takeScreenshot("assistant-sidebar");

			server.runCommand("execute as @a run ai body on");
			context.waitTicks(100);
			server.runCommand("execute as @a run ai how does the bank work");
			context.waitTicks(20);
			context.takeScreenshot("assistant-answer");

			// Asked to, she turns her back and stands so for a moment.
			context.waitTicks(80);
			server.runCommand("execute as @a run ai turn");
			context.waitTicks(24);
			context.takeScreenshot("assistant-turned");

			// Asked to, she walks across the hotbar to stand on its other side.
			context.waitTicks(80);
			server.runCommand("execute as @a run ai come over to the other side");
			context.waitTicks(30);
			context.takeScreenshot("assistant-walking");

			// While her player falls, air comes up under her and lifts her skirt.
			server.runCommand("execute as @a run ai body stay");
			context.waitTicks(150);
			server.runCommand("execute as @a at @s run tp @s ~ ~30 ~");
			context.waitTicks(28);
			context.takeScreenshot("assistant-skirt-lifted");
			server.runCommand("execute as @a run ai body on");

			// Told to rest she says goodnight, lies down on her side and sleeps, and the display goes dark with her.
			context.waitTicks(100);
			server.runCommand("execute as @a run ai sleep");
			context.waitTicks(130);
			context.takeScreenshot("assistant-asleep");

			// Woken, she is on her feet again and stretching.
			server.runCommand("execute as @a run ai wake");
			context.waitTicks(34);
			context.takeScreenshot("assistant-woken");
			context.waitTicks(80);

			server.runCommand("kill @a");
			context.waitTicks(50);
			context.takeScreenshot("assistant-rebooting");
			context.waitTicks(120);
			context.takeScreenshot("assistant-back");
		}
	}
}
