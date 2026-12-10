package com.civilcraft.test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import com.civilcraft.items.CustomItems;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;

/**
 * Takes pictures of things a unit test cannot judge: the sprite effects, the Understudy, worn sets with wings or capes, the new
 * 3D helmets and a held weapon. The pictures are copied to {@code build/looks/} for a person to open. Run with {@code -Ptests=looks}.
 */
public class LooksTest implements FabricClientGameTest {
	private static final String[] WINGED = {"whitebird", "sootbird", "vane", "signatory", "emberbuilt"};
	private static final String[] HELMETS = {
		"whitebird_helmet", "sootbird_helmet", "scanfault_helmet", "signatory_helmet", "doorguard_helmet",
		"ashcast_helmet", "emberbuilt_helmet", "redoubt_helmet", "vane_helmet", "understudy_faceplate"
	};
	private static final String[] SLOTS = {"helmet", "chestplate", "leggings", "boots"};
	private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final List<String> WEAPONS = List.of("n_14_mh", "n_03_lb", "n_22_ns", "n_31_mn", "n_08_rp", "n_40_sb", "n_17_td", "n_19_ck");

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("looks")) return;
		TestClient.quiet(context);
		Path shots = FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize().resolve("screenshots");
		clear(shots);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamemode creative @a");
			context.runOnClient(client -> hideHud(client, true));

			effects(context, world, server);
			understudy(context, world, server);
			sets(context, world, server);
			helmets(context, world, server);
			weapon(context, world, server);
			attached(context, world, server);
		} finally {
			copy(shots);
		}
	}

	// ------------------------------------------------------------------ effects

	private record Effect(String name, int pitch, int... atTicks) {
	}

	private void effects(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		int x = 0;

		// The wall: the player stands south of it looking north, the wall is placed where the player aimed.
		stage(context, world, server, x, 0, 180, 30);
		server.runCommand("execute as @a at @s run cca vfx fx gallery");
		context.waitTicks(10);
		stage(context, world, server, x, 16, 180, -8);
		context.takeScreenshot("looks-fx-gallery-wall");
		stage(context, world, server, x, 7, 180, 5);
		context.takeScreenshot("looks-fx-gallery-wall-near-low");
		stage(context, world, server, x, 7, 180, -25);
		context.takeScreenshot("looks-fx-gallery-wall-near-high");

		Effect[] list = {
			new Effect("ring", 8, 4, 12, 20),
			new Effect("slash", 8, 3, 6, 10),
			new Effect("bolt", 5, 2, 5, 16),
			new Effect("pillar", 5, 10, 30),
			new Effect("dome", 4, 20, 60),
			new Effect("comet", 3, 6, 12, 20),
			new Effect("impact", 8, 2, 5, 9),
			new Effect("orb", 8, 30),
			new Effect("crack", 20, 10, 40),
			new Effect("burst", 8, 4, 10),
			new Effect("shards", 8, 6, 14),
			new Effect("beam", 8, 10, 40),
		};

		for (Effect effect : list) {
			x += 96;
			stage(context, world, server, x, 0, 0, effect.pitch());
			server.runCommand("execute as @a at @s run cca vfx fx " + effect.name());
			int now = 0;

			for (int at : effect.atTicks()) {
				context.waitTicks(at - now);
				now = at;
				context.takeScreenshot("looks-fx-" + effect.name() + "-t" + at);
			}

			context.waitTicks(20);
		}
	}

	private void attached(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		stage(context, world, server, 1100, 0, 0, 10);
		context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		server.runCommand("execute as @a run cca vfx fx aura");
		context.waitTicks(20);
		context.takeScreenshot("looks-fx-aura-back");
		context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(5);
		context.takeScreenshot("looks-fx-aura-front");
		context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		server.runCommand("execute as @a run cca vfx fx trail");
		context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		server.runCommand("execute as @a run tp @s ~ ~ ~ 0 0");
		context.waitTicks(20);
		context.takeScreenshot("looks-fx-trail-back");
		context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
	}

	// ------------------------------------------------------------------ the boss

	private void understudy(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		stage(context, world, server, 600, 0, 0, 0);
		server.runCommand("execute as @a run cca bounty understudy");
		context.waitTicks(90);

		AtomicReference<double[]> boss = new AtomicReference<>();
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			Entity best = null;

			for (Entity entity : player.level().getEntities((Entity) null, player.getBoundingBox().inflate(60), e -> e.getType() == EntityTypes.ZOMBIE)) {
				if (best == null || entity.distanceToSqr(player) < best.distanceToSqr(player)) {
					best = entity;
				}
			}

			if (best == null) {
				throw new AssertionError("The Understudy did not spawn");
			}

			boss.set(new double[] {best.getX(), best.getY(), best.getZ(), best.getYRot()});
		});

		double[] b = boss.get();
		view(context, server, b, 0, 16, 0, "looks-understudy-front-far");
		view(context, server, b, 90, 16, 0, "looks-understudy-side-far");
		view(context, server, b, 180, 16, 0, "looks-understudy-back-far");
		context.runOnClient(client -> client.options.fov().set(30));
		view(context, server, b, 0, 16, 0, "looks-understudy-front-zoom");
		view(context, server, b, 90, 16, 0, "looks-understudy-side-zoom");
		context.runOnClient(client -> {
			client.options.fov().set(70);
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		});
		// Aimed beside the boss, so the player in front of the camera does not hide it.
		view(context, server, b, 0, 9, 5, "looks-understudy-scale-front");
		view(context, server, b, 90, 9, 5, "looks-understudy-scale-side");
		context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		context.waitTicks(60);
		view(context, server, b, 45, 12, 0, "looks-understudy-t200");
		server.runCommand("kill @e[type=zombie]");
		context.waitTicks(10);
	}

	/** Stands {@code distance} blocks from the boss, {@code around} degrees round from the way it faces, looking {@code aside} blocks to the right of it. */
	private static void view(ClientGameTestContext context, TestServerContext server, double[] boss, int around, int distance, int aside, String name) {
		double yaw = Math.toRadians(boss[3] + around);
		double px = boss[0] - Math.sin(yaw) * distance;
		double pz = boss[2] + Math.cos(yaw) * distance;
		double tx = boss[0] + Math.cos(yaw) * aside;
		double tz = boss[2] + Math.sin(yaw) * aside;
		server.runCommand(String.format(Locale.ROOT, "tp @a %.2f -60 %.2f facing %.2f %.2f %.2f", px, pz, tx, boss[1] + (aside == 0 ? 3.5 : 0.5), tz));
		context.waitTicks(10);
		context.takeScreenshot(name);
	}

	// ------------------------------------------------------------------ worn sets

	private void sets(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		stage(context, world, server, 800, 0, 0, 0);

		context.runOnClient(client -> client.options.fov().set(40));

		for (String set : WINGED) {
			wear(server, SLOTS.length, set);
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(8);
			context.takeScreenshot("looks-set-" + set + "-front");
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(8);
			context.takeScreenshot("looks-set-" + set + "-back");
			server.runCommand("tp @a 800 -60 0 90 0");
			context.waitTicks(8);
			context.takeScreenshot("looks-set-" + set + "-side");
			server.runCommand("tp @a 800 -60 0 0 0");
		}

		context.runOnClient(client -> {
			client.options.fov().set(70);
			client.options.setCameraType(CameraType.FIRST_PERSON);
		});
	}

	/** Each helmet on an armour stand, so the camera can go all the way round it without a player in the way. */
	private void helmets(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		stage(context, world, server, 900, 0, 0, 0);
		context.runOnClient(client -> client.options.fov().set(30));

		for (int i = 0; i < HELMETS.length; i++) {
			int standX = 900 + 8 * (i + 1);
			String helmet = HELMETS[i];
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				ArmorStand stand = new ArmorStand(EntityTypes.ARMOR_STAND, player.level());
				stand.setPos(standX + 0.5, -60, 0.5);
				stand.setNoGravity(true);
				stand.setItemSlot(EquipmentSlot.HEAD, CustomItems.stack(helmet, 1));
				player.level().addFreshEntity(stand);
			});
			orbit(context, server, standX, 0, helmet + "-front");
			orbit(context, server, standX, 90, helmet + "-side");
			orbit(context, server, standX, 180, helmet + "-back");
		}

		context.runOnClient(client -> client.options.fov().set(70));
	}

	/** Looks at the stand from {@code degrees} round from its front. */
	private static void orbit(ClientGameTestContext context, TestServerContext server, int standX, int degrees, String name) {
		double a = Math.toRadians(degrees);
		server.runCommand(String.format(Locale.ROOT, "tp @a %.2f -60 %.2f %d 0", standX + 0.5 + Math.sin(a) * 4, 0.5 + Math.cos(a) * 4, 180 - degrees));
		context.waitTicks(12);
		context.takeScreenshot("looks-helmet-" + name);
	}

	// ------------------------------------------------------------------ the held weapon

	private void weapon(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		stage(context, world, server, 1000, 0, 0, 0);
		server.runCommand("gamemode survival @a");
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			for (EquipmentSlot slot : WORN) {
				player.setItemSlot(slot, ItemStack.EMPTY);
			}
			for (int i = 0; i < WEAPONS.size(); i++) {
				player.getInventory().setItem(i, CustomItems.stack(WEAPONS.get(i), 1));
			}
		});
		context.runOnClient(client -> hideHud(client, false));
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
		context.waitTicks(10);
		server.runOnServer(s2 -> {
			ServerPlayer p = s2.getPlayerList().getPlayers().getFirst();
			StringBuilder seen = new StringBuilder("LOOKS entities near the player:");
			for (Entity e : p.level().getEntities((Entity) null, p.getBoundingBox().inflate(60), x -> x != p)) {
				seen.append(' ').append(e.getType()).append('@').append((int) e.getX()).append(',').append((int) e.getY()).append(',').append((int) e.getZ());
			}
			System.out.println(seen);
		});
		context.takeScreenshot("looks-n14-first-person");
		context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(8);
		context.takeScreenshot("looks-n14-third-front");
		context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(8);
		context.takeScreenshot("looks-n14-third-back");
		context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		context.waitTicks(4);
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitTicks(8);
		context.takeScreenshot("looks-n14-inventory");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
		context.runOnClient(client -> hideHud(client, true));
	}

	// ------------------------------------------------------------------ plumbing

	/** Wears the first {@code pieces} pieces of a set. */
	private static void wear(TestServerContext server, int pieces, String set) {
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			for (int i = 0; i < pieces; i++) {
				player.setItemSlot(WORN[i], CustomItems.stack(set + "_" + SLOTS[i], 1));
			}
		});
	}

	private static void stage(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server, int x, int z, int yaw, int pitch) {
		server.runCommand("tp @a " + x + " -60 " + z + " " + yaw + " " + pitch);
		context.waitTicks(15);
		world.getConnection().waitForChunksRender();
	}

	private static void hideHud(Minecraft client, boolean hidden) {
		if (client.gui.hud.isHidden() != hidden) {
			client.gui.hud.toggle();
		}
	}

	private static void clear(Path shots) {
		if (!Files.isDirectory(shots)) return;

		try (Stream<Path> files = Files.list(shots)) {
			files.filter(p -> p.getFileName().toString().contains("_looks-")).forEach(p -> p.toFile().delete());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** The framework numbers pictures like 0007_looks-x.png; they go to build/looks without the number. */
	private static void copy(Path shots) {
		Path out = shots.getParent().getParent().getParent().resolve("looks");

		try (Stream<Path> files = Files.list(shots)) {
			Files.createDirectories(out);
			for (Path file : files.filter(p -> p.getFileName().toString().contains("_looks-")).toList()) {
				String name = file.getFileName().toString();
				Files.copy(file, out.resolve(name.substring(name.indexOf('_') + 1)), StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
