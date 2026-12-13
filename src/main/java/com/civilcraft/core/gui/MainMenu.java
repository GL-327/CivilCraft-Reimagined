package com.civilcraft.core.gui;

import com.civilcraft.assistant.Assistant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * The hub, {@code /cc}. Features add themselves with {@link #add}. The hub sorts them under five tabs so that no
 * screen holds more than a dozen icons, shows the open tab's entries in its colour and keeps a short summary of the
 * player in the corner. It opens on the tab the player last had open.
 */
public final class MainMenu extends Menu {
	private record Entry(int order, Icon icon, Consumer<ServerPlayer> open) {
	}

	/**
	 * The tabs. An entry goes under the first tab that has a word of its name, so a feature needs no tab of its own to be
	 * found: a name that matches nothing lands under More.
	 */
	private enum Tab {
		YOU("You", "&a", Items.PLAYER_HEAD, "Your stats, your skills and what you have gathered",
			"stats", "skills", "file level", "collections", "bestiary", "records", "pets", "bag", "ender chest", "sidequests", "team"),
		MAKE("Make", "&e", Items.CRAFTING_TABLE, "Crafting, recipes, enchants and research",
			"crafting", "recipes", "catalog", "check recipe", "codex", "research"),
		TRADE("Trade", "&6", Items.GOLD_INGOT, "The market, the auction house, the exchange and the bank",
			"market", "auction", "stocks", "bank"),
		WORLD("World", "&b", Items.MAP, "The site, its people and what is going on out there",
			"government", "town", "bounties", "hunt", "quests", "travel", "minimap", "people"),
		MORE("More", "&7", Items.COMPARATOR, "Settings and help");

		final String title;
		final String colour;
		final Item icon;
		final String summary;
		final String[] words;

		Tab(String title, String colour, Item icon, String summary, String... words) {
			this.title = title;
			this.colour = colour;
			this.icon = icon;
			this.summary = summary;
			this.words = words;
		}

		static Tab of(Icon icon) {
			String name = icon.plainName().toLowerCase(Locale.ROOT);
			for (Tab tab : values()) {
				for (String word : tab.words) {
					if (name.contains(word)) {
						return tab;
					}
				}
			}
			return MORE;
		}
	}

	private static final int[] TAB_SLOTS = {2, 3, 4, 5, 6};
	private static final List<Entry> ENTRIES = new ArrayList<>();
	private static final List<Function<ServerPlayer, String>> SUMMARY = new ArrayList<>();
	private static final Map<UUID, Tab> LAST = new HashMap<>();

	private Tab tab;

	private MainMenu(ServerPlayer player) {
		super(player, "&8" + Assistant.hubTitle(player), 6);
		this.tab = LAST.getOrDefault(player.getUUID(), Tab.YOU);
	}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
			dispatcher.register(Commands.literal("cc").executes(context -> {
				open(context.getSource().getPlayerOrException());
				return 1;
			})));
		ServerPlayerEvents.LEAVE.register(player -> LAST.remove(player.getUUID()));
	}

	/** Lower orders come first inside a tab. */
	public static void add(int order, Icon icon, Consumer<ServerPlayer> open) {
		ENTRIES.add(new Entry(order, icon, open));
	}

	/** A line about the player for the corner of the hub: their purse, their level. Null leaves the line out. */
	public static void addSummary(Function<ServerPlayer, String> line) {
		SUMMARY.add(line);
	}

	public static void open(ServerPlayer player) {
		new MainMenu(player).open();
	}

	@Override
	protected void draw() {
		List<Entry> sorted = ENTRIES.stream().sorted(Comparator.comparingInt(Entry::order)).toList();
		set(0, about());
		Tab[] tabs = Tab.values();
		for (int i = 0; i < tabs.length; i++) {
			Tab each = tabs[i];
			long count = sorted.stream().filter(entry -> Tab.of(entry.icon) == each).count();
			Icon icon = (each == Tab.YOU ? Icon.of(head()) : Icon.of(each.icon)).name(each.colour + each.title + " &8(" + count + ")");
			List<String> lore = new ArrayList<>(Lore.wrap("&7", each.summary));
			lore.add("");
			lore.add(each == tab ? "&aOpen" : "&eClick to open");
			if (each == tab) {
				icon.glint();
			}
			set(TAB_SLOTS[i], icon.lore(lore), () -> {
				tab = each;
				LAST.put(player.getUUID(), each);
				refresh();
			});
		}
		List<Entry> shown = sorted.stream().filter(entry -> Tab.of(entry.icon) == tab).toList();
		int[] slots = Layout.grid(1, shown.size());
		for (int i = 0; i < slots.length && i < shown.size(); i++) {
			Entry entry = shown.get(i);
			// One colour for the whole tab reads better than each feature's own.
			set(slots[i], entry.icon.copy().name(tab.colour + entry.icon.plainName()), () -> entry.open.accept(player));
		}
	}

	private ItemStack head() {
		ItemStack head = new ItemStack(Items.PLAYER_HEAD);
		head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
		return head;
	}

	/** The corner icon: who the player is, in the few lines the features gave. */
	private Icon about() {
		List<String> lore = new ArrayList<>();
		for (Function<ServerPlayer, String> line : SUMMARY) {
			String text = line.apply(player);
			if (text != null) {
				lore.add(text);
			}
		}
		lore.add("");
		lore.add("&8The compass in your last hotbar");
		lore.add("&8slot opens this menu.");
		return Icon.of(head()).name("&f" + player.getPlainTextName()).lore(lore);
	}
}
