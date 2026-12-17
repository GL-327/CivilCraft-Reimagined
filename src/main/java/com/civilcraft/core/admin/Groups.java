package com.civilcraft.core.admin;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * How the first word after {@code /cca} is filed and shown in the hub. This is for looks only: a word that is not
 * listed goes under Other with a plain icon, so a new command needs nothing here to turn up.
 */
final class Groups {
	/** The shelves of the hub, in the order they are shown. */
	enum Section {
		ECONOMY("Economy", "Coins, the markets and the auction", () -> Items.EMERALD),
		POLITICS("Politics and settlements", "The government, towns and their wars", () -> Items.BELL),
		WORLD("World", "The Capitol, events, rifts and tunnels", () -> Items.GRASS_BLOCK),
		PLAYERS("Players", "What one player has: items, skills and records", () -> Items.PLAYER_HEAD),
		SYSTEM("System", "The config, the assistant and effects", () -> Items.COMMAND_BLOCK),
		OTHER("Other", "Commands that have no section yet", () -> Items.BUNDLE);

		private final String title;
		private final String about;
		private final Supplier<Item> item;

		Section(String title, String about, Supplier<Item> item) {
			this.title = title;
			this.about = about;
			this.item = item;
		}

		String title() {
			return title;
		}

		String about() {
			return about;
		}

		Item item() {
			return item.get();
		}
	}

	/** One group of commands. {@code order} is its place within its section. The icon is a supplier so that a lookup never needs the game's items to be loaded. */
	record Group(Section section, int order, String title, String about, Supplier<Item> icon) {
		Item item() {
			return icon.get();
		}
	}

	private static final Map<String, Group> KNOWN = new LinkedHashMap<>();

	static {
		add("coins", Section.ECONOMY, "Coins", "Give, take or set a player's coins", () -> Items.GOLD_INGOT);
		add("ledger", Section.ECONOMY, "Ledger", "Read where a player's coins came from and went", () -> Items.WRITABLE_BOOK);
		add("economy", Section.ECONOMY, "Economy", "The money supply and what feeds and drains it", () -> Items.GOLD_BLOCK);
		add("market", Section.ECONOMY, "Market", "The traders and the stock market", () -> Items.FILLED_MAP);
		add("underground", Section.ECONOMY, "Underground Auction", "Set the stage, start and stop the auction", () -> Items.LANTERN);

		add("politics", Section.POLITICS, "Politics", "The election cycle and the jail", () -> Items.LECTERN);
		add("crisis", Section.POLITICS, "Crisis", "Start, answer or end a government crisis", () -> Items.FIRE_CHARGE);
		add("settlement", Section.POLITICS, "Settlements", "List settlements and change them", () -> Items.CAMPFIRE);
		add("war", Section.POLITICS, "War", "Start and end wars between settlements", () -> Items.IRON_SWORD);
		add("siege", Section.POLITICS, "Siege", "Start a siege on a settlement", () -> Items.CROSSBOW);
		add("caravan", Section.POLITICS, "Caravans", "List caravans and send one out", () -> Items.CHEST_MINECART);

		add("capitol", Section.WORLD, "Capitol", "Place the Capitol and its stations", () -> Items.BEACON);
		add("station", Section.WORLD, "Stations", "Place, remove and list stations", () -> Items.CRAFTING_TABLE);
		add("season", Section.WORLD, "Season", "Change the season", () -> Items.SUNFLOWER);
		add("event", Section.WORLD, "World events", "The world bosses and the hunt", () -> Items.DRAGON_HEAD);
		add("boss", Section.WORLD, "Boss fights", "Stop a boss fight or start the test fight", () -> Items.WITHER_SKELETON_SKULL);
		add("rift", Section.WORLD, "Rifts", "Open or close a rift", () -> Items.ENDER_PEARL);
		add("copy", Section.WORLD, "Copies", "Go to a copy, open it to yourself, wake its boss or mend its tunnel", () -> Items.END_PORTAL_FRAME);
		add("miscopy", Section.WORLD, "Miscopy", "Check and play the miscopy effects", () -> Items.CRYING_OBSIDIAN);
		add("drius", Section.WORLD, "Drius", "Drius and the bodies of the fallen", () -> Items.SKELETON_SKULL);

		add("give", Section.PLAYERS, "Give item", "Give a custom item to a player", () -> Items.CHEST);
		add("skills", Section.PLAYERS, "Skills", "Set or add to a player's skills", () -> Items.EXPERIENCE_BOTTLE);
		add("bounty", Section.PLAYERS, "Bounties", "Spawn bounty specimens and set bounty levels", () -> Items.DIAMOND_SWORD);
		add("research", Section.PLAYERS, "Research", "Skip parts of the tree, or unlock and reset it for a player", () -> Items.KNOWLEDGE_BOOK);
		add("records", Section.PLAYERS, "Records", "Give records to a player or reset them", () -> Items.WRITTEN_BOOK);
		add("nemesis", Section.PLAYERS, "Nemesis", "Give a player a Nemesis or clear it", () -> Items.ZOMBIE_HEAD);

		add("reload", Section.SYSTEM, "Reload", "Read the config file again", () -> Items.CLOCK);
		add("ai", Section.SYSTEM, "Assistant", "Check the assistant and test its replies", () -> Items.ENDER_EYE);
		add("vfx", Section.SYSTEM, "Effects", "Play a visual effect where you look", () -> Items.FIREWORK_ROCKET);
	}

	private Groups() {
	}

	private static void add(String word, Section section, String title, String about, Supplier<Item> icon) {
		KNOWN.put(word, new Group(section, KNOWN.size(), title, about, icon));
	}

	/** Every word the hub has a section and an icon for, in the order they were listed. */
	static List<String> words() {
		return List.copyOf(KNOWN.keySet());
	}

	/** How a group is shown. One that is not listed goes under Other, after the listed ones, under its own word. */
	static Group of(String word) {
		Group known = KNOWN.get(word);
		return known != null ? known : new Group(Section.OTHER, KNOWN.size(), Words.title(word), "Commands under /cca " + word, () -> Items.PAPER);
	}
}
