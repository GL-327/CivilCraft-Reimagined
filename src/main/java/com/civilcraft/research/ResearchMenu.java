package com.civilcraft.research;

import com.civilcraft.core.Perms;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Lore;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.Panel;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.FamilyMenu;
import com.civilcraft.items.ItemBrowser;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The research tree on screen. There are three screens and nothing is carried to any of them:
 *
 * <ul>
 * <li>the tree, all of it at once over the whole window: the trunk along the top and one row for each branch, read left to right;
 * <li>a node: a list of what to gather with how far along each is, one button to research it and the items it opens;
 * <li>research complete, which takes over the screen when a node is done so it cannot be missed with a menu open.
 * </ul>
 *
 * A node counts what the player has come by ({@link Tally}), so it fills in while they play and they keep what they gathered.
 */
public final class ResearchMenu {
	/** How many branches the tree has a rail for, the trunk among them. */
	static final int LANES = 8;
	/** How many nodes of a branch fit on its rail, left to right. */
	static final int ROOM = 8;
	/** How many of the items a node opens are shown on its own page before the rest go behind a button. */
	private static final int SHOWN = 17;

	private enum State {
		DONE, READY, OPEN, LOCKED
	}

	private ResearchMenu() {
	}

	public static void open(ServerPlayer player) {
		// Hand-ins are gone. Anything a player still had on file from before comes back to them here.
		HandIns.settle(player);
		new TreeView(player).open();
	}

	public static void openNode(ServerPlayer player, ResearchNode node) {
		HandIns.settle(player);
		new NodeView(player, node).open();
	}

	/** Takes over the screen to say a node is done. */
	static void celebrate(ServerPlayer player, ResearchNode node) {
		new CompleteView(player, node).open();
	}

	private static State state(ServerPlayer player, ResearchNode node) {
		if (Research.unlocked(player, node.id())) {
			return State.DONE;
		}
		if (Research.canResearch(player, node)) {
			return State.READY;
		}
		return Research.parentsMet(player, node) ? State.OPEN : State.LOCKED;
	}

	private static String bonus(ResearchNode node) {
		return "&a+" + Research.formatNumber(node.bonusAmount()) + " " + node.bonusStat().displayName();
	}

	/** One thing a node asks to be gathered: how many of what, and how far along it is until it is done. */
	private static String reqLine(ServerPlayer player, ResearchNode node, ResearchNode.Req req) {
		boolean met = Research.reqMet(player, node, req);
		int need = Research.need(player, req);
		int have = Math.min(need, Research.have(player, node, req));
		return Lore.need(met, "Gather " + need + " " + label(req) + (met ? "" : " &8(" + have + " so far)"));
	}

	private static String label(ResearchNode.Req req) {
		String label = Research.needItem(req.itemId());
		return req.altItemId() == null ? label : label + " or " + Research.needItem(req.altItemId());
	}

	/** Everything still between a player and a node, a line each, with a tick on what is done. */
	private static List<String> todo(ServerPlayer player, ResearchNode node) {
		List<String> lines = new ArrayList<>();
		for (String parentId : node.parents()) {
			ResearchNode parent = ResearchTree.get(parentId);
			if (parent != null && !Research.unlocked(player, parentId)) {
				lines.add(Lore.need(false, "Research " + parent.name() + " first"));
			}
		}
		for (ResearchNode.Req req : node.requirements()) {
			lines.add(reqLine(player, node, req));
		}
		if (node.coins() > 0) {
			long cost = Research.coins(player, node);
			lines.add(Lore.need(Coins.purse(player.getUUID()) >= cost, "Pay " + Txt.num(cost) + " coins"));
		}
		return lines;
	}

	/** A node as one icon: its state in a word, what it gives and what is left to do. */
	private static Icon nodeIcon(ServerPlayer player, ResearchNode node, boolean clickable) {
		State state = state(player, node);
		String colour = switch (state) {
			case DONE -> "&a";
			case READY -> "&e";
			case OPEN -> node.branch().color;
			case LOCKED -> "&7";
		};
		Icon icon = (state == State.LOCKED ? Icon.gui("locked") : Icon.of(node.icon())).name(colour + node.name());
		if (state == State.DONE || state == State.READY) {
			icon.glint();
		}
		List<String> lore = new ArrayList<>();
		lore.add(switch (state) {
			case DONE -> Lore.DONE + "&aResearched";
			case READY -> "&e" + Lore.DOT + "Ready! You have everything it asks for";
			case OPEN -> "&b" + Lore.DOT + "You are working on this one";
			case LOCKED -> "&8" + Lore.DOT + "Locked for now";
		});
		lore.add("");
		lore.addAll(Lore.wrap("&7", node.tagline()));
		lore.add("");
		lore.add("&7You get " + bonus(node) + " &7for good");
		lore.add("&7and &f" + ResearchTree.unlocksFor(node.id()).size() + " &7new things to make");
		if (state != State.DONE) {
			lore.add("");
			lore.add("&7To do");
			lore.addAll(todo(player, node));
		}
		if (clickable) {
			lore.add("");
			lore.add(state == State.READY ? "&eClick to research it" : "&eClick to look closer");
		}
		return icon.lore(lore);
	}

	// ================================= The whole tree =================================

	private static final class TreeView extends Menu {
		/** The row of tools under the rails, and the bar where the hotbar is. */
		private static final int TOOLS = 9 * LANES;
		private static final int BAR = TOOLS + 9;

		TreeView(ServerPlayer player) {
			super(player, "&8Research", 6, true);
		}

		@Override
		protected char panel() {
			return Panel.RESEARCH;
		}

		@Override
		protected boolean framed() {
			return false;
		}

		@Override
		protected void draw() {
			// One rail for each branch, the trunk first: its name on the tab, then its nodes from first to last.
			List<ResearchNode> trunk = ResearchTree.byBranch(ResearchBranch.TRUNK);
			ResearchNode split = trunk.isEmpty() ? null : trunk.getLast();
			boolean splitOpen = split == null || Research.unlocked(player, split.id());
			int lane = 0;
			for (ResearchBranch branch : ResearchBranch.values()) {
				if (lane >= LANES) {
					break;
				}
				List<ResearchNode> nodes = ResearchTree.byBranch(branch);
				int done = 0;
				for (ResearchNode node : nodes) {
					done += Research.unlocked(player, node.id()) ? 1 : 0;
				}
				List<String> lore = new ArrayList<>();
				lore.add(Lore.squares(done, nodes.size(), branch.color));
				lore.add("");
				lore.addAll(Lore.wrap("&7", branch.summary));
				lore.add("");
				if (!branch.isSpecialization()) {
					lore.add("&7Everyone starts here. It opens the rest");
				} else {
					lore.add(splitOpen ? "&7Its nodes run along this row, first on the left" : Lore.MISSING + "&7Research " + split.name() + " first");
				}
				Icon header = Icon.of(branch.icon).name(branch.color + branch.title).lore(lore);
				if (done == nodes.size() && done > 0) {
					header.glint();
				}
				set(9 * lane, header);
				// A short branch has a gap between its nodes. A long one stands shoulder to shoulder.
				int step = nodes.size() <= 4 ? 2 : 1;
				int first = nodes.size() < ROOM ? 2 : 1;
				for (int i = 0; i < nodes.size() && i < ROOM; i++) {
					ResearchNode node = nodes.get(i);
					set(9 * lane + first + step * i, nodeIcon(player, node, true), () -> openNode(player, node));
				}
				lane++;
			}

			backButton(BAR);
			closeButton(BAR + 8);
			set(TOOLS, progressIcon());
			ResearchNode next = Research.recommended(player);
			if (next == null) {
				set(TOOLS + 2, Icon.of(Items.NETHER_STAR).name("&aThe whole tree is researched").glint());
			} else {
				boolean ready = Research.canResearch(player, next);
				List<String> lore = new ArrayList<>();
				lore.add("&8" + next.branch().title);
				lore.add("");
				lore.addAll(todo(player, next));
				lore.add("");
				lore.add("&eClick to go to it");
				Icon compass = Icon.of(Items.COMPASS).name((ready ? "&aReady now: " : "&eDo this next: ") + next.name()).lore(lore);
				if (ready) {
					compass.glint();
				}
				set(TOOLS + 2, compass, () -> openNode(player, next));
			}
			set(TOOLS + 4, Icon.of(Items.KNOWLEDGE_BOOK).name("&eAll recipes").lore("&7Every item and how it is made"), () -> ItemBrowser.open(player, true, null));
			// The side research has the last two wells of the row.
			int slot = TOOLS + 6;
			for (ResearchPerk.Section section : ResearchPerk.Section.values()) {
				if (slot >= BAR) {
					break;
				}
				int owned = 0;
				int all = 0;
				for (ResearchPerk perk : ResearchPerks.all()) {
					if (perk.section() == section) {
						all++;
						owned += ResearchPerks.owned(player, perk) ? 1 : 0;
					}
				}
				set(slot, Icon.of(section.icon).name(section.color + section.title).lore("&f" + owned + "&7/" + all + " researched", "",
					"&7" + section.summary[0], "&7" + section.summary[1], "", "&eClick to open"), () -> PerkMenu.open(player, section));
				slot += 2;
			}
			set(BAR + 4, Icon.of(Items.PAPER).name("&eHow it works").lore(
				"&7Every node asks you to gather things.",
				"&7It counts what you mine, loot, fish",
				"&7and craft while you play, and you",
				"&7keep all of it.",
				"",
				Lore.DONE + "&7Researched",
				"&e" + Lore.DOT + "&7Ready: click it to research",
				"&b" + Lore.DOT + "&7You are working on it",
				"&8" + Lore.DOT + "&7Locked until the one before it"));
			if (Perms.isAdmin(player)) {
				set(BAR + 7, Icon.of(Items.COMMAND_BLOCK).name("&dAdmin: skip the whole tree").lore("&7Researches every node and every",
					"&7side node with nothing asked.", "&8Only admins see this.", "", "&eClick, then confirm"),
					() -> Confirm.ask(player, "&dSkip the whole tree", Icon.of(Items.COMMAND_BLOCK).name("&dResearch everything").lore("&7Nothing gathered, no coins."),
						() -> {
							Research.skip(player, null);
							ResearchMenu.open(player);
						}));
			}
			fill(Icon.blank());
		}

		private Icon progressIcon() {
			int total = ResearchTree.all().size();
			int done = 0;
			for (ResearchNode node : ResearchTree.all()) {
				done += Research.unlocked(player, node.id()) ? 1 : 0;
			}
			List<String> lore = new ArrayList<>();
			lore.add(Lore.squares(done, total, "&b"));
			lore.add("");
			lore.add("&7Bonuses you have for good");
			StatMap mastery = Research.masteryStats(player);
			boolean any = false;
			for (Stat stat : Stat.values()) {
				double amount = mastery.get(stat);
				if (amount > 0) {
					lore.add("&a+" + Research.formatNumber(amount) + " &f" + stat.displayName());
					any = true;
				}
			}
			if (!any) {
				lore.add("&8None yet. Every node gives one.");
			}
			if (Research.costFactor(player) > 1) {
				lore.add("");
				lore.addAll(Lore.wrap("&7", "Your team shares this tree. What any of you gathers counts, and it asks for "
					+ Math.round((Research.costFactor(player) - 1) * 100) + "% more."));
			}
			return Icon.of(Items.WRITABLE_BOOK).name("&bYour research").lore(lore);
		}
	}

	// ================================= One node =================================

	private static final class NodeView extends Menu {
		private final ResearchNode node;

		NodeView(ServerPlayer player, ResearchNode node) {
			super(player, "&8" + node.name(), 6);
			this.node = node;
			// The counts move while the player has it open, when a teammate gathers something.
			autoRefresh(40);
		}

		@Override
		protected void draw() {
			State state = state(player, node);
			set(4, nodeIcon(player, node, false));

			// What to do, one icon each, left to right.
			int slot = 10;
			for (String parentId : node.parents()) {
				ResearchNode parent = ResearchTree.get(parentId);
				if (parent != null && !Research.unlocked(player, parentId) && slot <= 16) {
					set(slot++, Icon.gui("locked").name("&cResearch " + parent.name() + " first").lore("&eClick to go to it"), () -> openNode(player, parent));
				}
			}
			for (ResearchNode.Req req : node.requirements()) {
				if (slot <= 16) {
					set(slot++, reqIcon(req), () -> {
						if (CustomItems.find(req.itemId()) != null) {
							ItemBrowser.openItem(player, req.itemId());
						}
					});
				}
			}
			if (node.coins() > 0 && slot <= 16) {
				long cost = Research.coins(player, node);
				long purse = Coins.purse(player.getUUID());
				boolean paid = state == State.DONE;
				set(slot, Icon.of(Items.GOLD_NUGGET).name((paid || purse >= cost ? "&a" : "&c") + "Pay " + Txt.num(cost) + " coins").lore(
					paid ? Lore.DONE + "&aPaid" : Lore.need(purse >= cost, "You have " + Txt.num(purse) + " coins"),
					"&7The coins are taken when you research it.",
					"&7They are the only thing that is."));
			}

			// The one button.
			if (state == State.DONE) {
				set(22, Icon.gui("ready").name("&a&lRESEARCHED").lore("&7You have " + bonus(node) + " &7for good", "&7and everything below."));
			} else if (state == State.READY) {
				List<String> lore = new ArrayList<>();
				lore.add("&7You have everything it asks for.");
				if (node.coins() > 0) {
					lore.add("&7It costs &6" + Txt.num(Research.coins(player, node)) + " coins&7.");
				}
				lore.add("&7You keep what you gathered.");
				lore.add("");
				lore.add("&eClick to research it!");
				set(22, Icon.gui("confirm").name("&a&lRESEARCH " + node.name().toUpperCase(java.util.Locale.ROOT)).lore(lore).glint(), () -> {
					if (!Research.unlock(player, node)) {
						refresh();
					}
				});
			} else {
				List<String> lore = new ArrayList<>();
				lore.add("&7Still to do");
				for (String line : todo(player, node)) {
					if (line.startsWith(Lore.MISSING)) {
						lore.add(line);
					}
				}
				lore.add("");
				lore.add("&7Keep playing. This fills in by itself.");
				set(22, Icon.gui("locked").name("&cNot ready yet").lore(lore));
			}

			// What it opens: the things themselves, so they can be seen and clicked.
			List<CustomItem> unlocks = ResearchTree.unlocksFor(node.id());
			set(18, Icon.of(Items.KNOWLEDGE_BOOK).name("&eWhat you unlock").lore("&f" + unlocks.size() + " &7new things to make.",
				"&7They are in the two rows below.", "", "&eClick to see them all, set by set"), () -> showUnlocks(unlocks));
			set(26, Icon.of(Items.NETHER_STAR).name(bonus(node)).lore("&7Yours for good once this is researched."));
			for (int i = 0; i < unlocks.size() && i < SHOWN; i++) {
				CustomItem item = unlocks.get(i);
				set(27 + i, Icon.of(CustomItems.stack(item.id(), 1)).lore("", "&eClick to see how it is made"), () -> ItemBrowser.openItem(player, item.id()));
			}
			if (unlocks.size() > SHOWN) {
				set(44, Icon.gui("more").name("&eAnd " + (unlocks.size() - SHOWN) + " more").lore("&eClick to see them all, set by set"), () -> showUnlocks(unlocks));
			}
			set(bottom(4), Icon.of(Items.BEACON).name("&bThe whole tree"), () -> ResearchMenu.open(player));
			if (state != State.DONE && Perms.isAdmin(player)) {
				set(bottom(6), Icon.of(Items.COMMAND_BLOCK).name("&dAdmin: skip this node").lore("&7Researches it and everything before",
					"&7it with nothing gathered and no coins.", "&8Only admins see this.", "", "&eClick to skip"), () -> {
						if (Research.skip(player, node)) {
							celebrate(player, node);
						}
					});
			}
		}

		private void showUnlocks(List<CustomItem> unlocks) {
			FamilyMenu.open(player, node.name() + " unlocks", unlocks, item -> List.of());
		}

		/** One thing to gather: the item itself, how many, and a bar of how far along it is. */
		private Icon reqIcon(ResearchNode.Req req) {
			boolean met = Research.reqMet(player, node, req);
			int need = Research.need(player, req);
			int have = Math.min(need, Research.have(player, node, req));
			ItemStack stack = CustomItems.resolve(req.itemId(), Math.clamp(need, 1, 64));
			List<String> lore = new ArrayList<>();
			lore.add(Lore.squares(have, need, met ? "&a" : "&e"));
			lore.add("");
			if (met) {
				lore.add(Lore.DONE + "&aDone");
			} else {
				lore.add("&7It counts what you mine, loot, fish");
				lore.add("&7and craft. You keep the items.");
			}
			if (CustomItems.find(req.itemId()) != null) {
				lore.add("");
				lore.add("&eClick to see where it comes from");
			}
			Icon icon = Icon.plain(stack).name((met ? "&a" : "&f") + "Gather " + need + " " + label(req)).lore(lore);
			return met ? icon.glint() : icon;
		}
	}

	// ================================= Research complete =================================

	private static final class CompleteView extends Menu {
		private final ResearchNode node;

		CompleteView(ServerPlayer player, ResearchNode node) {
			super(player, "&2&lRESEARCH COMPLETE!", 6);
			this.node = node;
		}

		@Override
		protected boolean framed() {
			return false;
		}

		@Override
		protected void draw() {
			List<CustomItem> unlocks = ResearchTree.unlocksFor(node.id());
			Item pane = Items.STAINED_GLASS_PANE.lime();
			for (int slot = 0; slot < 18; slot++) {
				set(slot, Icon.of(pane).name("&a&lRESEARCH COMPLETE!"));
			}
			set(4, Icon.of(node.icon()).name("&a&l" + node.name()).lore("&7You researched it!", "", "&7You now have " + bonus(node) + " &7for good",
				"&7and &f" + unlocks.size() + " &7new things to make.").glint());
			set(11, Icon.of(Items.NETHER_STAR).name(bonus(node)).lore("&7Yours for good.").glint());
			set(13, Icon.gui("confirm").name("&a&lRESEARCH COMPLETE!").lore("&f" + node.name(), "&8" + node.branch().title).glint());
			set(15, Icon.of(Items.KNOWLEDGE_BOOK).name("&f" + unlocks.size() + " &enew things to make").lore("&7Some of them are below.", "",
				"&eClick to see them all, set by set"), this::showUnlocks);
			for (int i = 0; i < unlocks.size() && i < 27; i++) {
				CustomItem item = unlocks.get(i);
				set(18 + i, Icon.of(CustomItems.stack(item.id(), 1)).lore("", "&aYou can make this now", "&eClick to see how"), () -> ItemBrowser.openItem(player, item.id()));
			}
			backButton(bottom(0));
			closeButton(bottom(8));
			set(bottom(3), Icon.of(Items.BEACON).name("&bBack to the tree"), () -> ResearchMenu.open(player));
			ResearchNode next = Research.recommended(player);
			if (next != null) {
				set(bottom(4), Icon.of(Items.COMPASS).name("&eNext: " + next.name()).lore("&eClick to go to it"), () -> openNode(player, next));
			}
			set(bottom(5), Icon.of(Items.KNOWLEDGE_BOOK).name("&eEverything it unlocked").lore("&eClick to see it set by set"), this::showUnlocks);
			fill(Icon.blank());
		}

		private void showUnlocks() {
			FamilyMenu.open(player, node.name() + " unlocks", ResearchTree.unlocksFor(node.id()), item -> List.of());
		}
	}
}
