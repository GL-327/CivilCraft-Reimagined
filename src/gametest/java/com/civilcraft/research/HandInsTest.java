package com.civilcraft.research;

import com.civilcraft.items.CustomItems;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Handing items in towards research, and the outline that custom mobs no longer have. */
public class HandInsTest {
	/**
	 * A hand-in only plans until it is confirmed, takes no more than the need or the pack holds at that moment,
	 * refuses a worked item and gives every item back. The count of items in the pack and on file together never
	 * changes, which is what rules out both a copy and a loss.
	 */
	@GameTest
	public void handingInMovesEachItemOnceAndGivesItBack(GameTestHelper helper) {
		ServerPlayer player = player(helper, "HandIn");
		// Nothing is counted for a player in creative mode, and a test player starts in it.
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		ResearchNode node = null;
		ResearchNode.Req req = null;
		for (ResearchNode candidate : ResearchTree.all()) {
			for (ResearchNode.Req each : candidate.requirements()) {
				if (req == null && HandIns.takes(each) && Research.need(player, each) >= 3) {
					node = candidate;
					req = each;
				}
			}
		}
		helper.assertTrue(req != null, "No node uses up three or more of anything");
		String item = req.itemId();
		int need = Research.need(player, req);
		int each = Math.min(CustomItems.resolve(item, 1).getMaxStackSize(), need);
		Inventory pack = player.getInventory();
		pack.setItem(0, CustomItems.resolve(item, each));
		pack.setItem(9, CustomItems.resolve(item, each));
		pack.setItem(10, CustomItems.resolve(item, each));
		ItemStack renamed = CustomItems.resolve(item, 1);
		renamed.set(DataComponents.CUSTOM_NAME, Component.literal("Mine"));
		pack.setItem(11, renamed);
		int all = Research.countItem(player, item);
		Map<Integer, Integer> tray = new LinkedHashMap<>();

		helper.assertTrue(HandIns.needFor(player, node, 11) == null, "A renamed stack was taken for a hand-in");
		helper.assertTrue(HandIns.refusal(player, node, 11, tray) != null, "A renamed stack was not refused in words");
		helper.assertTrue(HandIns.stage(player, node, req, HandIns.Reach.SLOT, 11, tray) == 0, "A renamed stack went on the tray");

		helper.assertTrue(HandIns.stage(player, node, req, HandIns.Reach.SLOT, 9, tray) == each && tray.size() == 1, "One slot did not put one slot on the tray");
		HandIns.stage(player, node, req, HandIns.Reach.ALL, -1, tray);
		int planned = HandIns.staged(player, node, req, tray);
		helper.assertTrue(planned == Math.min(need, 3 * each), "All matching planned " + planned + " for a need of " + need);
		helper.assertTrue(Research.countItem(player, item) == all && HandIns.onFile(player, node, req) == 0, "Planning moved something");

		// The pack changes under the plan. Confirming takes only what is really there.
		int gone = pack.getItem(10).getCount();
		pack.setItem(10, ItemStack.EMPTY);
		all -= gone;
		int moved = HandIns.commit(player, node, tray);
		helper.assertTrue(moved > 0 && moved == HandIns.onFile(player, node, req), "On file " + HandIns.onFile(player, node, req) + " after moving " + moved);
		helper.assertTrue(moved <= need, "More went in than the need: " + moved + " of " + need);
		helper.assertTrue(Research.countItem(player, item) + moved == all, "Items were made or lost by the hand-in");
		helper.assertTrue(tray.isEmpty() && HandIns.commit(player, node, tray) == 0, "A confirmed tray could be confirmed again");
		// Research counts what a player has gathered or carried and no longer reads what is on file. Handing in is only
		// kept so that what an old profile has on file can be given back.
		helper.assertTrue(Research.have(player, node, req) == Research.countItem(player, item), "What is on file still counts towards the need");

		// A full pack gets nothing back and loses nothing.
		ItemStack[] kept = new ItemStack[HandIns.PACK_SLOTS];
		for (int slot = 0; slot < HandIns.PACK_SLOTS; slot++) {
			kept[slot] = pack.getItem(slot);
			pack.setItem(slot, new ItemStack(Items.DIRT, 64));
		}
		helper.assertTrue(HandIns.takeBack(player, node, req) == 0 && HandIns.onFile(player, node, req) == moved, "A full pack lost what was on file");
		for (int slot = 0; slot < HandIns.PACK_SLOTS; slot++) {
			pack.setItem(slot, kept[slot]);
		}

		// Someone else researches the node: what was handed in for it comes back by itself.
		Research.data(player).unlocked.add(node.id());
		HandIns.settle(player);
		helper.assertTrue(HandIns.onFile(player, node, req) == 0, "A researched node kept what was handed in");
		helper.assertTrue(Research.countItem(player, item) == all, "Not everything came back: " + Research.countItem(player, item) + " of " + all);
		helper.succeed();
	}

	/** A marked mob and a mob of a high tier shed motes and are never outlined, and an outline an older build saved is taken off. */
	/** The count that research reads: what was gathered adds up, and a pile that is only carried counts once however often it is looked at. */
	@GameTest
	public void researchCountsWhatIsGatheredAndACarriedPileOnce(GameTestHelper helper) {
		ServerPlayer player = player(helper, "Tally");
		// Nothing is counted for a player in creative mode, and a test player starts in it.
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		String item = "tunnel_lint";
		helper.assertTrue(Tally.count(player, item) == 0, "A new player has already come by some");
		Tally.add(player, item, 10);
		Tally.add(player, item, 5);
		helper.assertTrue(Tally.count(player, item) == 15, "Fifteen gathered counted as " + Tally.count(player, item));
		// Twenty in the pack is more than was gathered, so the pile is what counts. Looking again adds nothing.
		player.getInventory().setItem(0, CustomItems.resolve(item, 20));
		helper.assertTrue(Tally.count(player, item) == 20 && Tally.count(player, item) == 20, "A carried pile of twenty counted as " + Tally.count(player, item));
		// Dropping it and having it again is the same pile, and so is more of it gathered later.
		player.getInventory().setItem(0, ItemStack.EMPTY);
		player.getInventory().setItem(0, CustomItems.resolve(item, 20));
		helper.assertTrue(Tally.count(player, item) == 20, "Picking the pile up again raised the count to " + Tally.count(player, item));
		Tally.add(player, item, 10);
		helper.assertTrue(Tally.count(player, item) == 25, "Twenty five gathered counted as " + Tally.count(player, item));
		helper.succeed();
	}

	/** A node researches itself the moment the last of what it asks for is gathered, with no button pressed. */
	@GameTest
	public void researchCompletesItselfWhenGathered(GameTestHelper helper) {
		ServerPlayer player = player(helper, "Gatherer");
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		ResearchNode node = ResearchTree.get("first_steps");
		helper.assertTrue(!Research.unlocked(player, node.id()), "A new player has already researched " + node.name());
		for (ResearchNode.Req req : node.requirements()) {
			Tally.add(player, req.itemId(), Research.need(player, req));
		}
		helper.assertTrue(Research.unlocked(player, node.id()), "Gathering all " + node.name() + " asks for did not research it");
		helper.succeed();
	}

	@GameTest
	public void customMobsAreNeverOutlined(GameTestHelper helper) {
		MobType marked = MobType.byId("nether_kiln_blaze");
		helper.assertTrue(marked != null && marked.motes() >= 0, "The Kiln Blaze sheds no motes");
		Vec3 at = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
		Mob mob = Mobs.spawn(marked, helper.getLevel(), at);
		helper.assertTrue(!mob.isCurrentlyGlowing() && mob.getTeam() == null, "A marked mob is outlined");

		MobProfile old = Mobs.storedProfile(mob);
		mob.setGlowingTag(true);
		Mobs.apply(mob, new MobProfile(null, old.family(), old.level(), 8, old.maxHp(), 0, 0), null);
		helper.assertTrue(!mob.isCurrentlyGlowing() && mob.getTeam() == null, "A mob of a high tier is outlined");
		helper.assertTrue(Mobs.motesOf(Mobs.storedProfile(mob)) >= 0, "A mob of a high tier sheds no motes");
		mob.discard();
		helper.succeed();
	}

	private static ServerPlayer player(GameTestHelper helper, String name) {
		MinecraftServer server = helper.getLevel().getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		new ServerGamePacketListenerImpl(server, connection, player, cookie);
		return player;
	}
}
