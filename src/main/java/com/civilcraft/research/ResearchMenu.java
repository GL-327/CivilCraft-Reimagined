package com.civilcraft.research;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Lore;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemBrowser;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.vfx.Sfx;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.elements.GuiElement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The Neural Schematic Matrix GUI ({@code /research}, {@code /r}, {@code /rt}, {@code /tech}).
 * Three interconnected views:
 * 1) Nexus Overview: live lit Foundation Spine circuit splitting into 6 color-coded Specialization Branches.
 * 2) Branch Schematic Graph: horizontal 4-tier conduit graph with live clickable recipe previews underneath.
 * 3) Node Blueprint Console: live requirement checklist (distinguishing Scanned vs Consumed items) + one-click unlock.
 */
public final class ResearchMenu {
	private ResearchMenu() {
	}

	public static void open(ServerPlayer player) {
		HandIns.settle(player);
		new NexusView(player).open();
	}

	public static void openBranch(ServerPlayer player, ResearchBranch branch, @Nullable String focusNodeId) {
		new BranchView(player, branch, focusNodeId).open();
	}

	public static void openNode(ServerPlayer player, ResearchNode node) {
		new NodeConsole(player, node).open();
	}

	private static String bar(int done, int total, String color) {
		return Lore.squares(done, total, color);
	}

	private static Item statePane(ServerPlayer player, ResearchNode node) {
		if (Research.unlocked(player, node.id())) {
			return Items.STAINED_GLASS_PANE.lime();
		}
		if (Research.canResearch(player, node)) {
			return Items.STAINED_GLASS_PANE.yellow();
		}
		if (Research.parentsMet(player, node)) {
			return Items.STAINED_GLASS_PANE.lightBlue();
		}
		return Items.STAINED_GLASS_PANE.gray();
	}

	private static String statusBadge(ServerPlayer player, ResearchNode node) {
		if (Research.unlocked(player, node.id())) {
			return Lore.DONE + "&aResearched";
		}
		if (Research.canResearch(player, node)) {
			return "&e" + Lore.DOT + "Ready to research";
		}
		if (Research.parentsMet(player, node)) {
			int[] progress = Research.progress(player, node);
			return "&b" + Lore.DOT + "Next up &8(" + progress[0] + " of " + progress[1] + " in hand)";
		}
		return "&8" + Lore.DOT + "Locked";
	}

	/** A node as an icon: what it is, what it gives, what it opens and, until it is done, what it still needs. */
	private static Icon nodeIcon(ServerPlayer player, ResearchNode node, boolean selected) {
		boolean done = Research.unlocked(player, node.id());
		boolean ready = Research.canResearch(player, node);
		boolean avail = Research.parentsMet(player, node);
		String prefix = done ? "&a" : ready ? "&e" : avail ? node.branch().color : "&7";
		Icon icon = (done || avail ? Icon.of(node.icon()) : Icon.gui("locked"))
			.name(prefix + (selected ? "\u00BB " : "") + node.name() + " &8tier " + node.tier());
		if (done || ready || selected) {
			icon.glint();
		}
		List<String> lore = new ArrayList<>();
		lore.add(statusBadge(player, node));
		lore.add("");
		lore.addAll(Lore.wrap("&7", node.tagline()));
		lore.add("");
		lore.add(Lore.field("Gives", "&a+" + Research.formatNumber(node.bonusAmount()) + " " + node.bonusStat().displayName() + " &8for good"));
		lore.add(Lore.field("Opens", "&f" + ResearchTree.unlocksFor(node.id()).size() + " recipes"));
		lore.addAll(Lore.wrap("&8", node.unlocksSummary(), Lore.WIDTH, 4));
		if (!done) {
			lore.add("");
			lore.add("&7Needs");
			for (String pId : node.parents()) {
				ResearchNode p = ResearchTree.get(pId);
				if (p != null) {
					lore.add(Lore.need(Research.unlocked(player, p.id()), p.name() + " &8researched"));
				}
			}
			for (ResearchNode.Req req : node.requirements()) {
				lore.add(reqLine(player, node, req));
			}
			if (node.coins() > 0) {
				lore.add(Lore.need(Coins.purse(player.getUUID()) >= Research.coins(player, node), "&6" + Txt.num(Research.coins(player, node)) + " coins"));
			}
			if (Research.costFactor(player) > 1) {
				lore.add("&8Your team makes it cost +" + Math.round((Research.costFactor(player) - 1) * 100) + "%");
			}
		}
		lore.add("");
		if (ready) {
			lore.add("&eShift click to research now");
			lore.add("&eClick to look closer");
		} else {
			lore.add("&eClick to look closer");
		}
		return icon.lore(lore);
	}

	/** One requirement: how many of how many, what, and whether it is kept or used up. */
	private static String reqLine(ServerPlayer player, ResearchNode node, ResearchNode.Req req) {
		boolean ok = Research.reqMet(player, node, req);
		int need = Research.need(player, req);
		int have = Research.have(player, node, req);
		String label = Research.needItem(req.itemId());
		if (req.altItemId() != null) {
			label = label + " &7or &f" + Research.needItem(req.altItemId());
		}
		return Lore.need(ok, Math.min(have, need) + "&7/" + need + " &f" + label + (req.scanned() ? " &8(kept)" : ""));
	}
	// ================================= VIEW 1: NEXUS OVERVIEW =================================
	private static final class NexusView extends Menu {
		NexusView(ServerPlayer player) {
			super(player, "&8Research", 6);
		}

		@Override
		protected boolean framed() {
			return false;
		}

		@Override
		protected void draw() {
			int totalNodes = ResearchTree.all().size();
			int doneNodes = 0;
			for (ResearchNode n : ResearchTree.all()) {
				if (Research.unlocked(player, n.id())) {
					doneNodes++;
				}
			}
			int readyCount = Research.countReady(player);
			StatMap mastery = Research.masteryStats(player);

			// Row 0: where the player stands, what is next and what the tree is
			List<String> progLore = new ArrayList<>();
			progLore.add(bar(doneNodes, totalNodes, "&b"));
			progLore.add("");
			progLore.add("&7Bonuses you have for good");
			boolean anyStat = false;
			for (Stat s : Stat.values()) {
				double v = mastery.get(s);
				if (v > 0) {
					progLore.add("&a+" + Research.formatNumber(v) + " &f" + s.displayName());
					anyStat = true;
				}
			}
			if (!anyStat) {
				progLore.add("&8None yet. Every node gives one.");
			}
			set(0, Icon.of(Items.WRITABLE_BOOK).name("&bYour research").lore(progLore));

			ResearchNode rec = Research.recommended(player);
			if (rec != null) {
				boolean readyNow = Research.canResearch(player, rec);
				List<String> next = new ArrayList<>();
				next.add(statusBadge(player, rec));
				next.add("&8" + rec.branch().title);
				next.add("");
				next.addAll(Lore.wrap("&7", rec.tagline()));
				next.add("");
				next.add("&eClick to go to it");
				Icon comp = Icon.of(Items.COMPASS).name((readyNow ? "&aReady: " : "&eNext: ") + rec.name()).lore(next);
				if (readyNow) {
					comp.glint();
				}
				set(2, comp, () -> openNode(player, rec));
			} else {
				set(2, Icon.of(Items.NETHER_STAR).name("&aThe whole tree is researched").glint());
			}

			List<String> about = new ArrayList<>(Lore.wrap("&7", "You start with the vanilla recipes. Each node opens more of the custom ones and needs the node before it."));
			about.add("");
			about.addAll(Lore.wrap("&7", "A node takes resources. Anything marked (kept) is only checked and stays in your pack."));
			if (Research.costFactor(player) > 1) {
				about.add("");
				about.addAll(Lore.wrap("&7", "Your team shares one tree, so it costs " + Math.round((Research.costFactor(player) - 1) * 100) + "% more to push on."));
			}
			set(4, Icon.of(Items.BEACON).name("&bThe research tree").lore(about));

			set(6, Icon.of(Items.KNOWLEDGE_BOOK).name("&eBrowse recipes").lore("&7Every item and how it is made"),
				() -> ItemBrowser.open(player, true, null));

			Icon star = Icon.of(Items.NETHER_STAR).name("&a" + readyCount + " ready to research").lore("&eClick to go to one");
			if (readyCount > 0) {
				star.glint();
				set(8, star, () -> {
					ResearchNode next = Research.recommended(player);
					if (next != null) {
						openNode(player, next);
					}
				});
			} else {
				locked(8, "Nothing ready yet", "&7Gather what the next node needs.");
			}
			// Row 1: The Shared Foundation Spine Circuit (Slots 10, 12, 14, 16 with glowing links at 11, 13, 15)
			List<ResearchNode> trunk = ResearchTree.byBranch(ResearchBranch.TRUNK);
			int[] trunkSlots = {10, 12, 14, 16};
			for (int i = 0; i < trunk.size() && i < trunkSlots.length; i++) {
				ResearchNode node = trunk.get(i);
				int slot = trunkSlots[i];
				set(slot, nodeIcon(player, node, false), click -> {
					if (click.shift && Research.canResearch(player, node)) {
						if (Research.unlock(player, node)) {
							refresh();
						}
					} else {
						openNode(player, node);
					}
				});
				if (i + 1 < trunk.size()) {
					ResearchNode next = trunk.get(i + 1);
					Item link = Research.unlocked(player, next.id()) ? Items.STAINED_GLASS_PANE.lime()
						: Research.unlocked(player, node.id()) ? Items.STAINED_GLASS_PANE.lightBlue()
						: Items.STAINED_GLASS_PANE.gray();
					set(slot + 1, Icon.of(link).name("&8━━━▶"));
				}
			}

			// Row 2: Circuit Conduit Bus dropping from Specialization Split (Slot 16 -> 25 -> 19..25)
			boolean splitOpen = Research.unlocked(player, "branch_nexus");
			Item busPane = splitOpen ? Items.STAINED_GLASS_PANE.cyan() : Items.STAINED_GLASS_PANE.gray();
			String busName = splitOpen ? "&b▼ Specialization Bus Energized ▼" : "&8▼ Unlock Specialization Split to open branches ▼";
			for (int col = 1; col <= 7; col++) {
				set(18 + col, Icon.of(busPane).name(busName));
			}

			// Rows 3 & 4: The 6 Specialization Branch Portals
			ResearchBranch[] specs = {
				ResearchBranch.MINING, ResearchBranch.COMBAT, ResearchBranch.FARMING,
				ResearchBranch.ARCANA, ResearchBranch.FISHING, ResearchBranch.EXPLORATION
			};
			int[] specSlots = {28, 30, 32, 34, 37, 39};
			for (int i = 0; i < specs.length; i++) {
				ResearchBranch b = specs[i];
				int slot = specSlots[i];
				set(slot, branchPortalIcon(b, splitOpen), () -> openBranch(player, b, null));
			}

			// Row 5: Footer Bar
			backButton(bottom(0));
			set(bottom(4), Icon.of(Items.PAPER).name("&eWhat the colours mean").lore(
				Lore.DONE + "&7Researched",
				"&e" + Lore.DOT + "&7Ready to research now",
				"&b" + Lore.DOT + "&7Next up: gather what it needs",
				"&8" + Lore.DOT + "&7Locked behind an earlier node"));
			closeButton(bottom(8));
			// The two side sections sit beside the branches, where they are found without looking for them.
			for (ResearchPerk.Section section : ResearchPerk.Section.values()) {
				int owned = 0;
				int all = 0;
				for (ResearchPerk perk : ResearchPerks.all()) {
					if (perk.section() == section) {
						all++;
						owned += ResearchPerks.owned(player, perk) ? 1 : 0;
					}
				}
				List<String> lore = new ArrayList<>();
				lore.add("&f" + owned + "&7/" + all + " researched");
				lore.add("");
				lore.add("&7" + section.summary[0]);
				lore.add("&7" + section.summary[1]);
				lore.add("");
				lore.addAll(Lore.wrap("&8", "Six trees, each forking by what the research is for."));
				lore.add("");
				lore.add("&eClick to open");
				set(section == ResearchPerk.Section.SUPPLY ? 41 : 43, Icon.of(section.icon).name(section.color + section.title).lore(lore),
					() -> PerkMenu.open(player, section));
			}
			// The panel is the schematic board
			for (int s = 0; s < 54; s++) {
				if (getGuiElement(s) == null) {
					set(s, Icon.blank());
				}
			}
		}

		private Icon branchPortalIcon(ResearchBranch branch, boolean splitOpen) {
			List<ResearchNode> nodes = ResearchTree.byBranch(branch);
			int done = 0;
			int ready = 0;
			int recipes = 0;
			for (ResearchNode n : nodes) {
				recipes += ResearchTree.unlocksFor(n.id()).size();
				if (Research.unlocked(player, n.id())) {
					done++;
				} else if (Research.canResearch(player, n)) {
					ready++;
				}
			}
			Icon icon = (splitOpen ? Icon.of(branch.icon) : Icon.gui("locked")).name(branch.color + branch.title);
			if (ready > 0 || (done == nodes.size() && done > 0)) {
				icon.glint();
			}
			List<String> lore = new ArrayList<>();
			lore.add(splitOpen ? bar(done, nodes.size(), branch.color) : Lore.MISSING + "&7Research the Specialization Split first");
			lore.add("");
			lore.addAll(Lore.wrap("&7", branch.summary));
			lore.add("");
			for (ResearchNode n : nodes) {
				String mark = Research.unlocked(player, n.id()) ? Lore.DONE
					: Research.canResearch(player, n) ? "&e" + Lore.DOT
					: Research.parentsMet(player, n) ? "&b" + Lore.DOT : "&8" + Lore.DOT;
				lore.add(mark + "&f" + n.name() + " &8+" + Research.formatNumber(n.bonusAmount()) + " " + n.bonusStat().displayName());
			}
			lore.add("");
			lore.add(Lore.field("Opens", "&f" + recipes + " recipes"));
			if (ready > 0) {
				lore.add("&a" + ready + " ready to research");
			}
			lore.add("&eClick to open");
			return icon.lore(lore);
		}
	}
	// ================================= VIEW 2: BRANCH SCHEMATIC GRAPH =================================
	private static final class BranchView extends Menu {
		private final ResearchBranch branch;
		private String selectedNodeId;

		BranchView(ServerPlayer player, ResearchBranch branch, @Nullable String focusNodeId) {
			super(player, "&8" + branch.color + branch.title, 6);
			this.branch = branch;
			List<ResearchNode> nodes = ResearchTree.byBranch(branch);
			this.selectedNodeId = focusNodeId != null ? focusNodeId : pickDefault(nodes);
		}

		private String pickDefault(List<ResearchNode> nodes) {
			for (ResearchNode n : nodes) {
				if (!Research.unlocked(player, n.id())) {
					return n.id();
				}
			}
			return nodes.isEmpty() ? "first_steps" : nodes.getLast().id();
		}

		@Override
		protected boolean framed() {
			return false;
		}

		@Override
		protected void draw() {
			// Row 0: Quick Branch Switcher Tabs (jump directly between Trunk & all 6 Branches!)
			ResearchBranch[] allBranches = ResearchBranch.values();
			for (int i = 0; i < allBranches.length; i++) {
				ResearchBranch b = allBranches[i];
				Icon tab = Icon.of(b.icon).name((b == branch ? b.color + "\u00BB " : "&7") + b.title)
					.lore(b == branch ? "&aOpen" : "&eClick to open");
				if (b == branch) {
					tab.glint();
				}
				set(i + 1, tab, () -> {
					if (b != branch) {
						openBranch(player, b, null);
					}
				});
			}

			// Row 1: Horizontal Tier Schematic Circuit (Slots 10..16, centered for 2, 3 or 4 nodes)
			List<ResearchNode> nodes = ResearchTree.byBranch(branch);
			int[] slots = switch (nodes.size()) {
				case 2 -> new int[] {12, 14};
				case 3 -> new int[] {11, 13, 15};
				case 5 -> new int[] {10, 11, 13, 15, 16};
				case 6 -> new int[] {10, 11, 12, 14, 15, 16};
				case 7 -> new int[] {10, 11, 12, 13, 14, 15, 16};
				default -> new int[] {10, 12, 14, 16};
			};
			ResearchNode selected = ResearchTree.get(selectedNodeId);
			if (selected == null && !nodes.isEmpty()) {
				selected = nodes.getFirst();
				selectedNodeId = selected.id();
			}

			for (int i = 0; i < nodes.size() && i < slots.length; i++) {
				ResearchNode node = nodes.get(i);
				int slot = slots[i];
				boolean isSel = node.id().equals(selectedNodeId);
				set(slot, nodeIcon(player, node, isSel), click -> {
					if (click.shift && Research.canResearch(player, node)) {
						if (Research.unlock(player, node)) {
							refresh();
						}
					} else if (isSel) {
						openNode(player, node);
					} else {
						selectedNodeId = node.id();
						refresh();
					}
				});
				if (i + 1 < nodes.size()) {
					ResearchNode next = nodes.get(i + 1);
					Item link = Research.unlocked(player, next.id()) ? branch.conduitPane
						: Research.unlocked(player, node.id()) ? Items.STAINED_GLASS_PANE.lightBlue()
						: Items.STAINED_GLASS_PANE.gray();
					set(slot + 1, Icon.of(link).name(branch.color + "━━━▶"));
				}
			}

			// Row 2: Divider bar showing selected node summary + direct Console button
			if (selected != null) {
				ResearchNode selNode = selected;
				Item div = statePane(player, selNode);
				for (int col = 0; col < 9; col++) {
					set(18 + col, Icon.of(div).name(branch.color + selNode.name() + " &8- Click items below to view recipes"));
				}
				boolean ready = Research.canResearch(player, selNode);
				Icon consoleBtn = Icon.of(ready ? Items.EMERALD_BLOCK : Items.SMITHING_TABLE)
					.name(ready ? "&aResearch " + selNode.name() : "&eLook closer: &f" + selNode.name())
					.lore(statusBadge(player, selNode),
						"&7What it needs, and the button to research it");
				if (ready) {
					consoleBtn.glint();
				}
				set(22, consoleBtn, () -> openNode(player, selNode));

				// Rows 3 & 4 (Slots 28..34 and 37..43): Clickable Preview Strip of items unlocked by selected node!
				List<CustomItem> unlocks = ResearchTree.unlocksFor(selNode.id());
				int[] previewSlots = {28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
				int shown = Math.min(unlocks.size(), previewSlots.length);
				for (int i = 0; i < shown; i++) {
					CustomItem ci = unlocks.get(i);
					boolean isUnlocked = Research.unlocked(player, selNode.id());
					Icon preview = Icon.of(CustomItems.stack(ci.id(), 1)).lore(
						"",
						isUnlocked ? Lore.DONE + "&aIn your recipes" : Lore.MISSING + "&7Opens with " + selNode.name(),
						"&eClick for its recipe and stats");
					set(previewSlots[i], preview, () -> ItemBrowser.openItem(player, ci.id()));
				}
				if (unlocks.size() > previewSlots.length) {
					set(bottom(4), Icon.of(Items.BOOKSHELF).name("&eView All " + unlocks.size() + " Unlocked Recipes")
						.lore("&7Browse every item unlocked by &f" + selNode.name()),
						() -> new NodeUnlocksMenu(player, selNode).open());
				} else {
					set(bottom(4), Icon.of(Items.BOOK).name("&7Showing all &f" + unlocks.size() + " &7recipes for " + selNode.name()));
				}
			}

			// Row 5: Footer
			button(bottom(0), Icon.gui("back").name("&eBack to the tree"), () -> ResearchMenu.open(player));
			closeButton(bottom(8));

			for (int s = 0; s < 54; s++) {
				if (getGuiElement(s) == null) {
					set(s, Icon.blank());
				}
			}
		}
	}

	// ================================= VIEW 3: NODE BLUEPRINT CONSOLE =================================
	/**
	 * One node, with a column for each thing it needs. Reading down a column: what it asks for, what has been handed
	 * in towards it ahead of time, and the tray of what is set to go in next. The tray is only a plan. Nothing leaves
	 * the pack until it is confirmed, and it shows the stacks it will take first.
	 */
	private static final class NodeConsole extends Menu {
		private static final int COLUMNS = 5;
		private static final int NEEDS = 10;
		private static final int ON_FILE = 19;
		private static final int TRAY = 28;
		private static final int RESEARCH = 16;
		private static final int CONFIRM = 34;

		private final ResearchNode node;
		/** Pack slot to how many of its stack are set to go. See {@link HandIns#commit}. */
		private final Map<Integer, Integer> tray = new LinkedHashMap<>();

		NodeConsole(ServerPlayer player, ResearchNode node) {
			super(player, "&8" + node.branch().color + node.name(), 5);
			this.node = node;
			// A click on the pack offers that stack to the tray. The click itself never moves it.
			setLockPlayerInventory(true);
			// The pack can change under an open screen, so what is shown is checked again every second.
			autoRefresh(20);
		}

		@Override
		protected boolean framed() {
			return false;
		}

		@Override
		public void onOpen() {
			HandIns.settle(player);
			super.onOpen();
		}

		@Override
		protected void draw() {
			boolean done = Research.unlocked(player, node.id());
			boolean parentsOk = Research.parentsMet(player, node);
			boolean ready = Research.canResearch(player, node);
			if (done) {
				tray.clear();
			} else {
				HandIns.prune(player, node, tray);
			}

			set(4, nodeIcon(player, node, true));
			set(NEEDS - 1, Icon.of(Items.PAPER).name("&fWhat it needs").lore("&7Click one to see how it is made."));

			int column = 0;
			boolean takesHandIns = false;
			for (String pId : node.parents()) {
				ResearchNode parent = ResearchTree.get(pId);
				if (parent != null && column < COLUMNS - 1) {
					boolean ok = Research.unlocked(player, parent.id());
					Icon pIcon = Icon.of(ok ? Items.CONCRETE.lime() : Items.CONCRETE.red())
						.name(Lore.need(ok, parent.name()))
						.lore(ok ? "&7Researched" : "&7Has to be researched first", "", "&eClick to go to it");
					set(NEEDS + column++, pIcon, () -> openNode(player, parent));
				}
			}
			for (ResearchNode.Req req : node.requirements()) {
				if (column >= COLUMNS) {
					break;
				}
				drawNeed(NEEDS + column, req);
				if (HandIns.takes(req) && !done) {
					takesHandIns = true;
					drawOnFile(ON_FILE + column, req);
					drawTray(TRAY + column, req);
				}
				column++;
			}
			if (node.coins() > 0 && column < COLUMNS) {
				long purse = Coins.purse(player.getUUID());
				boolean ok = purse >= Research.coins(player, node);
				set(NEEDS + column, Icon.of(Items.GOLD_INGOT).name(Lore.need(ok, "&6" + Txt.num(Research.coins(player, node)) + " coins"))
					.lore("&7Your purse: &6" + Txt.num(purse), "&7Used up when you research this"));
			}
			if (takesHandIns) {
				set(ON_FILE - 1, Icon.of(Items.CHEST).name("&bOn file").lore(
					"&7What you handed in ahead of time.",
					"&7It is yours until this is researched",
					"&7and you can take it back."));
				set(TRAY - 1, Icon.of(Items.HOPPER).name("&eTray").lore(
					"&7What is set to go in next.",
					"&7Click a stack in your pack to add it.",
					"&7Shift click to add all of that item.",
					"&7Nothing leaves your pack until you confirm."));
				drawConfirm();
			}
			drawResearch(done, parentsOk, ready);

			button(bottom(0), Icon.gui("back").name("&eBack to " + node.branch().title),
				() -> openBranch(player, node.branch(), node.id()));
			int unlockCount = ResearchTree.unlocksFor(node.id()).size();
			set(bottom(4), Icon.of(Items.KNOWLEDGE_BOOK).name("&bAll " + unlockCount + " recipes it opens")
				.lore("&7Every item &f" + node.name() + " &7opens"),
				() -> new NodeUnlocksMenu(player, node).open());
			set(bottom(2), Icon.of(Items.BEACON).name("&7The whole tree"), () -> ResearchMenu.open(player));
			closeButton(bottom(8));

			Item accent = statePane(player, node);
			for (int s = 0; s < 45; s++) {
				if (getGuiElement(s) == null) {
					boolean edge = s < 9 || s >= 36;
					set(s, edge ? Icon.of(accent).name("&r") : Icon.blank());
				}
			}
		}

		/** Top of a column: the item, how much of it there is against how much is asked, and whether it is kept. */
		private void drawNeed(int slot, ResearchNode.Req req) {
			boolean ok = Research.reqMet(player, node, req);
			int need = Research.need(player, req);
			int onFile = HandIns.onFile(player, node, req);
			int carried = Research.countItem(player, req.itemId());
			String display = Research.needItem(req.itemId());
			String inspectId = req.itemId();
			if (req.altItemId() != null) {
				int altCarried = Research.countItem(player, req.altItemId());
				if (altCarried > carried) {
					carried = altCarried;
					inspectId = req.altItemId();
				}
				display = display + " &7or &f" + Research.needItem(req.altItemId());
			}
			List<String> lore = new ArrayList<>();
			lore.add(Lore.need(ok, Math.min(onFile + carried, need) + "&7/" + need));
			if (onFile > 0) {
				lore.add("&8On file  &f" + onFile);
			}
			lore.add("&8In your pack  &f" + carried);
			lore.add(req.scanned()
				? "&bKept: it is only checked and stays with you"
				: "&7Used up when you research this");
			if (CustomItems.find(req.itemId()) != null) {
				lore.add("");
				lore.add("&eClick to see how it is made");
			}
			String clickId = req.itemId();
			set(slot, Icon.of(stackOf(inspectId, need)).name((ok ? "&a" : "&c") + display).lore(lore), () -> {
				if (CustomItems.find(clickId) != null) {
					ItemBrowser.openItem(player, clickId);
				}
			});
		}

		/** Middle of a column: what has been handed in towards this need. A click gives it back. */
		private void drawOnFile(int slot, ResearchNode.Req req) {
			int onFile = HandIns.onFile(player, node, req);
			String display = Research.needItem(req.itemId());
			if (onFile <= 0) {
				set(slot, Icon.of(Items.STAINED_GLASS_PANE.gray()).name("&7Nothing on file").lore(
					"&7Hand &f" + display + " &7in ahead of time",
					"&7and it waits here for this node."));
				return;
			}
			set(slot, Icon.of(stackOf(req.itemId(), onFile)).name("&bOn file: &f" + onFile + "&7/" + Research.need(player, req) + " &f" + display).lore(
				"&7Handed in ahead of time and still yours.",
				"",
				"&eClick to take it back"), () -> {
				int back = HandIns.takeBack(player, node, req);
				if (back > 0) {
					Sfx.playTo(player, SoundEvents.ITEM_PICKUP, 0.6f, 0.9f);
					Txt.actionBar(player, "&7Took back &f" + back + " " + display + (back < onFile ? "&7. No room for the rest." : "&7."));
				} else {
					Txt.actionBar(player, "&cNo room in your pack.");
				}
				refresh();
			});
		}

		/** Bottom of a column: how many of this need are set to go in, shown as the stack that will be taken. */
		private void drawTray(int slot, ResearchNode.Req req) {
			String display = Research.needItem(req.itemId());
			int staged = HandIns.staged(player, node, req, tray);
			int owed = HandIns.owed(player, node, req);
			int carried = 0;
			int stagedSlots = 0;
			for (int pack = 0; pack < HandIns.PACK_SLOTS; pack++) {
				if (HandIns.needFor(player, node, pack) == req) {
					carried += player.getInventory().getItem(pack).getCount();
					stagedSlots += tray.containsKey(pack) ? 1 : 0;
				}
			}
			Icon icon;
			if (staged > 0) {
				icon = Icon.of(stackOf(req.itemId(), staged)).glint().name("&aGoing in: &f" + staged + " " + display).lore(
					"&7From &f" + stagedSlots + " &7pack " + (stagedSlots == 1 ? "slot" : "slots") + ". Still in your pack until you confirm.",
					"",
					"&eClick: add a stack",
					"&eShift click: add all you carry",
					"&eRight click: take it off the tray");
			} else if (owed <= 0) {
				icon = Icon.of(Items.STAINED_GLASS_PANE.lime()).name("&aCovered").lore("&7Nothing more to hand in for " + display + ".");
			} else if (carried <= 0) {
				icon = Icon.of(Items.STAINED_GLASS_PANE.gray()).name("&7Nothing to hand in").lore(
					"&7You carry no " + display + " that can go in.",
					"&7Only an item as it was issued or found",
					"&7can be handed in.");
			} else {
				icon = Icon.of(Items.STAINED_GLASS_PANE.yellow()).name("&eHand in " + display).lore(
					"&8In your pack  &f" + carried,
					"&8Still needed  &f" + owed,
					"",
					"&eClick: put a stack on the tray",
					"&eShift click: put all of it on the tray",
					"&7Or click a stack in your pack below.");
			}
			set(slot, icon, click -> {
				if (click.isRight) {
					tray.keySet().removeIf(pack -> HandIns.needFor(player, node, pack) == req);
				} else if (HandIns.stage(player, node, req, click.shift ? HandIns.Reach.ALL : HandIns.Reach.STACK, -1, tray) == 0) {
					Txt.actionBar(player, owed - staged <= 0 ? "&7That need is already covered." : "&7You carry no more " + display + " that can be handed in.");
				}
				refresh();
			});
		}

		/** The one place anything leaves the pack: it lists what the tray will take and takes it on a click. */
		private void drawConfirm() {
			List<String> lore = new ArrayList<>();
			int total = 0;
			for (ResearchNode.Req req : node.requirements()) {
				int staged = HandIns.takes(req) ? HandIns.staged(player, node, req, tray) : 0;
				if (staged > 0) {
					lore.add("&f" + staged + " &7" + Research.needItem(req.itemId()));
					total += staged;
				}
			}
			if (total == 0) {
				locked(CONFIRM, "The tray is empty",
					"&7Put items on the tray first.",
					"&7What it will take is listed here",
					"&7before anything leaves your pack.");
				return;
			}
			lore.add(0, "&7This will leave your pack:");
			lore.add("");
			lore.add("&7It goes on file for this node. You can");
			lore.add("&7take it back until it is researched.");
			lore.add("");
			lore.add("&eClick: hand it in");
			lore.add("&eRight click: empty the tray");
			set(CONFIRM, Icon.gui("confirm").glint().name("&aHand in &f" + total + (total == 1 ? " item" : " items")).lore(lore), click -> {
				if (click.isRight) {
					tray.clear();
				} else {
					int moved = HandIns.commit(player, node, tray);
					if (moved > 0) {
						Sfx.playTo(player, SoundEvents.ITEM_PICKUP, 0.8f, 1.3f);
						Txt.actionBar(player, "&aHanded in &f" + moved + (moved == 1 ? " item" : " items") + "&a.");
					} else {
						Txt.actionBar(player, "&cNothing on the tray could be handed in.");
					}
				}
				refresh();
			});
		}

		private void drawResearch(boolean done, boolean parentsOk, boolean ready) {
			if (done) {
				set(RESEARCH, Icon.of(Items.CONCRETE.lime()).name("&aResearched").glint().lore(
					Lore.field("Gives", "&a+" + Research.formatNumber(node.bonusAmount()) + " " + node.bonusStat().displayName()),
					"&7Its recipes are in your book."));
			} else if (!parentsOk) {
				String firstMissing = node.parents().stream().filter(p -> !Research.unlocked(player, p)).findFirst().orElse(null);
				ResearchNode missingParent = firstMissing == null ? null : ResearchTree.get(firstMissing);
				set(RESEARCH, Icon.gui("locked").name("&cLocked").lore(
					"&7Research this first:",
					missingParent != null ? "&f" + missingParent.name() : "&7An earlier node",
					"",
					"&eClick to go to it"), () -> {
					if (missingParent != null) {
						openNode(player, missingParent);
					}
				});
			} else if (ready) {
				set(RESEARCH, Icon.of(Items.EMERALD_BLOCK).name("&aResearch " + node.name()).glint().lore(
					"&7You have everything it needs.",
					"&7What is on file is used first.",
					"",
					Lore.field("Gives", "&a+" + Research.formatNumber(node.bonusAmount()) + " " + node.bonusStat().displayName() + " &8for good"),
					Lore.field("Opens", "&f" + ResearchTree.unlocksFor(node.id()).size() + " recipes"),
					"",
					"&eClick to research"), () -> {
					if (Research.unlock(player, node)) {
						refresh();
					}
				});
			} else {
				int[] inHand = Research.progress(player, node);
				set(RESEARCH, Icon.of(Items.GOLD_BLOCK).name("&eNot ready yet").lore(
					"&f" + inHand[0] + " &7of " + inHand[1] + " covered",
					"&7The red ones are still short.",
					"&7Click one to see how it is made."));
			}
		}

		/** A click on the pack: that stack goes on the tray or comes off it, and a shift click adds every stack of the item. */
		@Override
		public boolean onClick(int index, ClickType type, ContainerInput action, @Nullable GuiElement element) {
			int relative = index - getVirtualSize();
			if (relative >= 0 && relative < HandIns.PACK_SLOTS && !Research.unlocked(player, node.id())) {
				// Past the chest the main rows come first, then the hotbar.
				int pack = relative < 27 ? relative + 9 : relative - 27;
				ResearchNode.Req req = HandIns.needFor(player, node, pack);
				String refusal = HandIns.refusal(player, node, pack, tray);
				if (req != null && tray.containsKey(pack) && !type.shift) {
					tray.remove(pack);
				} else if (req != null && refusal == null) {
					HandIns.stage(player, node, req, type.shift ? HandIns.Reach.ALL : HandIns.Reach.SLOT, pack, tray);
				} else if (refusal != null) {
					Txt.actionBar(player, refusal);
				}
				refresh();
			}
			return super.onClick(index, type, action, element);
		}

		/** A stack for show: the item with a count as near the real one as a stack can hold. */
		private static ItemStack stackOf(String itemId, int count) {
			return CustomItems.resolve(itemId, Math.clamp(count, 1, CustomItems.resolve(itemId, 1).getMaxStackSize()));
		}
	}

	/** Full paged list of every custom item unlocked by a single Research Node. */
	private static final class NodeUnlocksMenu extends PagedMenu<CustomItem> {
		private final ResearchNode node;

		NodeUnlocksMenu(ServerPlayer player, ResearchNode node) {
			super(player, "&8Unlocks: " + node.branch().color + node.name());
			this.node = node;
		}

		@Override
		protected List<CustomItem> entries() {
			return ResearchTree.unlocksFor(node.id());
		}

		@Override
		protected Icon icon(CustomItem item) {
			boolean unlocked = Research.unlocked(player, node.id());
			return Icon.of(CustomItems.stack(item.id(), 1)).lore(
				"",
				unlocked ? "&a✔ Unlocked" : "&c✘ Locked behind " + node.name(),
				"&eClick to view recipe");
		}

		@Override
		protected void clicked(CustomItem item, ClickType click) {
			ItemBrowser.openItem(player, item.id());
		}

		@Override
		protected boolean searchable() {
			return true;
		}
	}
}
