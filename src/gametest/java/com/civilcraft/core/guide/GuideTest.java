package com.civilcraft.core.guide;

import com.civilcraft.core.gui.Icon;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The first steps, the next-step hint, the reminders and the cues. */
public class GuideTest {
	/** A player is welcomed on the first call only. */
	@GameTest
	public void firstJoinWelcomesOnce(GameTestHelper helper) {
		ServerPlayer player = player(helper, "Welcomed");
		helper.assertTrue(!Guide.welcomed(player), "A new player was already welcomed");
		helper.assertTrue(Guide.welcomeIfNew(player), "A new player was not welcomed");
		helper.assertTrue(Guide.welcomed(player), "The welcome was not recorded");
		helper.assertTrue(!Guide.welcomeIfNew(player), "A player was welcomed twice");
		helper.succeed();
	}

	/** Opening a first step's hub entry ticks it, and the badge on the entry goes with it. */
	@GameTest
	public void openingAnEntryTicksItsStep(GameTestHelper helper) {
		ServerPlayer player = player(helper, "Stepper");
		Icon quests = Icon.of(Items.MAP).name("&6Work Orders &7(/orders)");
		helper.assertTrue(!Guide.ticked(player, "work orders"), "A step was ticked before it was opened");
		helper.assertTrue(Guide.decorate(player, quests) != quests, "An untried step carried no badge");
		Guide.used(player, "Work Orders (/orders)");
		helper.assertTrue(Guide.ticked(player, "work orders"), "Opening the entry did not tick its step");
		helper.assertTrue(!Guide.ticked(player, "crafting"), "Another step was ticked as well");
		helper.assertTrue(Guide.decorate(player, quests) == quests, "A tried step kept its badge");
		helper.succeed();
	}

	/** The hint follows the player through the steps and says nothing once they are done and nothing else is waiting. */
	@GameTest
	public void nextStepHintChanges(GameTestHelper helper) {
		ServerPlayer player = player(helper, "Hinted");
		String first = Hints.next(player);
		helper.assertTrue(first != null && first.contains("/orders"), "The first hint was " + first);
		Guide.used(player, "work orders");
		String second = Hints.next(player);
		helper.assertTrue(second != null && second.contains("/research"), "The second hint was " + second);
		Guide.used(player, "research tree");
		String third = Hints.next(player);
		helper.assertTrue(third != null && third.contains("/craft"), "The third hint was " + third);
		Guide.used(player, "crafting");
		String last = Hints.next(player);
		helper.assertTrue(last == null || !last.contains("/"), "A step was still hinted after all three: " + last);
		helper.succeed();
	}

	/** Each feature is named once, one a time, and never one the player has opened. */
	@GameTest
	public void reminderIsGivenOnce(GameTestHelper helper) {
		ServerPlayer player = player(helper, "Reminded");
		Guide.used(player, "Skills");
		Set<String> named = new HashSet<>();
		String key;
		while ((key = Guide.remind(player)) != null) {
			helper.assertTrue(named.add(key), key + " was named twice");
			helper.assertTrue(!key.equals("skills"), "An opened feature was named");
			helper.assertTrue(named.size() <= Guide.FEATURES.size(), "More reminders than features");
		}
		helper.assertTrue(named.size() == Guide.FEATURES.size() - 1, "Named " + named.size() + " features");
		helper.assertTrue(Guide.remind(player) == null, "A reminder came after all were given");
		helper.succeed();
	}

	/** A cue is listed and pinned while it lasts. */
	@GameTest
	public void cueIsListed(GameTestHelper helper) {
		Cues.nearby(helper.getLevel(), new Vec3(10, 64, 10), 50, "Test cue", 1);
		helper.assertTrue(Cues.active().contains("Test cue"), "The cue was not listed");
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
