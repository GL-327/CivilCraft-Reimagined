package com.civilcraft.core.gui;

import com.civilcraft.assistant.Assistant;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.TabMenu;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * The hub, {@code /cc}. Features add themselves with {@link #add}. Everything is on one screen, a row to a group:
 * the coloured pane at the left of a row says what the row is and the entries follow it in that colour, so nothing
 * has to be looked for behind a tab.
 */
public final class MainMenu extends Menu {
	private record Entry(int order, Function<ServerPlayer, Icon> icon, Consumer<ServerPlayer> open) {
	}

	private record Placed(Icon icon, Consumer<ServerPlayer> open) {
	}

	/**
	 * The rows, top to bottom. An entry goes in the first row that has a word of its name, so a feature needs no row of
	 * its own to be found: a name that matches nothing lands in the last one.
	 */
	private enum Group {
		YOU("You", "&a", "Your stats, your skills and what you carry",
			"stats", "skills", "file level", "pets", "bag", "ender chest", "sidequests", "team"),
		PROGRESS("Progress", "&b", "Research and everything else you work towards",
			"research", "collections", "bestiary", "records", "bounties", "hunt", "quests"),
		MAKE("Make", "&e", "Crafting, recipes and enchants",
			"crafting", "recipe", "catalog", "codex"),
		TRADE("Trade", "&6", "The market, the auction house, the exchange and the bank",
			"market", "auction", "stocks", "bank"),
		WORLD("World", "&d", "The site and the people on it",
			"government", "town", "travel", "minimap", "people"),
		MORE("More", "&7", "Settings and help");

		final String title;
		final String colour;
		final String summary;
		final String[] words;

		Group(String title, String colour, String summary, String... words) {
			this.title = title;
			this.colour = colour;
			this.summary = summary;
			this.words = words;
		}

		static Group of(Icon icon) {
			String name = icon.plainName().toLowerCase(Locale.ROOT);
			for (Group group : values()) {
				for (String word : group.words) {
					if (name.contains(word)) {
						return group;
					}
				}
			}
			return MORE;
		}

		Item pane() {
			return switch (this) {
				case YOU -> Items.STAINED_GLASS_PANE.lime();
				case PROGRESS -> Items.STAINED_GLASS_PANE.lightBlue();
				case MAKE -> Items.STAINED_GLASS_PANE.yellow();
				case TRADE -> Items.STAINED_GLASS_PANE.orange();
				case WORLD -> Items.STAINED_GLASS_PANE.magenta();
				case MORE -> Items.STAINED_GLASS_PANE.lightGray();
			};
		}

		/** How many entries the row holds beside its label. The last row gives one slot to the close button. */
		int room() {
			return this == MORE ? 7 : 8;
		}
	}

	private static final List<Entry> ENTRIES = new ArrayList<>();
	private static final List<Function<ServerPlayer, String>> SUMMARY = new ArrayList<>();

	private MainMenu(ServerPlayer player) {
		super(player, "&8" + Assistant.hubTitle(player), 6);
	}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
			dispatcher.register(Commands.literal("cc").executes(context -> {
				open(context.getSource().getPlayerOrException());
				return 1;
			})));
		TabMenu.addHeader(0, player -> List.of("&6CIVILCRAFT", "&7" + Tasks.server().getPlayerList().getPlayerCount() + " on site"));
		TabMenu.addHeader(5, player -> {
			List<String> lines = summary(player);
			return lines.isEmpty() ? lines : List.of(String.join("   ", lines));
		});
	}

	/** Lower orders come first inside a row. */
	public static void add(int order, Icon icon, Consumer<ServerPlayer> open) {
		ENTRIES.add(new Entry(order, player -> icon, open));
	}

	/** An entry whose icon is built for whoever opens the hub, so it can say where that player stands. */
	public static void add(int order, Function<ServerPlayer, Icon> icon, Consumer<ServerPlayer> open) {
		ENTRIES.add(new Entry(order, icon, open));
	}

	/** A line about the player for the corner of the hub: their purse, their level. Null leaves the line out. */
	public static void addSummary(Function<ServerPlayer, String> line) {
		SUMMARY.add(line);
	}

	/** The lines the features gave about this player. */
	public static List<String> summary(ServerPlayer player) {
		List<String> lines = new ArrayList<>();
		for (Function<ServerPlayer, String> line : SUMMARY) {
			String text = line.apply(player);
			if (text != null) {
				lines.add(text);
			}
		}
		return lines;
	}

	public static void open(ServerPlayer player) {
		new MainMenu(player).open();
	}

	/** How many entries the hub has no slot for. More than none means a row has outgrown the screen. */
	public static int unplaced(ServerPlayer player) {
		return Math.max(0, rows(player).get(Group.MORE).size() - Group.MORE.room());
	}

	/** Every entry in its row. What a row cannot hold moves to the last one. */
	private static Map<Group, List<Placed>> rows(ServerPlayer player) {
		Map<Group, List<Placed>> rows = new EnumMap<>(Group.class);
		for (Group group : Group.values()) {
			rows.put(group, new ArrayList<>());
		}
		for (Entry entry : ENTRIES.stream().sorted(Comparator.comparingInt(Entry::order)).toList()) {
			Icon icon = entry.icon.apply(player);
			rows.get(Group.of(icon)).add(new Placed(icon, entry.open));
		}
		for (Group group : Group.values()) {
			List<Placed> row = rows.get(group);
			while (group != Group.MORE && row.size() > group.room()) {
				rows.get(Group.MORE).add(row.remove(row.size() - 1));
			}
		}
		return rows;
	}

	@Override
	protected boolean framed() {
		return false;
	}

	@Override
	protected void draw() {
		Map<Group, List<Placed>> rows = rows(player);
		for (Group group : Group.values()) {
			int first = group.ordinal() * 9;
			set(first, label(group));
			List<Placed> row = rows.get(group);
			for (int i = 0; i < group.room(); i++) {
				if (i < row.size()) {
					Placed placed = row.get(i);
					// One colour for the whole row reads better than each feature's own.
					set(first + 1 + i, placed.icon.copy().name(group.colour + placed.icon.plainName()), () -> placed.open.accept(player));
				} else {
					set(first + 1 + i, Icon.of(Items.STAINED_GLASS_PANE.black()).name("&r"));
				}
			}
		}
		closeButton(53);
	}

	/** What a row is. The first row's is the player themselves, with the few lines the features gave about them. */
	private Icon label(Group group) {
		List<String> lore = new ArrayList<>();
		if (group == Group.YOU) {
			lore.addAll(summary(player));
			lore.add("");
		}
		lore.addAll(Lore.wrap("&7", group.summary));
		if (group != Group.YOU) {
			return Icon.of(group.pane()).name(group.colour + group.title).lore(lore);
		}
		lore.add("");
		lore.add("&8The compass in your last hotbar");
		lore.add("&8slot opens this menu.");
		ItemStack head = new ItemStack(Items.PLAYER_HEAD);
		head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
		return Icon.of(head).name(group.colour + player.getPlainTextName()).lore(lore);
	}
}
