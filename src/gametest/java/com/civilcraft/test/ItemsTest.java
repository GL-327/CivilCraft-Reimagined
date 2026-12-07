package com.civilcraft.test;

import java.util.concurrent.atomic.AtomicReference;

import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Hands the player the starter gear and checks it the way a player meets it: worn armor, inventory
 * tooltips, the crafting grid, the browsers and a right-click ability. Run with {@code -Ptests=items}.
 */
public class ItemsTest implements FabricClientGameTest {
	// The window is 854x480 at GUI scale 2, which puts the 176x166 inventory at (125, 37) in GUI pixels.
	private static final int INVENTORY_LEFT = 125;
	private static final int INVENTORY_TOP = 37;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("items")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			server.runCommand("gamemode survival @a");

			AtomicReference<Double> defense = new AtomicReference<>(0.0);

			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.getInventory().setItem(0, CustomItems.stack("feral_blade", 1));
				player.getInventory().setItem(1, CustomItems.stack("gale_staff", 1));
				player.getInventory().setItem(2, CustomItems.stack("ashwood_bow", 1));
				player.getInventory().setItem(3, CustomItems.stack("deepcore_pickaxe", 1));
				player.getInventory().setItem(4, CustomItems.stack("enchanted_iron", 32));
				player.getInventory().setItem(5, CustomItems.stack("enchanted_diamond", 3));
				ItemStack ascended = CustomItems.stack("brood_fang", 1);
				ItemData.setUpgraded(ascended, true);
				player.getInventory().setItem(6, ascended);
				player.setItemSlot(EquipmentSlot.HEAD, CustomItems.stack("wildstalker_helmet", 1));
				player.setItemSlot(EquipmentSlot.CHEST, CustomItems.stack("wildstalker_chestplate", 1));
				player.setItemSlot(EquipmentSlot.LEGS, CustomItems.stack("wildstalker_leggings", 1));
				player.setItemSlot(EquipmentSlot.FEET, CustomItems.stack("wildstalker_boots", 1));
			});

			context.waitTicks(20);
			server.runOnServer(s -> defense.set(PlayerStats.get(s.getPlayerList().getPlayers().getFirst(), Stat.DEFENSE)));

			if (defense.get() <= 0) {
				throw new AssertionError("Wearing the Wildstalker set gave no DEFENSE");
			}

			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(5);
			context.takeScreenshot("items-worn-armor");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(5);
			hover(context, hotbarX(0), hotbarY(), "items-tooltip-sword");
			hover(context, hotbarX(1), hotbarY(), "items-tooltip-staff");
			hover(context, hotbarX(4), hotbarY(), "items-tooltip-material");
			hover(context, hotbarX(6), hotbarY(), "items-tooltip-ascended");
			hover(context, (INVENTORY_LEFT + 16) * 2, (INVENTORY_TOP + 16) * 2, "items-tooltip-helmet");
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(5);

			menu(context, server, "craft", "items-craft-menu");
			menu(context, server, "recipe", "items-recipe-browser");
			menu(context, server, "customitems", "items-browser");

			// Hold the staff and right-click: the ability must spend mana.
			context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
			context.waitTicks(5);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
			context.waitTicks(4);
			context.takeScreenshot("items-staff-ability");
			AtomicReference<Double> missing = new AtomicReference<>(0.0);
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				missing.set(Mana.max(player) - Mana.current(player));
			});

			if (missing.get() <= 0) {
				throw new AssertionError("Right-clicking the Gale Staff spent no mana");
			}
		}
	}

	private static int hotbarX(int slot) {
		return (INVENTORY_LEFT + 8 + 18 * slot + 8) * 2;
	}

	private static int hotbarY() {
		return (INVENTORY_TOP + 142 + 8) * 2;
	}

	private static void hover(ClientGameTestContext context, int x, int y, String name) {
		context.getInput().setCursorPos(x, y);
		context.waitTicks(3);
		context.takeScreenshot(name);
	}

	private static void menu(ClientGameTestContext context, TestServerContext server, String command, String name) {
		server.runCommand("execute as @a run " + command);
		context.waitTicks(10);
		context.takeScreenshot(name);
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
	}
}
