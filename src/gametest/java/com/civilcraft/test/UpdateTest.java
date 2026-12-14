package com.civilcraft.test;

import com.civilcraft.core.guide.Guide;
import com.civilcraft.items.CustomItems;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.research.HandIns;
import com.civilcraft.research.Research;
import com.civilcraft.research.ResearchMenu;
import com.civilcraft.research.ResearchNode;
import com.civilcraft.research.ResearchTree;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.inventory.ContainerInput;

/**
 * What the client sees of two changes: a marked mob behind a wall no longer shows through it, and items can be
 * handed in towards a research need from the node's screen. Run with {@code -Ptests=update}.
 */
public class UpdateTest implements FabricClientGameTest {
	private static final int NODE_SLOTS = 45;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("update")) return;
		TestClient.quiet(context);
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamemode creative @a");
			noOutlineThroughAWall(context, server);
			server.runCommand("kill @e[type=blaze]");
			server.runCommand("gamemode survival @a");
			handIn(context, server);
			firstJoin(context, server);
			sites(context, world, server);
			boss(context, world, server);
			for (String command : new String[] {"skills", "research", "shop", "cc settings"}) {
				server.runCommand("execute as @a run " + command);
				context.waitTicks(10);
				context.takeScreenshot("update-menu-" + command.replace(' ', '-'));
				context.getInput().pressKey(InputConstants.KEY_ESCAPE);
				context.waitTicks(5);
			}
		}
	}

	/** A Kiln Blaze stands behind a stone wall. It must not be seen from the near side. With the vanilla effect it would be. */
	private static void noOutlineThroughAWall(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 0");
		context.waitTicks(5);
		server.runCommand("execute at @a run fill ~-4 ~-1 ~4 ~4 ~6 ~5 stone");
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			Mob mob = Mobs.spawn(MobType.byId("nether_kiln_blaze"), player.level(), player.position().add(0, 1, 8));
			mob.setNoAi(true);
		});
		context.waitTicks(40);
		boolean outlined = context.computeOnClient(client -> {
			for (Entity entity : client.level.entitiesForRendering()) {
				if (entity instanceof Blaze && client.shouldEntityAppearGlowing(entity)) {
					return true;
				}
			}
			return false;
		});
		context.takeScreenshot("update-glow-wall");
		// The same wall with the vanilla effect on the mob, to show this picture would catch an outline.
		server.runCommand("effect give @e[type=blaze] glowing 10 0 true");
		context.waitTicks(20);
		context.takeScreenshot("update-glow-wall-control");
		server.runCommand("effect clear @e[type=blaze]");
		// Round the wall, where the mob and its motes are in plain sight.
		server.runCommand("execute as @a at @s run tp @s ~5 ~1 ~11 135 10");
		context.waitTicks(30);
		context.takeScreenshot("update-glow-open");
		if (outlined) {
			throw new AssertionError("A marked mob is outlined on the client");
		}
	}

	/** Opens a node, puts a pack stack on the tray, confirms it and takes it back, with a picture of each step. */
	private static void handIn(ClientGameTestContext context, TestServerContext server) {
		String[] found = new String[2];
		int[] at = new int[3];
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			for (ResearchNode node : Research.upNext(player)) {
				for (int i = 0; i < node.requirements().size() && found[0] == null; i++) {
					ResearchNode.Req req = node.requirements().get(i);
					if (node.parents().isEmpty() && HandIns.takes(req)) {
						found[0] = node.id();
						found[1] = req.itemId();
						at[0] = i;
						at[1] = Research.need(player, req);
					}
				}
			}
			if (found[0] == null) {
				return;
			}
			player.getInventory().add(CustomItems.resolve(found[1], Math.min(at[1], CustomItems.resolve(found[1], 1).getMaxStackSize())));
			for (int slot = 0; slot < 36; slot++) {
				if (CustomItems.canonical(found[1]).equals(CustomItems.idOf(player.getInventory().getItem(slot)))) {
					at[2] = slot;
				}
			}
			ResearchMenu.openNode(player, ResearchTree.get(found[0]));
		});
		if (found[0] == null) {
			throw new AssertionError("A new player has no first node that uses anything up");
		}
		context.waitTicks(15);
		if (!context.computeOnClient(client -> client.gui.screen() instanceof AbstractContainerScreen<?>)) {
			throw new AssertionError("The node screen did not open");
		}
		context.takeScreenshot("update-research-node");

		int packIndex = NODE_SLOTS + (at[2] >= 9 ? at[2] - 9 : at[2] + 27);
		click(context, packIndex);
		context.takeScreenshot("update-research-tray");
		int before = onFile(server, found[0], at[0]);
		click(context, 34);
		context.takeScreenshot("update-research-handed-in");
		int handedIn = onFile(server, found[0], at[0]);
		if (before != 0 || handedIn <= 0) {
			throw new AssertionError("On file went from " + before + " to " + handedIn + " after the tray was confirmed");
		}
		click(context, 19 + at[0]);
		context.takeScreenshot("update-research-taken-back");
		if (onFile(server, found[0], at[0]) != 0) {
			throw new AssertionError("Taking back left " + onFile(server, found[0], at[0]) + " on file");
		}
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
	}

	/** The welcome a new player gets: the hub with the three first steps marked, and the two sidebar lines behind it. */
	private static void firstJoin(ClientGameTestContext context, TestServerContext server) {
		boolean[] welcomed = new boolean[2];
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			welcomed[0] = Guide.welcomeIfNew(player);
			welcomed[1] = Guide.welcomeIfNew(player);
		});
		context.waitTicks(15);
		if (!welcomed[0] || welcomed[1]) {
			throw new AssertionError("A new player was welcomed " + (welcomed[0] ? "twice" : "not at all"));
		}
		if (!context.computeOnClient(client -> client.gui.screen() instanceof AbstractContainerScreen<?>)) {
			throw new AssertionError("The welcome did not open the hub");
		}
		context.takeScreenshot("update-hub-first-join");
		// The pointer on the first entry of the second row, for the hover frame and the tooltip.
		int[] at = context.computeOnClient(client -> new int[] {
			(int) (((client.getWindow().getGuiScaledWidth() - 176) / 2 + 8 + 18 + 8) * client.getWindow().getGuiScale()),
			(int) (((client.getWindow().getGuiScaledHeight() - 222) / 2 + 18 + 18 + 8) * client.getWindow().getGuiScale())});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(10);
		context.takeScreenshot("update-hub-hover");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(25);
		context.takeScreenshot("update-sidebar-next");
	}

	/** Three structures put down by the admin command, each far from the last, photographed from above one corner. */
	private static void sites(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode creative @a");
		for (String spec : new String[] {"inland_lighthouse", "doubled_barn", "fallen_ring_segment"}) {
			server.runCommand("execute as @a at @s run spreadplayers ~420 ~ 0 2 false @s");
			context.waitTicks(60);
			world.getConnection().waitForChunksRender();
			double[] at = new double[3];
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				at[0] = player.getX();
				at[1] = player.getY();
				at[2] = player.getZ();
			});
			server.runCommand("execute as @a at @s run cca site place " + spec + " 0");
			context.waitTicks(60);
			server.runCommand("gamemode spectator @a");
			server.runCommand("execute as @a run tp @s " + (at[0] - 16) + " " + (at[1] + 16) + " " + (at[2] - 16) + " facing " + (at[0] + 8) + " " + (at[1] + 6) + " " + (at[2] + 8));
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();
			context.getInput().pressKey(InputConstants.KEY_F1);
			context.waitTicks(5);
			context.takeScreenshot("update-site-" + spec);
			context.getInput().pressKey(InputConstants.KEY_F1);
			server.runCommand("gamemode creative @a");
			server.runCommand("execute as @a run tp @s " + at[0] + " " + (at[1] + 30) + " " + at[2]);
			context.waitTicks(5);
		}
		server.runCommand("execute as @a at @s run spreadplayers ~ ~ 0 2 false @s");
		server.runCommand("gamemode survival @a");
		context.waitTicks(20);
	}

	/** Each new boss called by the admin command far from the Capitol: its ground comes up, it is photographed and it is stopped. */
	private static void boss(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		for (String id : new String[] {"benchmark", "highwater", "second_sun"}) {
			boss(context, world, server, id);
		}
	}

	private static void boss(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server, String id) {
		server.runCommand("gamemode creative @a");
		server.runCommand("execute as @a at @s run spreadplayers ~900 ~ 0 2 false @s");
		context.waitTicks(60);
		world.getConnection().waitForChunksRender();
		double[] at = new double[3];
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			at[0] = player.getX();
			at[1] = player.getY();
			at[2] = player.getZ();
		});
		server.runCommand("execute as @a at @s run cca event boss " + id);
		context.waitTicks(260);
		server.runCommand("gamemode spectator @a");
		server.runCommand("execute as @a run tp @s " + (at[0] - 26) + " " + (at[1] + 26) + " " + (at[2] - 26) + " facing " + at[0] + " " + at[1] + " " + (at[2] + 10));
		context.waitTicks(40);
		world.getConnection().waitForChunksRender();
		context.getInput().pressKey(InputConstants.KEY_F1);
		context.waitTicks(5);
		context.takeScreenshot("update-boss-" + id);
		context.getInput().pressKey(InputConstants.KEY_F1);
		context.waitTicks(20);
		context.takeScreenshot("update-boss-" + id + "-hud");
		server.runCommand("cca event stop");
		server.runCommand("gamemode creative @a");
		server.runCommand("execute as @a at @s run spreadplayers ~ ~ 0 2 false @s");
		server.runCommand("gamemode survival @a");
		context.waitTicks(20);
	}

	private static void click(ClientGameTestContext context, int slot) {
		context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId, slot, 0, ContainerInput.PICKUP, client.player));
		context.waitTicks(10);
	}

	private static int onFile(TestServerContext server, String nodeId, int requirement) {
		int[] count = new int[1];
		server.runOnServer(s -> {
			ResearchNode node = ResearchTree.get(nodeId);
			count[0] = HandIns.onFile(s.getPlayerList().getPlayers().getFirst(), node, node.requirements().get(requirement));
		});
		return count[0];
	}
}
