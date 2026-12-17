package com.civilcraft.core.gui;

import com.civilcraft.assistant.Assistant;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.TabMenu;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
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
import org.jspecify.annotations.Nullable;

/**
 * The hub, {@code /cc}. Features add themselves with {@link #add}. Everything is on one screen, a row to a group:
 * the coloured pane at the left of a row says what the row is and the entries follow it in that colour, so nothing
 * has to be looked for behind a tab.
 */
public final class MainMenu extends Menu {
	private record Entry(int order, Function<ServerPlayer, Icon> icon, Consumer<ServerPlayer> open) {
	}

	/** {@code notable} is an entry a feature has badged for this player: a first step, or something that is ready. */
	private record Placed(Icon icon, Consumer<ServerPlayer> open, Group group, boolean notable) {
	}

	/** The entries a player opened last, newest first. They are the first row of shortcuts. */
	public static final class Recent {
		public List<String> names = new ArrayList<>();
	}

	/**
	 * The rows, top to bottom. An entry goes in the first row that has a word of its name, so a feature needs no row of
	 * its own to be found: a name that matches nothing lands in the last one. The panel has each row's name engraved on
	 * the tab at its left, so the names here are kept in step with {@code tools/gui.py}.
	 */
	private enum Group {
		YOU("You", "&b", "Your stats, your skills and what you carry",
			"stats", "skills", "file level", "pets", "bag", "backpack", "sidequests", "team"),
		WORK("Work", "&6", "Orders, research and everything else you work towards",
			"orders", "research", "collections", "bestiary", "records", "bounties", "hunt", "quests"),
		MAKE("Make", "&3", "Crafting, recipes and enchants",
			"crafting", "recipe", "catalog", "codex"),
		SHOP("Shop", "&a", "The market, the auction house, the exchange and the bank",
			"market", "auction", "stocks", "bank"),
		SITE("Site", "&d", "The site and the people on it",
			"government", "town", "travel", "minimap", "people", "bosses"),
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
	}

	/**
	 * Entries whose own icon is the same item as another entry's get one of their own here, by name, so no two in the hub look alike.
	 * An entry not named here keeps the icon its feature gave it.
	 */
	private static final Map<String, Item> HUB_ICONS = Map.of(
		"Auction House", Items.BELL,
		"Stocks and crypto", Items.EMERALD,
		"Item Catalog", Items.ITEM_FRAME,
		"Bounties", Items.IRON_SWORD,
		"File level", Items.NAME_TAG,
		"M.I.C.A Tutorial", Items.LECTERN);

	/** Every row holds this many entries beside its tab. */
	private static final int ROOM = 8;
	/** The player's own rows start here: three rows of shortcuts, then the tools where the hotbar is. */
	private static final int LOWER = 54;
	private static final int LAST = LOWER;
	private static final int NOW = LOWER + 9;
	private static final int FILE = LOWER + 18;
	private static final int TOOLS = LOWER + 27;
	private static final ProfileKey<Recent> RECENT = ProfileKey.of("hub", Recent.class, Recent::new);

	private static final List<Entry> ENTRIES = new ArrayList<>();
	private static final List<Function<ServerPlayer, String>> SUMMARY = new ArrayList<>();
	private static final List<BiFunction<ServerPlayer, Icon, Icon>> DECORATORS = new ArrayList<>();
	private static final List<BiConsumer<ServerPlayer, String>> OPENED = new ArrayList<>();

	/** What the player is searching the hub for, in lower case, or null. */
	private final @Nullable String search;

	private MainMenu(ServerPlayer player, @Nullable String search) {
		super(player, "&f" + Assistant.hubTitle(player) + (search == null ? "" : " &7\u203a &e" + search), 6, true);
		this.search = search;
	}

	@Override
	protected char panel() {
		return Panel.HUB;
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

	/** An entry whose icon is built for whoever opens the hub, so it can say where that player stands. Null leaves the entry out. */
	public static void add(int order, Function<ServerPlayer, Icon> icon, Consumer<ServerPlayer> open) {
		ENTRIES.add(new Entry(order, icon, open));
	}

	/**
	 * Changes an entry's icon for the viewer when the hub is drawn, for a badge or a glint. It gets the icon to work on and
	 * returns the one to show. An entry's icon is shared between viewers, so a decorator must {@link Icon#copy} before it adds to it.
	 */
	public static void addDecorator(BiFunction<ServerPlayer, Icon, Icon> decorator) {
		DECORATORS.add(decorator);
	}

	/** Told the plain name of every entry a player opens from the hub. */
	public static void onOpened(BiConsumer<ServerPlayer, String> listener) {
		OPENED.add(listener);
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
		new MainMenu(player, null).open();
	}

	/** How many entries the hub has no slot for. More than none means a row has outgrown the screen. */
	public static int unplaced(ServerPlayer player) {
		return Math.max(0, rows(player).get(Group.MORE).size() - ROOM);
	}

	/** Every entry in its row. What a row cannot hold moves to the last one. */
	private static Map<Group, List<Placed>> rows(ServerPlayer player) {
		Map<Group, List<Placed>> rows = new EnumMap<>(Group.class);
		for (Group group : Group.values()) {
			rows.put(group, new ArrayList<>());
		}
		for (Entry entry : ENTRIES.stream().sorted(Comparator.comparingInt(Entry::order)).toList()) {
			Icon plain = entry.icon.apply(player);
			if (plain == null) {
				continue;
			}
			Item own = HUB_ICONS.get(plain.plainName());
			if (own != null) {
				plain = plain.withItem(own);
			}
			Icon icon = plain;
			Group group = Group.of(icon);
			for (BiFunction<ServerPlayer, Icon, Icon> decorator : DECORATORS) {
				icon = decorator.apply(player, icon);
			}
			rows.get(group).add(new Placed(icon, entry.open, group, icon != plain));
		}
		for (Group group : Group.values()) {
			List<Placed> row = rows.get(group);
			while (group != Group.MORE && row.size() > ROOM) {
				Placed moved = row.remove(row.size() - 1);
				rows.get(Group.MORE).add(new Placed(moved.icon, moved.open, Group.MORE, moved.notable));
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
		Map<String, Placed> byName = new LinkedHashMap<>();
		List<Placed> notable = new ArrayList<>();
		for (Group group : Group.values()) {
			int first = group.ordinal() * 9;
			set(first, tab(group));
			List<Placed> row = rows.get(group);
			for (int i = 0; i < Math.min(row.size(), ROOM); i++) {
				Placed placed = row.get(i);
				byName.put(placed.icon.plainName(), placed);
				if (placed.notable) {
					notable.add(placed);
				}
				if (search == null || placed.icon.plainName().toLowerCase(Locale.ROOT).contains(search)) {
					entry(first + 1 + i, placed);
				}
			}
		}

		set(LAST, Icon.gui("blank").name("&fLast opened").lore("&7The menus you used last."));
		int slot = LAST + 1;
		for (String name : Profiles.of(player).get(RECENT).names) {
			Placed placed = byName.get(name);
			if (placed != null && slot <= LAST + ROOM) {
				entry(slot++, placed);
			}
		}

		set(NOW, Icon.gui("blank").name("&3Ready now").lore("&7What is new, or waiting for you."));
		if (notable.isEmpty()) {
			set(NOW + 1, Icon.gui("info").name("&7Nothing is waiting").lore("&7What is ready or new shows up here."));
		}
		for (int i = 0; i < Math.min(notable.size(), ROOM); i++) {
			entry(NOW + 1 + i, notable.get(i));
		}

		set(FILE, Icon.gui("blank").name("&bYour file").lore("&7Where you stand."));
		set(FILE + 1, file());

		set(TOOLS, Icon.gui("search").name("&eSearch").lore("&7Find a menu by its name."),
			() -> TextInput.ask(player, "Search the hub", search == null ? "" : search, text -> {
				String wanted = text.strip().toLowerCase(Locale.ROOT);
				new MainMenu(player, wanted.isEmpty() ? null : wanted).open();
			}));
		if (search != null) {
			button(TOOLS + 1, Icon.gui("cancel").name("&7Clear the search"), () -> open(player));
		}
		closeButton(TOOLS + ROOM);
		fill(Icon.blank());
	}

	/** An entry as a button. Opening it puts it first among the shortcuts. */
	private void entry(int slot, Placed placed) {
		String name = placed.icon.plainName();
		// One colour for the whole row reads better than each feature's own.
		button(slot, placed.icon.copy().name(placed.group.colour + name), () -> {
			Recent recent = Profiles.of(player).get(RECENT);
			recent.names.remove(name);
			recent.names.add(0, name);
			while (recent.names.size() > ROOM) {
				recent.names.remove(recent.names.size() - 1);
			}
			Profiles.of(player).markDirty();
			OPENED.forEach(listener -> listener.accept(player, name));
			placed.open.accept(player);
		});
	}

	/** What a row is. The panel has the name engraved where this sits, so the icon is blank and only the words show. */
	private static Icon tab(Group group) {
		return Icon.gui("blank").name(group.colour + group.title).lore(Lore.wrap("&7", group.summary));
	}

	/** The player themselves, with the few lines the features gave about them. */
	private Icon file() {
		List<String> lore = new ArrayList<>(summary(player));
		lore.add("");
		lore.add("&8The compass in your last hotbar");
		lore.add("&8slot opens this menu.");
		ItemStack head = new ItemStack(Items.PLAYER_HEAD);
		head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
		return Icon.of(head).name("&b" + player.getPlainTextName()).lore(lore);
	}
}
