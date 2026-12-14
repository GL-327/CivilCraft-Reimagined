package com.civilcraft.echest;

import com.civilcraft.core.gui.Confirm;
import com.mojang.authlib.GameProfile;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.SguiUtils;
import eu.pb4.sgui.api.gui.SimpleGui;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A page of the virtual ender chest keeps exactly what is in it, whichever way its window is left and reopened. */
public class EchestTest {
	private static final int FIRST = 9;
	private static final int UNLOCK = 1;
	private static final int CANCEL = 15;

	@GameTest
	public void sayingNoToAPageNeitherCopiesNorEatsItems(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		VirtualEchest.open(player, 0);
		put(player, FIRST, new ItemStack(Items.DIAMOND, 5));
		click(player, UNLOCK);
		helper.assertTrue(SguiUtils.getCurrentGui(player) instanceof Confirm, "The question did not open");
		click(player, CANCEL);
		helper.assertTrue(at(player, FIRST).getCount() == 5, "The page came back with " + at(player, FIRST));
		// Back in the page: one stack goes out and another goes in.
		put(player, FIRST, ItemStack.EMPTY);
		put(player, FIRST + 1, new ItemStack(Items.EMERALD, 3));
		player.closeContainer();

		VirtualEchest.open(player, 0);
		helper.assertTrue(at(player, FIRST).isEmpty(), "What was taken out is still there: " + at(player, FIRST));
		helper.assertTrue(at(player, FIRST + 1).is(Items.EMERALD) && at(player, FIRST + 1).getCount() == 3, "What was put in is gone: " + at(player, FIRST + 1));
		player.closeContainer();
		helper.succeed();
	}

	private static void click(ServerPlayer player, int slot) {
		((SimpleGui) SguiUtils.getCurrentGui(player)).click(slot, ClickType.MOUSE_LEFT, ContainerInput.PICKUP);
	}

	private static void put(ServerPlayer player, int slot, ItemStack stack) {
		player.containerMenu.getSlot(slot).set(stack);
	}

	private static ItemStack at(ServerPlayer player, int slot) {
		return player.containerMenu.getSlot(slot).getItem();
	}

	private static ServerPlayer player(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-echest"), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		new ServerGamePacketListenerImpl(server, connection, player, cookie);
		return player;
	}
}
