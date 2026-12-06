package com.civilcraft.skills;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** One skill: where its XP comes from, what each level gives and the perk track with chosen, open and locked milestones. */
final class SkillPage extends Menu {
	private static final int MILESTONES_PER_BAND = 5;

	private final Skill skill;

	SkillPage(ServerPlayer player, Skill skill) {
		super(player, String.format("&#%06x", skill.color) + skill.displayName, 6);
		this.skill = skill;
	}

	@Override
	protected void draw() {
		SkillData data = Skills.data(player);
		set(4, SkillsMenu.summary(player, skill, false));
		for (int i = 0; i < Perk.MILESTONES.length; i++) {
			int milestone = Perk.MILESTONES[i];
			int column = i % MILESTONES_PER_BAND * 2;
			int row = 1 + i / MILESTONES_PER_BAND * 2;
			for (Perk perk : Perk.at(skill, milestone)) {
				set((row + perk.option) * 9 + column, perkIcon(data, perk), () -> pick(perk));
			}
		}
		set(46, sources());
		set(48, perLevel());
		set(50, respecIcon(), this::respec);
		fill(Icon.filler());
		backButton(45);
		closeButton(53);
	}

	private Icon perkIcon(SkillData data, Perk perk) {
		boolean chosen = data.has(perk);
		boolean open = data.canChoose(perk);
		boolean sibling = !chosen && data.chosenAt(skill, perk.level) != null;
		List<String> lore = new ArrayList<>(SkillText.wrap("&7", perk.text));
		lore.add("");
		Icon icon;
		if (chosen) {
			lore.add("&aChosen");
			icon = Icon.of(Items.CONCRETE.lime()).name("&a" + perk.name).glint();
		} else if (open) {
			lore.add("&eClick to choose");
			icon = Icon.of(Items.CONCRETE.yellow()).name("&e" + perk.name);
		} else if (sibling) {
			lore.add("&8Not chosen. Respec to change.");
			icon = Icon.of(Items.CONCRETE.gray()).name("&8" + perk.name);
		} else {
			lore.add("&cUnlocks at level " + perk.level);
			icon = Icon.of(Items.CONCRETE.black()).name("&7" + perk.name);
		}
		return icon.lore(lore).count(perk.level);
	}

	private void pick(Perk perk) {
		SkillData data = Skills.data(player);
		if (!data.canChoose(perk)) {
			return;
		}
		Confirm.ask(player, "&aChoose " + perk.name + "?", Icon.of(Items.CONCRETE.yellow()).name("&e" + perk.name)
			.lore(SkillText.wrap("&7", perk.text)).lore("", "&7Changing it later means a respec."), () -> {
			if (Perks.choose(player, perk) == Perks.Pick.DONE) {
				Txt.send(player, "&aPerk chosen: &f" + perk.name);
			}
			reopen();
		});
	}

	private void respec() {
		long cost = Perks.respecCost(player);
		String price = cost == 0 ? "&aFree this time" : "&6" + Txt.num(cost) + " coins";
		Confirm.ask(player, "&cRespec " + skill.displayName + "?", Icon.of(Items.ANVIL).name("&cClear every " + skill.displayName + " perk")
			.lore("&7You pick them again afterwards.", "", "&7Cost: " + price), () -> {
			if (Perks.respec(player, skill)) {
				Txt.send(player, "&a" + skill.displayName + " perks cleared.");
			} else {
				Txt.send(player, "&cYou need " + Txt.num(cost) + " coins in your purse.");
			}
			reopen();
		});
	}

	/** Back to the overview first, so the page opens with the overview behind it and Back still works. */
	private void reopen() {
		SkillsMenu.open(player);
		new SkillPage(player, skill).open();
	}

	private Icon respecIcon() {
		long cost = Perks.respecCost(player);
		return Icon.of(Items.ANVIL).name("&cRespec").lore("&7Clear every " + skill.displayName + " perk",
			"&7and choose again.", "", cost == 0 ? "&aFree now, then every " + Config.get().skillFreeRespecDays + " days" : "&7Cost: &6" + Txt.num(cost) + " coins");
	}

	private Icon sources() {
		List<String> lore = new ArrayList<>();
		skill.sources.forEach(line -> lore.add("&7" + line));
		return Icon.of(Items.BOOK).name("&eWhere the XP comes from").lore(lore);
	}

	private Icon perLevel() {
		List<String> lore = new ArrayList<>();
		skill.perLevel.forEach((stat, value) -> lore.add(SkillText.statLine(stat, value) + " &7per level &8(" + Txt.num(value * SkillMath.MAX_LEVEL) + " at 50)"));
		if (skill.potionDuration > 0) {
			lore.add("&d+" + Txt.num(skill.potionDuration) + "% potion duration &7per level");
		}
		lore.add("");
		lore.add("&7A perk choice every 5 levels.");
		return Icon.of(Items.NETHER_STAR).name("&eWhat each level gives").lore(lore);
	}
}
