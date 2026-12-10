package com.civilcraft.test;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;

/**
 * Opens every menu a player can reach by command and takes a picture of each. A menu that throws while it is
 * being built never reaches the client, so "did a chest screen open" catches most breakage.
 * Run with {@code -Ptests=menus}.
 */
public class MenusTest implements FabricClientGameTest {
	/** Menus that must open for a fresh player standing in the Capitol. */
	private static final List<String> REQUIRED = List.of(
		"cc", "skills", "collections", "bestiary", "pets", "relics", "recipe", "customitems", "gov", "hunt", "bounty", "craft", "records", "stats", "level", "shop", "orders", "profile");
	/** These depend on where the player stands, what is going on or who the player is; they are photographed but may answer in chat. */
	private static final List<String> SITUATIONAL = List.of("bank", "stocks", "party", "town", "vote", "caravan",
		"recipe the gavel", "recipe pickaxe", "cca");

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("menus")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			server.runCommand("gamemode survival @a");
			server.runCommand("execute as @a at @s run cca capitol set");
			server.runCommand("cca capitol kit");
			// Furniture is protected through a patch that only loads with the first frame, stand or boat; spawn one of each so a broken patch fails here.
			for (String furniture : List.of("armor_stand", "item_frame", "painting", "oak_boat", "minecart")) {
				server.runCommand("execute at @a run summon " + furniture + " ~3 ~1 ~3");
			}
			context.waitTicks(40);

			List<String> closed = new ArrayList<>();
			for (String command : REQUIRED) {
				if (!open(context, server, command)) {
					closed.add(command);
				}
			}
			for (String command : SITUATIONAL) {
				System.out.println("[menus] /" + command + (open(context, server, command) ? " opened a menu" : " answered in chat"));
			}

			// Screens that are only reached by clicking: the command, then the slots to click. Photographed, never required.
			deeper(context, server, "stocks", 9);
			deeper(context, server, "bazaar", 9, 9);
			deeper(context, server, "customitems", 10);
			deeper(context, server, "collections", 9, 9);
			deeper(context, server, "skills", 10);
			deeper(context, server, "gov", 19);
			deeper(context, server, "cca", 9);
			deeper(context, server, "cca", 9, 9);
			deeper(context, server, "cca", 9, 9, 9);

			if (!closed.isEmpty()) {
				throw new AssertionError("These commands opened no menu: " + closed);
			}
		}
	}

	private static void deeper(ClientGameTestContext context, TestServerContext server, String command, int... slots) {
		server.runCommand("execute as @a run " + command);
		context.waitTicks(10);
		StringBuilder name = new StringBuilder("menus-" + command);
		for (int slot : slots) {
			if (!context.computeOnClient(client -> client.gui.screen() instanceof AbstractContainerScreen<?>)) {
				break;
			}
			context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId, slot, 0, ContainerInput.PICKUP, client.player));
			context.waitTicks(10);
			name.append('-').append(slot);
		}
		context.takeScreenshot(name.toString());
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
	}

	private static boolean open(ClientGameTestContext context, TestServerContext server, String command) {
		server.runCommand("execute as @a run " + command);
		context.waitTicks(10);
		boolean opened = context.computeOnClient(client -> client.gui.screen() instanceof AbstractContainerScreen<?>);
		context.takeScreenshot("menus-" + command);
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
		return opened;
	}
}
