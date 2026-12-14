package com.civilcraft.test;

import com.civilcraft.automation.Minions;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.auction.AuctionHouse;
import com.civilcraft.economy.stocks.Stocks;
import com.civilcraft.items.CustomItems;
import com.civilcraft.politics.TownAccess;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.world.station.Stations;
import com.civilcraft.world.travel.FastTravel;
import com.civilcraft.world.station.Station;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.SguiUtils;
import eu.pb4.sgui.api.gui.AnvilInputGui;
import eu.pb4.sgui.api.gui.SimpleGui;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Government, parties, settlements, minions, spawners, waystones, the minimap, stocks, the auction house and trading, played
 * by one survival player (plus two fake neighbours where a second person is needed). Run with {@code -Ptests=play-town}.
 * What works is asserted and what is wrong is printed as {@code [P3 BUG]}; everything is dumped to build/play/P3-dump.txt.
 */
public class PlayTownTest implements FabricClientGameTest {
	private static final Pattern STRAY = Pattern.compile("&[0-9a-fk-or]|\u00a7|\u2014|\\bnull\\b|%s|\\$\\{|NaN|Infinity|\\{\\}");
	private static final Path OUT = Path.of("C:/Users/Gathe/Desktop/CivilCraft Reimagined/build/play");
	private static final List<String> NOTES = new ArrayList<>();
	private static final List<String> CHAT = new ArrayList<>();
	private static final int FLOOR = -60;
	private static int bugs;
	private static String NAME = "Player";

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!TestClient.selected("play-town")) return;
		TestClient.quiet(context);
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) {
				synchronized (CHAT) {
					CHAT.add(message.getString());
				}
			}
		});
		long mark = System.nanoTime();
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(false)).create()) {
			TestServerContext server = world.getServer();
			world.getConnection().waitForChunksRender();
			server.runCommand("time set noon");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamemode survival @a");
			server.runCommand("effect give @a resistance 99999 255 true");
			doOnServer(server, p -> note("player name " + p.getGameProfile().name()));
			addNeighbours(server);
			step("gov", () -> gov(context, server));
			step("election", () -> election(context, server));
			step("taxes", () -> taxes(context, server));
			step("veto", () -> veto(context, server));
			step("party", () -> party(context, server));
			step("town", () -> town(context, server));
			step("minion", () -> minion(context, server));
			step("spawner", () -> spawner(context, server));
			step("waystone", () -> waystone(context, server));
			step("minimap", () -> minimap(context, server));
			step("stocks", () -> stocks(context, server));
			step("auction", () -> auction(context, server));
			step("trade", () -> trade(context, server));
		}
		synchronized (CHAT) {
			for (String line : CHAT) {
				NOTES.add("chat: " + line);
				if (STRAY.matcher(line).find()) {
					bug("stray text in chat: " + line);
				}
			}
		}
		write();
		System.out.println("[P3] done, " + bugs + " bug lines, " + (System.nanoTime() - mark) / 1_000_000_000L + "s");
	}

	// ------------------------------------------------------------------ plumbing

	private interface Part {
		void run() throws Exception;
	}

	private static void step(String name, Part part) {
		note("---- section " + name);
		try {
			part.run();
		} catch (Throwable t) {
			bug("section " + name + " stopped with " + t);
			StackTraceElement[] trace = t.getStackTrace();
			for (int i = 0; i < Math.min(8, trace.length); i++) {
				NOTES.add("    at " + trace[i]);
			}
		}
	}

	private static void note(String text) {
		NOTES.add(text);
		System.out.println("[P3] " + text);
	}

	private static void bug(String text) {
		bugs++;
		NOTES.add("BUG " + text);
		System.out.println("[P3 BUG] " + text);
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
			Files.write(OUT.resolve("P3-dump.txt"), NOTES, StandardCharsets.UTF_8);
		} catch (Exception e) {
			System.out.println("[P3] could not write the dump: " + e);
		}
	}

	private static int chatMark() {
		synchronized (CHAT) {
			return CHAT.size();
		}
	}

	private static String chatSince(int mark) {
		synchronized (CHAT) {
			return String.join(" // ", CHAT.subList(Math.min(mark, CHAT.size()), CHAT.size()));
		}
	}

	private static ServerPlayer me(net.minecraft.server.MinecraftServer s) {
		ServerPlayer first = s.getPlayerList().getPlayers().getFirst();
		NAME = first.getGameProfile().name();
		return first;
	}

	private static ServerPlayer other(net.minecraft.server.MinecraftServer s, String name) {
		return s.getPlayerList().getPlayers().stream().filter(p -> p.getGameProfile().name().equals(name)).findFirst().orElseThrow();
	}

	private static <T> T onServer(TestServerContext server, java.util.function.Function<ServerPlayer, T> work) {
		Object[] box = new Object[1];
		server.runOnServer(s -> box[0] = work.apply(me(s)));
		@SuppressWarnings("unchecked")
		T value = (T) box[0];
		return value;
	}

	private static void doOnServer(TestServerContext server, java.util.function.Consumer<ServerPlayer> work) {
		server.runOnServer(s -> work.accept(me(s)));
	}

	private static void admin(TestServerContext server, String command) {
		server.runOnServer(s -> {
			ServerPlayer player = me(s);
			s.getPlayerList().op(player.nameAndId());
			try {
				s.getCommands().performPrefixedCommand(player.createCommandSourceStack(), command);
			} finally {
				s.getPlayerList().deop(player.nameAndId());
			}
		});
	}

	private static void addNeighbours(TestServerContext server) {
		server.runOnServer(s -> {
			for (String name : new String[] {"Neighbour", "Rival"}) {
				CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name), false);
				ServerPlayer p = new ServerPlayer(s, s.overworld(), cookie.gameProfile(), cookie.clientInformation());
				Connection connection = new Connection(PacketFlow.SERVERBOUND);
				new EmbeddedChannel(connection);
				s.getPlayerList().placeNewPlayer(connection, p, cookie);
				p.teleportTo(5.5, FLOOR, 5.5);
				TownAccess.seed(p.getUUID(), name, 20, 40);
			}
		});
	}

	private static UUID id(String name) {
		return UUID.nameUUIDFromBytes(name.getBytes());
	}

	private static void shot(ClientGameTestContext context, String name) {
		context.takeScreenshot("p3-" + name);
	}

	private static void as(ClientGameTestContext context, TestServerContext server, String command) {
		server.runCommand("execute as " + NAME + " run " + command);
		context.waitTicks(12);
	}

	private static void close(ClientGameTestContext context) {
		if (context.computeOnClient(client -> client.gui.screen() == null)) {
			return;
		}
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(6);
	}

	private static boolean screenOpen(ClientGameTestContext context) {
		return context.computeOnClient(client -> client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>);
	}

	private static List<String> dump(ClientGameTestContext context, String label) {
		List<String> lines = context.computeOnClient(client -> {
			List<String> out = new ArrayList<>();
			if (client.gui.screen() == null) {
				out.add("=== " + label + " | NO SCREEN OPEN");
				return out;
			}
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
			System.out.println("[P3] " + line);
			if (STRAY.matcher(line).find()) {
				bug(label + ": stray text in " + line);
			}
		}
		if (lines.size() <= 1) {
			bug(label + ": the menu is empty or did not open");
		}
		return lines;
	}

	private static int findSlot(List<String> dump, String needle) {
		for (String line : dump) {
			if (line.startsWith("[")) {
				String[] parts = line.split(" \\| ");
				if (parts.length > 1 && parts[1].startsWith(needle)) {
					return Integer.parseInt(line.substring(1, line.indexOf(']')));
				}
			}
		}
		return -1;
	}

	private static void click(ClientGameTestContext context, int slot, int button, ContainerInput input) {
		context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId, slot, button, input, client.player));
		context.waitTicks(8);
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

	private static void left(ClientGameTestContext context, int slot) {
		click(context, slot, 0, ContainerInput.PICKUP);
	}

	private static void right(ClientGameTestContext context, int slot) {
		click(context, slot, 1, ContainerInput.PICKUP);
	}

	/** Clicks the first slot whose text holds the needle; false and a note when there is none. */
	private static boolean clickNamed(ClientGameTestContext context, List<String> dump, String needle, boolean rightClick) {
		int slot = findSlot(dump, needle);
		if (slot < 0) {
			bug("no slot named " + needle + " in " + dump.get(0));
			return false;
		}
		if (rightClick) {
			right(context, slot);
		} else {
			left(context, slot);
		}
		return true;
	}

	/** Answers a Confirm question with yes. */
	private static void confirm(ClientGameTestContext context, String label) {
		List<String> d = dump(context, label + " question");
		clickNamed(context, d, "Confirm", false);
	}

	private static void answerAnvil(TestServerContext server, String text) {
		server.runOnServer(s -> {
			ServerPlayer p = me(s);
			if (!(SguiUtils.getCurrentGui(p) instanceof AnvilInputGui anvil)) {
				bug("no anvil is open to type " + text + " into, screen is " + SguiUtils.getCurrentGui(p));
				return;
			}
			anvil.receiveInput(text);
			anvil.click(2, ClickType.MOUSE_LEFT, ContainerInput.PICKUP);
		});
	}

	private static void useBlock(TestServerContext server, int x, int y, int z, ItemStack inHand) {
		server.runOnServer(s -> {
			ServerPlayer p = me(s);
			p.setItemInHand(InteractionHand.MAIN_HAND, inHand);
			BlockPos pos = new BlockPos(x, y, z);
			p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
		});
	}

	private static void tp(TestServerContext server, int x, int z) {
		server.runCommand("execute as " + NAME + " run tp @s " + x + " " + FLOOR + " " + z + " 0 20");
	}

	private static long purse(TestServerContext server) {
		return onServer(server, p -> Coins.purse(p.getUUID()));
	}

	private static int itemCount(ServerPlayer p, String id) {
		int n = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (id.equals(CustomItems.idOf(s))) {
				n += s.getCount();
			}
		}
		return n;
	}

	/** Cornerstones in the pack, on the ground and standing as stations. */
	private static String cornerstones(TestServerContext server) {
		return onServer(server, p -> {
			ServerLevel level = p.level();
			int inv = itemCount(p, "settlement_cornerstone");
			int dropped = 0;
			for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(-3000, -64, -3000, 3000, 320, 3000))) {
				if ("settlement_cornerstone".equals(CustomItems.idOf(e.getItem()))) {
					dropped += e.getItem().getCount();
				}
			}
			int standing = 0;
			for (Station st : Stations.all()) {
				if (st.type.contains("cornerstone")) {
					standing++;
				}
			}
			return inv + "|" + dropped + "|" + standing;
		});
	}

	private static int cornerTotal(String state) {
		String[] parts = state.split("\\|");
		return Integer.parseInt(parts[0]) + Integer.parseInt(parts[1]) + Integer.parseInt(parts[2]);
	}

	// ------------------------------------------------------------------ government

	private static void gov(ClientGameTestContext context, TestServerContext server) {
		admin(server, "cca coins set " + NAME + " 400000");
		doOnServer(server, p -> TownAccess.seed(p.getUUID(), "" + NAME + "", 0, 0));
		as(context, server, "gov");
		List<String> d = dump(context, "gov");
		shot(context, "gov-main");
		close(context);
		String[] rooms = {"Taxes and interest", "National Perks", "Public record", "Impeachment", "Court", "Parties", "Crises"};
		for (String room : rooms) {
			as(context, server, "gov");
			d = dump(context, "gov again");
			if (clickNamed(context, d, room, false)) {
				List<String> page = dump(context, "gov page " + room);
				shot(context, "gov-" + room.split(" ")[0].toLowerCase());
				if (room.startsWith("Court") || room.startsWith("Impeach") || room.startsWith("Crisis")) {
					int first = -1;
					for (String line : page) {
						if (line.startsWith("[") && !line.contains("Back") && !line.contains("Close")) {
							first = Integer.parseInt(line.substring(1, line.indexOf(']')));
							if (first > 8) {
								break;
							}
						}
					}
				}
			}
			close(context);
		}
		as(context, server, "vote");
		context.waitTicks(4);
		expect(!context.computeOnClient(client -> client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>), "/vote answers in chat while there is nothing to vote on");
		as(context, server, "party");
		dump(context, "party outside a party");
		close(context);
	}

	private static void election(ClientGameTestContext context, TestServerContext server) {
		note("phase at start: " + TownAccess.phase());
		int mark = chatMark();
		if (!TownAccess.phase().equals("NOMINATION")) {
			admin(server, "cca politics phase nomination");
			context.waitTicks(4);
		}
		as(context, server, "gov");
		List<String> d = dump(context, "gov in nomination");
		clickNamed(context, d, "Nomination", false);
		d = dump(context, "nomination menu, new player");
		shot(context, "nomination-newbie");
		close(context);
		expect(d.stream().anyMatch(l -> l.contains("10 hours of playtime")), "a new player is told what standing needs");

		doOnServer(server, p -> TownAccess.seed(p.getUUID(), "" + NAME + "", 8, 11));
		long before = purse(server);
		as(context, server, "gov");
		d = dump(context, "gov again");
		clickNamed(context, d, "Nomination", false);
		d = dump(context, "nomination menu, eligible");
		shot(context, "nomination-eligible");
		clickNamed(context, d, "Stand for Chair", false);
		confirm(context, "stand for chair");
		context.waitTicks(6);
		close(context);
		expect(TownAccess.candidates() == 1, "filing as the only Chair candidate lists one candidate, saw " + TownAccess.candidates());
		expect(before - purse(server) == 10_000, "the filing fee of 10000 left the purse, purse " + before + " -> " + purse(server));
		as(context, server, "gov");
		d = dump(context, "gov again");
		clickNamed(context, d, "Nomination", false);
		d = dump(context, "nomination menu, after filing");
		clickNamed(context, d, "Stand for Judge", false);
		close(context);
		note("chat while filing: " + chatSince(mark));

		admin(server, "cca politics phase voting");
		context.waitTicks(4);
		as(context, server, "vote");
		d = dump(context, "ballot");
		shot(context, "ballot");
		int slot = findSlot(d, "" + NAME + "");
		if (slot >= 0) {
			left(context, slot);
			d = dump(context, "ballot after click");
		}
		close(context);
		as(context, server, "gov");
		dump(context, "gov while voting");
		shot(context, "gov-voting");
		close(context);
		admin(server, "cca politics phase term");
		context.waitTicks(6);
		note("result: chair=" + TownAccess.chair() + " vice=" + TownAccess.vice() + " judge=" + TownAccess.judge() + " note=" + TownAccess.chairNote());
		expect(id("" + NAME + "") != null && onServer(server, p -> p.getUUID().equals(TownAccess.chair())), "the one candidate won the Chair unopposed");
		expect(TownAccess.vice() == null || !TownAccess.vice().equals(TownAccess.chair()), "the Chair is not also the Vice Chair");
		as(context, server, "gov");
		d = dump(context, "gov as Chair");
		shot(context, "gov-chair");
		close(context);
		note("chat after election: " + chatSince(mark));
	}

	private static void taxes(ClientGameTestContext context, TestServerContext server) {
		int mark = chatMark();
		as(context, server, "gov");
		List<String> d = dump(context, "gov");
		clickNamed(context, d, "Taxes and interest", false);
		d = dump(context, "tax menu");
		shot(context, "taxes");
		int landBefore = TownAccess.rate("LAND");
		clickNamed(context, d, "Land tax", false);
		expect(TownAccess.rate("LAND") == landBefore + 50, "land tax rose by its weekly step, " + landBefore + " -> " + TownAccess.rate("LAND"));
		d = dump(context, "tax menu after land");
		clickNamed(context, d, "Land tax", false);
		expect(TownAccess.rate("LAND") == landBefore + 50, "a second raise inside the week is refused, rate " + TownAccess.rate("LAND"));
		note("chat: " + chatSince(mark));
		int salesBefore = TownAccess.rate("SALES");
		d = dump(context, "tax menu");
		clickNamed(context, d, "Sales tax", true);
		expect(TownAccess.rate("SALES") == salesBefore - 100, "sales tax lowered by right click, " + salesBefore + " -> " + TownAccess.rate("SALES"));
		d = dump(context, "tax menu");
		clickNamed(context, d, "Bank interest", false);
		d = dump(context, "tax menu after interest");
		shot(context, "taxes-after");
		close(context);
		note("land tax per tier-1 claim now " + TownAccess.landDue(1));
		doOnServer(server, p -> com.civilcraft.economy.Treasury.national().collectFrom(p.getUUID(), 300_000, com.civilcraft.economy.Reason.POLITICS, "seed"));
		as(context, server, "gov");
		d = dump(context, "gov");
		clickNamed(context, d, "National Perks", false);
		d = dump(context, "perk menu as Chair");
		shot(context, "perks");
		int mark2 = chatMark();
		for (int n = 0; n < 5; n++) {
			int slot = -1;
			for (String line : d) {
				if (line.startsWith("[") && line.contains("Click to switch on")) {
					slot = Integer.parseInt(line.substring(1, line.indexOf(']')));
					break;
				}
			}
			if (slot < 0) {
				break;
			}
			left(context, slot);
			d = dump(context, "perk menu after switching on #" + (n + 1));
		}
		shot(context, "perks-on");
		close(context);
		note("perk chat: " + chatSince(mark2));
	}

	private static void veto(ClientGameTestContext context, TestServerContext server) {
		int mark = chatMark();
		doOnServer(server, p -> TownAccess.seat(id("Neighbour"), p.getUUID()));
		String problem = onServer(server, p -> TownAccess.setTax(id("Neighbour"), "WEALTH", 40));
		note("Chair (Neighbour) sets wealth tax: " + problem + ", now " + TownAccess.rate("WEALTH"));
		as(context, server, "gov");
		List<String> d = dump(context, "gov as Vice Chair");
		shot(context, "gov-vice");
		if (clickNamed(context, d, "Veto", false)) {
			d = dump(context, "veto menu");
			shot(context, "veto-menu");
			if (clickNamed(context, d, "Wealth", false)) {
				confirm(context, "veto");
			}
		}
		close(context);
		note("chat: " + chatSince(mark));
		expect(TownAccess.rate("WEALTH") == 20, "the veto put the wealth tax back to 20, it is " + TownAccess.rate("WEALTH"));
		int mark3 = chatMark();
		note("Neighbour sets shop tax: " + TownAccess.setTax(id("Neighbour"), "SHOP_SELL", 400));
		as(context, server, "gov");
		d = dump(context, "gov as Vice Chair, second decision");
		if (clickNamed(context, d, "Veto", false)) {
			d = dump(context, "veto menu 2");
			if (clickNamed(context, d, "Shop", false)) {
				confirm(context, "second veto");
			}
		}
		close(context);
		note("second veto chat: " + chatSince(mark3));
		expect(TownAccess.rate("SHOP_SELL") == 400, "a second veto in one term is refused, shop tax " + TownAccess.rate("SHOP_SELL"));
		doOnServer(server, p -> TownAccess.seat(p.getUUID(), null));
	}

	private static void party(ClientGameTestContext context, TestServerContext server) {
		int mark = chatMark();
		admin(server, "cca coins set " + NAME + " 400000");
		tp(server, 800, 800);
		context.waitTicks(20);
		as(context, server, "party");
		List<String> d = dump(context, "party outside");
		shot(context, "party-outside");
		clickNamed(context, d, "Found a party", false);
		context.waitTicks(6);
		note("chat after Found outside the Capitol: " + chatSince(mark));
		close(context);
		tp(server, 0, 0);
		context.waitTicks(20);
		as(context, server, "party");
		d = dump(context, "party at the Capitol");
		clickNamed(context, d, "Found a party", false);
		context.waitTicks(4);
		answerAnvil(server, "Wolves");
		context.waitTicks(10);
		d = dump(context, "party colours");
		shot(context, "party-colours");
		if (clickNamed(context, d, "[Wolves]", false)) {
			context.waitTicks(6);
			d = dump(context, "party founders");
			shot(context, "party-founders");
		}
		close(context);
		String problem = onServer(server, p -> TownAccess.foundParty(p.getUUID(), "Wolves", List.of(id("Neighbour"), id("Rival"))));
		note("party founding through the code path: " + problem);
		expect(problem == null, "three founders can register a party: " + problem);
		note("party: " + onServer(server, p -> TownAccess.partyOf(p.getUUID())));
		as(context, server, "party");
		d = dump(context, "party inside");
		shot(context, "party-inside");
		String don = onServer(server, p -> TownAccess.donate(p.getUUID(), 20_000));
		note("donate: " + don);
		d = dump(context, "party inside");
		clickNamed(context, d, "Party perk", false);
		d = dump(context, "party perk list");
		shot(context, "party-perks");
		if (d.size() > 1) {
			int slot = -1;
			for (String line : d) {
				if (line.startsWith("[") && line.contains("Click to choose")) {
					slot = Integer.parseInt(line.substring(1, line.indexOf(']')));
					break;
				}
			}
			if (slot >= 0) {
				left(context, slot);
			}
		}
		close(context);
		note("party after perk: " + onServer(server, p -> TownAccess.partyOf(p.getUUID())));
		as(context, server, "party");
		d = dump(context, "party after perk");
		clickNamed(context, d, "Leave the party", false);
		confirm(context, "leave party");
		context.waitTicks(6);
		close(context);
		note("party after leaving: " + onServer(server, p -> TownAccess.partyOf(p.getUUID())) + " | chat " + chatSince(mark));
		expect(onServer(server, p -> TownAccess.partyOf(p.getUUID())) == null, "leaving the party leaves it");
	}

	// ------------------------------------------------------------------ settlement

	private static void town(ClientGameTestContext context, TestServerContext server) {
		int mark = chatMark();
		admin(server, "cca coins set " + NAME + " 400000");
		tp(server, 800, 800);
		server.runCommand("execute as " + NAME + " run fill 780 " + (FLOOR - 1) + " 780 820 " + (FLOOR - 1) + " 820 stone");
		context.waitTicks(30);
		note("cornerstones before: " + cornerstones(server));
		useBlock(server, 800, FLOOR - 1, 800, CustomItems.stack("settlement_cornerstone", 1));
		context.waitTicks(10);
		answerAnvil(server, "Ashford");
		context.waitTicks(10);
		Settlement s = onServer(server, p -> Settlements.of(p.getUUID()));
		expect(s != null, "right-clicking a Cornerstone on open ground and naming it founds a settlement; chat: " + chatSince(mark));
		if (s == null) {
			return;
		}
		note("fee paid, purse " + purse(server) + ", cornerstones " + cornerstones(server));
		expect(cornerTotal(cornerstones(server)) == 1, "exactly one Cornerstone after founding: " + cornerstones(server));
		as(context, server, "town");
		List<String> d = dump(context, "town");
		shot(context, "town-main");
		for (String page : new String[] {"Citizens", "Members", "Settings", "Stations", "War", "Treasury", "Appeal", "Trade Goods"}) {
			as(context, server, "town");
			d = dump(context, "town again");
			if (findSlot(d, page) >= 0) {
				clickNamed(context, d, page, false);
				dump(context, "town page " + page);
				shot(context, "town-" + page.split(" ")[0].toLowerCase());
			} else {
				note("no town icon named " + page);
			}
			close(context);
		}
		as(context, server, "town");
		d = dump(context, "town");
		clickNamed(context, d, "Invite a player", false);
		d = dump(context, "invite picker");
		shot(context, "town-invite-picker");
		if (!clickNamed(context, d, "Neighbour", false)) {
			note("no Neighbour in the picker");
		}
		context.waitTicks(6);
		close(context);
		note("invite chat: " + chatSince(mark));
		server.runOnServer(srv -> {
			try {
				srv.getCommands().performPrefixedCommand(other(srv, "Neighbour").createCommandSourceStack(), "town join Ashford");
			} catch (Exception e) {
				bug("Neighbour could not join: " + e);
			}
		});
		context.waitTicks(6);
		expect(onServer(server, p -> Settlements.of(p.getUUID()).members.size()) == 2, "an invited neighbour joins with /town join, members " + onServer(server, p -> Settlements.of(p.getUUID()).members.size()));
		as(context, server, "warp");
		d = dump(context, "warp with a settlement");
		close(context);
		int m1 = chatMark();
		as(context, server, "town deposit 1000");
		as(context, server, "town border");
		as(context, server, "town invite Neighbour");
		as(context, server, "town info");
		note("chat for deposit, border, invite, info: " + chatSince(m1));
		note("treasury after deposit: " + onServer(server, p -> com.civilcraft.settlement.Settlements.treasury(Settlements.of(p.getUUID())).balance()));
		int m2 = chatMark();
		server.runCommand("execute as " + NAME + " run tp @s 804 " + FLOOR + " 804 0 60");
		context.waitTicks(10);
		as(context, server, "town place town_board");
		context.waitTicks(10);
		note("town place town_board chat: " + chatSince(m2));
		shot(context, "town-board-placed");
		BlockPos board = onServer(server, p -> {
			for (Station st : Stations.all()) {
				if (st.type.equals("town_board")) {
					return st.pos;
				}
			}
			return null;
		});
		note("town board station at " + board);
		expect(board != null, "/town place town_board put a Town Board down");
		if (board != null) {
			useBlock(server, board.getX(), board.getY(), board.getZ(), ItemStack.EMPTY);
			context.waitTicks(8);
			dump(context, "town board used");
			close(context);
		}
		as(context, server, "town");
		d = dump(context, "town with a board");
		close(context);

		// Land tax and the grant.
		long due = TownAccess.landDue(1);
		note("land tax now " + due + " per tier");
		String settlementId = onServer(server, p -> Settlements.of(p.getUUID()).id);
		doOnServer(server, p -> com.civilcraft.economy.Treasury.national().collectFrom(p.getUUID(), 100_000, com.civilcraft.economy.Reason.POLITICS, "seed"));
		String grant = onServer(server, p -> TownAccess.grant(p.getUUID(), settlementId, 5_000));
		note("grant by code (the Chair has no menu or command for it): " + grant);
		as(context, server, "gov");
		d = dump(context, "gov Chair row");
		close(context);

		// Relocate and place again.
		as(context, server, "town relocate");
		context.waitTicks(6);
		note("after relocate pick-up: " + cornerstones(server) + " chat " + chatSince(m2));
		expect(cornerTotal(cornerstones(server)) == 1, "exactly one Cornerstone while it is picked up: " + cornerstones(server));
		tp(server, 900, 900);
		server.runCommand("execute as " + NAME + " run fill 880 " + (FLOOR - 1) + " 880 920 " + (FLOOR - 1) + " 920 stone");
		context.waitTicks(30);
		doOnServer(server, p -> {
			for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
				if ("settlement_cornerstone".equals(CustomItems.idOf(p.getInventory().getItem(i)))) {
					p.getInventory().setSelectedSlot(i < 9 ? i : 0);
					if (i >= 9) {
						ItemStack stone = p.getInventory().getItem(i);
						p.getInventory().setItem(0, stone.copy());
						p.getInventory().setItem(i, ItemStack.EMPTY);
					}
					break;
				}
			}
		});
		useBlock(server, 900, FLOOR - 1, 900, onServer(server, p -> p.getMainHandItem()));
		context.waitTicks(10);
		note("after the move: " + cornerstones(server) + " settlement centre " + onServer(server, p -> Settlements.of(p.getUUID()).center));
		expect(cornerTotal(cornerstones(server)) == 1, "exactly one Cornerstone after relocating: " + cornerstones(server));
		expect(onServer(server, p -> !Settlements.of(p.getUUID()).relocating), "the settlement is no longer relocating");

		// Disband.
		as(context, server, "town disband");
		confirm(context, "disband");
		context.waitTicks(10);
		close(context);
		expect(onServer(server, p -> Settlements.of(p.getUUID()) == null), "disbanding ends the settlement");
		expect(cornerTotal(cornerstones(server)) == 1, "exactly one Cornerstone after disbanding: " + cornerstones(server));

		// Found again, pick up for a move, then disband while holding it.
		doOnServer(server, p -> p.getInventory().clearContent());
		useBlock(server, 900, FLOOR - 1, 900, CustomItems.stack("settlement_cornerstone", 1));
		context.waitTicks(10);
		answerAnvil(server, "Brookmere");
		context.waitTicks(10);
		expect(onServer(server, p -> Settlements.of(p.getUUID()) != null), "founding a second time works after a disband; chat " + chatSince(m2));
		as(context, server, "town relocate");
		context.waitTicks(6);
		as(context, server, "town disband");
		confirm(context, "disband while relocating");
		context.waitTicks(10);
		close(context);
		note("after disband while relocating: " + cornerstones(server));
		expect(cornerTotal(cornerstones(server)) == 1, "exactly one Cornerstone after a disband that began while it was picked up: " + cornerstones(server));
	}

	// ------------------------------------------------------------------ machines

	private static void minion(ClientGameTestContext context, TestServerContext server) {
		int mark = chatMark();
		admin(server, "cca coins set " + NAME + " 400000");
		tp(server, 1200, 1200);
		server.runCommand("execute as " + NAME + " run fill 1180 " + (FLOOR - 1) + " 1180 1220 " + (FLOOR - 1) + " 1220 stone");
		context.waitTicks(30);
		doOnServer(server, p -> p.getInventory().clearContent());
		useBlock(server, 1200, FLOOR - 1, 1200, CustomItems.stack("mining_minion", 1));
		context.waitTicks(6);
		note("place chat: " + chatSince(mark));
		String id = onServer(server, p -> {
			for (Station st : Stations.all()) {
				if (st.type.equals("skill_minion")) {
					return st.get("minion");
				}
			}
			return null;
		});
		expect(id != null, "a placed minion stands as a station");
		if (id == null) {
			return;
		}
		BlockPos at = onServer(server, p -> {
			for (Station st : Stations.all()) {
				if (st.type.equals("skill_minion")) {
					return st.pos;
				}
			}
			return null;
		});
		useBlock(server, at.getX(), at.getY(), at.getZ(), ItemStack.EMPTY);
		context.waitTicks(8);
		List<String> d = dump(context, "minion menu");
		shot(context, "minion-new");
		clickNamed(context, d, "Upgrade to Tier II", false);
		context.waitTicks(10);
		d = dump(context, "minion menu after upgrade");
		shot(context, "minion-upgraded");
		close(context);
		expect(onServer(server, p -> Minions.byId(id).tier == 2), "the upgrade took the minion to tier 2");
		// Let it work: three hours.
		doOnServer(server, p -> Minions.byId(id).lastCalcMs -= 3 * 3_600_000L);
		useBlock(server, at.getX(), at.getY(), at.getZ(), ItemStack.EMPTY);
		context.waitTicks(8);
		d = dump(context, "minion menu after three hours");
		shot(context, "minion-worked");
		int mark2 = chatMark();
		clickNamed(context, d, "Collect All", false);
		context.waitTicks(6);
		note("claim chat: " + chatSince(mark2));
		close(context);
		// Work again, then pick up with a full pack.
		doOnServer(server, p -> {
			Minions.byId(id).lastCalcMs -= 3 * 3_600_000L;
			Minions.catchUp(Minions.byId(id), System.currentTimeMillis());
			for (int i = 0; i < 36; i++) {
				p.getInventory().setItem(i, i == p.getInventory().getSelectedSlot() ? ItemStack.EMPTY : new ItemStack(Items.COBBLESTONE, 64));
			}
		});
		int stored = onServer(server, p -> Minions.byId(id).stored.values().stream().mapToInt(Integer::intValue).sum());
		int invBefore = 35 * 64;
		note("stored before pick-up: " + stored);
		useBlock(server, at.getX(), at.getY(), at.getZ(), ItemStack.EMPTY);
		context.waitTicks(8);
		d = dump(context, "minion menu, full pack");
		clickNamed(context, d, "Pick Up Minion", false);
		context.waitTicks(10);
		close(context);
		int[] after = onServer(server, p -> {
			int inv = 0;
			for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
				ItemStack s = p.getInventory().getItem(i);
				if (!"mining_minion".equals(CustomItems.idOf(s))) {
					inv += s.getCount();
				}
			}
			int ground = 0;
			for (ItemEntity e : p.level().getEntitiesOfClass(ItemEntity.class, new AABB(1100, -64, 1100, 1300, 320, 1300))) {
				if (!"mining_minion".equals(CustomItems.idOf(e.getItem()))) {
					ground += e.getItem().getCount();
				}
			}
			return new int[] {inv, ground, itemCount(p, "mining_minion")};
		});
		note("after pick-up with a full pack: pack " + after[0] + " ground " + after[1] + " minions in pack " + after[2] + ", stored was " + stored + ", pack before " + invBefore);
		expect(after[0] + after[1] >= invBefore + stored - 0, "nothing was lost on a pick-up with a full pack (pack+ground " + (after[0] + after[1]) + " vs " + (invBefore + stored) + ")");
		expect(after[2] == 1 || onServer(server, p -> p.level().getEntitiesOfClass(ItemEntity.class, new AABB(1100, -64, 1100, 1300, 320, 1300)).stream().anyMatch(e -> "mining_minion".equals(CustomItems.idOf(e.getItem())))), "the minion itself came back");
		// The very item that was handed back is placed again, to see which tier it comes back as.
		ItemStack[] back = new ItemStack[1];
		doOnServer(server, p -> {
			for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
				if ("mining_minion".equals(CustomItems.idOf(p.getInventory().getItem(i)))) {
					back[0] = p.getInventory().getItem(i).copyWithCount(1);
				}
			}
			for (ItemEntity e : p.level().getEntitiesOfClass(ItemEntity.class, new AABB(1100, -64, 1100, 1300, 320, 1300))) {
				if (back[0] == null && "mining_minion".equals(CustomItems.idOf(e.getItem()))) {
					back[0] = e.getItem().copyWithCount(1);
				}
			}
			p.getInventory().clearContent();
		});
		expect(back[0] != null, "there is a minion item to place again");
		useBlock(server, 1204, FLOOR - 1, 1204, back[0] == null ? CustomItems.stack("mining_minion", 1) : back[0]);
		context.waitTicks(6);
		int tierAgain = onServer(server, p -> {
			int best = 0;
			for (Station st : Stations.all()) {
				if (st.type.equals("skill_minion") && Minions.byId(st.get("minion")) != null) {
					best = Math.max(best, Minions.byId(st.get("minion")).tier);
				}
			}
			return best;
		});
		note("tier of the minion placed again after being upgraded to II and picked up: " + tierAgain);
		expect(tierAgain >= 2, "an upgraded minion keeps its tier when picked up and placed again (it came back as tier " + tierAgain + ")");
	}

	private static void spawner(ClientGameTestContext context, TestServerContext server) {
		int mark = chatMark();
		server.runCommand("time set midnight");
		tp(server, 1300, 1300);
		server.runCommand("execute as " + NAME + " run fill 1280 " + (FLOOR - 1) + " 1280 1320 " + (FLOOR - 1) + " 1320 stone");
		context.waitTicks(30);
		useBlock(server, 1300, FLOOR - 1, 1306, CustomItems.stack("mob_spawner_zombie", 1));
		context.waitTicks(6);
		note("spawner place chat: " + chatSince(mark));
		BlockPos at = onServer(server, p -> {
			for (Station st : Stations.all()) {
				if (st.type.equals("containment_spawner")) {
					return st.pos;
				}
			}
			return null;
		});
		expect(at != null, "a containment spawner stands as a station");
		if (at == null) {
			return;
		}
		useBlock(server, at.getX(), at.getY(), at.getZ(), ItemStack.EMPTY);
		context.waitTicks(8);
		dump(context, "spawner menu");
		shot(context, "spawner-menu");
		close(context);
		List<Mob> seen = new ArrayList<>();
		int count = 0;
		int count2 = 0;
		for (int round = 1; round <= 14; round++) {
			context.waitTicks(100);
			int[] box = new int[1];
			String state = onServer(server, p -> {
				for (Mob m : p.level().getEntitiesOfClass(Mob.class, new AABB(at).inflate(48), m -> m.entityTags().stream().anyMatch(t -> t.startsWith("cc_spawner_")))) {
					if (!seen.contains(m)) {
						seen.add(m);
					}
				}
				box[0] = (int) p.level().getEntitiesOfClass(Mob.class, new AABB(at).inflate(48), m -> m.isAlive() && m.entityTags().stream().anyMatch(t -> t.startsWith("cc_spawner_"))).size();
				return "player " + p.position() + " hp " + p.getHealth() + " alive " + p.isAlive() + " station " + (Stations.at(p.level(), at) != null);
			});
			count = box[0];
			if (round == 4) {
				count2 = count;
			}
			note("spawner probe " + round * 5 + "s: alive tagged mobs " + count + ", " + state);
		}
		for (Mob m : seen) {
			note("a spawner mob: alive=" + m.isAlive() + " removal=" + m.getRemovalReason() + " pos=" + m.position() + " health=" + m.getHealth());
		}
		expect(!seen.isEmpty(), "the spawner makes mobs");
		expect(count2 <= 6, "the spawner holds at six mobs, saw " + count2);
		note("mobs near the spawner at the end: " + count + ". They push the player about, so the count says little by then.");
	}

	private static void waystone(ClientGameTestContext context, TestServerContext server) {
		int mark = chatMark();
		tp(server, 1400, 1400);
		server.runCommand("execute as " + NAME + " run fill 1380 " + (FLOOR - 1) + " 1380 1420 " + (FLOOR - 1) + " 1420 stone");
		context.waitTicks(30);
		useBlock(server, 1400, FLOOR - 1, 1405, CustomItems.stack("field_waystone", 1));
		context.waitTicks(8);
		answerAnvil(server, "Far Camp");
		context.waitTicks(8);
		note("waystone chat: " + chatSince(mark));
		expect(FastTravel.allWaystones().size() == 1, "a Field Waystone placed and named is listed, count " + FastTravel.allWaystones().size());
		shot(context, "waystone");
		as(context, server, "warp");
		List<String> d = dump(context, "warp page 1");
		shot(context, "warp-1");
		int next = findSlot(d, "Next");
		if (next >= 0) {
			left(context, next);
			dump(context, "warp page 2");
			shot(context, "warp-2");
		}
		d = dump(context, "warp");
		close(context);
		as(context, server, "warp");
		d = dump(context, "warp again");
		if (clickNamed(context, d, "Far Camp", false)) {
			context.waitTicks(80);
			Vec3 pos = onServer(server, p -> p.position());
			note("position after warping to Far Camp: " + pos);
			expect(Math.abs(pos.x - 1400) < 30 && Math.abs(pos.z - 1405) < 30, "warping to the waystone puts the player at it, at " + pos);
		}
		close(context);
	}

	private static void minimap(ClientGameTestContext context, TestServerContext server) {
		int mark = chatMark();
		doOnServer(server, p -> p.getInventory().clearContent());
		as(context, server, "minimap");
		as(context, server, "minimap");
		int maps = onServer(server, p -> {
			int n = 0;
			for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
				if (p.getInventory().getItem(i).is(Items.FILLED_MAP)) {
					n++;
				}
			}
			return n;
		});
		note("minimap chat: " + chatSince(mark));
		expect(maps == 1, "asking for the minimap twice leaves one map, found " + maps);
		doOnServer(server, p -> p.getInventory().setSelectedSlot(0));
		context.waitTicks(40);
		shot(context, "minimap-held");
		List<String> held = onServer(server, p -> {
			List<String> out = new ArrayList<>();
			for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
				ItemStack s = p.getInventory().getItem(i);
				if (s.is(Items.FILLED_MAP)) {
					out.add("slot " + i + " " + s.getHoverName().getString());
				}
			}
			return out;
		});
		note("map in pack: " + held);
		note("relog not tried: the singleplayer harness cannot rejoin the same player");
	}

	// ------------------------------------------------------------------ markets

	private static void stocks(ClientGameTestContext context, TestServerContext server) {
		int mark = chatMark();
		admin(server, "cca coins set " + NAME + " 0");
		tp(server, 0, 0);
		as(context, server, "stocks");
		List<String> d = dump(context, "stocks list");
		shot(context, "stocks-list");
		int first = -1;
		for (String line : d) {
			if (line.startsWith("[") && line.contains("&") == false && line.contains("|")) {
				int slot = Integer.parseInt(line.substring(1, line.indexOf(']')));
				if (slot >= 9 && slot < 45) {
					first = slot;
					break;
				}
			}
		}
		if (first < 0) {
			bug("no ticker found in the stocks list");
			return;
		}
		left(context, first);
		d = dump(context, "ticker page");
		shot(context, "stocks-ticker");
		String symbol = onServer(server, p -> "?");
		int shares = findSlot(d, "shares");
		clickNamed(context, d, "1 shares", false);
		context.waitTicks(6);
		dump(context, "after the empty purse click");
		note("empty purse buy chat: " + chatSince(mark));
		close(context);
		long held = onServer(server, p -> {
			long total = 0;
			for (var e : Stocks.positions(p.getUUID()).values()) {
				total += e.shares;
			}
			return total;
		});
		expect(held == 0, "buying with an empty purse is refused, shares held " + held);
		expect(purse(server) == 0, "the empty purse stays at zero, is " + purse(server));
		admin(server, "cca coins set " + NAME + " 100000");
		as(context, server, "stocks");
		d = dump(context, "stocks list");
		left(context, first);
		d = dump(context, "ticker page funded");
		int mark2 = chatMark();
		clickNamed(context, d, "1 shares", false);
		confirm(context, "buy with money");
		context.waitTicks(6);
		note("funded buy chat: " + chatSince(mark2));
		held = onServer(server, p -> {
			long total = 0;
			for (var e : Stocks.positions(p.getUUID()).values()) {
				total += e.shares;
			}
			return total;
		});
		expect(held == 1, "buying one share with money holds one share, held " + held);
		expect(purse(server) < 100000, "the purse paid for the share, purse " + purse(server));
		d = dump(context, "ticker page after buying");
		clickNamed(context, d, "Portfolio", false);
		dump(context, "portfolio");
		shot(context, "stocks-portfolio");
		close(context);
	}

	private static void auction(ClientGameTestContext context, TestServerContext server) {
		int mark = chatMark();
		admin(server, "cca coins set " + NAME + " 100000");
		doOnServer(server, p -> {
			p.getInventory().clearContent();
			p.getInventory().add(new ItemStack(Items.DIAMOND, 3));
		});
		as(context, server, "ah");
		List<String> d = dump(context, "auction house");
		shot(context, "ah-main");
		clickNamed(context, d, "Sell an item", false);
		d = dump(context, "sell setup");
		shot(context, "ah-setup");
		clickNamed(context, d, "Price", false);
		context.waitTicks(4);
		answerAnvil(server, "500");
		context.waitTicks(8);
		d = dump(context, "sell setup after price");
		clickNamed(context, d, "Choose the item", false);
		d = dump(context, "place the item");
		doOnServer(server, p -> p.containerMenu.getSlot(13).set(new ItemStack(Items.DIAMOND, 2)));
		clickNamed(context, d, "List it", false);
		context.waitTicks(8);
		note("listing chat: " + chatSince(mark));
		int active = onServer(server, p -> AuctionHouse.activeCount(p.getUUID()));
		expect(active == 1, "one listing is up, count " + active);
		close(context);
		as(context, server, "ah");
		d = dump(context, "auction house with a listing");
		clickNamed(context, d, "My auctions", false);
		d = dump(context, "my auctions");
		shot(context, "ah-mine");
		clickNamed(context, d, "My listings", false);
		d = dump(context, "my listings");
		int listing = -1;
		for (String line : d) {
			if (line.startsWith("[") && line.contains("Diamond")) {
				listing = Integer.parseInt(line.substring(1, line.indexOf(']')));
				break;
			}
		}
		if (listing >= 0) {
			left(context, listing);
			d = dump(context, "my listing page");
			shot(context, "ah-listing");
			clickNamed(context, d, "Take it down", false);
			context.waitTicks(6);
			d = dump(context, "after take down");
		} else {
			bug("my listing did not show the diamond stack");
		}
		close(context);
		int after = onServer(server, p -> AuctionHouse.activeCount(p.getUUID()));
		expect(after == 0, "cancelling removed the listing, count " + after);
		note("claims after cancel: " + onServer(server, p -> AuctionHouse.claim(p.getUUID()).items));
		note("auction chat: " + chatSince(mark));
	}

	private static void trade(ClientGameTestContext context, TestServerContext server) {
		int mark = chatMark();
		as(context, server, "trade Neighbour");
		context.waitTicks(6);
		server.runOnServer(s -> {
			ServerPlayer n = other(s, "Neighbour");
			try {
				s.getCommands().performPrefixedCommand(n.createCommandSourceStack(), "trade accept");
			} catch (Exception e) {
				bug("Neighbour could not accept: " + e);
			}
		});
		context.waitTicks(12);
		List<String> d = dump(context, "trade screen");
		shot(context, "trade");
		hover(context, 6, 0);
		shot(context, "trade-hover-head");
		close(context);
		note("trade chat: " + chatSince(mark));
		as(context, server, "trade cancel");
	}
}
