package com.civilcraft.core.admin;

import com.civilcraft.core.gui.Confirm;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.ParseContext;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import com.civilcraft.mixin.CommandBoxAccessor;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.SguiUtils;
import eu.pb4.sgui.api.elements.GuiElement;
import eu.pb4.sgui.api.gui.AnvilInputGui;
import eu.pb4.sgui.api.gui.SimpleGui;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/**
 * Works the admin menus on a dedicated server the way an admin would, by clicking ({@code gradlew runGameTest}).
 * The admin here never joins: no feature reacts to them and nobody sees them, but menus open for them and commands
 * run as them. This covers that a menu opens, leads where it should and runs the right command. How a client draws
 * it is left to the client tests.
 */
public class AdminMenuTest {
	/** Ticks between two clicks. The menus drop a click that comes sooner than this as the tail of a double click. */
	private static final int GAP = Board.SETTLE + 2;
	/** Room for the longest of the scripts below. */
	private static final int TICKS = 40 * GAP;
	/** The first words under /cca that the hub has an icon and a section for. */
	private static final List<String> FILED = List.of("ai", "reload", "drius", "underground", "coins", "ledger", "economy", "market", "give",
		"boss", "crisis", "politics", "records", "caravan", "siege", "settlement", "war", "skills", "bounty", "event", "capitol", "miscopy",
		"nemesis", "rift", "season", "station", "thinspot", "vfx");

	@GameTest
	public void onlyAnAdminGetsTheHub(GameTestHelper helper) {
		ServerPlayer guest = player(helper, "test-guest", false);
		type(guest, "cca");
		helper.assertTrue(SguiUtils.getCurrentGui(guest) == null, "A player who is no admin was shown the admin hub");

		ServerPlayer admin = player(helper, "test-admin", true);
		type(admin, "cca");
		helper.assertTrue(SguiUtils.getCurrentGui(admin) instanceof Hub, "/cca did not open the hub for an admin");
		List<String> shown = names(screen(admin));
		for (String section : List.of("Economy", "Politics and settlements", "World", "Players", "System", "Close")) {
			helper.assertTrue(shown.contains(section), "The hub has no " + section + ": " + shown);
		}
		helper.assertTrue(!shown.contains("Back"), "The hub has a Back button and nowhere to go back to");
		admin.closeContainer();
		helper.succeed();
	}

	@GameTest
	public void aPlayerWhoIsNoAdminIsNotOfferedAdminCommands(GameTestHelper helper) {
		ServerPlayer guestPlayer = player(helper, "test-guest", false);
		ServerPlayer adminPlayer = player(helper, "test-admin", true);
		// The tree commands run on, and the one a client is sent for suggestions.
		RootCommandNode<ParseContext> runs = tree(helper.getLevel().getServer().getCommands().parseBox());
		RootCommandNode<SuggestionContext> shown = tree(helper.getLevel().getServer().getCommands().suggestionBox());
		var guest = ParseContext.of(guestPlayer.createCommandSourceStack());
		var admin = ParseContext.of(adminPlayer.createCommandSourceStack());
		System.out.println("[perms] offered to a player: " + runs.getChildren().stream()
			.filter(node -> node.canUse(guest)).map(CommandNode::getName).sorted().toList());
		for (String word : List.of(Admin.ROOT, "customitems", "tester", "invsee", "recipe")) {
			helper.assertTrue(!runs.getChild(word).canUse(guest), "A player who is no admin can run /" + word);
			helper.assertTrue(!shown.getChild(word).canUse(new ServerPlayerSuggestionContext(guestPlayer)), "/" + word + " is shown to a player who is no admin");
			helper.assertTrue(runs.getChild(word).canUse(admin), "An admin cannot run /" + word);
		}
		type(guestPlayer, "cc");
		helper.assertTrue(!names(screen(guestPlayer)).contains("Item Catalog"), "The main menu offers the item catalog to a player");
		type(adminPlayer, "cc");
		helper.assertTrue(names(screen(adminPlayer)).contains("Item Catalog"), "The main menu lost the item catalog for an admin");
		helper.succeed();
	}

	/** The words the hub files under a section are real commands. From each of them every way down ends in something that runs. */
	@GameTest
	public void everyCommandCanBeReached(GameTestHelper helper) {
		ServerPlayer admin = player(helper, "test-admin", true);
		SuggestionContext source = new ServerPlayerSuggestionContext(admin);
		CommandDispatcher<SuggestionContext> dispatcher = Admin.dispatcher(admin);
		CommandNode<SuggestionContext> root = dispatcher.getRoot().getChild(Admin.ROOT);
		helper.assertTrue(root.getCommand() != null, "/cca on its own runs nothing");
		for (String word : FILED) {
			helper.assertTrue(root.getChild(word) != null, "The hub files /cca " + word + ", which is no command");
		}
		List<String> dead = new ArrayList<>();
		int[] ends = {0};
		follow(dispatcher, source, Admin.ROOT, root, dead, ends);
		helper.assertTrue(dead.isEmpty(), "These lead nowhere and do not run: " + dead);
		helper.assertTrue(ends[0] >= FILED.size(), "Only " + ends[0] + " commands were found under /cca");
		helper.succeed();
	}

	private static void follow(CommandDispatcher<SuggestionContext> dispatcher, SuggestionContext source, String line,
		CommandNode<SuggestionContext> node, List<String> dead, int[] ends) {
		List<CommandNode<SuggestionContext>> options = Tree.options(node, source);
		if (node.getCommand() != null) {
			ends[0]++;
		} else if (options.isEmpty()) {
			dead.add(line);
		}
		for (CommandNode<SuggestionContext> option : options) {
			if (option instanceof ArgumentCommandNode<SuggestionContext, ?> argument) {
				// Must name a kind for whatever a feature uses without throwing.
				ArgKind.of(argument.getType());
				ArgKind.range(argument.getType());
			}
			if (Tree.forms(dispatcher, source, line, option).isEmpty()) {
				dead.add(Tree.join(line, option.getUsageText()));
			}
			follow(dispatcher, source, Tree.join(line, option.getUsageText()), option, dead, ends);
		}
	}

	@GameTest(maxTicks = TICKS)
	public void aCommandRunsFromItsPanelAndReportsBack(GameTestHelper helper) {
		ServerPlayer admin = player(helper, "test-admin", true);
		play(helper, admin,
			() -> type(admin, "cca"),
			() -> {
				click(admin, "System");
				expectTitle(admin, "Admin: System");
				// Straight after the screen is drawn a click is taken for the tail of a double click. Nothing happens.
				click(admin, "Reload");
				expectTitle(admin, "Admin: System");
			},
			() -> {
				click(admin, "Reload");
				expectTitle(admin, "/cca reload");
				expect(heading(admin).equals("Reload"), "The panel of a group starts with " + heading(admin) + " in its top bar");
				click(admin, "Run");
				expect(heading(admin).equals("Reload"), "A double click ran the command");
			},
			() -> {
				click(admin, "Run");
				expectTitle(admin, "/cca reload");
				expect(heading(admin).equals("The last command ran"), "After /cca reload the top bar says: " + heading(admin));
				expect(lore(admin).getFirst().equals("/cca reload"), "The result does not start with the command: " + lore(admin));
				expect(lore(admin).size() >= 3 && !lore(admin).get(2).contains("Look in chat"), "What the command said was not kept: " + lore(admin));
			},
			() -> {
				click(admin, "Back");
				expectTitle(admin, "Admin: System");
			},
			() -> {
				click(admin, "Back");
				expectTitle(admin, "CivilCraft Admin");
				expect(!names(screen(admin)).contains("Back"), "Coming back to the hub gave it a Back button");
			});
	}

	@GameTest(maxTicks = TICKS)
	public void aNumberIsAskedForAgainUntilItFits(GameTestHelper helper) {
		ServerPlayer admin = player(helper, "test-admin", true);
		play(helper, admin,
			() -> type(admin, "cca"),
			() -> click(admin, "Politics and settlements"),
			() -> {
				click(admin, "Crisis");
				expectTitle(admin, "/cca crisis");
				List<String> shown = names(screen(admin));
				expect(shown.containsAll(List.of("Start", "Respond", "End", "List")), "The crisis panel shows " + shown);
			},
			() -> {
				click(admin, "Respond");
				expect(screen(admin) instanceof AnvilInputGui, "A number is not asked for with the anvil");
				expect(title(admin).startsWith("index (1 to "), "The anvil does not name the number and its limits: " + title(admin));
			},
			() -> {
				answer(admin, "999");
				expect(screen(admin) instanceof AnvilInputGui, "A number out of range was not asked for again");
				expect(title(admin).startsWith("index (1 to "), "Asking again lost the name of the number: " + title(admin));
			},
			() -> {
				answer(admin, "1");
				expectTitle(admin, "/cca crisis");
				expect(heading(admin).startsWith("The last command"), "After /cca crisis respond 1 the top bar says: " + heading(admin));
				expect(lore(admin).getFirst().equals("/cca crisis respond 1"), "The wrong command ran: " + lore(admin));
			});
	}

	@GameTest(maxTicks = TICKS)
	public void aCommandThatEndsSomethingAsksFirst(GameTestHelper helper) {
		ServerPlayer admin = player(helper, "test-admin", true);
		play(helper, admin,
			() -> type(admin, "cca"),
			() -> click(admin, "Politics and settlements"),
			() -> click(admin, "Crisis"),
			() -> {
				click(admin, "End");
				expect(screen(admin) instanceof Confirm, "/cca crisis end ran without asking");
				click(admin, "Cancel");
				expectTitle(admin, "/cca crisis");
				expect(heading(admin).equals("Crisis"), "Cancel ran the command");
			},
			() -> {
				click(admin, "End");
				// A yes straight after the question is the tail of a double click: the question is asked again.
				click(admin, "Confirm");
				expect(screen(admin) instanceof Confirm, "A double click got past the question");
			},
			() -> {
				click(admin, "Confirm");
				expectTitle(admin, "/cca crisis");
				expect(heading(admin).startsWith("The last command"), "After a yes the top bar says: " + heading(admin));
				expect(lore(admin).getFirst().equals("/cca crisis end"), "The wrong command ran: " + lore(admin));
			});
	}

	@GameTest(maxTicks = TICKS)
	public void valuesArePickedOrTypedOneAfterAnother(GameTestHelper helper) {
		ServerPlayer admin = player(helper, "test-admin", true);
		play(helper, admin,
			() -> type(admin, "cca"),
			() -> click(admin, "Players"),
			() -> {
				click(admin, "Give item");
				expectTitle(admin, "/cca give");
			},
			() -> {
				click(admin, "Choose player");
				expect(screen(admin) instanceof Picker, "A player is not picked from a list");
				expectTitle(admin, "Choose player");
			},
			() -> {
				click(admin, "Type it instead");
				expect(screen(admin) instanceof AnvilInputGui, "Type it instead did not bring the anvil");
			},
			() -> {
				// Nobody of this name is online. The command only finds that out when it runs.
				answer(admin, "test-nobody");
				expect(screen(admin) instanceof Picker, "The items a player can be given are not offered as a list");
				expectTitle(admin, "Choose item");
				List<String> shown = names(screen(admin));
				expect(shown.contains("Search"), "A long list has no search: " + shown);
				expect(shown.contains("Back"), "After a text prompt there is no way back: " + shown);
			},
			() -> {
				screen(admin).click(9, ClickType.MOUSE_LEFT, ContainerInput.PICKUP);
				expect(heading(admin).startsWith("/cca give test-nobody "), "Picking an item led to " + heading(admin));
				List<String> shown = names(screen(admin));
				expect(shown.contains("Run now") && shown.stream().anyMatch(name -> name.startsWith("Enter count")), "A command that can stop here shows " + shown);
			},
			() -> {
				click(admin, names(screen(admin)).stream().filter(name -> name.startsWith("Enter count")).findFirst().orElseThrow());
				expect(screen(admin) instanceof AnvilInputGui, "A count is not asked for with the anvil");
			},
			() -> {
				answer(admin, "999999");
				expect(screen(admin) instanceof AnvilInputGui, "A count out of range was not asked for again");
			},
			() -> {
				answer(admin, "3");
				expectTitle(admin, "/cca give");
				// The command only looks for the player when it runs. Then it objects, which has to come back as a failure.
				expect(heading(admin).equals("The last command failed"), "Giving to nobody: " + heading(admin));
				expect(lore(admin).getFirst().startsWith("/cca give test-nobody ") && lore(admin).getFirst().endsWith(" 3"), "The wrong command ran: " + lore(admin));
			});
	}

	/** Runs the steps one after another, {@link #GAP} ticks apart. The test passes after the last. */
	private static void play(GameTestHelper helper, ServerPlayer player, Runnable... steps) {
		for (int i = 0; i < steps.length; i++) {
			helper.runAfterDelay((long) i * GAP + 1, steps[i]);
		}
		helper.runAfterDelay((long) steps.length * GAP + 1, () -> {
			player.closeContainer();
			helper.succeed();
		});
	}

	@SuppressWarnings("unchecked")
	private static <C> RootCommandNode<C> tree(Object box) {
		return ((CommandDispatcher<C>) ((CommandBoxAccessor) box).civilcraft$dispatcher()).getRoot();
	}

	/** A player with a connection that leads nowhere, who is not put into the world or the list of players. */
	private static ServerPlayer player(GameTestHelper helper, String name, boolean admin) {
		MinecraftServer server = helper.getLevel().getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
			@Override
			public PermissionSet permissions() {
				return admin ? LevelBasedPermissionSet.OWNER : super.permissions();
			}
		};
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		new ServerGamePacketListenerImpl(server, connection, player, cookie);
		return player;
	}

	/** Runs a command the way the game does when the player types it. */
	private static void type(ServerPlayer player, String command) {
		player.level().getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack(), command);
	}

	private static SimpleGui screen(ServerPlayer player) {
		if (SguiUtils.getCurrentGui(player) instanceof SimpleGui gui) {
			return gui;
		}
		throw new IllegalStateException("No menu is open");
	}

	private static String title(ServerPlayer player) {
		// Menu leads a title with the menu before it, as "Parent \u203a Title". The panel art is private-use glyphs in the title. The tests ask for the words alone.
		String text = screen(player).getTitle().getString().replaceAll("[\\uE000-\\uF8FF]", "");
		int crumb = text.lastIndexOf(" \u203a ");
		return crumb < 0 ? text : text.substring(crumb + 3);
	}

	/** The names of everything on a screen that has one. */
	private static List<String> names(SimpleGui gui) {
		List<String> names = new ArrayList<>();
		for (int slot = 0; slot < gui.getVirtualSize(); slot++) {
			GuiElement element = gui.getGuiElement(slot);
			if (element != null && !element.getItemStack().getHoverName().getString().isBlank()) {
				names.add(element.getItemStack().getHoverName().getString());
			}
		}
		return names;
	}

	private static void click(ServerPlayer player, String name) {
		SimpleGui gui = screen(player);
		for (int slot = 0; slot < gui.getVirtualSize(); slot++) {
			GuiElement element = gui.getGuiElement(slot);
			if (element != null && element.getItemStack().getHoverName().getString().equals(name)) {
				gui.click(slot, ClickType.MOUSE_LEFT, ContainerInput.PICKUP);
				return;
			}
		}
		throw new IllegalStateException("No " + name + " on " + gui.getTitle().getString() + ", only " + names(gui));
	}

	/** Types into the anvil and takes the result out of it. */
	private static void answer(ServerPlayer player, String text) {
		if (!(screen(player) instanceof AnvilInputGui anvil)) {
			throw new IllegalStateException("No anvil is open to type " + text + " into");
		}
		anvil.receiveInput(text);
		anvil.click(2, ClickType.MOUSE_LEFT, ContainerInput.PICKUP);
	}

	/** The icon in the middle of the top bar. */
	private static ItemStack top(ServerPlayer player) {
		GuiElement element = screen(player).getGuiElement(4);
		if (element == null) {
			throw new IllegalStateException("Nothing in the middle of the top bar of " + title(player));
		}
		return element.getItemStack();
	}

	private static String heading(ServerPlayer player) {
		return top(player).getHoverName().getString();
	}

	private static List<String> lore(ServerPlayer player) {
		return top(player).getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().stream().map(Component::getString).toList();
	}

	private static void expect(boolean ok, String otherwise) {
		if (!ok) {
			throw new IllegalStateException(otherwise);
		}
	}

	private static void expectTitle(ServerPlayer player, String title) {
		expect(title(player).equals(title), "Expected the screen " + title + " and got " + title(player));
	}
}
