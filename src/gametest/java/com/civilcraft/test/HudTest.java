package com.civilcraft.test;

import com.civilcraft.items.CustomItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * The stat line where the hearts were (full and hungry), a set worn with its helmet as a head, the flat armour icons in the
 * inventory and the stats screen. Run with {@code -Ptests=hud}.
 */
public class HudTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("hud")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamemode survival @a");
			server.runCommand("effect give @a minecraft:resistance 3000 4 true");
			server.runCommand("xp add @a 12 levels");
			context.waitTicks(40);
			context.takeScreenshot("hud-stat-line");

			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.getFoodData().setFoodLevel(5);
				player.setItemSlot(EquipmentSlot.HEAD, CustomItems.stack("angler_helmet", 1));
				player.setItemSlot(EquipmentSlot.CHEST, CustomItems.stack("angler_chestplate", 1));
				player.setItemSlot(EquipmentSlot.LEGS, CustomItems.stack("angler_leggings", 1));
				player.setItemSlot(EquipmentSlot.FEET, CustomItems.stack("angler_boots", 1));
				player.getInventory().setItem(9, CustomItems.stack("leafwrap_helmet", 1));
				player.getInventory().setItem(10, CustomItems.stack("leafwrap_chestplate", 1));
				player.getInventory().setItem(11, CustomItems.stack("leafwrap_leggings", 1));
				player.getInventory().setItem(12, CustomItems.stack("leafwrap_boots", 1));
				player.getInventory().setItem(0, CustomItems.stack("ashwood_bow", 1));
			});
			context.waitTicks(30);
			context.takeScreenshot("hud-hungry-armoured");

			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(10);
			context.takeScreenshot("hud-worn-head-front");
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(10);
			context.takeScreenshot("hud-worn-head-back");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

			context.runOnClient(client -> client.setScreenAndShow(new InventoryScreen(client.player)));
			context.waitTicks(10);
			context.takeScreenshot("hud-inventory-icons");
			context.runOnClient(client -> client.player.closeContainer());

			server.runCommand("execute as @a run recipe leafwrap_helmet");
			context.waitTicks(20);
			context.takeScreenshot("hud-recipe-shape");
			context.runOnClient(client -> client.player.closeContainer());
			server.runCommand("execute as @a run stats");
			context.waitTicks(20);
			context.takeScreenshot("hud-stats-menu");
		}
	}
}
