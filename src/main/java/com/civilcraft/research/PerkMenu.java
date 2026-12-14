package com.civilcraft.research;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.research.ResearchPerk.Section;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * A side section of the research tree, one discipline at a time: its tabs along the top, the root under them and the two
 * forks running down either side. The pane between the root and a fork carries the fork's name.
 */
final class PerkMenu extends Menu {
	private static final int[] TABS = {1, 2, 3, 5, 6, 7};

	private final Section section;
	private ResearchBranch branch;

	PerkMenu(ServerPlayer player, Section section, ResearchBranch branch) {
		super(player, "&8" + section.title, 6);
		this.section = section;
		this.branch = branch;
	}

	static void open(ServerPlayer player, Section section) {
		new PerkMenu(player, section, ResearchPerks.BRANCHES.getFirst()).open();
	}

	@Override
	protected void draw() {
		for (int i = 0; i < TABS.length && i < ResearchPerks.BRANCHES.size(); i++) {
			ResearchBranch tab = ResearchPerks.BRANCHES.get(i);
			List<ResearchPerk> perks = ResearchPerks.of(section, tab);
			long done = perks.stream().filter(perk -> ResearchPerks.owned(player, perk)).count();
			Icon icon = Icon.of(tab.icon).name(tab.color + tab.title)
				.lore("&7Researched: &f" + done + "&7/&f" + perks.size(), "", tab == branch ? "&aShowing" : "&eClick to show");
			if (tab == branch) {
				icon.glint();
			}
			set(TABS[i], icon, () -> {
				branch = tab;
				refresh();
			});
		}
		List<String> about = new ArrayList<>();
		for (String line : section.summary) {
			about.add("&7" + line);
		}
		about.add("");
		about.add("&7Each node asks for a resource you have gathered");
		about.add("&7and needs the node before it.");
		set(4, Icon.of(section.icon).name(section.color + section.title).lore(about));

		for (ResearchPerk perk : ResearchPerks.of(section, branch)) {
			set(perk.slot(), icon(perk), () -> {
				if (ResearchPerks.research(player, perk)) {
					refresh();
				}
			});
			// The first node of a fork hangs off the root: two panes lead to it, and they carry the fork's name.
			if (perk.fork() != null && perk.slot() == ResearchPerks.LEFT_SLOTS[0]) {
				link(perk, 12, 11);
			} else if (perk.fork() != null && perk.slot() == ResearchPerks.RIGHT_SLOTS[0]) {
				link(perk, 14, 15);
			}
		}
		Section other = section.other();
		set(bottom(4), Icon.of(other.icon).name(other.color + other.title).lore("&7" + other.summary[0], "&7" + other.summary[1], "", "&eClick to open"),
			() -> new PerkMenu(player, other, branch).open());
	}

	private void link(ResearchPerk first, int... slots) {
		ResearchPerk root = ResearchPerks.get(first.parent());
		boolean lit = root != null && ResearchPerks.owned(player, root);
		Item pane = lit ? branch.conduitPane : Items.STAINED_GLASS_PANE.gray();
		for (int slot : slots) {
			set(slot, Icon.of(pane).name(branch.color + first.fork()).lore(lit ? "&7This fork is open." : "&8Research the root to open this fork."));
		}
	}

	private Icon icon(ResearchPerk perk) {
		String effect = perk.effect().describe();
		if (ResearchPerks.owned(player, perk)) {
			return Icon.of(perk.icon()).glint().name("&a" + perk.name()).lore("&7" + effect, "", "&aResearched");
		}
		if (!ResearchPerks.reachable(player, perk)) {
			ResearchPerk parent = ResearchPerks.get(perk.parent());
			return Icon.gui("locked").name("&8" + perk.name())
				.lore("&8" + effect, "", "&cResearch " + (parent == null ? "the node before it" : parent.name()) + " first");
		}
		long have = Tally.count(player, perk.costItem());
		int cost = ResearchPerks.cost(player, perk);
		boolean enough = have >= cost;
		return Icon.of(perk.icon()).count(Math.min(64, cost)).name("&e" + perk.name()).lore(
			"&7" + effect,
			"",
			"&7Gather " + (enough ? "&a" : "&c") + cost + " " + Research.needItem(perk.costItem()) + " &8(" + Math.min(have, cost) + " so far, and you keep them)",
			"",
			enough ? "&eClick to research" : "&cYou need " + (cost - have) + " more");
	}
}
