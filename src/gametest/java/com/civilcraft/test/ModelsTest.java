package com.civilcraft.test;

import java.util.List;

import com.civilcraft.items.CustomItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Shows every hero item model the way a player meets it: held (or worn) seen from the front in third person, held in
 * first person, and as inventory icons. Run with {@code -Ptests=models}.
 */
public class ModelsTest implements FabricClientGameTest {
	private static final List<String> HELMETS = List.of("voidwalkers_crown", "ender_phase_helmet");
	private static final List<String> HEROES = List.of("daniels_pickaxe", "harveys_stick", "the_gavel", "venomous_dagger", "voidwalkers_crown", "ender_phase_helmet",
		"hpebm_mk1", "hpebm_mk2", "hpebm_mk3", "hpebm_mk4", "hpebm_mk5", "ultra_overclocked_hpebm",
		"sovereign_edge", "abyssal_longbow", "cinderwake_greatsword", "rift_katana", "warlord_halberd", "deepsworn_glaive", "riftbinder_staff");

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("models")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runCommand("gamemode survival @a");

			for (String id : HEROES) {
				boolean helmet = HELMETS.contains(id);
				equip(server, id, helmet ? EquipmentSlot.HEAD : EquipmentSlot.MAINHAND);
				look(context, CameraType.THIRD_PERSON_FRONT, helmet ? 30 : 45);
				context.takeScreenshot("models-" + id + "-3p");
				if (helmet) {
					equip(server, id, EquipmentSlot.MAINHAND);
				}
				look(context, CameraType.FIRST_PERSON, 70);
				context.takeScreenshot("models-" + id + "-1p");
				// A display entity shows the whole model in its item frame pose, which a held item never does.
				server.runCommand("execute as @p at @p run summon item_display ~ ~1.6 ~3 {Tags:[\"modelshow\"],Rotation:[180f,0f],item_display:\"fixed\","
					+ "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[2.6f,2.6f,2.6f]},"
					+ "item:{id:\"minecraft:stick\",count:1,components:{\"minecraft:item_model\":\"civilcraft:" + id + "\"}}}");
				context.waitTicks(8);
				context.takeScreenshot("models-" + id + "-fixed");
				server.runCommand("kill @e[type=minecraft:item_display,tag=modelshow]");
			}

			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.getInventory().clearContent();
				player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
				for (int i = 0; i < HEROES.size(); i++) {
					player.getInventory().setItem(i, CustomItems.stack(HEROES.get(i), 1));
				}
			});
			look(context, CameraType.FIRST_PERSON, 70);
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(10);
			context.takeScreenshot("models-inventory");
		}
	}

	private static void equip(TestServerContext server, String id, EquipmentSlot slot) {
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.getInventory().clearContent();
			player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
			player.setItemSlot(slot, CustomItems.stack(id, 1));
		});
	}

	private static void look(ClientGameTestContext context, CameraType camera, int fov) {
		context.runOnClient(client -> {
			client.options.setCameraType(camera);
			client.options.fov().set(fov);
		});
		context.waitTicks(8);
	}
}
