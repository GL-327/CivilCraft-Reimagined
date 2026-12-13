package com.civilcraft.skills;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** {@code /skills}: the seven skills with their level and progress. */
final class SkillsMenu extends Menu {

	private SkillsMenu(ServerPlayer player) {
		super(player, "&aSkills", Layout.height(Skill.values().length));
	}

	static void open(ServerPlayer player) {
		new SkillsMenu(player).open();
	}

	static Item iconOf(Skill skill) {
		return switch (skill) {
			case COMBAT -> Items.IRON_SWORD;
			case MINING -> Items.IRON_PICKAXE;
			case FARMING -> Items.GOLDEN_HOE;
			case FORAGING -> Items.IRON_AXE;
			case FISHING -> Items.FISHING_ROD;
			case ALCHEMY -> Items.BREWING_STAND;
			case ENCHANTING -> Items.ENCHANTING_TABLE;
		};
	}

	/** Level, progress bar and what the skill has given so far; shared with the skill page header. */
	static Icon summary(ServerPlayer player, Skill skill, boolean clickHint) {
		SkillData data = Skills.data(player);
		int level = data.level(skill);
		double xp = data.xp(skill);
		List<String> lore = new ArrayList<>();
		lore.add("&7Level &f" + level + "&8/&f" + SkillMath.MAX_LEVEL);
		if (level >= SkillMath.MAX_LEVEL) {
			lore.add(SkillText.bar(1, 24, "&a", "&8") + " &aMAX");
		} else {
			double into = SkillMath.into(xp, level);
			long need = SkillMath.toNext(level);
			lore.add(SkillText.bar(into / need, 24, "&a", "&8") + " &7" + Math.round(into * 100 / need) + "%");
			lore.add("&7XP &f" + Txt.num(Math.floor(into)) + "&8/&f" + Txt.num(need));
		}
		lore.add("");
		lore.add("&7Given so far:");
		skill.perLevel.forEach((stat, value) -> lore.add(" " + SkillText.statLine(stat, value * level)));
		if (skill.potionDuration > 0) {
			lore.add(" &d+" + Txt.num(Math.floor(skill.potionDuration * level)) + "% potion duration");
		}
		long perks = data.chosen().stream().filter(perk -> perk.skill == skill).count();
		lore.add("");
		lore.add("&7Perks chosen &f" + perks + "&8/&f" + Perk.MILESTONES.length);
		if (clickHint) {
			lore.add("&eClick for details");
		}
		return Icon.of(iconOf(skill)).name(String.format("&#%06x", skill.color) + "&l" + skill.displayName).lore(lore);
	}

	@Override
	protected void draw() {
		SkillData data = Skills.data(player);
		Skill[] skills = Skill.values();
		int[] slots = Layout.grid(1, skills.length);
		for (int i = 0; i < slots.length; i++) {
			Skill skill = skills[i];
			Icon icon = summary(player, skill, true);
			boolean waiting = hasOpenChoice(data, skill);
			set(slots[i], waiting ? icon.glint() : icon, () -> new SkillPage(player, skill).open());
		}
		set(4, Icon.of(Items.NETHER_STAR).name("&6Total skill levels").lore("&f" + data.totalLevels() + "&8/&f" + skills.length * SkillMath.MAX_LEVEL,
			"", "&7Glowing skills have a perk", "&7waiting to be chosen."));
		SkillAbility active = data.chosenAbility();
		if (active != null) {
			set(bottom(4), Icon.of(active.icon).glint().name("&6★ Active Ability: &f" + active.name)
				.lore("&7Skill: &f" + active.skill.displayName, "&7" + active.description, "&7Cooldown: &f" + active.cooldownSeconds + "s",
					"", "&8You may only pick ONE Skill Tree Ability.", "&8Respec " + active.skill.displayName + " to switch.", "", "&eClick to activate (or run /skill)"),
				() -> {
					close();
					SkillAbility.trigger(player);
				});
		} else {
			set(bottom(4), Icon.of(Items.BLAZE_POWDER).name("&eSkill Tree Ability &7(Pick 1)")
				.lore("&7You have not chosen a Skill Tree Ability yet.", "&7Reach level 5 in any skill and open its",
					"&7page to pick your &f1 &7signature ability."));
		}
	}

	private static boolean hasOpenChoice(SkillData data, Skill skill) {
		for (int milestone : Perk.MILESTONES) {
			if (data.level(skill) >= milestone && data.chosenAt(skill, milestone) == null) {
				return true;
			}
		}
		return false;
	}
}
