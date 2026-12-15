package com.civilcraft.research;

import com.civilcraft.core.Perms;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Lore;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.Panel;
import com.civilcraft.core.text.Txt;
import com.civilcraft.core.text.Wrap;
import com.civilcraft.economy.Coins;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.ItemBrowser;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Sets;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The research tree on screen. There are four screens and nothing is carried to any of them:
 *
 * <ul>
 * <li>the front page: the trunk along the top and a line down from its last node to a door for every branch;
 * <li>a branch: its nodes in order along one winding track that lights up as each one is done;
 * <li>a node: where it sits on its path, what to gather with how far along each is, one button to research it and the items it opens;
 * <li>research complete, which takes over the screen when a node is done so it cannot be missed with a menu open.
 * </ul>
 *
 * A node counts what the player has come by ({@link Tally}), so it fills in while they play and they keep what they gathered.
 */
public final class ResearchMenu {
	/** How many trunk nodes the front page has a place for, along its top row. */
	static final int TRUNK_ROOM = 4;
	/** How many branches the front page has a door for, under the trunk. */
	static final int DOORS = 8;
	/** How many nodes a branch page has track for. */
	static final int ROOM = Panel.BRANCH_ROOM;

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

	// ================================= Paths =================================

	/** A slot of the whole window by column and row: six rows of the menu, three of the pack, then the hotbar. */
	private static int at(int column, int row) {
		return 9 * row + column;
	}

	/**
	 * Where node index of a branch sits on its page: three to a row, read left to right and then right to left, on rows 1, 3,
	 * 5 and 7. Kept in step with path_cell in tools/gui.py, which draws the track between them.
	 */
	static int pathSlot(int index) {
		int lap = index / 3;
		int step = index % 3;
		return at(lap % 2 == 0 ? 2 + 3 * step : 8 - 3 * step, 1 + 2 * lap);
	}

	/** A stretch of track: lit once the node before it is done, or else the dim track of the panel showing through. */
	private static Icon track(String piece, boolean lit) {
		return lit ? Icon.gui(piece).name("&r").silent() : Icon.blank();
	}

	/** The last trunk node, which opens every branch. */
	private static ResearchNode split() {
		List<ResearchNode> trunk = ResearchTree.byBranch(ResearchBranch.TRUNK);
		return trunk.isEmpty() ? null : trunk.getLast();
	}

	private static boolean branchOpen(ServerPlayer player, ResearchBranch branch) {
		ResearchNode split = split();
		return !branch.isSpecialization() || split == null || Research.unlocked(player, split.id());
	}

	/** A branch as one icon: how far along it is, what it is for and the lines given. */
	private static Icon branchIcon(ServerPlayer player, ResearchBranch branch, String... tail) {
		List<ResearchNode> nodes = ResearchTree.byBranch(branch);
		int done = 0;
		for (ResearchNode node : nodes) {
			done += Research.unlocked(player, node.id()) ? 1 : 0;
		}
		List<String> lore = new ArrayList<>();
		lore.add(Lore.squares(done, nodes.size(), branch.color));
		lore.add("");
		lore.addAll(Lore.wrap("&7", branch.summary));
		if (tail.length > 0) {
			lore.add("");
			lore.addAll(List.of(tail));
		}
		Icon icon = Icon.of(branch.icon).name(branch.color + branch.title).lore(lore);
		return done == nodes.size() && done > 0 ? icon.glint() : icon;
	}

	private static Icon howItWorks() {
		return Icon.of(Items.PAPER).name("&eHow it works").lore(
			"&7Every branch is one path. Its nodes go",
			"&7in order, and the track lights up",
			"&7green as you research each one.",
			"",
			"&7A node asks you to gather things. It",
			"&7counts what you mine, loot, fish and",
			"&7craft while you play, and you keep all of it.",
			"",
			Lore.DONE + "&7Researched",
			"&e" + Lore.DOT + "&7Ready: click it to research",
			"&b" + Lore.DOT + "&7You are working on it",
			"&8" + Lore.DOT + "&7Locked until the one before it");
	}

	// ================================= The front page =================================

	private static final class TreeView extends Menu {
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
			// The trunk along the top, from its tab to the node that opens the branches.
			List<ResearchNode> trunk = ResearchTree.byBranch(ResearchBranch.TRUNK);
			set(at(0, 1), branchIcon(player, ResearchBranch.TRUNK, "&7Everyone starts here. It opens every branch"));
			boolean lit = true;
			for (int i = 0; i < trunk.size() && i < TRUNK_ROOM; i++) {
				ResearchNode node = trunk.get(i);
				set(at(1 + 2 * i, 1), track("path_h", lit));
				set(at(2 + 2 * i, 1), nodeIcon(player, node, true).count(i + 1), () -> openNode(player, node));
				lit = Research.unlocked(player, node.id());
			}
			// From the last of the trunk down to the door of every branch.
			ResearchNode split = split();
			boolean open = branchOpen(player, ResearchBranch.MINING);
			set(at(8, 2), track("path_uld", open));
			for (int column = 2; column < 8; column++) {
				set(at(column, 2), track("path_lrd", open));
			}
			set(at(1, 2), track("path_rd", open));
			int column = 1;
			for (ResearchBranch branch : ResearchBranch.values()) {
				if (!branch.isSpecialization() || column > DOORS) {
					continue;
				}
				set(at(column, 3), track("path_v", open));
				set(at(column, 5), track("path_v", open));
				upTo(at(column, 6), branch);
				Icon door = open || split == null ? branchIcon(player, branch, "&eClick to follow its path")
					: branchIcon(player, branch, Lore.MISSING + "&7Research " + split.name() + " first", "", "&eClick to look along its path");
				set(at(column, 4), door, () -> new BranchView(player, branch).open());
				column++;
			}
			tools();
		}

		/** The node a branch is up to, under its door, or a star once all of it is researched. */
		private void upTo(int slot, ResearchBranch branch) {
			List<ResearchNode> nodes = ResearchTree.byBranch(branch);
			for (int i = 0; i < nodes.size(); i++) {
				ResearchNode node = nodes.get(i);
				if (!Research.unlocked(player, node.id())) {
					set(slot, nodeIcon(player, node, true).count(i + 1), () -> openNode(player, node));
					return;
				}
			}
			set(slot, Icon.of(Items.NETHER_STAR).name(branch.color + "All of " + branch.title + " is researched").glint());
		}

		private void tools() {
			int tools = at(0, 8);
			int bar = at(0, 9);
			backButton(bar);
			closeButton(bar + 8);
			set(tools, progressIcon());
			ResearchNode next = Research.recommended(player);
			if (next == null) {
				set(tools + 2, Icon.of(Items.NETHER_STAR).name("&aThe whole tree is researched").glint());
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
				set(tools + 2, compass, () -> openNode(player, next));
			}
			set(tools + 4, Icon.of(Items.KNOWLEDGE_BOOK).name("&eAll recipes").lore("&7Every item and how it is made"), () -> ItemBrowser.open(player, true, null));
			// The side research has the last two wells of the row.
			int slot = tools + 6;
			for (ResearchPerk.Section section : ResearchPerk.Section.values()) {
				if (slot >= bar) {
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
			set(bar + 4, howItWorks());
			if (Perms.isAdmin(player)) {
				set(bar + 7, Icon.of(Items.COMMAND_BLOCK).name("&dAdmin: skip the whole tree").lore("&7Researches every node and every",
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

	// ================================= One branch =================================

	private static final class BranchView extends Menu {
		private final ResearchBranch branch;

		BranchView(ServerPlayer player, ResearchBranch branch) {
			super(player, "&8" + branch.title, 6, true);
			this.branch = branch;
			// The panel is picked by how long the branch is, which the constructor above could not know yet.
			retitle("&8" + branch.title);
		}

		@Override
		protected char panel() {
			return branch == null ? Panel.RESEARCH : Panel.branch(ResearchTree.byBranch(branch).size());
		}

		@Override
		protected boolean framed() {
			return false;
		}

		@Override
		protected void draw() {
			List<ResearchNode> nodes = ResearchTree.byBranch(branch);
			boolean open = branchOpen(player, branch);
			ResearchNode split = split();
			int from = at(0, 1);
			if (open || split == null) {
				set(from, branchIcon(player, branch, "&7Its nodes go in order along the track"));
			} else {
				set(from, branchIcon(player, branch, Lore.MISSING + "&7Research " + split.name() + " first", "", "&eClick to go to it"),
					() -> openNode(player, split));
			}
			boolean lit = open;
			ResearchNode next = null;
			for (int i = 0; i < nodes.size() && i < ROOM; i++) {
				ResearchNode node = nodes.get(i);
				int to = pathSlot(i);
				lay(from, to, lit);
				set(to, nodeIcon(player, node, true).count(i + 1), () -> openNode(player, node));
				lit = Research.unlocked(player, node.id());
				if (!lit && next == null) {
					next = node;
				}
				from = to;
			}

			set(at(0, 8), branchBonuses(nodes));
			if (next == null) {
				set(at(4, 8), Icon.of(Items.NETHER_STAR).name(branch.color + "This whole path is researched").glint());
			} else {
				ResearchNode target = next;
				List<String> lore = new ArrayList<>(todo(player, target));
				lore.add("");
				lore.add("&eClick to go to it");
				set(at(4, 8), Icon.of(Items.COMPASS).name("&eNext on this path: " + target.name()).lore(lore), () -> openNode(player, target));
			}
			set(at(8, 8), Icon.of(Items.KNOWLEDGE_BOOK).name("&eAll recipes").lore("&7Every item and how it is made"), () -> ItemBrowser.open(player, true, null));
			int bar = at(0, 9);
			backButton(bar);
			set(bar + 4, howItWorks());
			if (Perms.isAdmin(player) && next != null && !nodes.isEmpty()) {
				set(bar + 7, Icon.of(Items.COMMAND_BLOCK).name("&dAdmin: skip this path").lore("&7Researches every node on it and",
					"&7everything before it with nothing asked.", "&8Only admins see this.", "", "&eClick to skip"), () -> {
						Research.skip(player, nodes.getLast());
						refresh();
					});
			}
			closeButton(bar + 8);
			fill(Icon.blank());
		}

		/** Track from one stop to the next: along the row, or down from the end of one row to the start of the next. */
		private void lay(int from, int to, boolean lit) {
			if (from / 9 == to / 9) {
				for (int slot = Math.min(from, to) + 1; slot < Math.max(from, to); slot++) {
					set(slot, track("path_h", lit));
				}
			} else {
				set(from + 9, track("path_v", lit));
			}
		}

		private Icon branchBonuses(List<ResearchNode> nodes) {
			List<String> lore = new ArrayList<>();
			int done = 0;
			for (ResearchNode node : nodes) {
				if (Research.unlocked(player, node.id())) {
					done++;
					lore.add(bonus(node) + " &8from " + node.name());
				}
			}
			lore.addFirst("");
			lore.addFirst(Lore.squares(done, nodes.size(), branch.color));
			if (done == 0) {
				lore.add("&8Nothing yet. Every node gives a bonus.");
			}
			return Icon.of(Items.WRITABLE_BOOK).name(branch.color + "What this path has given you").lore(lore);
		}
	}

	// ================================= One node =================================

	private static final class NodeView extends Menu {
		/** The wells for what a node opens: eight to a row on five rows. */
		private static final int MAKE_ROWS = 5;
		private final ResearchNode node;

		NodeView(ServerPlayer player, ResearchNode node) {
			super(player, "&8" + node.name(), 6, true);
			this.node = node;
			// The counts move while the player has it open, when a teammate gathers something.
			autoRefresh(40);
		}

		@Override
		protected char panel() {
			return Panel.RESEARCH_NODE;
		}

		@Override
		protected boolean framed() {
			return false;
		}

		@Override
		protected void draw() {
			State state = state(player, node);
			path(state);

			// What to do, one icon each, left to right.
			int slot = at(1, 1);
			int end = at(8, 1);
			for (String parentId : node.parents()) {
				ResearchNode parent = ResearchTree.get(parentId);
				if (parent != null && !Research.unlocked(player, parentId) && slot <= end) {
					set(slot++, Icon.gui("locked").name("&cResearch " + parent.name() + " first").lore("&eClick to go to it"), () -> openNode(player, parent));
				}
			}
			for (ResearchNode.Req req : node.requirements()) {
				if (slot <= end) {
					set(slot++, reqIcon(req), () -> {
						if (CustomItems.find(req.itemId()) != null) {
							ItemBrowser.openItem(player, req.itemId());
						}
					});
				}
			}
			if (node.coins() > 0 && slot <= end) {
				long cost = Research.coins(player, node);
				long purse = Coins.purse(player.getUUID());
				boolean paid = state == State.DONE;
				set(slot, Icon.of(Items.GOLD_NUGGET).name((paid || purse >= cost ? "&a" : "&c") + "Pay " + Txt.num(cost) + " coins").lore(
					paid ? Lore.DONE + "&aPaid" : Lore.need(purse >= cost, "You have " + Txt.num(purse) + " coins"),
					"&7The coins are taken when you research it.",
					"&7They are the only thing that is."));
			}

			// The one button, with what it gives on either side.
			set(at(2, 3), Icon.of(Items.NETHER_STAR).name(bonus(node)).lore("&7Yours for good once this is researched."));
			if (state == State.READY) {
				set(at(4, 3), button(state), () -> {
					if (!Research.unlock(player, node)) {
						new NodeView(player, node).open();
					}
				});
			} else {
				set(at(4, 3), button(state));
			}
			List<CustomItem> unlocks = ResearchTree.unlocksFor(node.id());
			set(at(6, 3), Icon.of(Items.KNOWLEDGE_BOOK).name("&f" + unlocks.size() + " &enew things to make").lore("&7They are in the rows below.", "",
				"&eClick to see them set by set"), this::showUnlocks);

			// What it opens: the things themselves, so they can be seen and clicked.
			int room = 8 * MAKE_ROWS;
			for (int i = 0; i < unlocks.size() && i < room; i++) {
				int place = at(1 + i % 8, 4 + i / 8);
				if (i == room - 1 && unlocks.size() > room) {
					set(place, Icon.gui("more").name("&eAnd " + (unlocks.size() - room + 1) + " more").lore("&eClick to see them all, set by set"), this::showUnlocks);
					break;
				}
				CustomItem item = unlocks.get(i);
				set(place, Icon.of(CustomItems.stack(item.id(), 1)).lore("", "&eClick to see how it is made"), () -> ItemBrowser.openItem(player, item.id()));
			}

			int bar = at(0, 9);
			backButton(bar);
			set(bar + 3, Icon.of(node.branch().icon).name(node.branch().color + "The " + node.branch().title + " path"), () -> new BranchView(player, node.branch()).open());
			set(bar + 4, Icon.of(Items.BEACON).name("&bThe whole tree"), () -> ResearchMenu.open(player));
			if (state != State.DONE && Perms.isAdmin(player)) {
				set(bar + 6, Icon.of(Items.COMMAND_BLOCK).name("&dAdmin: skip this node").lore("&7Researches it and everything before",
					"&7it with nothing gathered and no coins.", "&8Only admins see this.", "", "&eClick to skip"), () -> {
						if (Research.skip(player, node)) {
							celebrate(player, node);
						}
					});
			}
			closeButton(bar + 8);
			fill(Icon.blank());
		}

		/** The top row: the node before it on its path, this one, and the one after, joined by track. */
		private void path(State state) {
			List<ResearchNode> line = ResearchTree.byBranch(node.branch());
			int index = line.indexOf(node);
			ResearchNode before = index > 0 ? line.get(index - 1) : node.branch().isSpecialization() ? split() : null;
			ResearchNode after = index >= 0 && index + 1 < line.size() ? line.get(index + 1) : null;
			if (before == null) {
				set(at(0, 0), branchIcon(player, node.branch(), "&7The start of the path"));
			} else {
				Icon icon = nodeIcon(player, before, true);
				set(at(0, 0), index > 0 ? icon.count(index) : icon, () -> openNode(player, before));
			}
			boolean beforeDone = before == null || Research.unlocked(player, before.id());
			for (int column = 1; column < 4; column++) {
				set(at(column, 0), track("path_h", beforeDone));
				set(at(column + 4, 0), track("path_h", state == State.DONE));
			}
			set(at(4, 0), nodeIcon(player, node, false).count(index + 1));
			if (after == null) {
				set(at(8, 0), Icon.of(Items.NETHER_STAR).name(node.branch().color + "The end of the " + node.branch().title + " path")
					.lore("&7Nothing comes after this node."));
			} else {
				set(at(8, 0), nodeIcon(player, after, true).count(index + 2), () -> openNode(player, after));
			}
		}

		private Icon button(State state) {
			if (state == State.DONE) {
				return Icon.gui("ready").name("&a&lRESEARCHED").lore("&7You have " + bonus(node) + " &7for good", "&7and everything below.");
			}
			if (state == State.READY) {
				List<String> lore = new ArrayList<>();
				lore.add("&7You have everything it asks for.");
				if (node.coins() > 0) {
					lore.add("&7It costs &6" + Txt.num(Research.coins(player, node)) + " coins&7.");
				}
				lore.add("&7You keep what you gathered.");
				lore.add("");
				lore.add("&eClick to research it!");
				return Icon.gui("confirm").name("&a&lRESEARCH " + node.name().toUpperCase(java.util.Locale.ROOT)).lore(lore).glint();
			}
			List<String> lore = new ArrayList<>();
			lore.add("&7Still to do");
			for (String line : todo(player, node)) {
				if (line.startsWith(Lore.MISSING)) {
					lore.add(line);
				}
			}
			lore.add("");
			lore.add("&7Keep playing. This fills in by itself.");
			return Icon.gui("locked").name("&cNot ready yet").lore(lore);
		}

		private void showUnlocks() {
			new UnlocksView(player, node).open();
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
			super(player, "&2&l" + node.name(), 6, true);
			this.node = node;
		}

		@Override
		protected char panel() {
			return Panel.RESEARCH_DONE;
		}

		@Override
		protected boolean framed() {
			return false;
		}

		@Override
		protected void draw() {
			List<CustomItem> unlocks = ResearchTree.unlocksFor(node.id());
			set(at(2, 2), Icon.of(Items.NETHER_STAR).name(bonus(node)).lore("&7Yours for good.").glint());
			set(at(4, 2), Icon.of(node.icon()).name("&a&l" + node.name()).lore("&7You researched it!", "&8" + node.branch().title, "",
				"&7You now have " + bonus(node) + " &7for good", "&7and &f" + unlocks.size() + " &7new things to make.").glint());
			set(at(6, 2), Icon.of(Items.KNOWLEDGE_BOOK).name("&f" + unlocks.size() + " &enew things to make").lore("&7They are below.", "",
				"&eClick to see them set by set"), this::showUnlocks);
			int room = 9 * 6;
			for (int i = 0; i < unlocks.size() && i < room; i++) {
				int place = at(i % 9, 3 + i / 9);
				if (i == room - 1 && unlocks.size() > room) {
					set(place, Icon.gui("more").name("&eAnd " + (unlocks.size() - room + 1) + " more").lore("&eClick to see them all, set by set"), this::showUnlocks);
					break;
				}
				CustomItem item = unlocks.get(i);
				set(place, Icon.of(CustomItems.stack(item.id(), 1)).lore("", "&aYou can make this now", "&eClick to see how"), () -> ItemBrowser.openItem(player, item.id()));
			}
			int bar = at(0, 9);
			backButton(bar);
			set(bar + 2, Icon.of(node.branch().icon).name(node.branch().color + "Back to the " + node.branch().title + " path"),
				() -> new BranchView(player, node.branch()).open());
			set(bar + 3, Icon.of(Items.BEACON).name("&bBack to the tree"), () -> ResearchMenu.open(player));
			ResearchNode next = Research.recommended(player);
			if (next != null) {
				set(bar + 5, Icon.of(Items.COMPASS).name("&eNext: " + next.name()).lore("&8" + next.branch().title, "", "&eClick to go to it"),
					() -> openNode(player, next));
			}
			closeButton(bar + 8);
			fill(Icon.blank());
		}

		private void showUnlocks() {
			new UnlocksView(player, node).open();
		}
	}

	// ================================= What a node opens =================================

	/**
	 * What a node opens over the whole window. A set has a row: its stand on the left, then its armour, weapons and tools, with
	 * the last place given to a button when there are more than fit. The stand and the button both open the set on a page of
	 * its own. Under the sets, everything that belongs to none stands in columns under a heading for what it is.
	 */
	private static final class UnlocksView extends Menu {
		private final ResearchNode node;
		private final List<Unlocks.Page> pages;
		private int page;

		UnlocksView(ServerPlayer player, ResearchNode node) {
			super(player, "&8" + node.name() + " unlocks", 6, true);
			this.node = node;
			this.pages = Unlocks.sort(ResearchTree.unlocksFor(node.id())).pages();
			// The window was titled before the pages were known, with the art of a page that is sets all the way down.
			retitle("&8" + node.name() + " unlocks");
		}

		@Override
		protected char panel() {
			return Panel.unlocks(pages == null ? Unlocks.ROWS : pages.get(page).headingRow());
		}

		@Override
		protected boolean framed() {
			return false;
		}

		@Override
		protected void draw() {
			Unlocks.Page shown = pages.get(page);
			int row = 0;
			for (Unlocks.Line set : shown.sets()) {
				setRow(row++, set);
			}
			for (int column = 0; column < shown.columns().size(); column++) {
				Unlocks.Column stack = shown.columns().get(column);
				set(at(column, row), Icon.of(stack.group().icon()).name("&f" + stack.group().label())
					.lore("&7" + stack.items().size() + (stack.items().size() == 1 ? " thing" : " things") + " in this column"));
				for (int i = 0; i < stack.items().size(); i++) {
					set(at(column, row + 1 + i), unlock(player, node, stack.items().get(i)), browse(player, stack.items().get(i)));
				}
			}
			int bar = at(0, 9);
			backButton(bar);
			if (page > 0) {
				set(bar + 3, Icon.gui("prev").name("&ePrevious page"), () -> turn(-1));
			}
			int all = ResearchTree.unlocksFor(node.id()).size();
			set(bar + 4, Icon.of(node.icon()).name("&f" + node.name()).lore("&7Opens &f" + all + " &7things to make",
				pages.size() > 1 ? "&8Page " + (page + 1) + " of " + pages.size() : "&8All on this page"));
			if (page < pages.size() - 1) {
				set(bar + 5, Icon.gui("next").name("&eNext page"), () -> turn(1));
			}
			closeButton(bar + 8);
			fill(Icon.blank());
		}

		/** The art under a page depends on how many rows of it are sets, so a turned page is opened afresh. */
		private void turn(int by) {
			page += by;
			retitle("&8" + node.name() + " unlocks");
			refresh();
		}

		private void setRow(int row, Unlocks.Line set) {
			List<CustomItem> items = set.inOrder();
			Runnable whole = () -> new SetView(player, node, set).open();
			set(at(0, row), Icon.of(Items.ARMOR_STAND).name("&f" + set.name()).lore("&7" + items.size() + " pieces", "", "&eClick to see the whole set"), whole);
			boolean spills = items.size() > Unlocks.ROW_ROOM;
			int shown = spills ? Unlocks.ROW_ROOM - 1 : items.size();
			for (int i = 0; i < shown; i++) {
				set(at(1 + i, row), unlock(player, node, items.get(i)), browse(player, items.get(i)));
			}
			if (spills) {
				set(at(Unlocks.ROW_ROOM, row), Icon.gui("more").name("&eAnd " + (items.size() - shown) + " more")
					.lore("&7The rest of " + set.name(), "", "&eClick to see the whole set"), whole);
			}
		}
	}

	/** An item a node opens, as it shows on the pages above: whether it is the player's yet, and that a click shows how it is made. */
	private static Icon unlock(ServerPlayer player, ResearchNode node, CustomItem item) {
		boolean done = Research.unlocked(player, node.id());
		return Icon.of(CustomItems.stack(item.id(), 1)).lore("", done ? "&aYou can make this" : "&8Yours once " + node.name() + " is researched",
			"&eClick to see how it is made");
	}

	private static Runnable browse(ServerPlayer player, CustomItem item) {
		return () -> ItemBrowser.openItem(player, item.id());
	}

	/**
	 * One set on a page of its own: the armour down a stand on the left as it is worn, its weapons and its tools in two blocks
	 * beside it, and under the bar what wearing it does and what it is made of. Kept in step with set_page in tools/gui.py.
	 */
	private static final class SetView extends Menu {
		/** Places for weapons, and as many again for tools: three rows of five. */
		static final int BLOCK = 15;
		private static final int ACROSS = 5;
		private final ResearchNode node;
		private final Unlocks.Line set;

		SetView(ServerPlayer player, ResearchNode node, Unlocks.Line set) {
			super(player, "&8" + set.name(), 6, true);
			this.node = node;
			this.set = set;
		}

		@Override
		protected char panel() {
			return Panel.RESEARCH_SET;
		}

		@Override
		protected boolean framed() {
			return false;
		}

		@Override
		protected void draw() {
			for (CustomItem piece : set.armour()) {
				// Helmet on row 1 down to boots on row 4, whichever of them the set has.
				int row = 1 + piece.kind().ordinal() - ItemKind.HELMET.ordinal();
				set(at(1, row), unlock(player, node, piece), browse(player, piece));
			}
			block(set.weapons(), 0);
			block(set.tools(), 3);
			List<String> made = Unlocks.madeOf(set, ACROSS);
			for (int i = 0; i < made.size(); i++) {
				String id = made.get(i);
				Icon icon = Icon.of(CustomItems.resolve(id, 1)).lore("", "&7" + set.name() + " is made of this");
				CustomItem material = CustomItems.find(id);
				if (material == null) {
					set(at(4 + i, 7), icon);
				} else {
					set(at(4 + i, 7), icon.lore("", "&7" + set.name() + " is made of this", "&eClick to see how it is made"), browse(player, material));
				}
			}
			ArmorSet worn = Sets.find(set.key());
			if (worn != null && !worn.bonuses().isEmpty()) {
				List<String> lore = new ArrayList<>();
				for (ArmorSet.Bonus bonus : worn.bonuses()) {
					if (!lore.isEmpty()) {
						lore.add("");
					}
					lore.add("&6With " + bonus.pieces() + " worn");
					lore.addAll(Wrap.lines("&7" + bonus.description(false), 36));
				}
				set(at(1, 7), Icon.of(Items.ENCHANTED_BOOK).name("&dWhat wearing it does").lore(lore));
			}
			int bar = at(0, 9);
			backButton(bar);
			set(bar + 4, Icon.of(node.icon()).name("&f" + node.name()).lore("&7" + set.name() + " opens with this node",
				"&f" + set.items().size() + " &7pieces in the set"));
			closeButton(bar + 8);
			fill(Icon.blank());
		}

		/** Up to {@link #BLOCK} items in three rows of five from this row down. The last place says how many are left over. */
		private void block(List<CustomItem> items, int firstRow) {
			boolean spills = items.size() > BLOCK;
			int shown = spills ? BLOCK - 1 : items.size();
			for (int i = 0; i < shown; i++) {
				set(at(4 + i % ACROSS, firstRow + i / ACROSS), unlock(player, node, items.get(i)), browse(player, items.get(i)));
			}
			if (spills) {
				set(at(4 + ACROSS - 1, firstRow + 2), Icon.gui("more").name("&eAnd " + (items.size() - shown) + " more")
					.lore("&7Find them in the item browser."));
			}
		}
	}
}
