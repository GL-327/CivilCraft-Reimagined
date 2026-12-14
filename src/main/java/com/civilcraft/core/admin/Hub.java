package com.civilcraft.core.admin;

import com.civilcraft.core.gui.Icon;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/**
 * The first screen of the admin tool: a button for each section that holds something the player may use. A section
 * opens onto its groups and a group onto its panel.
 */
final class Hub extends Board {
	/** Longer lines are broken, so the box under the cursor stays narrow. */
	private static final int WIDTH = com.civilcraft.core.text.Wrap.WIDTH;

	private Hub(ServerPlayer player, List<Button> sections) {
		super(player, "&8CivilCraft Admin", Icon.of(Items.BOOK).name("&eCivilCraft Admin")
			.lore("&7Every command under &f/cca&7, by clicking.", "&7The typed commands work as before."), sections);
	}

	/** Reads what follows {@code /cca} in the command tree as it is now, so a command added by any feature is in the hub. */
	static void open(ServerPlayer player) {
		CommandNode<SuggestionContext> root = Admin.dispatcher(player).getRoot().getChild(Admin.ROOT);
		Map<Groups.Section, List<CommandNode<SuggestionContext>>> found = new EnumMap<>(Groups.Section.class);
		for (CommandNode<SuggestionContext> group : Tree.options(root, new ServerPlayerSuggestionContext(player))) {
			// A group is a word. A bare value straight after /cca would have no name to file it under.
			if (group instanceof LiteralCommandNode) {
				found.computeIfAbsent(Groups.of(group.getName()).section(), section -> new ArrayList<>()).add(group);
			}
		}
		List<Button> sections = new ArrayList<>();
		found.forEach((section, groups) -> {
			groups.sort(Comparator.comparingInt((CommandNode<SuggestionContext> group) -> Groups.of(group.getName()).order())
				.thenComparing(CommandNode::getName));
			Icon heading = Icon.of(section.item()).name("&e" + section.title()).lore("&7" + section.about());
			Icon button = heading.copy().lore("");
			String words = String.join(", ", groups.stream().map(CommandNode::getName).toList());
			for (String row : Words.wrap(words, WIDTH)) {
				button.lore("&8" + Words.plain(row));
			}
			sections.add(new Button(button.lore("", "&eClick to open"), () -> openSection(player, section, heading, groups)));
		});
		new Hub(player, sections).open();
	}

	private static void openSection(ServerPlayer player, Groups.Section section, Icon heading, List<CommandNode<SuggestionContext>> groups) {
		List<Button> buttons = new ArrayList<>();
		for (CommandNode<SuggestionContext> group : groups) {
			Groups.Group look = Groups.of(group.getName());
			String line = Tree.join(Admin.ROOT, group.getName());
			Icon about = Icon.of(look.item()).name("&e" + Words.plain(look.title())).lore("&7" + Words.plain(look.about()), "&8/" + Words.plain(line));
			buttons.add(new Button(about.copy().lore("", "&eClick to open"), () -> Walk.open(player, line, group, about)));
		}
		new Board(player, "&8Admin: " + section.title(), heading, buttons).open();
	}

	// The hub is where the tool starts. A menu takes the screen it opens over as the one to go back to. Coming back
	// here from a section would make that section it, so the hub never shows Back.
	@Override
	protected void backButton(int slot) {
	}
}
