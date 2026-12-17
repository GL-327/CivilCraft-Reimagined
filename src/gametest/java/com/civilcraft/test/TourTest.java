package com.civilcraft.test;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.mobs.MobType;
import com.civilcraft.research.Research;
import com.civilcraft.research.ResearchBranch;
import com.civilcraft.research.ResearchMenu;
import com.civilcraft.research.ResearchNode;
import com.civilcraft.research.ResearchTree;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.world.ore.VoidOre;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A picture of every newer feature, for a person to look at: the hub and its screens, held weapons in third person, mob looks,
 * the designed Capitol, drift ground, void ore with the Laser Drill and the End. Each part is its own name, so a run can take one:
 * {@code -Ptests=tour-ui,tour-holds,tour-mobs,tour-capitol,tour-ores,tour-drill,tour-drift,tour-end,tour-minimap}.
 */
public class TourTest implements FabricClientGameTest {
	private static final Set<ItemKind> HELD = EnumSet.of(ItemKind.SWORD, ItemKind.DAGGER, ItemKind.SPEAR, ItemKind.AXE, ItemKind.MACE, ItemKind.BOW,
		ItemKind.STAFF, ItemKind.PICKAXE, ItemKind.TOOL_AXE, ItemKind.HOE, ItemKind.SHOVEL, ItemKind.FISHING_ROD);
	/** Ground of the flat test world. */
	private static final int FLOOR = -60;

	@Override
	public void runTest(ClientGameTestContext context) {
		flat(context, "tour-ui", TourTest::ui);
		flat(context, "tour-holds", TourTest::holds);
		flat(context, "tour-rack", TourTest::rack);
		flat(context, "tour-mobhold", TourTest::mobHold);
		flat(context, "tour-actionbar", TourTest::actionBar);
		flat(context, "tour-mobs", TourTest::mobs);
		flat(context, "tour-mobwalk", TourTest::mobWalk);
		flat(context, "tour-capitol", TourTest::capitol);
		natural(context, "tour-biomes", TourTest::biomes);
		natural(context, "tour-device", TourTest::device);
		flat(context, "tour-ores", TourTest::ores);
		flat(context, "tour-drill", TourTest::drill);
		natural(context, "tour-drift", TourTest::drift);
		natural(context, "tour-end", TourTest::end);
		natural(context, "tour-minimap", TourTest::minimap);
		flat(context, "tour-sidebar", TourTest::sidebar);
		flat(context, "tour-research", TourTest::research);
		flat(context, "tour-gear", TourTest::gear);
		flat(context, "tour-warden", TourTest::warden);
	}

	/**
	 * The sidebar in its groups, with a teammate far off and then close by. Then out past the Capitol a few things go in
	 * the backpack and six deaths follow: each costs credit, five spend the charges and the sixth drops the backpack.
	 */
	private static void sidebar(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode survival @a");
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			com.civilcraft.economy.Coins.give(player.getUUID(), 12_902, com.civilcraft.economy.Reason.ADMIN, "tour");
			com.civilcraft.social.Teams.create(player);
			CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "Glorb_8000"), false);
			ServerPlayer mate = new ServerPlayer(s, s.overworld(), cookie.gameProfile(), cookie.clientInformation());
			Connection connection = new Connection(PacketFlow.SERVERBOUND);
			new EmbeddedChannel(connection);
			s.getPlayerList().placeNewPlayer(connection, mate, cookie);
			com.civilcraft.social.Teams.of(player.getUUID()).members.add(mate.getUUID());
			mate.teleportTo(player.getX() + 900, player.getY(), player.getZ() - 1100);
		});
		context.waitTicks(60);
		context.takeScreenshot("tour-sidebar-groups");
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			s.getPlayerList().getPlayers().getLast().teleportTo(player.getX() + 3, player.getY(), player.getZ());
		});
		context.waitTicks(40);
		context.takeScreenshot("tour-sidebar-near");
		server.runCommand("execute as @a[name=!Glorb_8000] run tp @s 3000 ~ 3000 0 60");
		context.waitTicks(40);
		world.getConnection().waitForChunksRender();
		server.runCommand("execute as @a[name=!Glorb_8000] run backpack");
		context.waitTicks(10);
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.containerMenu.getSlot(9).set(new ItemStack(Items.DIAMOND, 12));
			player.containerMenu.getSlot(10).set(new ItemStack(Items.OAK_LOG, 64));
			player.closeContainer();
			int credit = com.civilcraft.economy.bank.CreditSystem.score(player.getUUID());
			for (int i = 0; i < 6; i++) {
				com.civilcraft.stats.damage.DamageEvents.PLAYER_KILLED.invoker().killed(player, null, player.damageSources().generic());
			}
			int lost = credit - com.civilcraft.economy.bank.CreditSystem.score(player.getUUID());
			if (lost != 6 * com.civilcraft.economy.bank.CreditSystem.DEATH_POINTS) {
				throw new AssertionError("Six deaths took " + lost + " credit");
			}
			if (!com.civilcraft.echest.VirtualEchest.takeAll(player.getUUID()).isEmpty()) {
				throw new AssertionError("The backpack kept its things after it dropped");
			}
			List<ItemEntity> packs = player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4),
				item -> com.civilcraft.echest.BackpackDrops.idOf(item.getItem()) != null);
			if (packs.size() != 1) {
				throw new AssertionError(packs.size() + " backpacks dropped");
			}
			player.setItemInHand(InteractionHand.MAIN_HAND, packs.getFirst().getItem().copy());
			packs.getFirst().discard();
		});
		context.waitTicks(20);
		context.takeScreenshot("tour-sidebar-backpack-dropped");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(15);
		context.takeScreenshot("tour-sidebar-backpack-loot");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
	}

	/** The corner map over real ground: standing still, one block on, and after a longer step with a turn. */
	/**
	 * The Warden bounty boss from the moment it is called. A warden left to its own brain digs back into the ground as soon as
	 * it may, which is five seconds after this one has climbed out, so it is watched for twenty and has to be standing at the end.
	 */
	private static void warden(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode creative @a");
		server.runCommand("tp @a 0 " + FLOOR + " 0 0 0");
		context.waitTicks(20);
		server.runCommand("execute as @a at @s run cca bounty spawn warden 1");
		server.runCommand("tp @a 0 " + (FLOOR + 3) + " -14 0 12");
		int waited = 0;
		String last = "";
		for (int at : new int[] {30, 80, 130, 200, 400}) {
			context.waitTicks(at - waited);
			waited = at;
			last = server.computeOnServer(s -> {
				List<com.civilcraft.mobs.boss.BossFight> fights = com.civilcraft.mobs.boss.BossFight.active();
				if (fights.isEmpty()) {
					return "gone";
				}
				Mob boss = fights.getFirst().boss();
				return boss.isRemoved() ? "gone" : boss.getPose() + String.format(Locale.ROOT, " at y %.1f", boss.getY());
			});
			System.out.println("[warden] " + at + " ticks: " + last);
			context.takeScreenshot("tour-warden-" + at);
		}
		if (last.equals("gone") || last.startsWith("DIGGING")) {
			throw new AssertionError("the Warden bounty boss did not stay up: " + last);
		}
	}

	/**
	 * The gear that fills in lines that had a gap: each new piece with the set it goes with, on the player from the front and
	 * the back and in the first person, the crossbow spanned, and all of it in the inventory with a tooltip.
	 */
	private static void gear(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		String[][] kits = {{"magmaweave", "magmaweave_harpoon"}, {"lintwoven", "thornleg_spear"}, {"soulwick", "soulwick_censer"},
			{"warpstride", "warp_javelin"}, {"ironbark", "ironbark_mace"}, {"sporecap", "sporecap_mace"}, {"gourd", "gourd_pike"},
			{"wildstalker", "wildstalker_crossbow"}};
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		String[] pieces = {"helmet", "chestplate", "leggings", "boots"};
		server.runCommand("gamemode creative @a");
		server.runCommand("tp @a 0 " + FLOOR + " 0 0 0");
		context.waitTicks(20);
		for (String[] kit : kits) {
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				for (int i = 0; i < slots.length; i++) {
					player.setItemSlot(slots[i], CustomItems.stack(kit[0] + "_" + pieces[i], 1));
				}
				player.setItemSlot(EquipmentSlot.MAINHAND, CustomItems.stack(kit[1], 1));
			});
			threeViews(context, kit[0], kit[1]);
		}
		server.runOnServer(s -> {
			ItemStack bow = CustomItems.stack("wildstalker_crossbow", 1);
			bow.set(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES,
				net.minecraft.world.item.component.ChargedProjectiles.of(new net.minecraft.world.item.ItemStackTemplate(net.minecraft.world.item.Items.ARROW)));
			s.getPlayerList().getPlayers().getFirst().setItemSlot(EquipmentSlot.MAINHAND, bow);
		});
		threeViews(context, "wildstalker-loaded", "wildstalker_crossbow-loaded");
		context.runOnClient(client -> client.options.fov().set(70));
		server.runCommand("gamemode survival @a");
		server.runCommand("clear @a");
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			for (String id : new String[] {"sporecap_mace", "ironbark_mace", "soulwick_censer", "gourd_pike", "magmaweave_harpoon", "warp_javelin",
				"wildstalker_crossbow", "magmaweave_helmet", "magmaweave_chestplate", "magmaweave_leggings", "magmaweave_boots", "lintwoven_helmet",
				"lintwoven_chestplate", "lintwoven_leggings", "lintwoven_boots"}) {
				player.getInventory().add(CustomItems.stack(id, 1));
			}
		});
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitTicks(10);
		context.takeScreenshot("gear-inventory");
		int[][] tips = {{0, 142}, {2, 142}, {6, 142}, {0, 84}, {4, 84}};
		for (int i = 0; i < tips.length; i++) {
			hoverSlot(context, 8 + 18 * tips[i][0] + 8, tips[i][1] + 8);
			context.takeScreenshot("gear-tooltip-" + i);
		}
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
	}

	/** The player from the front and the back with nothing else on screen, then what the player sees. */
	private static void threeViews(ClientGameTestContext context, String worn, String held) {
		context.runOnClient(client -> {
			client.gui.hud.toggle();
			client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		});
		context.waitTicks(12);
		context.takeScreenshot("gear-front-" + worn);
		context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(6);
		context.takeScreenshot("gear-back-" + worn);
		context.runOnClient(client -> {
			client.gui.hud.toggle();
			client.options.setCameraType(CameraType.FIRST_PERSON);
		});
		context.waitTicks(6);
		context.takeScreenshot("gear-first-" + held);
	}

	private static void minimap(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode survival @a");
		context.waitTicks(60);
		context.takeScreenshot("tour-minimap-1");
		server.runCommand("execute as @a at @s run tp @s ~1 ~ ~");
		context.waitTicks(15);
		context.takeScreenshot("tour-minimap-2");
		server.runCommand("execute as @a at @s run tp @s ~6 ~ ~3 90 0");
		context.waitTicks(15);
		context.takeScreenshot("tour-minimap-3");
		server.runCommand("execute as @a run minimap size");
		context.waitTicks(15);
		context.takeScreenshot("tour-minimap-4-big");
		server.runCommand("execute as @a run minimap size");
		// Walk a ring so the chip files some ground, and file a waypoint out on it. Each mark costs 2,500 more than the last.
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			com.civilcraft.economy.Coins.give(player.getUUID(), 50_000, com.civilcraft.economy.Reason.ADMIN, "tour");
		});
		int[][] ring = {{96, 0}, {96, 96}, {0, 96}, {-96, 96}, {-96, 0}, {-96, -96}, {0, -96}, {96, -96}, {0, 0}};
		for (int i = 0; i < ring.length; i++) {
			server.runCommand("spreadplayers " + ring[i][0] + " " + ring[i][1] + " 0 1 false @a");
			context.waitTicks(50);
			if (i == 1) {
				server.runOnServer(s -> markAndCheck(s.getPlayerList().getPlayers().getFirst(), "Ridge", 2_500));
			}
		}
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.teleportTo(player.getX() + 18, player.getY(), player.getZ() + 14);
			markAndCheck(player, "Home", 5_000);
			checkPrice(player, 7_500);
			com.civilcraft.minimap.Waypoints.remove(player, com.civilcraft.minimap.Waypoints.owned(player.getUUID()).getLast());
			checkPrice(player, 5_000);
			markAndCheck(player, "Home", 5_000);
			player.teleportTo(player.getX() - 18, player.getY(), player.getZ() - 14);
			// A teammate who shares where they are, standing a little to the north east.
			com.civilcraft.social.Teams.create(player);
			CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "Mate"), false);
			ServerPlayer mate = new ServerPlayer(s, s.overworld(), cookie.gameProfile(), cookie.clientInformation());
			Connection connection = new Connection(PacketFlow.SERVERBOUND);
			new EmbeddedChannel(connection);
			s.getPlayerList().placeNewPlayer(connection, mate, cookie);
			com.civilcraft.social.Teams.of(player.getUUID()).members.add(mate.getUUID());
			mate.teleportTo(player.getX() + 22, player.getY(), player.getZ() - 16);
		});
		context.waitTicks(30);
		context.takeScreenshot("tour-minimap-5-marks");
		server.runCommand("execute as @a[name=!Mate] run minimap world");
		context.waitTicks(30);
		context.takeScreenshot("tour-minimap-6-chart");
		server.runCommand("execute as @a[name=!Mate] run minimap zoom");
		context.waitTicks(30);
		context.takeScreenshot("tour-minimap-7-chart-zoom");
		server.runCommand("execute as @a[name=!Mate] run minimap world");
		// A room dug out under the ground, for the slice the corner map draws below a roof.
		server.runCommand("execute as @a[name=!Mate] at @s run fill ~-4 ~-24 ~-4 ~4 ~-21 ~4 air");
		server.runCommand("execute as @a[name=!Mate] at @s run fill ~-1 ~-24 ~5 ~1 ~-22 ~12 air");
		server.runCommand("execute as @a[name=!Mate] at @s run tp @s ~ ~-24 ~");
		context.waitTicks(30);
		context.takeScreenshot("tour-minimap-8-cave");
	}

	private static void markAndCheck(ServerPlayer player, String name, long price) {
		long before = com.civilcraft.economy.Coins.purse(player.getUUID());
		checkPrice(player, price);
		if (!com.civilcraft.minimap.Waypoints.add(player, name) || before - com.civilcraft.economy.Coins.purse(player.getUUID()) != price) {
			throw new AssertionError("Waypoint " + name + " was not filed for " + price);
		}
	}

	private static void checkPrice(ServerPlayer player, long price) {
		if (com.civilcraft.minimap.Waypoints.price(player.getUUID()) != price) {
			throw new AssertionError("The next waypoint costs " + com.civilcraft.minimap.Waypoints.price(player.getUUID()) + ", not " + price);
		}
	}

	/** The research front page, a branch, a node, what a node unlocks and research complete, then the same part way along. */
	private static void research(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode survival @a");
		context.waitTicks(20);
		server.runCommand("execute as @a run research");
		context.waitTicks(15);
		context.takeScreenshot("tour-research-tree");
		hoverWhole(context, 2, 0);
		context.takeScreenshot("tour-research-tree-tip");
		click(context, 9 * 4 + 2);
		context.takeScreenshot("tour-research-branch");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
		ResearchNode first = ResearchTree.byBranch(ResearchBranch.TRUNK).getFirst();
		ResearchNode later = ResearchTree.byBranch(ResearchBranch.values()[2]).get(2);
		server.runOnServer(s -> ResearchMenu.openNode(s.getPlayerList().getPlayers().getFirst(), first));
		context.waitTicks(15);
		context.takeScreenshot("tour-research-node");
		server.runOnServer(s -> ResearchMenu.openNode(s.getPlayerList().getPlayers().getFirst(), later));
		context.waitTicks(15);
		context.takeScreenshot("tour-research-node-locked");
		click(context, 9 * 3 + 6);
		context.takeScreenshot("tour-research-unlocks-locked");
		server.runOnServer(s -> ResearchMenu.openNode(s.getPlayerList().getPlayers().getFirst(), first));
		context.waitTicks(15);
		click(context, 9 * 3 + 6);
		context.takeScreenshot("tour-research-unlocks");
		click(context, 0);
		context.takeScreenshot("tour-research-set");
		// A set with weapons and tools of its own, a node whose sets run over pages, and one that is nearly all loose things.
		for (String id : new String[] {"fishing_3", "rift_3", "combat_3", "pattern_press", "matter_compaction", "arcana_3"}) {
			ResearchNode node = ResearchTree.get(id);
			server.runOnServer(s -> ResearchMenu.openNode(s.getPlayerList().getPlayers().getFirst(), node));
			context.waitTicks(15);
			click(context, 9 * 3 + 6);
			context.takeScreenshot("tour-research-unlocks-" + id);
			if (id.equals("pattern_press") || id.equals("matter_compaction") || id.equals("combat_3")) {
				for (int turn = 0; turn < 3; turn++) {
					click(context, 9 * 9 + 5);
				}
				context.takeScreenshot("tour-research-unlocks-" + id + "-later");
			} else if (!id.equals("arcana_3")) {
				click(context, 0);
				context.takeScreenshot("tour-research-set-" + id);
			}
		}
		// Everything the first node asks for, put on file without the gathering hook so the node waits for its button.
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			for (ResearchNode.Req req : first.requirements()) {
				Research.data(player).obtained.merge(req.itemId(), (long) Research.need(player, req), Long::sum);
			}
			ResearchMenu.openNode(player, first);
		});
		context.waitTicks(15);
		context.takeScreenshot("tour-research-node-ready");
		click(context, 9 * 3 + 4);
		context.waitTicks(15);
		context.takeScreenshot("tour-research-complete");
		server.runOnServer(s -> {
			if (!Research.unlocked(s.getPlayerList().getPlayers().getFirst(), first.id())) {
				throw new AssertionError("the research button did not research " + first.name());
			}
		});
		// The next node researches itself as soon as the last of what it asks for is gathered.
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			ResearchNode second = ResearchTree.get("pattern_press");
			for (ResearchNode.Req req : second.requirements()) {
				com.civilcraft.research.Tally.add(player, req.itemId(), Research.need(player, req));
			}
			if (!Research.unlocked(player, second.id())) {
				throw new AssertionError("gathering everything " + second.name() + " asks for did not research it");
			}
		});
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
		server.runCommand("execute as @a run research");
		context.waitTicks(15);
		context.takeScreenshot("tour-research-tree-after");
		server.runOnServer(s -> ResearchMenu.openNode(s.getPlayerList().getPlayers().getFirst(), later));
		context.waitTicks(15);
		click(context, 9 * 9 + 6);
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
		server.runCommand("execute as @a run research");
		context.waitTicks(15);
		click(context, 9 * 4 + 2);
		context.takeScreenshot("tour-research-branch-after");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
	}

	/** Puts the pointer on a slot of a whole-window menu: six chest rows over the player's four. */
	private static void hoverWhole(ClientGameTestContext context, int column, int row) {
		int y = row < 6 ? 18 + 18 * row : row < 9 ? 140 + 18 * (row - 6) : 198;
		int[] at = context.computeOnClient(client -> new int[] {
			(client.getWindow().getGuiScaledWidth() - 176) / 2 + 8 + 18 * column + 8, (client.getWindow().getGuiScaledHeight() - 222) / 2 + y + 8,
			client.getWindow().getGuiScale()});
		context.getInput().setCursorPos(at[0] * at[2], at[1] * at[2]);
		context.waitTicks(8);
	}

	private interface Part {
		void run(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server);
	}

	private static void flat(ClientGameTestContext context, String name, Part part) {
		if (!TestClient.selected(name)) return;
		TestClient.quiet(context);
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			go(context, world, part);
		}
	}

	private static void natural(ClientGameTestContext context, String name, Part part) {
		if (!TestClient.selected(name)) return;
		TestClient.quiet(context);
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false)
			.adjustSettings(settings -> {
				settings.setSeed("civilcraft-bot");
				settings.setAllowCommands(true);
			}).create()) {
			go(context, world, part);
		}
	}

	private static void go(ClientGameTestContext context, TestSingleplayerContext world, Part part) {
		TestServerContext server = world.getServer();
		world.getConnection().waitForChunksRender();
		for (String rule : new String[] {"spawn_mobs false", "advance_time false", "advance_weather false"}) {
			server.runCommand("gamerule " + rule);
		}
		server.runCommand("time set noon");
		part.run(context, world, server);
	}

	// ------------------------------------------------------------------ screens, the sidebar and a name plate

	private static void ui(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode survival @a");
		server.runCommand("execute as @a at @s run cca capitol set");
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.getInventory().setItem(0, CustomItems.stack("chorus_thorn", 1));
			player.getInventory().setItem(1, CustomItems.stack("chime_blade", 1));
			player.getInventory().setItem(2, CustomItems.stack("tunnel_device", 1));
			player.getInventory().setItem(3, CustomItems.resolve("minecraft:oak_log", 32));
		});
		context.waitTicks(40);
		context.takeScreenshot("tour-sidebar");
		for (String command : new String[] {"cc", "shop", "compare", "upgrades", "mastery", "research", "r", "craft", "gov", "cc settings", "backpack", "bag"}) {
			screen(context, server, command, "tour-" + command.replace(' ', '-'));
		}
		server.runCommand("execute as @a run shop");
		for (int slot : new int[] {10, 11, 12, 13, 19}) {
			context.waitTicks(10);
			click(context, slot);
			context.takeScreenshot("tour-shop-click-" + slot);
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(5);
			server.runCommand("execute as @a run shop");
		}
		context.waitTicks(10);
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitTicks(10);
		context.takeScreenshot("tour-inventory");
		hoverSlot(context, 8 + 8, 142 + 8);
		context.takeScreenshot("tour-inventory-tooltip-locked");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);

		server.runCommand("execute as @a at @s run tp @s 200 " + FLOOR + " 0 0 20");
		context.waitTicks(20);
		server.runCommand("setblock 200 " + (FLOOR) + " 3 crafting_table");
		context.waitTicks(5);
		context.getInput().lookAt(new BlockPos(200, FLOOR, 3));
		context.waitTicks(3);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(10);
		context.takeScreenshot("tour-crafting-table");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);

		// A second player with a line to nowhere, for the plate other people see.
		server.runOnServer(s -> {
			CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "Neighbour"), false);
			ServerPlayer other = new ServerPlayer(s, s.overworld(), cookie.gameProfile(), cookie.clientInformation());
			Connection connection = new Connection(PacketFlow.SERVERBOUND);
			new EmbeddedChannel(connection);
			s.getPlayerList().placeNewPlayer(connection, other, cookie);
			other.teleportTo(200.5, FLOOR, 60.5);
		});
		for (int distance : new int[] {4, 10, 20, 30}) {
			server.runCommand("tp GametestPlayer 200.5 " + FLOOR + " " + (60.5 - distance) + " 0 0");
			server.runOnServer(s -> s.getPlayerList().getPlayers().stream().filter(p -> !p.getGameProfile().name().equals("Neighbour"))
				.forEach(p -> p.teleportTo(200.5, FLOOR, 60.5 - distance)));
			context.waitTicks(30);
			context.takeScreenshot("tour-plate-" + distance);
		}
		context.getInput().holdKeyFor(options -> options.keyPlayerList, 10);
		server.runCommand("execute as @a[name=!Neighbour] run invsee Neighbour");
		context.waitTicks(10);
		context.takeScreenshot("tour-invsee");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
		server.runCommand("execute as @a[name=!Neighbour] run echest see Neighbour");
		context.waitTicks(10);
		context.takeScreenshot("tour-echest-see");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
	}

	private static void screen(ClientGameTestContext context, TestServerContext server, String command, String name) {
		server.runCommand("execute as @a run " + command);
		context.waitTicks(12);
		context.takeScreenshot(name);
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
	}

	/** Puts the pointer on a place in a 176 by 166 screen. */
	private static void hoverSlot(ClientGameTestContext context, int x, int y) {
		int[] at = context.computeOnClient(client -> new int[] {
			(client.getWindow().getGuiScaledWidth() - 176) / 2 + x, (client.getWindow().getGuiScaledHeight() - 166) / 2 + y, client.getWindow().getGuiScale()});
		context.getInput().setCursorPos(at[0] * at[2], at[1] * at[2]);
		context.waitTicks(8);
	}

	private static void click(ClientGameTestContext context, int slot) {
		context.runOnClient(client -> {
			if (client.player.containerMenu.slots.size() > slot) {
				client.gameMode.handleContainerInput(client.player.containerMenu.containerId, slot, 0,
					net.minecraft.world.inventory.ContainerInput.PICKUP, client.player);
			}
		});
		context.waitTicks(10);
	}

	// ------------------------------------------------------------------ every held weapon and tool in third person

	private static void holds(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode creative @a");
		server.runCommand("tp @a 0 " + FLOOR + " 0 0 0");
		context.waitTicks(20);
		context.runOnClient(client -> {
			client.gui.hud.toggle();
			client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			client.options.fov().set(40);
		});
		List<String> ids = new ArrayList<>();
		for (CustomItem item : CustomItems.all()) {
			if (HELD.contains(item.kind())) {
				ids.add(item.id());
			}
		}
		for (String id : ids) {
			server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().setItemSlot(EquipmentSlot.MAINHAND, CustomItems.stack(id, 1)));
			context.waitTicks(10);
			context.takeScreenshot("hold-" + id);
		}
		context.runOnClient(client -> {
			client.gui.hud.toggle();
			client.options.setCameraType(CameraType.FIRST_PERSON);
			client.options.fov().set(70);
		});
	}

	/** A warning over the hotbar has to outlast the stat line, which is sent on the same channel twice a second. */
	private static void actionBar(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode survival @a");
		context.waitTicks(20);
		server.runOnServer(s -> com.civilcraft.core.text.Txt.actionBar(s.getPlayerList().getPlayers().getFirst(), "&cNot cleared: research Field Salvage"));
		context.waitTicks(35);
		String shown = context.computeOnClient(client -> {
			try {
				java.lang.reflect.Field field = client.gui.hud.getClass().getDeclaredField("overlayMessageString");
				field.setAccessible(true);
				Object overlay = field.get(client.gui.hud);
				return overlay == null ? "" : ((net.minecraft.network.chat.Component) overlay).getString();
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});
		System.out.println("[tour] action bar after 35 ticks: " + shown);
		context.takeScreenshot("actionbar-warning");
		if (!shown.contains("Not cleared")) {
			throw new AssertionError("the warning was gone from the action bar after 35 ticks: " + shown);
		}
	}

	// ------------------------------------------------------------------ weapons in the hands of mobs, whose arms are posed their own way

	/** Zombies hold their arms out and the others do not, so a weapon that is right on a player can still look wrong on a mob. A vanilla sword first in each row. */
	private static void mobHold(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		String[] held = {"minecraft:iron_sword", "feral_blade", "plate_cutter", "the_other_sabre", "carver_for_twelve", "clearing_axe"};
		net.minecraft.world.entity.EntityType<?>[] bodies = {net.minecraft.world.entity.EntityTypes.ZOMBIE, net.minecraft.world.entity.EntityTypes.SKELETON,
			net.minecraft.world.entity.EntityTypes.PIGLIN, net.minecraft.world.entity.EntityTypes.VINDICATOR};
		server.runCommand("gamemode spectator @a");
		// Late enough that nothing burns, early enough to see.
		server.runCommand("time set 12600");
		context.runOnClient(client -> {
			client.gui.hud.toggle();
			client.options.fov().set(50);
		});
		for (net.minecraft.world.entity.EntityType<?> body : bodies) {
			for (float yaw : new float[] {-90, 0}) {
				// Taken away, not killed, so nothing drops in front of the next row.
				server.runOnServer(s -> s.overworld().getEntities((Entity) null, new net.minecraft.world.phys.AABB(-5, FLOOR - 2, 0, 20, FLOOR + 5, 16), e -> !(e instanceof ServerPlayer)).forEach(Entity::discard));
				server.runOnServer(s -> {
					for (int i = 0; i < held.length; i++) {
						net.minecraft.world.entity.Mob mob = (net.minecraft.world.entity.Mob) body.create(s.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
						mob.snapTo(i * 2.2, FLOOR, 8, yaw, 0);
						mob.setYHeadRot(yaw);
						mob.setYBodyRot(yaw);
						mob.setNoAi(true);
						mob.setItemSlot(EquipmentSlot.MAINHAND, held[i].startsWith("minecraft:") ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD)
							: CustomItems.stack(held[i], 1));
						s.overworld().addFreshEntity(mob);
					}
				});
				server.runCommand(String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 2", (held.length - 1) * 2.2 / 2, FLOOR - 0.4, 16.5));
				context.waitTicks(25);
				String view = yaw == 0 ? "front" : "side";
				context.takeScreenshot("mobhold-" + net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(body).getPath() + "-" + view);
			}
		}
		server.runOnServer(s -> s.overworld().getEntities((Entity) null, new net.minecraft.world.phys.AABB(-5, FLOOR - 2, 0, 20, FLOOR + 5, 16), e -> !(e instanceof ServerPlayer)).forEach(Entity::discard));
		context.runOnClient(client -> {
			client.gui.hud.toggle();
			client.options.fov().set(70);
		});
	}

	// ------------------------------------------------------------------ the same items in the hands of mannequins seen from their right side

	/** A blade that points the wrong way only shows from the side, and a player's own camera never gets there. Left to right as printed in the log. */
	private static void rack(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		int wide = 6;
		server.runCommand("gamemode spectator @a");
		server.runCommand("tp @a 0 " + FLOOR + " 0 0 0");
		context.waitTicks(20);
		server.runOnServer(s -> {
			for (int i = 0; i < wide; i++) {
				Entity doll = net.minecraft.world.entity.EntityTypes.MANNEQUIN.create(s.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
				// They face along +x, so the camera looking north sees the right hand side on.
				doll.snapTo(i * 2.2, FLOOR, 8, -90, 0);
				doll.setYHeadRot(-90);
				doll.setYBodyRot(-90);
				doll.addTag("rack" + i);
				s.overworld().addFreshEntity(doll);
			}
		});
		server.runCommand(String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 2", (wide - 1) * 2.2 / 2, FLOOR - 0.6, 16.5));
		context.runOnClient(client -> {
			client.gui.hud.toggle();
			client.options.fov().set(50);
		});
		List<String> ids = new ArrayList<>();
		for (CustomItem item : CustomItems.all()) {
			if (HELD.contains(item.kind())) {
				ids.add(item.id());
			}
		}
		for (int from = 0; from < ids.size(); from += wide) {
			List<String> part = ids.subList(from, Math.min(ids.size(), from + wide));
			server.runOnServer(s -> {
				for (Entity entity : s.overworld().getEntities((Entity) null, new net.minecraft.world.phys.AABB(-3, FLOOR - 2, 5, 20, FLOOR + 4, 11))) {
					for (int i = 0; i < wide; i++) {
						if (entity.entityTags().contains("rack" + i) && entity instanceof net.minecraft.world.entity.LivingEntity doll) {
							doll.setItemSlot(EquipmentSlot.MAINHAND, i < part.size() ? CustomItems.stack(part.get(i), 1) : ItemStack.EMPTY);
							doll.setItemSlot(EquipmentSlot.OFFHAND, i < part.size() ? CustomItems.stack(part.get(i), 1) : ItemStack.EMPTY);
						}
					}
				}
			});
			context.waitTicks(12);
			context.takeScreenshot(String.format(Locale.ROOT, "rack-%03d", from / wide));
			if (from / wide < 37) {
				// The hand made models, from the other side: the left hand has to be the mirror of the right.
				server.runCommand(String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 0 2", (wide - 1) * 2.2 / 2, FLOOR - 0.6, -0.5));
				context.waitTicks(4);
				context.takeScreenshot(String.format(Locale.ROOT, "left-%03d", from / wide));
				server.runCommand(String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f 180 2", (wide - 1) * 2.2 / 2, FLOOR - 0.6, 16.5));
			}
			System.out.println("[rack] " + from / wide + " " + String.join(" ", part));
		}
		context.runOnClient(client -> {
			client.gui.hud.toggle();
			client.options.fov().set(70);
		});
	}

	// ------------------------------------------------------------------ every custom mob type

	private static void mobs(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode creative @a");
		server.runCommand("gamerule send_command_feedback false");
		server.runCommand("tp @a 0 " + FLOOR + " 0 0 5");
		context.waitTicks(20);
		context.runOnClient(client -> client.gui.hud.toggle());
		List<String> ids = new ArrayList<>();
		MobType.all().forEach(type -> ids.add(type.id()));
		// CC_MOBS=a,b photographs only those, both from the front and from behind.
		String only = System.getenv("CC_MOBS");
		if (only != null && !only.isBlank()) {
			ids.retainAll(List.of(only.split(",")));
		}
		for (String id : only != null && !only.isBlank() ? ids.stream().flatMap(each -> java.util.stream.Stream.of(each, each + "@back")).toList() : ids) {
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				Mob mob = Mobs.spawn(MobType.byId(id.replace("@back", "")), player.level(), player.position().add(0, 0, 7));
				float yaw = id.endsWith("@back") ? -20 : 160;
				mob.setNoAi(true);
				mob.setYRot(yaw);
				mob.setYHeadRot(yaw);
				mob.setYBodyRot(yaw);
			});
			context.waitTicks(14);
			context.takeScreenshot("mob-" + id.replace("@", "-"));
			server.runOnServer(s -> {
				// Listed first: letting one go may take its riders and displays with it.
				List<Entity> left = new ArrayList<>();
				s.overworld().getAllEntities().forEach(left::add);
				for (Entity entity : left) {
					if (entity != null && !(entity instanceof ServerPlayer) && !entity.isRemoved()) {
						entity.discard();
					}
				}
			});
		}
		context.runOnClient(client -> client.gui.hud.toggle());
	}

	/** CC_MOB names a mob that walks up to a player who cannot be hurt and fights, photographed as it comes. */
	private static void mobWalk(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode survival @a");
		server.runCommand("gamerule send_command_feedback false");
		server.runCommand("effect give @a resistance infinite 255 true");
		server.runCommand("tp @a 0 " + FLOOR + " 0 0 5");
		context.waitTicks(20);
		context.runOnClient(client -> client.gui.hud.toggle());
		String id = System.getenv().getOrDefault("CC_MOB", "nether_ash_marshal");
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			Mob mob = Mobs.spawn(MobType.byId(id), player.level(), player.position().add(0, 0, 9));
			mob.setTarget(player);
		});
		for (int shot = 0; shot < 6; shot++) {
			context.waitTicks(25);
			context.takeScreenshot("mobwalk-" + shot);
		}
		context.runOnClient(client -> client.gui.hud.toggle());
	}

	// ------------------------------------------------------------------ the designed Capitol

	private static void capitol(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode spectator @a");
		server.runCommand("tp @a 0 " + FLOOR + " 0 0 0");
		context.waitTicks(20);
		server.runCommand("execute as @a at @s run cca capitol set");
		server.runCommand("execute as @a at @s run cca capitol build");
		context.waitTicks(1200);
		// aerial, the north avenue, the contract office, the mast, the north west quarter, the drill yard, the south row,
		// the south east from above and the whole site from overhead
		double[][] views = {{-70, 45, -70, -45, 30}, {0, 5, -62, 0, 0}, {-24, 3, -18, 90, 5}, {20, 10, -35, 180, -15},
			{-40, 8, -38, 180, 10}, {-40, 15, -15, 90, 30}, {0, 6, 64, 0, 5}, {60, 30, 60, 135, 30}, {0, 140, 0, 0, 90}};
		for (int i = 0; i < views.length; i++) {
			double[] v = views[i];
			server.runCommand(String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f %.1f %.1f", v[0], FLOOR + v[1], v[2], v[3], v[4]));
			context.waitTicks(30);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("tour-capitol-" + i);
		}
	}

	// ------------------------------------------------------------------ void ores and the Laser Drill

	/**
	 * The eight ore faces up close in a wall of stone, then each cut by hand with a diamond pickaxe: every one has to drop its
	 * raw element. Last the element relics in the inventory.
	 */
	private static void ores(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode survival @a");
		server.runCommand("fill 394 " + FLOOR + " 405 405 " + (FLOOR + 3) + " 405 stone");
		server.runOnServer(s -> {
			for (VoidOre ore : VoidOre.values()) {
				int x = 396 + ore.ordinal();
				for (int up = 0; up < 2; up++) {
					com.civilcraft.world.ore.OrePut.put(s.overworld(), new BlockPos(x, FLOOR + up, 405), ore);
				}
			}
		});
		server.runCommand("tp @a 399.5 " + FLOOR + " 401.5 0 15");
		context.getInput().pressKey(InputConstants.KEY_F1);
		context.waitTicks(40);
		context.takeScreenshot("tour-ores-wall");
		context.getInput().pressKey(InputConstants.KEY_F1);
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			// Eight blocks in one tick is a nuker to the anti-cheat.
			com.civilcraft.core.config.Config.get().antiCheat = false;
			player.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
			player.getInventory().setSelectedSlot(0);
			List<String> missing = new ArrayList<>();
			for (VoidOre ore : VoidOre.values()) {
				BlockPos at = new BlockPos(396 + ore.ordinal(), FLOOR + 1, 405);
				VoidOre marked = com.civilcraft.world.ore.VoidOres.at(s.overworld(), at);
				boolean broke = player.gameMode.destroyBlock(at);
				List<String> seen = s.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(1.5))
					.stream().map(item -> CustomItems.of(item.getItem()) == null ? item.getItem().toString() : CustomItems.of(item.getItem()).id()).toList();
				if (seen.stream().noneMatch(id -> CustomItems.canonical(id).equals(CustomItems.canonical(ore.rawId())))) {
					missing.add(ore.id + " (marked " + marked + ", broke " + broke + ", now " + s.overworld().getBlockState(at) + ", saw " + seen + ")");
				}
			}
			if (!missing.isEmpty()) {
				throw new AssertionError("void ore cut by hand dropped no raw element: " + missing);
			}
			player.getInventory().clearContent();
			int slot = 9;
			for (String id : com.civilcraft.world.ore.OreRelics.ALL) {
				player.getInventory().setItem(slot++, CustomItems.stack(id, 1));
			}
			for (VoidOre ore : VoidOre.values()) {
				player.getInventory().setItem(slot++, CustomItems.stack(ore.rawId(), 8));
			}
		});
		context.waitTicks(20);
		context.takeScreenshot("tour-ores-cut");
		context.runOnClient(client -> client.setScreenAndShow(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player)));
		context.waitTicks(10);
		context.takeScreenshot("tour-ores-relics");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
	}

	private static void drill(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode survival @a");
		server.runCommand("tp @a 400 " + FLOOR + " 400 0 0");
		context.waitTicks(30);
		server.runCommand("fill 385 " + FLOOR + " 408 415 -50 425 stone");
		server.runOnServer(s -> {
			int x = 393;
			for (VoidOre ore : VoidOre.values()) {
				for (int up = 0; up < 2; up++) {
					com.civilcraft.world.ore.OrePut.put(s.overworld(), new BlockPos(x, FLOOR + 1 + up, 408), ore);
				}
				// A second one in the drill's way, buried, so what it stores can be checked.
				com.civilcraft.world.ore.OrePut.put(s.overworld(), new BlockPos(400, FLOOR + 1, 410 + ore.ordinal()), ore);
				x += 2;
			}
		});
		context.waitTicks(20);
		context.takeScreenshot("tour-ores");
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.getInventory().setItem(0, CustomItems.stack("laser_drill", 1));
			player.getInventory().setItem(1, CustomItems.stack("hpebm_mk3", 1));
			player.getInventory().setItem(2, CustomItems.resolve("minecraft:coal_block", 64));
			player.getInventory().setSelectedSlot(0);
		});
		server.runCommand("tp @a 400.5 " + FLOOR + " 404.5 0 40");
		context.waitTicks(20);
		context.getInput().lookAt(new BlockPos(400, FLOOR - 1, 406));
		context.waitTicks(3);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(20);
		context.takeScreenshot("tour-drill-placed");
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(15);
		context.takeScreenshot("tour-drill-menu");
		// The beam and the fuel by shift-click from the hotbar, then the switch.
		for (int slot : new int[] {54 + 27 + 1, 54 + 27 + 2}) {
			context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId, slot, 0,
				net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, client.player));
			context.waitTicks(10);
		}
		context.takeScreenshot("tour-drill-loaded");
		click(context, 15);
		context.takeScreenshot("tour-drill-on");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		for (int shot = 0; shot < 3; shot++) {
			context.waitTicks(100);
			context.takeScreenshot("tour-drill-run-" + shot);
		}
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(15);
		context.takeScreenshot("tour-drill-store");
	}

	// ------------------------------------------------------------------ drift ground

	private static void drift(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode spectator @a");
		for (int distance : new int[] {1500, 5000, 12_000}) {
			server.runCommand("execute in minecraft:overworld run tp @a " + distance + " 130 0 90 25");
			context.waitTicks(100);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("tour-drift-" + distance);
		}
	}

	private static void biomes(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode spectator @a");
		for (String biome : com.civilcraft.world.drift.DriftBiomes.NAMES) {
			server.runCommand("execute in minecraft:overworld run tp @a 14000 130 0");
			context.waitTicks(10);
			boolean[] found = new boolean[1];
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				var at = player.level().findClosestBiome3d(holder -> holder.is(com.civilcraft.core.Ids.of("drift/" + biome)), player.blockPosition(), 6400, 32, 64);
				if (at != null) {
					int y = player.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, at.getFirst().getX(), at.getFirst().getZ());
					player.teleportTo(at.getFirst().getX(), y + 18, at.getFirst().getZ());
					player.setXRot(25);
					found[0] = true;
				}
			});
			System.out.println("[tour] drift biome " + biome + (found[0] ? " found" : " NOT FOUND"));
			context.waitTicks(80);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("tour-biome-" + biome);
		}
		for (int distance : new int[] {1000, 4000, 9000}) {
			server.runCommand("execute in minecraft:overworld run tp @a " + distance + " 130 0 90 25");
			context.waitTicks(100);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("tour-drift-main-" + distance);
		}
	}

	// ------------------------------------------------------------------ the Copy Transit Device

	private static void device(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode survival @a");
		server.runCommand("effect give @a resistance infinite 4 true");
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.getInventory().setItem(0, CustomItems.stack("tunnel_device", 1));
			player.getInventory().setSelectedSlot(0);
		});
		context.waitTicks(20);
		server.runOnServer(s -> com.civilcraft.core.config.Config.get().itemGates = false);
		context.waitTicks(10);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(15);
		context.takeScreenshot("tour-device-menu");
		int copy = 0;
		for (int slot = 9; slot < 45 && copy == 0; slot++) {
			click(context, slot);
			context.waitTicks(130);
			copy = context.computeOnClient(client -> client.level.dimension().identifier().getPath().contains("copy") ? 1 : 0);
		}
		System.out.println("[tour] the device " + (copy == 1 ? "reached a copy" : "WENT NOWHERE"));
		context.waitTicks(40);
		world.getConnection().waitForChunksRender();
		context.takeScreenshot("tour-device-arrived");
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(15);
		context.takeScreenshot("tour-device-menu-inside");
	}

	// ------------------------------------------------------------------ the End and the dragon

	private static void end(ClientGameTestContext context, TestSingleplayerContext world, TestServerContext server) {
		server.runCommand("gamemode survival @a");
		server.runCommand("effect give @a resistance infinite 4 true");
		server.runCommand("effect give @a regeneration infinite 10 true");
		server.runCommand("execute in minecraft:the_end run tp @a 0 75 30 180 -5");
		context.waitTicks(100);
		world.getConnection().waitForChunksRender();
		float[] shares = {1f, 0.68f, 0.44f, 0.34f, 0.2f};
		for (int i = 0; i < shares.length; i++) {
			float share = shares[i];
			server.runOnServer(s -> {
				for (EnderDragon dragon : s.getLevel(Level.END).getDragons()) {
					if (share < 1) {
						dragon.setHealth(dragon.getMaxHealth() * share);
					}
					System.out.println("[tour] dragon at " + share + ": " + dragon.getHealth() + " of " + dragon.getMaxHealth());
				}
			});
			context.waitTicks(30);
			context.takeScreenshot("tour-dragon-" + i + "-a");
			for (int shot = 0; shot < 4; shot++) {
				context.waitTicks(45);
				context.takeScreenshot("tour-dragon-" + i + "-" + (char) ('b' + shot));
			}
		}
		server.runOnServer(s -> s.getLevel(Level.END).getDragons().forEach(dragon -> dragon.kill(s.getLevel(Level.END))));
		context.waitTicks(260);
		context.takeScreenshot("tour-dragon-dead");
		for (int shot = 0; shot < 6; shot++) {
			server.runCommand("execute as @a at @s in minecraft:the_end run spreadplayers 1200 0 0 200 false @s");
			context.waitTicks(shot == 0 ? 200 : 120);
			context.takeScreenshot("tour-end-outer-" + shot);
		}
	}
}
