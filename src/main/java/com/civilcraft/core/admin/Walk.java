package com.civilcraft.core.admin;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import eu.pb4.sgui.api.SguiUtils;
import eu.pb4.sgui.api.gui.GuiLike;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * Builds one command by clicking. It starts at the panel of a group and goes down the command tree from there. A
 * word is chosen from buttons and a value is asked for in the way that suits it. Once the command is complete it
 * runs and the panel comes back with what was said.
 *
 * <p>The line is always the command as it would be typed, without the slash. After each value the whole line is read
 * again by the game's own parser, so the walk can never end up somewhere a typed command would not.
 */
final class Walk {
	/** How many ways of typing a command one button lists. */
	private static final int FORMS = 4;
	/** Longer lines are broken, so the box under the cursor stays narrow. */
	private static final int WIDTH = 46;

	private final ServerPlayer player;
	/** The panel of the group. Results go there. So does the player after a text prompt. */
	private Panel home;

	private Walk(ServerPlayer player) {
		this.player = player;
	}

	/** Opens the panel of a group, such as {@code cca coins}. */
	static void open(ServerPlayer player, String line, CommandNode<SuggestionContext> group, Icon heading) {
		Walk walk = new Walk(player);
		walk.home = walk.panel(line, group, walk.options(group), heading);
		walk.home.open();
	}

	private CommandDispatcher<SuggestionContext> dispatcher() {
		return Admin.dispatcher(player);
	}

	/** Made afresh each time, so a player who stops being an admin stops seeing admin commands. */
	private SuggestionContext source() {
		return new ServerPlayerSuggestionContext(player);
	}

	private List<CommandNode<SuggestionContext>> options(CommandNode<SuggestionContext> node) {
		return Tree.options(node, source());
	}

	private Panel panel(String line, CommandNode<SuggestionContext> node, List<CommandNode<SuggestionContext>> options, Icon heading) {
		List<Board.Button> buttons = new ArrayList<>();
		if (node.getCommand() != null) {
			Icon run = Icon.of(Items.LEVER).name(options.isEmpty() ? "&aRun" : "&aRun now").lore("&8/" + Words.plain(line));
			buttons.add(new Board.Button(run.lore("", options.isEmpty() ? "&eClick to run" : "&eClick to run it as it stands"), () -> finish(line)));
		}
		for (CommandNode<SuggestionContext> option : options) {
			buttons.add(new Board.Button(button(line, option), () -> take(line, option)));
		}
		return new Panel(player, line, heading, buttons);
	}

	/** The button for one thing that can follow the line, with the commands it leads to under it. */
	private Icon button(String line, CommandNode<SuggestionContext> option) {
		Icon icon;
		if (option instanceof ArgumentCommandNode<SuggestionContext, ?> argument) {
			ArgKind kind = ArgKind.of(argument.getType());
			boolean picked = kind == ArgKind.PLAYER || kind == ArgKind.BOOLEAN;
			icon = Icon.of(kind.item()).name((picked ? "&eChoose " : "&eEnter ") + Words.plain(label(argument)));
		} else {
			icon = Icon.of(Verb.of(option.getName()).item()).name((asks(option) ? "&c" : "&e") + Words.plain(Words.title(option.getName())));
		}
		List<String> forms = Tree.forms(dispatcher(), source(), line, option);
		for (String form : forms.subList(0, Math.min(forms.size(), FORMS))) {
			icon.lore("&8/" + Words.plain(form));
		}
		if (forms.size() > FORMS) {
			icon.lore("&8and " + (forms.size() - FORMS) + " more");
		}
		if (asks(option)) {
			icon.lore("&7It asks before it runs.");
		}
		// The player should know which click runs a command there and then.
		return icon.lore("", Tree.runsAtOnce(option, source()) ? "&eClick to run" : "&eClick to continue");
	}

	/** Whether a button is for a word that ends or removes something. Such a command is shown in full before it runs. */
	private static boolean asks(CommandNode<SuggestionContext> option) {
		return !(option instanceof ArgumentCommandNode) && Verb.destructive(option.getName());
	}

	/** Goes on from the point the line has reached: runs it, asks for the one thing that can follow or shows the choices. */
	private void visit(String line, CommandNode<SuggestionContext> node) {
		List<CommandNode<SuggestionContext>> options = options(node);
		boolean complete = node.getCommand() != null;
		if (options.isEmpty() && complete) {
			finish(line);
		} else if (options.isEmpty()) {
			Txt.send(player, "&cNothing you may use follows /" + Words.plain(line) + ".");
			home.show();
		} else if (options.size() == 1 && !complete && node.getRedirect() == null) {
			// Only one way on, so there is nothing to choose. A node that points elsewhere is left to a click: two that point at each other would never end.
			take(line, options.getFirst());
		} else {
			show(panel(line, node, options, Icon.of(Items.PAPER).name("&f/" + Words.plain(line)).lore("&7Choose what comes next")));
		}
	}

	/** Takes one of the things that can follow the line: a word is added as it is, a value is asked for. */
	private void take(String line, CommandNode<SuggestionContext> option) {
		if (option instanceof ArgumentCommandNode<SuggestionContext, ?> argument) {
			ask(line, argument);
		} else {
			visit(Tree.join(line, option.getName()), option);
		}
	}

	private void ask(String line, ArgumentCommandNode<SuggestionContext, ?> argument) {
		switch (ArgKind.of(argument.getType())) {
			case PLAYER -> askPlayer(line, argument);
			case BOOLEAN -> askBoolean(line, argument);
			case NUMBER -> prompt(line, argument, "", false);
			case TEXT -> askText(line, argument);
		}
	}

	/** The players online as heads. Typing is there for someone who is offline. */
	private void askPlayer(String line, ArgumentCommandNode<SuggestionContext, ?> argument) {
		List<Picker.Choice> online = new ArrayList<>();
		for (ServerPlayer other : player.level().getServer().getPlayerList().getPlayers()) {
			String name = other.getGameProfile().name();
			ItemStack head = new ItemStack(Items.PLAYER_HEAD);
			head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(other.getGameProfile()));
			online.add(new Picker.Choice(name, Icon.of(head).name("&f" + name).lore("&eClick to choose")));
		}
		online.sort(Comparator.comparing(Picker.Choice::value, String.CASE_INSENSITIVE_ORDER));
		show(picker(line, argument, online));
	}

	private void askBoolean(String line, ArgumentCommandNode<SuggestionContext, ?> argument) {
		show(new Board(player, "&8Choose " + Words.plain(argument.getName()), asking(line, argument), List.of(
			new Board.Button(Icon.of(Items.DYE.lime()).name("&aTrue"), () -> enter(line, argument, "true", false)),
			new Board.Button(Icon.of(Items.DYE.red()).name("&cFalse"), () -> enter(line, argument, "false", false)))));
	}

	/** What the command suggests for this value as a list. The text prompt comes at once when it suggests nothing. */
	private void askText(String line, ArgumentCommandNode<SuggestionContext, ?> argument) {
		List<Picker.Choice> offered = new ArrayList<>();
		for (Suggestion suggestion : Tree.suggestions(dispatcher(), source(), line, argument)) {
			Icon icon = Icon.of(Items.PAPER).name("&f" + Words.plain(suggestion.getText()));
			if (suggestion.getTooltip() != null) {
				icon.lore("&7" + Words.plain(suggestion.getTooltip().getString()));
			}
			offered.add(new Picker.Choice(suggestion.getText(), icon.lore("&eClick to choose")));
		}
		if (offered.isEmpty()) {
			prompt(line, argument, "", false);
		} else {
			show(picker(line, argument, offered));
		}
	}

	private Picker picker(String line, ArgumentCommandNode<SuggestionContext, ?> argument, List<Picker.Choice> choices) {
		return new Picker(player, "&8Choose " + Words.plain(argument.getName()), asking(line, argument), choices,
			value -> enter(line, argument, value, false), () -> prompt(line, argument, "", false));
	}

	/** The heading of a screen that asks for a value: the value's name and where it goes in the command. */
	private static Icon asking(String line, ArgumentCommandNode<SuggestionContext, ?> argument) {
		return Icon.of(Items.PAPER).name("&f" + Words.plain(label(argument))).lore("&8/" + Words.plain(Tree.join(line, argument.getUsageText())));
	}

	/** The name of a value, with its limits when it is a number: "tier (1 to 5)". */
	private static String label(ArgumentCommandNode<SuggestionContext, ?> argument) {
		String range = ArgKind.range(argument.getType());
		return range.isEmpty() ? argument.getName() : argument.getName() + " (" + range + ")";
	}

	/** The anvil. A title in red means the last value was turned down. Confirming an empty box goes back to the group. */
	private void prompt(String line, ArgumentCommandNode<SuggestionContext, ?> argument, String initial, boolean again) {
		TextInput.ask(player, (again ? "&4" : "&8") + Words.plain(label(argument)), initial, text -> {
			if (text.isBlank()) {
				home.show();
			} else {
				enter(line, argument, text, true);
			}
		});
	}

	/**
	 * Adds a value to the line and goes on from wherever the line then ends. A value the command does not take is
	 * turned down with Brigadier's own reason. A typed one is asked for again. One that was picked sends the player
	 * back to the group.
	 */
	private void enter(String line, ArgumentCommandNode<SuggestionContext, ?> argument, String value, boolean typed) {
		String longer = Tree.join(line, Tree.fit(argument.getType(), value));
		List<CommandNode<SuggestionContext>> path;
		try {
			path = Tree.read(dispatcher(), source(), longer);
		} catch (CommandSyntaxException refused) {
			Txt.send(player, "&c" + Words.plain(refused.getRawMessage().getString()));
			if (typed) {
				prompt(line, argument, value, true);
			} else {
				home.show();
			}
			return;
		}
		visit(longer, path.getLast());
	}

	/** The command is complete. One that ends or removes something is shown in full first and runs only on a yes. */
	private void finish(String line) {
		if (!Verb.destructive(words(line))) {
			run(line);
			return;
		}
		Icon summary = Icon.of(Items.TNT).name("&cRun this command?");
		for (String part : Words.wrap("/" + line, WIDTH)) {
			summary.lore("&f" + Words.plain(part));
		}
		ground();
		long asked = Tasks.tick();
		Confirm.ask(player, Panel.title(line), summary.lore("", "&7It ends or removes something.", "&7It runs as soon as you confirm."), () -> {
			// A yes that comes straight after the question is the tail of a double click on the button before it. Ask again.
			if (Tasks.tick() - asked > Board.SETTLE) {
				run(line);
			} else {
				finish(line);
			}
		});
	}

	/** The fixed words of a line. Values are left out, so a town called Reset does not make a command look dangerous. */
	private List<String> words(String line) {
		try {
			return Tree.literals(Tree.read(dispatcher(), source(), line));
		} catch (CommandSyntaxException unreadable) {
			// Running it will say what is wrong with it.
			return List.of();
		}
	}

	private void run(String line) {
		GuiLike before = SguiUtils.getCurrentGui(player);
		Outcome outcome = Runner.run(player, line);
		// A command may put up a screen of its own. That one stays. The panel keeps the result for when the player comes back to it.
		home.report(outcome, SguiUtils.getCurrentGui(player) == before);
	}

	private void show(Menu next) {
		ground();
		next.open();
	}

	/**
	 * A text prompt leaves no screen behind it. A menu only gets its Back button from the screen it opens over, so
	 * the group's panel goes up again first. Back and Cancel then lead there.
	 */
	private void ground() {
		if (!(SguiUtils.getCurrentGui(player) instanceof Menu)) {
			home.open();
		}
	}
}
