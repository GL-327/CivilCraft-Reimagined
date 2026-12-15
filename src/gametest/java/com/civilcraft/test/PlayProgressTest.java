package com.civilcraft.test;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.guide.Guide;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.shop.Shop;
import com.civilcraft.economy.shop.ShopCatalog;
import com.civilcraft.economy.shop.ShopCatalog.Entry;
import com.civilcraft.items.Abilities;
import com.civilcraft.items.Ability;
import com.civilcraft.items.AbilityContext;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.items.Station;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.gate.Gate;
import com.civilcraft.items.mastery.Mastery;
import com.civilcraft.items.mastery.WeaponType;
import com.civilcraft.politics.Taxes;
import com.civilcraft.research.HandIns;
import com.civilcraft.research.Research;
import com.civilcraft.research.ResearchMenu;
import com.civilcraft.research.ResearchNode;
import com.civilcraft.research.ResearchTree;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import com.civilcraft.stats.Fed;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.Vitals;
import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.network.chat.Component;

/**
 * A new player's progression and money, played through menus and commands the way a person would: the hub, the stores,
 * research and gear gates, weapon mastery, compare and upgrades, crafting, golden apples, the bank, orders, the ender
 * chest and the accessory bag. Every menu is also dumped to text and checked for stray codes. Run with
 * {@code -Ptests=play-progress}. Things that work are asserted; what is wrong is printed as {@code [P1 BUG]} lines
 * and collected in build/play/P1-dump.txt, so a run always finishes and shows everything.
 */
public class PlayProgressTest implements FabricClientGameTest {
	private static final Pattern STRAY = Pattern.compile("&[0-9a-fk-or]|\u00a7|\u2014|\\bnull\\b|%s|\\$\\{|NaN|Infinity|\\{\\}");
	private static final Path OUT = Path.of("C:/Users/Gathe/Desktop/CivilCraft Reimagined/build/play");
	private static final List<String> NOTES = new ArrayList<>();
	private static final List<String> CHAT = new ArrayList<>();
	private static int bugs;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("play-progress")) return;
		TestClient.quiet(context);
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) {
				synchronized (CHAT) {
					CHAT.add(message.getString());
				}
			}
		});
		gatesOn();
		long mark = System.nanoTime();
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(false)).create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamemode survival @a");
			note("started");
			int cap = Config.get().shopDailyCap;
			try {
				step("hub", () -> hub(context, server));
				step("shop", () -> shop(context, server));
				step("sellHandAndRecent", () -> sellHandAndRecent(context, server));
				step("gate", () -> gate(context, server));
				step("research", () -> research(context, server));
				step("mastery", () -> mastery(context, server));
				step("compare", () -> compare(context, server));
				step("craft", () -> craft(context, server));
				step("apple", () -> apple(context, server));
				step("bank", () -> bank(context, server));
				step("orders", () -> orders(context, server));
				step("echest", () -> echest(context, server));
				step("bag", () -> bag(context, server));
			} finally {
				Config.get().shopDailyCap = cap;
			}
		}
		note("chat lines seen: " + CHAT.size());
		synchronized (CHAT) {
			for (String line : CHAT) {
				NOTES.add("chat: " + line);
				if (STRAY.matcher(line).find()) {
					bug("stray text in chat: " + line);
				}
			}
		}
		write();
		System.out.println("[P1] done, " + bugs + " bug lines, " + (System.nanoTime() - mark) / 1_000_000_000L + "s");
	}

	// ------------------------------------------------------------------ plumbing

	private interface Part {
		void run() throws Exception;
	}

	private static void step(String name, Part part) {
		try {
			part.run();
		} catch (Throwable t) {
			bug("section " + name + " stopped with " + t);
			StackTraceElement[] trace = t.getStackTrace();
			for (int i = 0; i < Math.min(6, trace.length); i++) {
				NOTES.add("    at " + trace[i]);
			}
		}
	}

	private static void note(String text) {
		NOTES.add(text);
		System.out.println("[P1] " + text);
	}

	private static void bug(String text) {
		bugs++;
		NOTES.add("BUG " + text);
		System.out.println("[P1 BUG] " + text);
	}

	private static void expect(boolean ok, String text) {
		if (ok) {
			note("ok: " + text);
		} else {
			bug(text);
		}
	}

	private static void write() {
		try {
			Files.createDirectories(OUT);
			Files.write(OUT.resolve("P1-dump.txt"), NOTES, StandardCharsets.UTF_8);
		} catch (Exception e) {
			System.out.println("[P1] could not write the dump: " + e);
		}
	}

	/** Gear is held back from admins, creative players and test runs. A test run sets that last flag, which this puts back. */
	private static void gatesOn() {
		try {
			Field flag = Gate.class.getDeclaredField("UNDER_TEST");
			Field unsafeField = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");
			unsafeField.setAccessible(true);
			sun.misc.Unsafe unsafe = (sun.misc.Unsafe) unsafeField.get(null);
			unsafe.putBoolean(unsafe.staticFieldBase(flag), unsafe.staticFieldOffset(flag), false);
			flag.setAccessible(true);
			note("gates switched on for the test, UNDER_TEST=" + flag.getBoolean(null));
		} catch (Exception e) {
			note("could not switch the gates on: " + e);
		}
	}

	private static <T> T onServer(TestServerContext server, java.util.function.Function<ServerPlayer, T> work) {
		Object[] box = new Object[1];
		server.runOnServer(s -> box[0] = work.apply(s.getPlayerList().getPlayers().getFirst()));
		@SuppressWarnings("unchecked")
		T value = (T) box[0];
		return value;
	}

	private static void doOnServer(TestServerContext server, java.util.function.Consumer<ServerPlayer> work) {
		server.runOnServer(s -> work.accept(s.getPlayerList().getPlayers().getFirst()));
	}

	private static void admin(TestServerContext server, String command) {
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			s.getPlayerList().op(player.nameAndId());
			try {
				s.getCommands().performPrefixedCommand(player.createCommandSourceStack(), command);
			} finally {
				s.getPlayerList().deop(player.nameAndId());
			}
			note("admin command " + command + " ran, admin again: " + com.civilcraft.core.Perms.isAdmin(player));
		});
	}

	private static void shot(ClientGameTestContext context, String name) {
		context.takeScreenshot("p1-" + name);
	}

	private static void as(ClientGameTestContext context, TestServerContext server, String command) {
		server.runCommand("execute as @a run " + command);
		context.waitTicks(10);
	}

	private static void close(ClientGameTestContext context) {
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(6);
	}

	private static boolean screenOpen(ClientGameTestContext context) {
		return context.computeOnClient(client -> client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>);
	}

	private static String screenTitle(ClientGameTestContext context) {
		return context.computeOnClient(client -> client.gui.screen() == null ? "(no screen)" : client.gui.screen().getTitle().getString());
	}

	private static int menuSize(ClientGameTestContext context) {
		return context.computeOnClient(client -> client.player.containerMenu.slots.size() - 36);
	}

	/** Every named stack of the open menu with its tooltip, written down and checked for text that should not be there. */
	private static List<String> dump(ClientGameTestContext context, String label) {
		List<String> lines = context.computeOnClient(client -> {
			List<String> out = new ArrayList<>();
			int size = client.player.containerMenu.slots.size() - 36;
			out.add("=== " + label + " | title: " + client.gui.screen().getTitle().getString() + " | slots " + size);
			for (int i = 0; i < size; i++) {
				ItemStack stack = client.player.containerMenu.slots.get(i).getItem();
				if (stack.isEmpty()) {
					continue;
				}
				List<Component> tip = stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL);
				StringBuilder text = new StringBuilder("[" + i + "] x" + stack.getCount());
				for (Component line : tip) {
					text.append(" | ").append(line.getString());
				}
				out.add(text.toString());
			}
			return out;
		});
		for (String line : lines) {
			NOTES.add(line);
			if (STRAY.matcher(line).find()) {
				bug(label + ": stray text in " + line);
			}
		}
		return lines;
	}

	private static String slotText(List<String> dump, int slot) {
		for (String line : dump) {
			if (line.startsWith("[" + slot + "] ")) {
				return line;
			}
		}
		return null;
	}

	private static int findSlot(List<String> dump, String needle) {
		for (String line : dump) {
			if (line.startsWith("[") && line.contains(needle)) {
				return Integer.parseInt(line.substring(1, line.indexOf(']')));
			}
		}
		return -1;
	}

	private static void hover(ClientGameTestContext context, int rows, int slot) {
		int[] at = context.computeOnClient(client -> {
			int scale = client.getWindow().getGuiScale();
			int left = (client.getWindow().getGuiScaledWidth() - 176) / 2;
			int top = (client.getWindow().getGuiScaledHeight() - (114 + rows * 18)) / 2;
			return new int[] {(left + 8 + slot % 9 * 18 + 8) * scale, (top + 18 + slot / 9 * 18 + 8) * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(8);
	}

	private static void click(ClientGameTestContext context, int slot, int button, ContainerInput input) {
		context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId, slot, button, input, client.player));
		context.waitTicks(8);
	}

	private static void left(ClientGameTestContext context, int slot) {
		click(context, slot, 0, ContainerInput.PICKUP);
	}

	private static void right(ClientGameTestContext context, int slot) {
		click(context, slot, 1, ContainerInput.PICKUP);
	}

	private static void shiftLeft(ClientGameTestContext context, int slot) {
		click(context, slot, 0, ContainerInput.QUICK_MOVE);
	}

	private static void shiftRight(ClientGameTestContext context, int slot) {
		click(context, slot, 1, ContainerInput.QUICK_MOVE);
	}

	private static void dropKey(ClientGameTestContext context, int slot) {
		click(context, slot, 0, ContainerInput.THROW);
	}

	/** The menu slot of an inventory slot, under a menu of {@code size} slots. */
	private static int invIndex(int size, int invSlot) {
		return size + (invSlot >= 9 ? invSlot - 9 : invSlot + 27);
	}

	private static long digits(String text) {
		String only = text.replaceAll("[^0-9]", "");
		return only.isEmpty() ? -1 : Long.parseLong(only);
	}

	/** The number after {@code key} in a tooltip line, commas and suffixes ignored. */
	private static long after(String line, String key) {
		int at = line.indexOf(key);
		if (at < 0) {
			return -1;
		}
		String rest = line.substring(at + key.length()).trim();
		StringBuilder number = new StringBuilder();
		for (char c : rest.toCharArray()) {
			if (Character.isDigit(c) || c == ',') {
				number.append(c);
			} else if (number.length() > 0) {
				break;
			}
		}
		return number.length() == 0 ? -1 : Long.parseLong(number.toString().replace(",", ""));
	}

	/** The coins a "Sold ... for N coins (T tax)" line paid after tax. */
	private static long expected0(String chat) {
		java.util.regex.Matcher m = Pattern.compile("for ([0-9,]+) coins(?: \\(([0-9,]+) tax\\))?").matcher(chat);
		if (!m.find()) {
			return -1;
		}
		return Long.parseLong(m.group(1).replace(",", "")) - (m.group(2) == null ? 0 : Long.parseLong(m.group(2).replace(",", "")));
	}

	private static long purse(TestServerContext server) {
		return onServer(server, player -> Coins.purse(player.getUUID()));
	}

	private static int carried(TestServerContext server, String id) {
		return onServer(server, player -> {
			int count = 0;
			for (int slot = 0; slot < 36; slot++) {
				if (id.equals(CustomItems.idOf(player.getInventory().getItem(slot)))) {
					count += player.getInventory().getItem(slot).getCount();
				}
			}
			return count;
		});
	}

	private static int chatMark() {
		synchronized (CHAT) {
			return CHAT.size();
		}
	}

	private static String chatSince(int mark) {
		synchronized (CHAT) {
			return String.join(" / ", CHAT.subList(Math.min(mark, CHAT.size()), CHAT.size()));
		}
	}

	private static void clearInventory(TestServerContext server) {
		doOnServer(server, player -> {
			player.getInventory().clearContent();
			player.getInventory().setSelectedSlot(0);
		});
	}

	// ------------------------------------------------------------------ /cc and the hub

	private void hub(ClientGameTestContext context, TestServerContext server) {
		note("player is admin: " + onServer(server, com.civilcraft.core.Perms::isAdmin) + ", creative: " + onServer(server, ServerPlayer::isCreative));
		as(context, server, "cc");
		expect(screenOpen(context), "/cc opens a menu");
		shot(context, "hub");
		List<String> lines = dump(context, "hub");
		expect(lines.size() > 8, "the hub lists its entries, " + (lines.size() - 1) + " found");
		// A tooltip on a few of the entries, and every entry opened once to see it does something.
		int shown = 0;
		for (String line : lines) {
			if (!line.startsWith("[") || shown >= 3) {
				continue;
			}
			hover(context, menuSize(context) / 9, Integer.parseInt(line.substring(1, line.indexOf(']'))));
			if (shown++ == 1) {
				shot(context, "hub-hover");
			}
		}
		int size = menuSize(context);
		int empties = 0;
		for (int slot = 0; slot < size; slot++) {
			if (slotText(lines, slot) == null) {
				empties++;
			}
		}
		note("hub has " + size + " slots, " + empties + " without an entry");
		close(context);
		as(context, server, "cc");
		close(context);
	}

	// ------------------------------------------------------------------ /shop

	private int pickedSlot;
	private String pickedName;
	private long pickedBuy;
	private long pickedSell;
	private int pickedPer;
	private String pickedId;

	private void shop(ClientGameTestContext context, TestServerContext server) {
		clearInventory(server);
		doOnServer(server, player -> Coins.give(player.getUUID(), 200_000, Reason.ADMIN, "test purse"));
		as(context, server, "shop");
		expect(screenOpen(context), "/shop opens the market menu");
		shot(context, "market");
		dump(context, "market");
		close(context);

		// Per shelf: the first good the stores buy and the first one this player may buy, among the first 28 of the shelf.
		Object[] pick = onServer(server, player -> {
			Object[] out = {null, -1, null, null, -1, null};
			for (ShopCatalog.Category category : ShopCatalog.Category.values()) {
				int index = 0;
				for (Entry entry : ShopCatalog.in(category)) {
					if (!CustomItems.exists(entry.id())) {
						continue;
					}
					if (index < 28 && out[0] == null && entry.bought() && entry.per() == 1 && Shop.sellPrice(entry.id()) > 0
						&& CustomItems.resolve(entry.id(), 1).getMaxStackSize() >= 16 && !ShopCatalog.isBlock(entry.id())) {
						out[0] = entry.id();
						out[1] = index;
						out[2] = category.key();
					}
					if (index < 28 && out[3] == null && entry.sold() && com.civilcraft.economy.shop.ItemDiscovery.lock(player, entry.id()) == null) {
						out[3] = entry.id();
						out[4] = index;
						out[5] = category.key();
					}
					index++;
				}
			}
			return out;
		});
		pickedId = (String) pick[0];
		expect(pickedId != null, "there is a bought good in the first page of a shelf: " + pickedId + " on " + pick[2]);
		String buyId = (String) pick[3];
		note("first good this new player may buy: " + buyId + " on " + pick[5]);
		if (buyId != null) {
			int bi = (Integer) pick[4];
			String shelf = (String) pick[5];
			as(context, server, "shop " + shelf);
			int slot = (1 + bi / 7) * 9 + 1 + bi % 7;
			List<String> shelfLines = dump(context, "shelf " + shelf);
			String line = slotText(shelfLines, slot);
			long price = after(line == null ? "" : line, "Buy");
			long before0 = purse(server);
			int n0 = carried(server, buyId);
			left(context, slot);
			expect(carried(server, buyId) == n0 + 1 && before0 - purse(server) == price, "left click buys one " + buyId + " for the shown " + price + " (spent " + (before0 - purse(server)) + ")");
			shot(context, "shop-buy-open-good");
			close(context);
		}
		if (pickedId == null) {
			return;
		}
		int index = (Integer) pick[1];
		pickedSlot = (1 + index / 7) * 9 + 1 + index % 7;
		doOnServer(server, player -> player.getInventory().setItem(0, CustomItems.resolve(pickedId, CustomItems.resolve(pickedId, 1).getMaxStackSize())));
		as(context, server, "shop " + pick[2]);
		shot(context, "shop-shelf");
		List<String> lines = dump(context, "shop shelf " + pick[2]);
		String text = slotText(lines, pickedSlot);
		note("picked " + pickedId + " at slot " + pickedSlot + ": " + text);
		expect(text != null, "the chosen good sits where the layout says");
		if (text == null) {
			close(context);
			return;
		}
		pickedSell = after(text, "Sells for");
		pickedName = CustomItems.resolve(pickedId, 1).getHoverName().getString();
		expect(text.contains(pickedName), "the slot is named " + pickedName);
		expect(pickedSell > 0, "tooltip shows a sell price " + pickedSell);
		expect(text.contains("Sold today"), "the tooltip tells the daily limit");
		hover(context, 6, pickedSlot);
		shot(context, "shop-tooltip");
		int stack = CustomItems.resolve(pickedId, 1).getMaxStackSize();
		long purse;
		int before;

		// Right click sells one, less the tax.
		int taxRate = Taxes.rate(Taxes.Kind.SHOP_SELL);
		note("shop sell tax basis points " + taxRate);
		purse = purse(server);
		before = carried(server, pickedId);
		int mark = chatMark();
		right(context, pickedSlot);
		long gained = purse(server) - purse;
		long tax = onServer(server, player -> Taxes.amount(player.getUUID(), pickedSell, Taxes.Kind.SHOP_SELL));
		expect(carried(server, pickedId) == before - 1 && gained == pickedSell - tax,
			"right click sells 1: gained " + gained + ", shown " + pickedSell + ", tax " + tax + " chat: " + chatSince(mark));
		// Shift right click sells a stack. We hold 1 + 64 - 1 = 64 now, sell a stack.
		purse = purse(server);
		before = carried(server, pickedId);
		shiftRight(context, pickedSlot);
		int sold = before - carried(server, pickedId);
		expect(sold == Math.min(before, stack), "shift right click sells a stack (sold " + sold + " of " + before + ")");
		shot(context, "shop-sold-stack");
		// Buy a stack again and sell past a tiny daily limit with Q.
		long limit = 10;
		Config.get().shopDailyCap = (int) limit;
		doOnServer(server, player -> player.getInventory().setItem(1, CustomItems.resolve(pickedId, stack)));
		before = carried(server, pickedId);
		long soldBefore = after(dump(context, "shop all after cap change").stream().filter(l -> l.startsWith("[" + pickedSlot + "] ")).findFirst().orElse(""), "Sold today");
		note("sold today before the cap test: " + soldBefore + ", carrying " + before);
		purse = purse(server);
		int mark3 = chatMark();
		dropKey(context, pickedSlot);
		gained = purse(server) - purse;
		note("Q sale said: " + chatSince(mark3));
		if (chatSince(mark3).contains("Order done")) {
			gained = (long) expected0(chatSince(mark3));
		}
		long full = Math.max(0, Math.min(before, limit - soldBefore));
		long expected = pickedSell * full + pickedSell * (before - full) * Config.get().shopOverCapPercent / 100;
		long expectedTax = onServer(server, player -> Taxes.amount(player.getUUID(), expected, Taxes.Kind.SHOP_SELL));
		expect(carried(server, pickedId) == 0 && gained == expected - expectedTax,
			"Q sells every one past the daily limit at the reduced rate: gained " + gained + ", expected " + (expected - expectedTax) + " (gross " + expected + ", " + before + " items, limit " + limit + ")");
		List<String> after = dump(context, "shop all past the cap");
		note("after the cap: " + slotText(after, pickedSlot));
		hover(context, 6, pickedSlot);
		shot(context, "shop-past-cap");
		// With nothing left, the right click must say so and take nothing.
		int mark2 = chatMark();
		right(context, pickedSlot);
		note("selling with none carried says: " + chatSince(mark2));
		expect(chatSince(mark2).toLowerCase().contains("no plain"), "selling none says you carry none");
		close(context);
		Config.get().shopDailyCap = 3_200;
	}

	private void sellHandAndRecent(ClientGameTestContext context, TestServerContext server) {
		if (pickedId == null) {
			return;
		}
		Config.get().shopDailyCap = 3_200;
		// A fresh day for the player so the limit is not the thing under test here.
		clearInventory(server);
		doOnServer(server, player -> player.getInventory().setItem(0, CustomItems.resolve(pickedId, 20)));
		long purse = purse(server);
		int mark = chatMark();
		as(context, server, "sell hand");
		long gained = purse(server) - purse;
		note("sell hand: " + chatSince(mark) + " | purse +" + gained);
		expect(carried(server, pickedId) == 0 && gained > 0, "/sell hand sells the held stack and pays");
		long lastPaid = gained;
		// Sell something else too, so recent sales has two lines.
		doOnServer(server, player -> player.getInventory().setItem(0, CustomItems.resolve(pickedId, 5)));
		as(context, server, "sell hand");
		// Holding nothing.
		mark = chatMark();
		as(context, server, "sell hand");
		note("sell hand with an empty hand says: " + chatSince(mark));
		expect(!chatSince(mark).isEmpty(), "/sell hand with nothing held explains itself");
		// A renamed stack is refused.
		doOnServer(server, player -> {
			ItemStack renamed = CustomItems.resolve(pickedId, 3);
			renamed.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Mine"));
			player.getInventory().setItem(0, renamed);
		});
		mark = chatMark();
		as(context, server, "sell hand");
		note("sell hand with a renamed stack says: " + chatSince(mark));
		expect(carried(server, pickedId) == 3, "a renamed stack is not sold");
		clearInventory(server);

		as(context, server, "sell recent");
		expect(screenOpen(context), "/sell recent opens");
		shot(context, "recent");
		List<String> lines = dump(context, "recent sales");
		close(context);
		as(context, server, "sell");
		shot(context, "sell-crate");
		dump(context, "sell crate");
		close(context);

		// Take the newest sale back: coins out, items in, the daily count down.
		long soldToday = onServer(server, player -> Shop.soldToday(player.getUUID(), pickedId));
		long before = purse(server);
		as(context, server, "sell recent");
		int slot = findSlot(lines, "Click to take back");
		note("take back slot " + slot);
		if (slot < 0) {
			bug("recent sales shows no sale to take back after two sales");
			close(context);
			return;
		}
		int mark4 = chatMark();
		left(context, slot);
		note("take back said: " + chatSince(mark4));
		shot(context, "recent-taken-back");
		int back = carried(server, pickedId);
		long spent = before - purse(server);
		long soldAfter = onServer(server, player -> Shop.soldToday(player.getUUID(), pickedId));
		boolean order = chatSince(mark4).contains("work order");
		expect(order || back == 5 && spent > 0, "take back returns the 5 and costs coins (items " + back + ", coins " + spent + ")");
		expect(order || soldAfter == soldToday - 5, "take back lowers the daily count: " + soldToday + " to " + soldAfter);
		dump(context, "recent sales after take back");
		close(context);
		// Taking it back with a full inventory must refuse and keep the entry.
		note("sell all confirm: ");
		doOnServer(server, player -> player.getInventory().setItem(3, CustomItems.resolve(pickedId, 10)));
		as(context, server, "sell all");
		if (screenOpen(context)) {
			shot(context, "sell-all-confirm");
			dump(context, "sell all confirm");
			close(context);
		}
		note("last sale paid " + lastPaid);
	}

	// ------------------------------------------------------------------ an item held back by research and skill

	private String gatedId;
	private String gatedNode;

	private void gate(ClientGameTestContext context, TestServerContext server) {
		clearInventory(server);
		String[] chosen = onServer(server, player -> {
			CustomItem best = null;
			for (CustomItem item : CustomItems.all()) {
				if (item.kind() != ItemKind.SWORD || item.tier() < 2 || item.stats().get(Stat.DAMAGE) <= 0) {
					continue;
				}
				Gate.Need need = Gate.needOf(item);
				if (need.node() == null || need.level() <= 0) {
					continue;
				}
				boolean click = item.abilities().stream().anyMatch(a -> a.trigger().isClick());
				if (click && (best == null || item.tier() < best.tier())) {
					best = item;
				}
			}
			return best == null ? new String[] {null, null} : new String[] {best.id(), Gate.needOf(best).node().id()};
		});
		gatedId = chosen[0];
		gatedNode = chosen[1];
		expect(gatedId != null, "there is a click-ability sword that asks for research and a level: " + gatedId + " via " + gatedNode);
		if (gatedId == null) {
			return;
		}
		boolean applies = onServer(server, Gate::applies);
		expect(applies, "the gate applies to this player (admin " + onServer(server, com.civilcraft.core.Perms::isAdmin) + ")");
		Skill skill = onServer(server, player -> Gate.needOf(CustomItems.find(gatedId)).skill());
		int level = onServer(server, player -> Gate.needOf(CustomItems.find(gatedId)).level());
		note("gated sword needs node " + gatedNode + " and " + skill + " " + level);

		double[] bare = new double[2];
		doOnServer(server, player -> {
			bare[0] = PlayerStats.get(player, Stat.STRENGTH);
			player.getInventory().setItem(0, CustomItems.stack(gatedId, 1));
			player.getInventory().setSelectedSlot(0);
			PlayerStats.invalidate(player);
			bare[1] = PlayerStats.get(player, Stat.STRENGTH);
		});
		context.waitTicks(5);
		// State A: neither the research nor the level.
		String whyA = onServer(server, player -> Gate.why(player, player.getMainHandItem()));
		double damageA = onServer(server, player -> {
			PlayerStats.invalidate(player);
			return PlayerStats.get(player, Stat.STRENGTH);
		});
		boolean firedA = onServer(server, player -> Abilities.fire(player, clickTrigger(), AbilityContext.NONE));
		expect(whyA != null, "without research and level the sword is held back: " + whyA);
		expect(damageA == bare[0], "held back, the sword adds no damage (" + bare[0] + " bare, " + damageA + " holding it)");
		expect(!firedA, "held back, its click ability does not fire");
		openInventory(context, "gate-a-locked");

		// State B: research done, level missing.
		admin(server, "cca research unlock Player0 " + gatedNode);
		context.waitTicks(5);
		String whyB = onServer(server, player -> Gate.why(player, player.getMainHandItem()));
		expect(whyB != null && whyB.contains(skill.displayName), "with the research but not the level it still asks for the skill: " + whyB);
		double damageB = onServer(server, player -> {
			PlayerStats.invalidate(player);
			return PlayerStats.get(player, Stat.STRENGTH);
		});
		// The node itself gives a stat, so the sword is judged against the same player with an empty hand.
		double emptyB = onServer(server, player -> {
			ItemStack held = player.getMainHandItem().copy();
			player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			PlayerStats.invalidate(player);
			double strength = PlayerStats.get(player, Stat.STRENGTH);
			player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, held);
			PlayerStats.invalidate(player);
			return strength;
		});
		expect(damageB == emptyB, "with research alone the sword still adds nothing (" + damageB + " holding it, " + emptyB + " without)");
		openInventory(context, "gate-b-level");

		// State C: both.
		doOnServer(server, player -> Skills.setLevel(player, skill, level));
		context.waitTicks(5);
		String whyC = onServer(server, player -> Gate.why(player, player.getMainHandItem()));
		double damageC = onServer(server, player -> {
			PlayerStats.invalidate(player);
			return PlayerStats.get(player, Stat.STRENGTH);
		});
		doOnServer(server, player -> com.civilcraft.stats.Mana.current(player));
		boolean firedC = onServer(server, player -> Abilities.fire(player, clickTrigger(), AbilityContext.NONE));
		expect(whyC == null, "with research and level the sword is free: " + whyC);
		expect(damageC > bare[0], "and adds its damage (" + bare[0] + " to " + damageC + ")");
		note("click ability fired with both: " + firedC + " (a handler that needs a target may say no)");
		double cooldown = onServer(server, player -> {
			CustomItem item = CustomItems.find(gatedId);
			double left = 0;
			for (Ability ability : item.abilities()) {
				left = Math.max(left, Abilities.cooldownLeft(player, item, ability));
			}
			return left;
		});
		note("cooldown running after the cast: " + cooldown);
		openInventory(context, "gate-c-open");
	}

	private Trigger clickTrigger() {
		CustomItem item = CustomItems.find(gatedId);
		for (Ability ability : item.abilities()) {
			if (ability.trigger().isClick()) {
				return ability.trigger();
			}
		}
		return Trigger.RIGHT_CLICK;
	}

	/** The pack screen with the pointer on the held sword, for its tooltip. */
	private void openInventory(ClientGameTestContext context, String name) {
		context.getInput().pressKey(InputConstants.KEY_E);
		context.waitTicks(8);
		int[] at = context.computeOnClient(client -> {
			int scale = client.getWindow().getGuiScale();
			int left = (client.getWindow().getGuiScaledWidth() - 176) / 2;
			int top = (client.getWindow().getGuiScaledHeight() - 166) / 2;
			return new int[] {(left + 8 + 8) * scale, (top + 142 + 8) * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(8);
		shot(context, name);
		List<String> tip = context.computeOnClient(client -> {
			List<String> out = new ArrayList<>();
			ItemStack stack = client.player.getInventory().getItem(0);
			for (Component line : stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL)) {
				out.add(line.getString());
			}
			return out;
		});
		NOTES.add("=== tooltip " + name + ": " + String.join(" | ", tip));
		for (String line : tip) {
			if (STRAY.matcher(line).find()) {
				bug(name + ": stray text in tooltip line " + line);
			}
		}
		close(context);
	}

	// ------------------------------------------------------------------ research: hand in, unlock by menu and by command

	private void research(ClientGameTestContext context, TestServerContext server) {
		clearInventory(server);
		as(context, server, "research");
		expect(screenOpen(context), "/research opens");
		shot(context, "research");
		List<String> lines = dump(context, "research tree");
		hover(context, 6, 10);
		shot(context, "research-first-node");
		close(context);

		// Hand in: one first node that uses something up, by the tray, as UpdateTest does, but also checks the lines.
		String[] found = new String[2];
		int[] at = new int[3];
		doOnServer(server, player -> {
			for (ResearchNode node : Research.upNext(player)) {
				for (int i = 0; i < node.requirements().size() && found[0] == null; i++) {
					ResearchNode.Req req = node.requirements().get(i);
					if (HandIns.takes(req)) {
						found[0] = node.id();
						found[1] = req.itemId();
						at[0] = i;
						at[1] = Research.need(player, req);
					}
				}
			}
			if (found[0] == null) {
				return;
			}
			int give = Math.min(at[1], CustomItems.resolve(found[1], 1).getMaxStackSize());
			player.getInventory().setItem(4, CustomItems.resolve(found[1], give));
			at[2] = 4;
			ResearchMenu.openNode(player, ResearchTree.get(found[0]));
		});
		expect(found[0] != null, "a first node takes hand-ins: " + found[0] + " wants " + found[1] + " x" + at[1]);
		if (found[0] == null) {
			return;
		}
		context.waitTicks(10);
		shot(context, "research-node");
		List<String> node = dump(context, "research node " + found[0]);
		int size = menuSize(context);
		left(context, invIndex(size, at[2]));
		shot(context, "research-tray");
		dump(context, "research node tray");
		int confirm = findSlot(node, "Hand in");
		note("hand-in confirm slot guess " + confirm + " (UpdateTest used 34)");
		left(context, 34);
		shot(context, "research-handed-in");
		int onFile = onServer(server, player -> {
			ResearchNode n = ResearchTree.get(found[0]);
			return HandIns.onFile(player, n, n.requirements().get(at[0]));
		});
		expect(onFile > 0, "handing the tray in puts " + onFile + " on file");
		dump(context, "research node after hand in");
		close(context);

		// The gate part unlocked the trunk on its way, so the tree starts over.
		admin(server, "cca research reset Player0");
		context.waitTicks(5);
		// Unlock by the menu: give everything the first trunk node asks for, then shift click it.
		String trunk = onServer(server, player -> {
			ResearchNode first = ResearchTree.byBranch(com.civilcraft.research.ResearchBranch.TRUNK).getFirst();
			for (ResearchNode.Req req : first.requirements()) {
				int need = Research.need(player, req);
				while (need > 0) {
					ItemStack stack = CustomItems.resolve(req.itemId(), Math.min(need, CustomItems.resolve(req.itemId(), 1).getMaxStackSize()));
					need -= stack.getCount();
					player.getInventory().add(stack);
				}
			}
			Coins.give(player.getUUID(), Research.coins(player, first) + 10, Reason.ADMIN, "test");
			return first.id();
		});
		boolean was = onServer(server, player -> Research.unlocked(player, trunk));
		as(context, server, "research");
		shot(context, "research-ready");
		dump(context, "research tree ready");
		shiftLeft(context, 10);
		shot(context, "research-after-shift-click");
		boolean now = onServer(server, player -> Research.unlocked(player, trunk));
		note("first trunk node " + trunk + " unlocked before " + was + " after shift click " + now + " chat: " + chatSince(Math.max(0, chatMark() - 3)));
		expect(!was && now, "shift click on a ready node researches it by the menu");
		dump(context, "research tree after");
		close(context);

		// A node by the admin command, with prerequisites.
		admin(server, "cca research unlock Player0 all");
		context.waitTicks(5);
		expect(onServer(server, player -> Research.unlocked(player, gatedNode == null ? trunk : gatedNode)), "cca research unlock all unlocks nodes");
		admin(server, "cca research reset Player0");
		context.waitTicks(5);
		expect(!onServer(server, player -> Research.unlocked(player, trunk)), "cca research reset takes them away again");
		admin(server, "cca research unlock Player0 nothing_here");
		admin(server, "cca research unlock Player0 all");
		context.waitTicks(5);
	}

	// ------------------------------------------------------------------ a kill that gives weapon mastery

	private void mastery(ClientGameTestContext context, TestServerContext server) {
		clearInventory(server);
		String sword = onServer(server, player -> {
			for (CustomItem item : CustomItems.all()) {
				if (item.kind() == ItemKind.SWORD && item.tier() == 0 && item.stats().get(Stat.DAMAGE) > 0) {
					return item.id();
				}
			}
			return null;
		});
		expect(sword != null, "a tier 0 sword exists for the mastery kill: " + sword);
		if (sword == null) {
			return;
		}
		String[] kind = new String[1];
		double[] xp = new double[2];
		doOnServer(server, player -> {
			player.getInventory().setItem(0, CustomItems.stack(sword, 1));
			player.getInventory().setSelectedSlot(0);
			PlayerStats.invalidate(player);
			WeaponType type = WeaponType.of(player.getMainHandItem());
			kind[0] = type == null ? null : type.displayName;
			xp[0] = type == null ? -1 : Mastery.xp(player, type);
		});
		expect(kind[0] != null, "the sword has a weapon type: " + kind[0]);
		as(context, server, "mastery");
		shot(context, "mastery-before");
		dump(context, "mastery before");
		close(context);
		doOnServer(server, player -> {
			Zombie zombie = EntityTypes.ZOMBIE.spawn(player.level(), player.blockPosition().offset(2, 0, 0), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			if (zombie != null) {
				zombie.setTarget(player);
				zombie.setHealth(1.0f);
			}
		});
		context.waitTicks(5);
		for (int swing = 0; swing < 30; swing++) {
			boolean dead = onServer(server, player -> {
				var zombies = player.level().getEntitiesOfClass(Zombie.class, player.getBoundingBox().inflate(6));
				if (zombies.isEmpty()) {
					return true;
				}
				Zombie zombie = zombies.getFirst();
				player.teleportTo(zombie.getX() - 1.2, zombie.getY(), zombie.getZ());
				player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, zombie.position().add(0, 1, 0));
				player.attack(zombie);
				return !zombie.isAlive();
			});
			context.waitTicks(12);
			if (dead) {
				break;
			}
		}
		double gained = onServer(server, player -> {
			WeaponType type = WeaponType.of(player.getMainHandItem());
			return type == null ? -1 : Mastery.xp(player, type) - xp[0];
		});
		note("mastery xp gained from the kill: " + gained + " chat: " + chatSince(Math.max(0, chatMark() - 4)));
		expect(gained > 0, "a kill with the sword gives mastery xp (" + gained + ")");
		as(context, server, "mastery");
		shot(context, "mastery-after");
		dump(context, "mastery after");
		hover(context, menuSize(context) / 9, 10);
		close(context);
	}

	// ------------------------------------------------------------------ /compare and /upgrades

	private void compare(ClientGameTestContext context, TestServerContext server) {
		clearInventory(server);
		String[] pair = onServer(server, player -> {
			List<String> ids = new ArrayList<>();
			for (CustomItem item : CustomItems.all()) {
				if (item.kind() == ItemKind.SWORD && item.stats().get(Stat.DAMAGE) > 0 && !item.abilities().isEmpty()) {
					ids.add(item.id());
				}
			}
			ids.sort(java.util.Comparator.comparingInt((String id) -> CustomItems.find(id).tier()));
			return new String[] {ids.getFirst(), ids.get(ids.size() / 2)};
		});
		doOnServer(server, player -> {
			player.getInventory().setItem(0, CustomItems.stack(pair[0], 1));
			player.getInventory().setItem(1, CustomItems.stack(pair[1], 1));
			player.getInventory().setSelectedSlot(0);
			player.setItemInHand(InteractionHand.OFF_HAND, CustomItems.stack(pair[1], 1));
		});
		note("compare " + pair[0] + " against " + pair[1]);
		as(context, server, "compare");
		expect(screenOpen(context), "/compare opens");
		shot(context, "compare-stats");
		List<String> stats = dump(context, "compare stats");
		hover(context, 6, 18);
		shot(context, "compare-hover");
		// The abilities tab.
		left(context, 5);
		shot(context, "compare-abilities");
		dump(context, "compare abilities");
		left(context, 3);
		// Pick from the pack: slot 1 goes to the side marked as next.
		left(context, invIndex(54, 1));
		shot(context, "compare-picked");
		dump(context, "compare after picking a pack item");
		left(context, 49 + 0);
		close(context);
		as(context, server, "cmp");
		close(context);

		// /upgrades with a weapon in hand and again with it gone.
		as(context, server, "upgrades");
		expect(screenOpen(context), "/upgrades opens");
		shot(context, "upgrades-hand");
		List<String> up = dump(context, "upgrades hand");
		// The pickers are on row 1, the steps on row 3.
		for (int slot : new int[] {11, 12, 13, 14, 15}) {
			left(context, slot);
			dump(context, "upgrades picker " + slot);
			if (slot == 12) {
				shot(context, "upgrades-head");
			}
		}
		int step = findSlot(dump(context, "upgrades after pickers"), "How to get it");
		note("first step slot " + step);
		left(context, 10);
		int stepSlot = findSlot(dump(context, "upgrades hand again"), "Click for its item page");
		if (stepSlot >= 0) {
			hover(context, 5, stepSlot);
			shot(context, "upgrades-step");
			left(context, stepSlot);
			shot(context, "upgrades-step-opened");
			note("step click opened: " + screenTitle(context));
			dump(context, "upgrades step page");
		}
		close(context);
		close(context);
		doOnServer(server, player -> {
			player.getInventory().clearContent();
			player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		});
		as(context, server, "upgrades");
		shot(context, "upgrades-empty");
		dump(context, "upgrades with nothing in hand");
		close(context);
		as(context, server, "compare");
		shot(context, "compare-empty");
		dump(context, "compare with nothing");
		close(context);
		note("upgrades slots: " + up.size());
	}

	// ------------------------------------------------------------------ /craft: a custom recipe and a vanilla one

	private void craft(ClientGameTestContext context, TestServerContext server) {
		clearInventory(server);
		admin(server, "cca research unlock Player0 all");
		context.waitTicks(3);
		// A shapeless custom recipe at the grid with one to three kinds of ingredient.
		Object[] recipe = onServer(server, player -> {
			for (Recipe each : Recipes.all()) {
				if (each.station() != Station.GRID || each.ingredients().isEmpty() || each.ingredients().size() > 3 || !shapeless(each)) {
					continue;
				}
				if (!CustomItems.exists(each.result()) || !com.civilcraft.items.Gates.open(player, each)) {
					continue;
				}
				boolean fits = true;
				for (Recipe.Ingredient ingredient : each.ingredients()) {
					fits &= ingredient.count() <= 64 && CustomItems.exists(ingredient.id());
				}
				if (fits && each.resultCount() >= 1) {
					return new Object[] {each.result(), each.ingredients()};
				}
			}
			return new Object[] {null, null};
		});
		String result = (String) recipe[0];
		expect(result != null, "a shapeless grid recipe exists for the craft test: " + result);
		if (result != null) {
			@SuppressWarnings("unchecked")
			List<Recipe.Ingredient> ingredients = (List<Recipe.Ingredient>) recipe[1];
			doOnServer(server, player -> {
				for (int i = 0; i < ingredients.size(); i++) {
					player.getInventory().setItem(i, CustomItems.resolve(ingredients.get(i).id(), ingredients.get(i).count()));
				}
			});
			as(context, server, "craft");
			expect(screenOpen(context), "/craft opens the grid");
			shot(context, "craft-empty");
			dump(context, "craft empty");
			int[] grid = {10, 11, 12, 19, 20, 21, 28, 29, 30};
			int size = menuSize(context);
			for (int i = 0; i < ingredients.size(); i++) {
				left(context, invIndex(size, i));
				left(context, grid[i]);
			}
			shot(context, "craft-custom-ready");
			List<String> ready = dump(context, "craft custom ready");
			note("craft result slot: " + slotText(ready, 25));
			int before = carried(server, CustomItems.canonical(result));
			left(context, 25);
			left(context, invIndex(size, 20));
			shot(context, "craft-custom-done");
			int after = carried(server, CustomItems.canonical(result));
			expect(after > before, "crafting the custom recipe " + result + " gives it (" + before + " to " + after + ")");
			close(context);
		}
		clearInventory(server);
		doOnServer(server, player -> player.getInventory().setItem(0, new ItemStack(Items.OAK_PLANKS, 8)));
		as(context, server, "craft");
		int size = menuSize(context);
		left(context, invIndex(size, 0));
		right(context, 10);
		right(context, 19);
		shot(context, "craft-vanilla-ready");
		dump(context, "craft vanilla ready");
		left(context, 25);
		shot(context, "craft-vanilla-cursor");
		left(context, invIndex(size, 20));
		int sticks = onServer(server, player -> {
			int count = 0;
			for (int slot = 0; slot < 36; slot++) {
				if (player.getInventory().getItem(slot).is(Items.STICK)) {
					count += player.getInventory().getItem(slot).getCount();
				}
			}
			return count;
		});
		expect(sticks == 4, "two planks in the grid craft 4 sticks, found " + sticks);
		close(context);
		int leftover = onServer(server, player -> {
			int count = 0;
			for (int slot = 0; slot < 36; slot++) {
				if (player.getInventory().getItem(slot).is(Items.OAK_PLANKS)) {
					count += player.getInventory().getItem(slot).getCount();
				}
			}
			return count;
		});
		expect(leftover == 6, "closing /craft leaves the 6 planks that were not used, found " + leftover);
	}

	private static boolean shapeless(Recipe recipe) {
		try {
			Field rows = Recipe.class.getDeclaredField("rows");
			rows.setAccessible(true);
			return rows.get(recipe) == null;
		} catch (Exception e) {
			return false;
		}
	}

	// ------------------------------------------------------------------ eating a golden apple

	private void apple(ClientGameTestContext context, TestServerContext server) {
		clearInventory(server);
		doOnServer(server, player -> {
			player.getInventory().setItem(0, new ItemStack(Items.GOLDEN_APPLE, 3));
			player.getInventory().setSelectedSlot(0);
			player.setHealth(player.getMaxHealth() * 0.3f);
		});
		context.waitTicks(5);
		double[] hp = new double[3];
		doOnServer(server, player -> {
			hp[0] = Vitals.hp(player);
			hp[1] = Vitals.maxHp(player);
		});
		context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(50);
		context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(5);
		doOnServer(server, player -> hp[2] = Vitals.hp(player));
		double share = (hp[2] - hp[0]) / hp[1];
		note("golden apple: hp " + hp[0] + " to " + hp[2] + " of " + hp[1] + " share " + share);
		int left = onServer(server, player -> player.getInventory().getItem(0).getCount());
		expect(left == 2, "one golden apple was eaten, " + left + " left");
		expect(share > 0.22 && share < 0.34, "a golden apple heals about a quarter of max health: " + share);
		shot(context, "golden-apple");
		context.getInput().pressKey(InputConstants.KEY_E);
		context.waitTicks(8);
		int[] at = context.computeOnClient(client -> {
			int scale = client.getWindow().getGuiScale();
			int leftEdge = (client.getWindow().getGuiScaledWidth() - 176) / 2;
			int top = (client.getWindow().getGuiScaledHeight() - 166) / 2;
			return new int[] {(leftEdge + 8 + 8) * scale, (top + 142 + 8) * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(8);
		shot(context, "golden-apple-tooltip");
		List<String> tip = context.computeOnClient(client -> {
			List<String> out = new ArrayList<>();
			for (Component line : client.player.getInventory().getItem(0).getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL)) {
				out.add(line.getString());
			}
			return out;
		});
		NOTES.add("=== tooltip golden apple: " + String.join(" | ", tip));
		expect(String.join(" ", tip).toLowerCase().contains("heal"), "the golden apple tooltip speaks of healing");
		close(context);
	}

	// ------------------------------------------------------------------ /bank

	private void bank(ClientGameTestContext context, TestServerContext server) {
		doOnServer(server, player -> {
			long have = Coins.purse(player.getUUID());
			if (have < 5_000) {
				Coins.give(player.getUUID(), 5_000 - have, Reason.ADMIN, "test");
			}
		});
		as(context, server, "bank");
		expect(screenOpen(context), "/bank opens");
		shot(context, "bank");
		dump(context, "bank normal");
		long purse = purse(server);
		long bank = onServer(server, player -> Coins.bank(player.getUUID()));
		left(context, 20);
		long purse2 = purse(server);
		long bank2 = onServer(server, player -> Coins.bank(player.getUUID()));
		note("deposit all by the button: purse " + purse + " to " + purse2 + ", bank " + bank + " to " + bank2);
		expect(purse2 < purse && bank2 - bank == purse - purse2, "Deposit All moves coins from purse to bank");
		shot(context, "bank-deposited");
		left(context, 23);
		long purse3 = purse(server);
		expect(purse3 > purse2, "Withdraw 25% pays coins out (purse " + purse2 + " to " + purse3 + ")");
		dump(context, "bank after withdraw");
		for (int tab : new int[] {1, 2, 3}) {
			close(context);
			as(context, server, tab == 1 ? "bank savings" : tab == 2 ? "bank loans" : "bank credit");
			shot(context, "bank-tab-" + tab);
			dump(context, "bank tab " + tab);
		}
		close(context);
		int mark = chatMark();
		long before = purse(server);
		as(context, server, "bank deposit 1k");
		as(context, server, "bank withdraw 400");
		note("bank commands said: " + chatSince(mark));
		expect(purse(server) == before - 1000 + 400, "bank deposit 1k and withdraw 400 net -600 (" + (purse(server) - before) + ")");
		mark = chatMark();
		as(context, server, "bank withdraw 999m");
		as(context, server, "bank deposit abc");
		as(context, server, "bank deposit 0");
		as(context, server, "bank info");
		note("bank bad input said: " + chatSince(mark));
		as(context, server, "bank deposit all");
		as(context, server, "withdraw all");
	}

	// ------------------------------------------------------------------ /orders

	private void orders(ClientGameTestContext context, TestServerContext server) {
		as(context, server, "orders");
		expect(screenOpen(context), "/orders opens");
		shot(context, "orders");
		List<String> lines = dump(context, "orders");
		expect(findSlot(lines, "Progress") > 0, "orders show progress lines");
		hover(context, 5, 10);
		shot(context, "orders-hover");
		int swap = findSlot(lines, "Swap this order");
		note("swap slot " + swap);
		if (swap >= 0) {
			left(context, swap);
			shot(context, "orders-swap-confirm");
			dump(context, "orders swap confirm");
		}
		close(context);
		close(context);
		for (String alias : new String[] {"quests", "daily"}) {
			as(context, server, alias);
			expect(screenOpen(context), "/" + alias + " opens the orders too");
			close(context);
		}
	}

	// ------------------------------------------------------------------ /backpack

	private void echest(ClientGameTestContext context, TestServerContext server) {
		clearInventory(server);
		doOnServer(server, player -> player.getInventory().setItem(2, new ItemStack(Items.DIAMOND, 7)));
		as(context, server, "backpack");
		expect(screenOpen(context), "/backpack opens");
		shot(context, "echest");
		dump(context, "echest page 1");
		int size = menuSize(context);
		left(context, invIndex(size, 2));
		left(context, 9);
		shot(context, "echest-put");
		close(context);
		int inInv = onServer(server, player -> player.getInventory().countItem(Items.DIAMOND));
		expect(inInv == 0, "putting the diamonds in the ender chest takes them from the pack, " + inInv + " left");
		as(context, server, "bp");
		shot(context, "echest-reopened");
		List<String> lines = dump(context, "echest reopened");
		expect(slotText(lines, 9) != null && slotText(lines, 9).contains("Diamond"), "the diamonds are still there after closing and reopening");
		left(context, 9);
		left(context, invIndex(size, 5));
		shot(context, "echest-taken");
		close(context);
		inInv = onServer(server, player -> player.getInventory().countItem(Items.DIAMOND));
		expect(inInv == 7, "taking them out gives all 7 back, " + inInv);
		// Page 2 costs coins; look at its confirm text.
		as(context, server, "echest");
		int mark = chatMark();
		left(context, 1);
		shot(context, "echest-unlock-confirm");
		dump(context, "echest unlock confirm");
		close(context);
		close(context);
		note("echest unlock said: " + chatSince(mark));
	}

	// ------------------------------------------------------------------ /bag

	private void bag(ClientGameTestContext context, TestServerContext server) {
		clearInventory(server);
		String relic = onServer(server, player -> {
			for (CustomItem item : CustomItems.all()) {
				if (item.kind() == ItemKind.RELIC) {
					return item.id();
				}
			}
			return null;
		});
		expect(relic != null, "a relic exists: " + relic);
		if (relic == null) {
			return;
		}
		doOnServer(server, player -> player.getInventory().setItem(3, CustomItems.stack(relic, 1)));
		as(context, server, "bag");
		expect(screenOpen(context), "/bag opens");
		shot(context, "bag-empty");
		List<String> lines = dump(context, "bag");
		int size = menuSize(context);
		left(context, invIndex(size, 3));
		shot(context, "bag-put");
		boolean gone = onServer(server, player -> CustomItems.idOf(player.getInventory().getItem(3)) == null);
		expect(gone, "clicking the relic in the pack puts it in the bag");
		List<String> after = dump(context, "bag with relic");
		int slot = findSlot(after, "Click to take out");
		expect(slot >= 0, "the bag lists the relic with a take out line");
		if (slot >= 0) {
			hover(context, size / 9, slot);
			shot(context, "bag-hover");
			left(context, slot);
			int back = carried(server, relic);
			expect(back == 1, "clicking it in the bag takes it out again");
		}
		close(context);
		note("bag first dump had " + lines.size() + " lines");
		doOnServer(server, player -> player.getInventory().setItem(3, CustomItems.stack(relic, 1)));
		as(context, server, "accessories");
		close(context);
	}
}
