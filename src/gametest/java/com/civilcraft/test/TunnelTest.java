package com.civilcraft.test;

import com.civilcraft.world.tunnel.Copies;
import com.civilcraft.world.tunnel.Depth;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Builds a small house and trees by the Capitol on normal terrain, then takes the Capitol itself and each of the four copies
 * from the same three viewpoints: above, at eye level in the middle and at the edge. Run with {@code -Ptests=tunnel}.
 */
public class TunnelTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("tunnel")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false)
			.adjustSettings(settings -> settings.setSeed("civilcraft-bot")).create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			for (String rule : new String[] {"spawn_mobs false", "advance_time false", "advance_weather false"}) {
				server.runCommand("gamerule " + rule);
			}
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runCommand("gamemode creative @a");
			int ground = server.computeOnServer(s -> s.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0));
			server.runCommand("tp @a 0 " + ground + " 0 0 0");
			context.waitTicks(20);
			server.runCommand("execute as @a at @s run cca capitol set");
			server.runCommand("execute as @a at @s run cca capitol kit");
			context.waitTicks(20);
			buildHouseAndTrees(server, ground);
			context.waitTicks(20);

			server.runCommand("gamemode spectator @a");
			shoot(context, world, server, "tunnel-d0", "minecraft:overworld", 0, ground, 0);
			for (int depth = 1; depth <= 4; depth++) {
				server.runCommand("execute as @a at @s run cca tunnel preview " + depth);
				int[] spot = null;
				for (int wait = 0; wait < 120 && spot == null; wait++) {
					context.waitTicks(10);
					int wanted = depth;
					spot = server.computeOnServer(s -> Copies.active().stream().filter(copy -> copy.depth() == wanted && copy.isReady()).findFirst()
						.map(copy -> new int[] {copy.spot().getX(), copy.spot().getY(), copy.spot().getZ()}).orElse(null));
				}
				if (spot == null) {
					throw new AssertionError("The depth " + depth + " copy was never ready");
				}
				context.waitTicks(40);
				shoot(context, world, server, "tunnel-d" + depth, "civilcraft:copy_" + Depth.runStop(depth), spot[0], spot[1], spot[2]);
				server.runCommand("execute as @a at @s run cca tunnel leave");
				context.waitTicks(60);
			}
		}
	}

	private static void buildHouseAndTrees(TestServerContext server, int ground) {
		int top = ground + 4;
		server.runCommand("fill 6 " + (ground - 5) + " 6 14 " + (ground - 1) + " 12 minecraft:stone_bricks");
		server.runCommand("fill 6 " + ground + " 6 14 " + top + " 12 minecraft:spruce_planks hollow");
		server.runCommand("fill 5 " + (top + 1) + " 5 15 " + (top + 1) + " 13 minecraft:dark_oak_slab");
		for (int x : new int[] {6, 14}) {
			for (int z : new int[] {6, 12}) {
				server.runCommand("fill " + x + " " + ground + " " + z + " " + x + " " + top + " " + z + " minecraft:stripped_oak_log");
			}
		}
		server.runCommand("fill 6 " + (ground + 1) + " 8 6 " + (ground + 2) + " 10 minecraft:glass_pane");
		server.runCommand("fill 10 " + (ground + 1) + " 6 10 " + (ground + 2) + " 6 minecraft:air");
		server.runCommand("setblock 8 " + (ground + 1) + " 8 minecraft:chest");
		server.runCommand("setblock 9 " + (ground + 1) + " 8 minecraft:red_bed");
		server.runCommand("fill 16 " + ground + " 6 22 " + ground + " 6 minecraft:oak_fence");
		for (int[] tree : new int[][] {{-8, -6}, {-12, 5}, {4, -12}, {18, -8}}) {
			int x = tree[0];
			int z = tree[1];
			server.runCommand("fill " + x + " " + ground + " " + z + " " + x + " " + (ground + 5) + " " + z + " minecraft:oak_log");
			server.runCommand("fill " + (x - 2) + " " + (ground + 4) + " " + (z - 2) + " " + (x + 2) + " " + (ground + 6) + " " + (z + 2) + " minecraft:oak_leaves replace minecraft:air");
		}
	}

	/** Three views of whatever stands around {@code (x, y, z)}: from above and the south, from the west looking east at the house, and from near the east edge looking out. */
	private static void shoot(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server, String name, String dimension, int x, int y, int z) {
		context.runOnClient(client -> client.gui.hud.getChat().clearMessages(true));
		view(context, world, server, name + "-overview", dimension, x + 0.5, y + 70, z - 62, 0, 50);
		view(context, world, server, name + "-centre", dimension, x - 2.5, y + 4, z - 10.5, -32, 6);
		view(context, world, server, name + "-edge", dimension, x + 30.5, y + 45, z + 30.5, -45, 35);
	}

	/** {@code tp} acts in the dimension of whoever runs it, which for the test server is the overworld, so say where. */
	private static void view(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server, String name, String dimension, double x, double y, double z, float yaw, float pitch) {
		server.runCommand("execute in " + dimension + " run tp @a " + x + " " + y + " " + z + " " + yaw + " " + pitch);
		context.waitTicks(25);
		world.getConnection().waitForChunksRender();
		context.takeScreenshot(name);
	}
}
