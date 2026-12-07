package com.civilcraft.world.hunt;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.CustomItems;
import com.civilcraft.world.station.Stations;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** {@code /hunt}: the Quarry and their clues, the board and your standing. The Huntmaster's shop opens from here or from the NPC. */
final class HuntMenu extends Menu {
	/** What the Huntmaster sells, for Hunter's Marks only. */
	record Offer(String item, String name, int price, Item icon) {
	}

	static final List<Offer> OFFERS = List.of(
		new Offer("hunters_band", "Hunter's Band", 30, Items.RABBIT_HIDE),
		new Offer("almanac_of_seasons", "Almanac of Seasons", 60, Items.BOOK),
		new Offer("pet_hivekeeper_bee", "Hivekeeper Bee", 25, Items.HONEYCOMB),
		new Offer("pet_caravan_tortoise", "Caravan Tortoise", 40, Items.TURTLE_SCUTE));

	private static final int[] QUARRY_SLOTS = {10, 11, 12, 13, 14};
	private static final int[] BOARD_SLOTS = {28, 29, 30, 31, 32, 37, 38, 39, 40, 41};

	private HuntMenu(ServerPlayer player) {
		super(player, "&6The Great Hunt", 6);
		autoRefresh(20);
	}

	static void open(ServerPlayer player) {
		new HuntMenu(player).open();
	}

	static void openShop(ServerPlayer player, boolean atHuntmaster) {
		new Shop(player, atHuntmaster).open();
	}

	private static boolean nearHuntmaster(ServerPlayer player) {
		return Stations.nearest(player.level(), player.blockPosition(), Hunt.HUNTMASTER, Config.get().serviceRadius) != null;
	}

	@Override
	protected void draw() {
		border(Icon.filler());
		Hunt.Run run = Hunt.run();
		List<String> status = new ArrayList<>();
		if (run != null) {
			status.add("&6LIVE &f" + Txt.time(Hunt.secondsLeft()) + " &7left");
			status.add("&7Tiered mobs spawn more often.");
			status.add("&7Kill tiered mobs, Quarry, Nemesis and");
			status.add("&7rift guardians for points.");
		} else {
			status.add("&7Next hunt &f" + Hunt.nextAt());
			status.add("&7Ninety minutes, five Quarry beasts,");
			status.add("&7clues that sharpen as it goes.");
		}
		set(4, Icon.of(Items.CLOCK).name("&6The Great Hunt").lore(status));
		for (int i = 0; i < Quarry.ALL.size(); i++) {
			set(QUARRY_SLOTS[i], quarryIcon(Quarry.ALL.get(i), run));
		}
		drawStanding(run);
		drawBoard();
		backButton(45);
		set(49, Icon.of(Items.EMERALD).name("&aHuntmaster's shop").lore("&7Spend Hunter's Marks on relics and pets.",
			nearHuntmaster(player) ? "&aThe Huntmaster is here." : "&7Trading is at the Huntmaster in the Capitol."), () -> new Shop(player, nearHuntmaster(player)).open());
		closeButton(53);
	}

	private Icon quarryIcon(Quarry.Def def, Hunt.Run run) {
		List<String> lore = new ArrayList<>();
		lore.add("&7" + (def.ring() == 0 ? "Any ring" : "Ring " + Txt.roman(def.ring())) + " &8- &c" + Txt.compact(def.hp()) + " HP &8- &e" + Txt.num(def.points()) + " points");
		for (var spec : def.moves()) {
			lore.add("&8- &f" + spec.name());
		}
		lore.add("");
		Hunt.Q q = run == null ? null : run.quarries.stream().filter(candidate -> candidate.id.equals(def.id())).findFirst().orElse(null);
		if (run == null) {
			lore.add("&7Roams during the hunt.");
		} else if (q == null) {
			lore.add("&7Not in this hunt.");
		} else if (q.killed) {
			lore.add("&aSlain by " + q.killer);
		} else {
			lore.add("&6Clue: &f" + Hunt.clueFor(q, Math.max(0, run.clue)));
		}
		return Icon.of(iconFor(def)).name("&c" + def.name()).lore(lore);
	}

	private static Item iconFor(Quarry.Def def) {
		return switch (def.id()) {
			case "thunderhoof" -> Items.IRON_HORSE_ARMOR;
			case "bramblemaw" -> Items.MOSS_BLOCK;
			case "gloomstag" -> Items.GOAT_HORN;
			case "ashback_boar" -> Items.MAGMA_BLOCK;
			default -> Items.PHANTOM_MEMBRANE;
		};
	}

	private void drawStanding(Hunt.Run run) {
		List<String> lore = new ArrayList<>();
		if (run != null) {
			int rank = 0;
			for (Hunt.Row row : Hunt.board()) {
				if (row.id.equals(player.getUUID())) {
					rank = row.rank;
				}
			}
			lore.add("&7Points &f" + Txt.num(Math.round(Hunt.points(player.getUUID()))) + (rank > 0 ? " &8(#" + rank + ")" : ""));
			lore.add("&7At least &f" + (int) HuntScoring.MIN_POINTS + " &7points to earn a reward.");
		} else {
			lore.add("&7Points are counted during a hunt.");
		}
		lore.add("&7Hunter's Marks held &b" + Hunt.countTokens(player));
		set(16, Icon.of(Items.RABBIT_FOOT).name("&eYour hunt").lore(lore));
	}

	private void drawBoard() {
		List<Hunt.Row> rows = Hunt.board();
		boolean live = Hunt.live();
		for (int i = 0; i < BOARD_SLOTS.length; i++) {
			if (i < rows.size()) {
				Hunt.Row row = rows.get(i);
				set(BOARD_SLOTS[i], Icon.of(i == 0 ? Items.GOLD_INGOT : i < 3 ? Items.IRON_INGOT : Items.COPPER_INGOT).name("&e#" + row.rank + " &f" + row.name)
					.lore("&7" + Txt.num(Math.round(row.points)) + " points", "&7" + reward(row.rank, row.points)).count(Math.max(1, Math.min(64, row.rank))));
			} else {
				set(BOARD_SLOTS[i], Icon.of(Items.STAINED_GLASS_PANE.gray()).name("&8#" + (i + 1)).lore(live ? "&7Unclaimed" : "&7No result"));
			}
		}
		set(19, Icon.of(Items.PAPER).name(live ? "&6Standing now" : "&6Last hunt's board").lore("&7Top ten by points"));
	}

	private static String reward(int rank, double points) {
		int tokens = HuntScoring.tokens(rank, points);
		long coins = HuntScoring.coins(rank, points);
		return tokens == 0 ? "No reward yet" : tokens + " Marks" + (coins > 0 ? ", " + Txt.num(coins) + " coins" : "");
	}

	/** The Huntmaster's stock. Buying needs the Huntmaster close by; looking does not. */
	private static final class Shop extends Menu {
		private final boolean atHuntmaster;

		Shop(ServerPlayer player, boolean atHuntmaster) {
			super(player, "&6Huntmaster", 3);
			this.atHuntmaster = atHuntmaster;
			autoRefresh(20);
		}

		@Override
		protected void draw() {
			fill(Icon.filler());
			int held = Hunt.countTokens(player);
			for (int i = 0; i < OFFERS.size(); i++) {
				Offer offer = OFFERS.get(i);
				List<String> lore = new ArrayList<>();
				lore.add("&7Price &b" + offer.price() + " Hunter's Marks");
				lore.add("&7You hold &b" + held);
				lore.add(!atHuntmaster ? "&cVisit the Huntmaster to trade" : held >= offer.price() ? "&aClick to buy" : "&cNot enough Marks");
				set(10 + i * 2, Icon.of(offer.icon()).name("&f" + offer.name()).lore(lore), () -> buy(offer));
			}
			backButton(18);
			closeButton(26);
		}

		private void buy(Offer offer) {
			if (!atHuntmaster) {
				Txt.send(player, "&cThe Huntmaster trades at the Capitol.");
				return;
			}
			Confirm.ask(player, "&6Buy " + offer.name(), Icon.of(offer.icon()).name("&f" + offer.name()).lore("&7For &b" + offer.price() + " Hunter's Marks"), () -> {
				if (!Hunt.takeTokens(player, offer.price())) {
					Txt.send(player, "&cYou need " + offer.price() + " Hunter's Marks.");
					return;
				}
				Gathering.give(player, CustomItems.stack(offer.item(), 1));
				Txt.send(player, "&aBought &f" + offer.name() + "&a.");
			});
		}
	}
}
