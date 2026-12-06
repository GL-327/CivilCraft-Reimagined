package com.civilcraft.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/**
 * Plays every {@code /cca vfx} effect on a flat world and screenshots it at a few moments, so the
 * effects can be reviewed as pictures. Run with {@code -Ptests=vfx}.
 */
public class VfxGalleryTest implements FabricClientGameTest {
	private record Shot(String effect, int... atTicks) {
	}

	/** Effects placed in the world, watched from above. */
	private static final Shot[] WORLD_EFFECTS = {
		new Shot("numbers", 4, 12),
		new Shot("shockwave", 5, 11, 18),
		new Shot("telegraph", 15, 50, 61),
		new Shot("beam", 2, 6, 30),
		new Shot("slash", 1, 3),
		new Shot("erupt", 6, 16),
		new Shot("arena", 25, 90, 175),
		new Shot("meteor", 12, 26, 34),
		new Shot("burst", 4, 10),
		new Shot("item", 30, 61, 66),
		new Shot("board", 10),
		new Shot("sfx", 4),
	};

	/** The same effects as a player standing next to them sees them. */
	private static final Shot[] CLOSE_UPS = {
		new Shot("numbers", 3, 8, 14, 19),
		new Shot("slash", 1, 2, 3, 5),
		new Shot("shockwave", 5, 11),
		new Shot("erupt", 6, 12),
		new Shot("item", 30, 61, 64),
		new Shot("board", 10),
	};

	/** Effects attached to the player, watched in third person. */
	private static final Shot[] PLAYER_EFFECTS = {
		new Shot("orbit", 20, 35),
		new Shot("companion", 20),
		new Shot("tether", 15),
	};

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("vfx")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			server.runCommand("gamemode spectator @a");

			int x = 0;

			for (Shot shot : WORLD_EFFECTS) {
				// Each effect gets fresh ground. The flat world's surface is at y=-60; the camera hovers 9 blocks
				// above it and looks down at a spot 14 blocks ahead.
				x += 96;
				server.runCommand("tp @a " + x + " -51 0 -90 33");
				context.waitTicks(15);
				world.getConnection().waitForChunksRender();
				play(context, server, shot, "");
			}

			server.runCommand("gamemode creative @a");

			for (Shot shot : CLOSE_UPS) {
				// Standing on the ground facing south: the effect lands about 7 blocks ahead.
				x += 96;
				server.runCommand("tp @a " + x + " -60 0 0 12");
				context.waitTicks(15);
				world.getConnection().waitForChunksRender();
				play(context, server, shot, "close-");
			}

			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));

			for (Shot shot : PLAYER_EFFECTS) {
				x += 96;
				server.runCommand("tp @a " + x + " -60 0 -90 10");
				server.runCommand("execute at @a run summon pig ~4 ~ ~2 {NoAI:1b}");
				context.waitTicks(15);
				world.getConnection().waitForChunksRender();
				play(context, server, shot, "");
			}

			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		}
	}

	private static void play(ClientGameTestContext context, TestServerContext server, Shot shot, String prefix) {
		server.runCommand("execute as @a at @s run cca vfx " + shot.effect());
		int now = 0;

		for (int at : shot.atTicks()) {
			context.waitTicks(at - now);
			now = at;
			context.takeScreenshot("vfx-" + prefix + shot.effect() + "-t" + at);
		}

		context.waitTicks(20);
	}
}
