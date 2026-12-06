package com.civilcraft.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/**
 * Plays every {@code /cca vfx} effect on a flat world and screenshots it at a few moments, so the
 * effects can be reviewed as pictures. Run with {@code -Ptests=vfx}.
 */
public class VfxGalleryTest implements FabricClientGameTest {
	/** Where the camera stands; the effect lands where the player looks, so pitch sets the distance. */
	private enum View {
		/** Hovering 8 blocks up, effect about 10 blocks ahead. */
		TOP("top-", -52, 40, "spectator"),
		/** On the ground, effect about 7 blocks ahead. */
		CLOSE("close-", -60, 12, "creative"),
		/** On the ground, effect about 18 blocks ahead. */
		FAR("far-", -60, 5, "creative");

		final String prefix;
		final int y;
		final int pitch;
		final String mode;

		View(String prefix, int y, int pitch, String mode) {
			this.prefix = prefix;
			this.y = y;
			this.pitch = pitch;
			this.mode = mode;
		}
	}

	private record Shot(String effect, View view, int... atTicks) {
	}

	private static final Shot[] DAY = {
		new Shot("numbers", View.CLOSE, 3, 6, 10, 16),
		new Shot("numbers", View.FAR, 6),
		new Shot("slash", View.CLOSE, 2, 3, 4, 6, 9),
		new Shot("swing", View.CLOSE, 2, 3, 4, 6, 13, 14, 15, 16),
		new Shot("slash", View.FAR, 4),
		new Shot("shockwave", View.TOP, 5, 11),
		new Shot("shockwave", View.CLOSE, 5, 11),
		new Shot("telegraph", View.TOP, 20, 50, 63),
		new Shot("telegraph", View.CLOSE, 30, 62, 65),
		new Shot("inside", View.CLOSE, 30, 60, 61, 62),
		new Shot("beam", View.TOP, 3, 8),
		new Shot("beam", View.CLOSE, 4, 30),
		new Shot("erupt", View.CLOSE, 5, 9, 14),
		new Shot("erupt", View.FAR, 9),
		new Shot("arena", View.TOP, 25, 90, 175),
		new Shot("arena", View.CLOSE, 40),
		new Shot("meteor", View.CLOSE, 12, 26, 32, 36),
		new Shot("meteor", View.FAR, 24, 32),
		new Shot("burst", View.CLOSE, 4, 8),
		new Shot("item", View.CLOSE, 30, 61, 64),
		new Shot("item", View.FAR, 30, 62),
		new Shot("board", View.CLOSE, 10),
		new Shot("board", View.FAR, 10),
		new Shot("sfx", View.TOP, 4),
	};

	/** Glow, brightness and particle contrast at midnight. */
	private static final Shot[] NIGHT = {
		new Shot("numbers", View.CLOSE, 6),
		new Shot("slash", View.CLOSE, 3, 5),
		new Shot("shockwave", View.CLOSE, 5),
		new Shot("telegraph", View.CLOSE, 40, 63),
		new Shot("beam", View.CLOSE, 4),
		new Shot("erupt", View.CLOSE, 9),
		new Shot("arena", View.CLOSE, 40),
		new Shot("meteor", View.CLOSE, 24),
		new Shot("item", View.CLOSE, 30, 62),
		new Shot("board", View.CLOSE, 10),
	};

	/** Effects attached to the player, watched in third person. */
	private static final Shot[] PLAYER_EFFECTS = {
		new Shot("swing", View.CLOSE, 3, 4, 6, 17, 19),
		new Shot("orbit", View.CLOSE, 20, 35),
		new Shot("companion", View.CLOSE, 20),
		new Shot("tether", View.CLOSE, 15),
	};

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("vfx")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			context.runOnClient(client -> hideHud(client, true));

			int[] x = {0};
			run(context, world, server, DAY, x);

			server.runCommand("time set midnight");
			run(context, world, server, NIGHT, x);
			server.runCommand("time set noon");

			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			for (Shot shot : PLAYER_EFFECTS) {
				x[0] += 96;
				stage(context, world, server, shot.view(), x[0]);
				server.runCommand("execute at @a run summon pig ~4 ~ ~2 {NoAI:1b}");
				context.waitTicks(10);
				play(context, server, shot);
			}

			context.runOnClient(client -> {
				client.options.setCameraType(CameraType.FIRST_PERSON);
				hideHud(client, false);
			});
		}
	}

	private static void hideHud(Minecraft client, boolean hidden) {
		if (client.gui.hud.isHidden() != hidden) {
			client.gui.hud.toggle();
		}
	}

	private static void run(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server, Shot[] shots, int[] x) {
		for (Shot shot : shots) {
			// Each effect gets fresh ground, 96 blocks from the last.
			x[0] += 96;
			stage(context, world, server, shot.view(), x[0]);
			play(context, server, shot);
		}
	}

	private static void stage(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server, View view, int x) {
		server.runCommand("gamemode " + view.mode + " @a");
		server.runCommand("tp @a " + x + " " + view.y + " 0 0 " + view.pitch);
		context.waitTicks(15);
		world.getConnection().waitForChunksRender();
	}

	private static void play(ClientGameTestContext context, TestServerContext server, Shot shot) {
		server.runCommand("execute as @a at @s run cca vfx " + shot.effect());
		int now = 0;

		for (int at : shot.atTicks()) {
			context.waitTicks(at - now);
			now = at;
			context.takeScreenshot("vfx-" + shot.view().prefix + shot.effect() + "-t" + at);
		}

		context.waitTicks(20);
	}
}
