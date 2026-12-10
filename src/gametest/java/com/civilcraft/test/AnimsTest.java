package com.civilcraft.test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Motion;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.ItemStack;

/**
 * Holds one item of every motion class (see {@code MOTIONS} in {@code tools/models.py}) in first person, third person from
 * the front and from the side, idle and with its button held: attack against a bedrock wall, or use for a channelled item.
 * The first shot with the button down is a few ticks in, so a swing shows. The side view is a mannequin holding the item,
 * so it shows the swing and the use pose but not the attack model, which is only for the player whose eyes these are. Run
 * with {@code -Ptests=anims}.
 */
public class AnimsTest implements FabricClientGameTest {
	private static final List<String> PREFERRED = List.of("coring_drill", "hpebm_mk3", "the_gavel", "deepsworn_glaive", "bloom_scythe",
		"gale_staff", "cinderwake_greatsword", "brood_fang", "chime_blade", "kettle_axe");

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("anims")) return;
		TestClient.quiet(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamemode survival @a");
			server.runCommand("execute as @p at @p run tp @s ~ ~ ~ 0 0");

			examples().forEach((motion, id) -> {
				boolean onUse = Motion.of(CustomItems.get(id).look().shownModel()).onUse();
				server.runOnServer(s -> {
					ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
					player.getInventory().clearContent();
					player.setItemSlot(EquipmentSlot.MAINHAND, CustomItems.stack(id, 1));
				});
				String name = "anims-" + motion + "-" + id;
				server.runCommand("execute as @p at @p run fill ~-2 ~ ~2 ~2 ~2 ~2 minecraft:bedrock");
				look(context, CameraType.FIRST_PERSON);
				// A slow weapon is held low until its attack has recharged.
				context.waitTicks(40);
				context.takeScreenshot(name + "-1p");
				hold(context, onUse, name + "-1p-held");
				server.runCommand("execute as @p at @p run fill ~-2 ~ ~2 ~2 ~2 ~2 minecraft:air");
				look(context, CameraType.THIRD_PERSON_FRONT);
				context.takeScreenshot(name + "-3p");
				hold(context, onUse, name + "-3p-held");
				// From the side: a mannequin holds the item facing west and the player, empty handed, looks at its right side.
				server.runCommand("execute as @p at @p run summon minecraft:mannequin ~ ~ ~3.5 {Tags:[\"animcam\"]}");
				server.runOnServer(s -> {
					ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
					player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
					for (Entity entity : s.overworld().getAllEntities()) {
						if (entity instanceof Mannequin mannequin) {
							mannequin.setItemSlot(EquipmentSlot.MAINHAND, CustomItems.stack(id, 1));
							mannequin.setYRot(90.0F);
							mannequin.setYBodyRot(90.0F);
							mannequin.setYHeadRot(90.0F);
						}
					}
				});
				look(context, CameraType.FIRST_PERSON);
				context.takeScreenshot(name + "-side");
				server.runOnServer(s -> {
					for (Entity entity : s.overworld().getAllEntities()) {
						if (entity instanceof Mannequin mannequin) {
							if (onUse) {
								mannequin.startUsingItem(InteractionHand.MAIN_HAND);
							} else {
								mannequin.swing(InteractionHand.MAIN_HAND, mannequin.getMainHandItem().getAttackAnimation(), true);
							}
						}
					}
				});
				context.waitTicks(4);
				context.takeScreenshot(name + "-side-held");
				server.runCommand("kill @e[type=minecraft:mannequin,tag=animcam]");
			});
		}
	}

	/** One item per motion class, a known good one where there is one. */
	private static Map<String, String> examples() {
		Map<String, String> out = new TreeMap<>();
		for (CustomItem item : CustomItems.all()) {
			Motion motion = Motion.of(item.look().shownModel());
			if (motion != null && (!out.containsKey(motion.name()) || PREFERRED.contains(item.id()))) {
				out.put(motion.name(), item.id());
			}
		}
		return out;
	}

	private static void hold(ClientGameTestContext context, boolean onUse, String name) {
		java.util.function.Function<Options, KeyMapping> key = onUse ? options -> options.keyUse : options -> options.keyAttack;
		context.getInput().holdKey(key);
		context.waitTicks(4);
		context.takeScreenshot(name);
		context.waitTicks(26);
		context.takeScreenshot(name + "2");
		context.getInput().releaseKey(key);
		context.waitTicks(30);
	}

	private static void look(ClientGameTestContext context, CameraType camera) {
		context.runOnClient(client -> {
			client.options.setCameraType(camera);
			client.options.fov().set(70);
		});
		context.waitTicks(8);
	}
}
