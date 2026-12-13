package com.civilcraft.research;

import com.civilcraft.skills.Skill;
import com.civilcraft.stats.Stat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * One node of the two side sections of the research tree. Each discipline has a small tree in each section: a root and
 * two forks of three. A node costs an amount of one resource, handed in, and needs the node before it.
 * {@code slot} is where it sits in the menu and {@code fork} names the fork it belongs to, or is null for a root.
 */
public record ResearchPerk(String id, Section section, ResearchBranch branch, String name, Item icon, int slot, @Nullable String fork,
		@Nullable String parent, String costItem, int costCount, Effect effect) {
	public enum Section {
		SUPPLY("supply", "Supply Lines", "&6", Items.CHEST,
			"Hand in a resource once and the Shopkeepers", "sell it to you from then on."),
		BUFFS("buffs", "Conditioning", "&d", Items.BLAZE_POWDER,
			"Spend resources on small bonuses", "that stay with you for good.");

		public final String id;
		public final String title;
		public final String color;
		public final Item icon;
		public final String[] summary;

		Section(String id, String title, String color, Item icon, String... summary) {
			this.id = id;
			this.title = title;
			this.color = color;
			this.icon = icon;
			this.summary = summary;
		}

		public Section other() {
			return this == SUPPLY ? BUFFS : SUPPLY;
		}
	}

	/** What a node gives once it is researched. */
	public sealed interface Effect {
		String describe();
	}

	/** A flat amount of a stat, for good. */
	public record StatBonus(Stat stat, double amount) implements Effect {
		@Override
		public String describe() {
			return "+" + stat.format(amount) + " " + stat.displayName();
		}
	}

	/** A percentage on the XP one skill gains. It multiplies with every other bonus instead of adding to them. */
	public record SkillXp(Skill skill, double percent) implements Effect {
		@Override
		public String describe() {
			return "x" + Research.formatNumber(1 + percent / 100) + " " + skill.displayName + " XP (+" + Research.formatNumber(percent) + "%, multiplied)";
		}
	}

	/** The Shopkeepers sell this item to the player from now on. */
	public record ShopUnlock(String itemId) implements Effect {
		@Override
		public String describe() {
			return "Shopkeepers sell you " + Research.displayItem(itemId);
		}
	}
}
