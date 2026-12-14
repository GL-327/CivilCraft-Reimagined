package com.civilcraft.test;

import java.util.List;
import java.util.function.Predicate;

import com.civilcraft.world.tunnel.Depth;
import com.civilcraft.economy.Coins;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.Stations;
import com.civilcraft.world.tunnel.Copies;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * A solo run from the first copy: arrival, the signs, a bad copy of the player, the keeper, the open tunnel, the choice to
 * continue into the second copy, then the signal for recovery. Run with {@code -Ptests=tunnelrun}.
 */
public class TunnelRunTest implements FabricClientGameTest {
	private static TestSingleplayerContext active;
	private static final String[] PIECES = {"_helmet", "_chestplate", "_leggings", "_boots"};
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("tunnelrun")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false)
			.adjustSettings(settings -> settings.setSeed("civilcraft-bot")).create()) {
			active = world;
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			for (String rule : new String[] {"spawn_mobs false", "advance_time false", "advance_weather false", "keep_inventory true"}) {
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
			buildHouse(server, ground);
			server.runOnServer(s -> kit(s.getPlayerList().getPlayers().getFirst()));
			server.runCommand("gamemode survival @a");
			server.runCommand("effect give @a minecraft:resistance 3000 4 true");
			context.waitTicks(20);

			BlockPos gate = server.computeOnServer(s -> Stations.all().stream().filter(station -> station.type.equals("tunnel_gate")).map(station -> station.pos).findFirst().orElse(null));
			if (gate == null) throw new AssertionError("The Capitol kit did not place the gate");
			standFacing(context, server, gate, 6, 3);
			context.takeScreenshot("run-01-gate");
			standFacing(context, server, gate, 3, 0);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
			context.waitTicks(10);
			if (!context.computeOnClient(client -> client.gui.screen() instanceof AbstractContainerScreen<?>)) throw new AssertionError("The gate opened no menu");
			context.takeScreenshot("run-02-gate-menu");
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(5);

			long before = server.computeOnServer(s -> Coins.purse(s.getPlayerList().getPlayers().getFirst().getUUID()));
			server.runCommand("execute as @a run cca tunnel run 1");
			waitFor(context, server, 1_200, s -> inCopy(s, 1), "arrive in the first copy");
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("run-03-arrival");

			Vec3[] route = server.computeOnServer(s -> {
				Copies.Handle copy = copyAt(1);
				BlockPos edge = copy.edge();
				BlockPos stand = copy.propSpot("minecraft:quartz_stairs");
				return new Vec3[] {Vec3.atBottomCenterOf(edge), Vec3.atBottomCenterOf(stand)};
			});
			// Down the line of signs from a little above the ground.
			stand(context, server, 1, along(route, 0.1, 0), route[1], 6);
			context.takeScreenshot("run-04-signs");

			stand(context, server, 1, along(route, 0.22, 0), route[1], 0);
			waitFor(context, server, 400, s -> !doubles(s, 1).isEmpty(), "meet a bad copy of the player");
			context.waitTicks(30);
			Vec3[] pair = server.computeOnServer(s -> {
				Vec3 foe = doubles(s, 1).getFirst().position();
				Vec3 me = s.getPlayerList().getPlayers().getFirst().position();
				Vec3 away = me.subtract(foe).multiply(1, 0, 1).normalize().scale(3);
				return new Vec3[] {foe, top(1, foe.x + away.x, foe.z + away.z)};
			});
			server.runCommand("execute in civilcraft:copy_" + Depth.runStop(1) + " run tp @a " + pair[1].x + " " + pair[1].y + " " + pair[1].z + " facing " + pair[0].x + " " + (pair[0].y + 1.6) + " " + pair[0].z);
			context.waitTicks(6);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("run-05-double");

			stand(context, server, 1, along(route, 0.78, 0), route[1], 0);
			waitFor(context, server, 400, s -> !BossFight.active().isEmpty(), "wake the keeper");
			context.waitTicks(80);
			Vec3[] keeper = server.computeOnServer(s -> {
				Vec3 foe = BossFight.active().getFirst().boss().position();
				Vec3 toward = route[0].subtract(route[1]).multiply(1, 0, 1).normalize().scale(9);
				return new Vec3[] {foe, top(1, foe.x + toward.x, foe.z + toward.z)};
			});
			server.runCommand("execute in civilcraft:copy_" + Depth.runStop(1) + " run tp @a " + keeper[1].x + " " + keeper[1].y + " " + keeper[1].z + " facing " + keeper[0].x + " " + (keeper[0].y + 2) + " " + keeper[0].z);
			context.waitTicks(10);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("run-06-keeper");
			server.runCommand("execute as @a run cca tunnel skip");
			waitFor(context, server, 400, s -> BossFight.active().isEmpty(), "bring the keeper down");
			context.waitTicks(40);
			context.takeScreenshot("run-07-tunnel-open");

			useTunnel(context, server, 1, route, true);
			context.takeScreenshot("run-08-tunnel-menu");
			clickSlot(context, 11);
			context.waitTicks(10);
			context.takeScreenshot("run-09-continue-confirm");
			clickSlot(context, 11);
			waitFor(context, server, 1_200, s -> inCopy(s, 2), "arrive in the second copy");
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("run-10-depth-2");
			Vec3[] route2 = server.computeOnServer(s -> {
				Copies.Handle copy = copyAt(2);
				return new Vec3[] {Vec3.atBottomCenterOf(copy.edge()), Vec3.atBottomCenterOf(copy.propSpot("minecraft:quartz_stairs"))};
			});
			stand(context, server, 2, along(route2, 0.1, 0), route2[1], 6);
			context.takeScreenshot("run-11-depth-2-signs");

			server.runCommand("execute as @a run cca tunnel skip");
			context.waitTicks(30);
			useTunnel(context, server, 2, route2, false);
			clickSlot(context, 15);
			context.waitTicks(10);
			context.takeScreenshot("run-12-recovery-confirm");
			clickSlot(context, 11);
			waitFor(context, server, 600, s -> !inAnyCopy(s), "be recovered");
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("run-13-recovered");

			long after = server.computeOnServer(s -> Coins.purse(s.getPlayerList().getPlayers().getFirst().getUUID()));
			if (after <= before) throw new AssertionError("The case was never paid: " + before + " then " + after);
			waitFor(context, server, 1_200, s -> Copies.active().isEmpty(), "release the copies");

			// Signing on at the gate takes the fee. A copy that stays open too long closes on the team.
			server.runOnServer(s -> com.civilcraft.core.config.Config.get().tunnelWindowMinutes = 1);
			standFacing(context, server, gate, 3, 0);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
			context.waitTicks(10);
			clickSlot(context, 15);
			context.waitTicks(5);
			context.takeScreenshot("run-14-signed-on");
			long paid = server.computeOnServer(s -> Coins.purse(s.getPlayerList().getPlayers().getFirst().getUUID()));
			if (paid != after - 2_500) throw new AssertionError("The fee was not taken: " + after + " then " + paid);
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			waitFor(context, server, 1_800, s -> inCopy(s, 1), "arrive after signing on");
			waitFor(context, server, 1_800, s -> !inAnyCopy(s), "be recovered when the window closes");
			server.runOnServer(s -> com.civilcraft.core.config.Config.get().tunnelWindowMinutes = 12);
			waitFor(context, server, 1_200, s -> Copies.active().isEmpty(), "release the copy after the window closed");
			context.waitTicks(20);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("run-15-window-closed");

			// Dying in a copy is a recovery and drops no Credit Note.
			server.runCommand("execute as @a run cca tunnel run 1");
			waitFor(context, server, 1_200, s -> inCopy(s, 1), "arrive for the last run");
			context.waitTicks(60);
			server.runCommand("execute as @a run kill @s");
			waitFor(context, server, 200, s -> !inAnyCopy(s), "be recovered after dying");
			context.waitTicks(20);
			boolean alive = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().isAlive() && s.getPlayerList().getPlayers().getFirst().getHealth() > 0);
			long notes = server.computeOnServer(s -> com.civilcraft.economy.CreditNotes.liveTotal());
			if (!alive || notes != 0) throw new AssertionError("Dying in the copy was not a recovery: alive=" + alive + " notes=" + notes);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("run-16-after-death");
			waitFor(context, server, 1_200, s -> Copies.active().isEmpty(), "release the copy after dying");

			// Continuing from the deepest copy puts the team back at the real Capitol with the case and a bonus.
			long beforeEnd = server.computeOnServer(s -> Coins.purse(s.getPlayerList().getPlayers().getFirst().getUUID()));
			server.runCommand("execute as @a run cca tunnel run 4");
			waitFor(context, server, 1_800, s -> inCopy(s, 4), "arrive in the fourth copy");
			context.waitTicks(40);
			Vec3[] route4 = server.computeOnServer(s -> {
				Copies.Handle copy = copyAt(4);
				return new Vec3[] {Vec3.atBottomCenterOf(copy.edge()), Vec3.atBottomCenterOf(copy.propSpot("minecraft:quartz_stairs"))};
			});
			stand(context, server, 4, along(route4, 0.1, 0), route4[1], 6);
			context.takeScreenshot("run-17-depth-4");
			server.runCommand("execute as @a run cca tunnel skip");
			context.waitTicks(30);
			useTunnel(context, server, 4, route4, false);
			clickSlot(context, 11);
			context.waitTicks(10);
			clickSlot(context, 11);
			waitFor(context, server, 600, s -> !inAnyCopy(s), "return to the real Capitol");
			context.waitTicks(20);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("run-18-complete");
			long afterEnd = server.computeOnServer(s -> Coins.purse(s.getPlayerList().getPlayers().getFirst().getUUID()));
			if (afterEnd < beforeEnd + 27_000) throw new AssertionError("The last tunnel did not pay the case with its bonus: " + beforeEnd + " then " + afterEnd);
			waitFor(context, server, 1_200, s -> Copies.active().isEmpty(), "release the last copy");
		}
	}

	private static void kit(ServerPlayer player) {
		player.getInventory().clearContent();
		for (int i = 0; i < PIECES.length; i++) {
			ItemStack piece = CustomItems.stack("gravecaller" + PIECES[i], 1);
			ItemData.setReforge(piece, "sturdy");
			player.setItemSlot(SLOTS[i], piece);
		}
		ItemStack sword = CustomItems.stack("grave_cleaver", 1);
		ItemData.setReforge(sword, "brutal");
		player.getInventory().setItem(0, sword);
	}

	/** The ground in a copy: its chunks are held loaded, so the height map can be trusted. */
	private static Vec3 top(int depth, double x, double z) {
		return new Vec3(x, copyAt(depth).level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z)), z);
	}

	private static Copies.Handle copyAt(int depth) {
		return Copies.active().stream().filter(copy -> copy.depth() == depth && copy.isReady()).findFirst().orElseThrow();
	}

	private static boolean inAnyCopy(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst().level().dimension().identifier().getPath().startsWith("copy_");
	}

	private static boolean inCopy(net.minecraft.server.MinecraftServer server, int depth) {
		ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
		return player.level().dimension().identifier().getPath().equals("copy_" + Depth.runStop(depth)) && Copies.active().stream().anyMatch(copy -> copy.depth() == depth && copy.isReady());
	}

	private static List<Entity> doubles(net.minecraft.server.MinecraftServer server, int depth) {
		ServerLevel level = copyAt(depth).level();
		List<Entity> found = new java.util.ArrayList<>();
		for (Entity entity : level.getAllEntities()) {
			if (entity.entityTags().stream().anyMatch(tag -> tag.startsWith("tunnel_double_")) && entity.isAlive()) found.add(entity);
		}
		return found;
	}

	private static Vec3 along(Vec3[] route, double fraction, double lift) {
		return route[0].add(route[1].subtract(route[0]).scale(fraction)).add(0, lift, 0);
	}

	/** Puts the player on the ground at a spot in the copy, facing the tunnel, looking down by {@code pitch} degrees. */
	private static void stand(ClientGameTestContext context, TestServerContext server, int depth, Vec3 at, Vec3 tunnel, float pitch) {
		Vec3 spot = server.computeOnServer(s -> top(depth, at.x, at.z));
		double yaw = Math.toDegrees(Math.atan2(-(tunnel.x - at.x), tunnel.z - at.z));
		server.runCommand("execute in civilcraft:copy_" + Depth.runStop(depth) + " run tp @a " + spot.x + " " + spot.y + " " + spot.z + " " + yaw + " " + pitch);
		context.waitTicks(25);
		active.getConnection().waitForChunksRender();
	}

	private static void useTunnel(ClientGameTestContext context, TestServerContext server, int depth, Vec3[] route, boolean shoot) {
		Vec3 tunnel = route[1];
		Vec3 back = tunnel.subtract(route[0]).normalize();
		// The ground of a deep copy is broken up, so one standing spot may have a stray block in the line of sight. Try a few.
		for (double distance : new double[] {3, 2, 4, 2.5}) {
			Vec3 spot = server.computeOnServer(s -> top(depth, tunnel.x - back.x * distance, tunnel.z - back.z * distance));
			double yaw = Math.toDegrees(Math.atan2(-(tunnel.x - spot.x), tunnel.z - spot.z));
			server.runCommand("execute in civilcraft:copy_" + Depth.runStop(depth) + " run tp @a " + spot.x + " " + spot.y + " " + spot.z + " " + yaw + " 0");
			context.waitTicks(20);
			BlockPos aim = BlockPos.containing(tunnel.x, tunnel.y + 1, tunnel.z);
			context.getInput().lookAt(aim);
			context.waitTicks(5);
			active.getConnection().waitForChunksRender();
			if (shoot && distance == 3) context.takeScreenshot("run-07b-tunnel");
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
			context.waitTicks(10);
			if (context.computeOnClient(client -> client.gui.screen() instanceof AbstractContainerScreen<?>)) return;
		}
		// Say what was there, so a failure can be read from the log alone.
		String seen = server.computeOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			StringBuilder out = new StringBuilder("player " + player.position() + ", tunnel prop " + tunnel + ", near it:");
			for (Entity entity : player.level().getAllEntities()) {
				if (entity != player && entity.position().distanceTo(tunnel) < 6) {
					out.append(' ').append(entity.getType().toShortString()).append('@').append(entity.position());
				}
			}
			return out.toString();
		});
		String aimed = context.computeOnClient(client -> String.valueOf(client.hitResult == null ? null : client.hitResult.getType() + " " + client.hitResult.getLocation()));
		context.takeScreenshot("run-tunnel-no-menu");
		throw new AssertionError("The tunnel opened no menu: " + seen + ", aiming at " + aimed);
	}

	private static void clickSlot(ClientGameTestContext context, int slot) {
		context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId, slot, 0, ContainerInput.PICKUP, client.player));
		context.waitTicks(5);
	}

	private static void waitFor(ClientGameTestContext context, TestServerContext server, int ticks, Predicate<net.minecraft.server.MinecraftServer> done, String what) {
		for (int waited = 0; waited < ticks; waited += 5) {
			if (server.computeOnServer(done::test)) return;
			context.waitTicks(5);
		}
		throw new AssertionError("Never managed to " + what);
	}

	private static void buildHouse(TestServerContext server, int ground) {
		int top = ground + 4;
		server.runCommand("fill 6 " + (ground - 5) + " 6 14 " + (ground - 1) + " 12 minecraft:stone_bricks");
		server.runCommand("fill 6 " + ground + " 6 14 " + top + " 12 minecraft:spruce_planks hollow");
		server.runCommand("fill 5 " + (top + 1) + " 5 15 " + (top + 1) + " 13 minecraft:dark_oak_slab");
		server.runCommand("fill 10 " + (ground + 1) + " 6 10 " + (ground + 2) + " 6 minecraft:air");
	}

	/** Puts the player a few blocks from a station, on the side facing the Capitol centre, looking at it. */
	private static void standFacing(ClientGameTestContext context, TestServerContext server, BlockPos station, double distance, int lookUp) {
		double length = Math.max(1, Math.sqrt(station.getX() * station.getX() + station.getZ() * station.getZ()));
		final double x = station.getX() + 0.5 - station.getX() / length * distance;
		final double z = station.getZ() + 0.5 - station.getZ() / length * distance;
		int y = server.computeOnServer(s -> s.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z)));
		server.runCommand("tp @a " + x + " " + y + " " + z);
		context.waitTicks(10);
		context.getInput().lookAt(station.above(lookUp));
		context.waitTicks(10);
	}
}
