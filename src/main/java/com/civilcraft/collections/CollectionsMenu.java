package com.civilcraft.collections;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemBrowser;
import com.civilcraft.items.Sets;
import com.civilcraft.items.enchant.EnchantBooks;
import com.civilcraft.skills.Skill;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** {@code /collections}: a page per skill, a bar per collection, and a page per collection with every tier's unlocks. */
final class CollectionsMenu {
	private static final Skill[] CATEGORIES = {Skill.MINING, Skill.FARMING, Skill.FORAGING, Skill.FISHING, Skill.COMBAT};
	private static final Item[] CATEGORY_ICONS = {Items.IRON_PICKAXE, Items.GOLDEN_HOE, Items.IRON_AXE, Items.FISHING_ROD, Items.IRON_SWORD};
	private static final int BAR_WIDTH = 20;

	private CollectionsMenu() {
	}

	static void open(ServerPlayer player) {
		new Categories(player).open();
	}

	/** What a collection unlock looks like in a menu, or null when nothing provides it. */
	private static @Nullable Icon unlockIcon(String unlock, boolean reached) {
		String[] parts = unlock.split(":");
		String status = reached ? "&aUnlocked" : "&8Locked";
		return switch (parts[0]) {
			case "set" -> {
				ArmorSet set = Sets.find(parts[1]);
				List<CustomItem> pieces = set == null ? List.of() : set.pieces();
				yield pieces.isEmpty() ? null : Icon.of(CustomItems.stack(pieces.get(0).id(), 1)).name("&f" + set.name() + " set").lore(status, "&eClick for the recipes");
			}
			case "book" -> Icon.of(EnchantBooks.of(parts[1], Integer.parseInt(parts[2]))).lore(status, "&7Handed over when you reach the tier");
			default -> CustomItems.exists(unlock)
				? Icon.of(CustomItems.stack(unlock, 1)).lore(status, "&eClick for the recipe")
				: null;
		};
	}

	/** The item whose recipe page an unlock opens. */
	private static @Nullable String recipeItem(String unlock) {
		String[] parts = unlock.split(":");
		if (parts[0].equals("book")) {
			return null;
		}
		if (parts[0].equals("set")) {
			ArmorSet set = Sets.find(parts[1]);
			return set == null || set.pieces().isEmpty() ? null : set.pieces().get(0).id();
		}
		return unlock;
	}

	private static final class Categories extends Menu {
		Categories(ServerPlayer player) {
			super(player, "&8Collections", 3);
		}

		@Override
		protected void draw() {
			int[] slots = Layout.row(1, CATEGORIES.length);
			for (int i = 0; i < slots.length; i++) {
				Skill skill = CATEGORIES[i];
				int tiers = 0;
				List<Collection> collections = CollectionTable.of(skill);
				for (Collection collection : collections) {
					tiers += Collecting.tier(player, collection.key());
				}
				set(slots[i], Icon.of(CATEGORY_ICONS[i]).name("&f" + skill.displayName).lore("&7Collections: &f" + collections.size(),
					"&7Tiers: &f" + tiers + "&7/" + collections.size() * Collection.MAX_TIER), () -> new Category(player, skill).open());
			}
		}
	}

	private static final class Category extends Menu {
		private final Skill skill;

		Category(ServerPlayer player, Skill skill) {
			super(player, "&8" + skill.displayName + " collections", Layout.height(CollectionTable.of(skill).size()));
			this.skill = skill;
		}

		@Override
		protected void draw() {
			List<Collection> collections = CollectionTable.of(skill);
			int[] slots = Layout.grid(1, collections.size());
			for (int i = 0; i < slots.length; i++) {
				Collection collection = collections.get(i);
				long count = Collecting.count(player, collection.key());
				int tier = collection.tierOf(count);
				List<String> lore = new ArrayList<>();
				lore.add("&7Tier: &f" + (tier == 0 ? "none" : Txt.roman(tier)) + "&7/" + Txt.roman(Collection.MAX_TIER));
				if (tier < Collection.MAX_TIER) {
					long low = tier == 0 ? 0 : collection.threshold(tier);
					long high = collection.threshold(tier + 1);
					lore.add("&7Next: &f" + Txt.num(count) + "&7/&f" + Txt.num(high) + " &8(" + Math.round(100.0 * (count - low) / (high - low)) + "%)");
					lore.add(bar(count, low, high));
				} else {
					lore.add("&7Collected: &f" + Txt.num(count) + " &6complete");
				}
				lore.add("&eClick to see the unlocks");
				set(slots[i], Icon.of(collection.icon()).name("&f" + collection.name()).lore(lore),
					() -> new Detail(player, collection).open());
			}
		}

		private static String bar(long count, long low, long high) {
			return "&a" + "|".repeat((int) Math.round(BAR_WIDTH * (double) (count - low) / (high - low)))
				+ "&8" + "|".repeat(BAR_WIDTH - (int) Math.round(BAR_WIDTH * (double) (count - low) / (high - low)));
		}
	}

	private static final class Detail extends Menu {
		private final Collection collection;

		Detail(ServerPlayer player, Collection collection) {
			super(player, "&8" + collection.name() + " collection", 6);
			this.collection = collection;
		}

		@Override
		protected void draw() {
			long count = Collecting.count(player, collection.key());
			int tier = collection.tierOf(count);
			// Tiers one to four on the first line and five to seven on the second, each with what it unlocks underneath.
			int[] slots = Layout.grid(1, Collection.MAX_TIER, 2);
			for (int t = 1; t <= Collection.MAX_TIER; t++) {
				boolean reached = t <= tier;
				int slot = slots[t - 1];
				set(slot, Icon.of(reached ? Items.STAINED_GLASS_PANE.lime() : Items.STAINED_GLASS_PANE.gray())
					.name((reached ? "&a" : "&7") + "Tier " + Txt.roman(t)).lore("&7Needs &f" + Txt.num(collection.threshold(t)) + " &7collected",
						reached ? "&aReached" : "&7You have &f" + Txt.num(count)).count(t));
				List<String> unlocks = collection.unlocksAt(t);
				Icon icon = unlocks.isEmpty() ? null : unlockIcon(unlocks.get(0), reached);
				if (icon == null) {
					set(slot + 9, Icon.of(Items.PAPER).name("&7Skill XP and relic bag progress"));
					continue;
				}
				String first = recipeItem(unlocks.get(0));
				Icon other = unlocks.size() > 1 ? unlockIcon(unlocks.get(1), reached) : null;
				String second = other == null ? null : recipeItem(unlocks.get(1));
				if (other != null) {
					icon.lore("&7Also unlocks &f" + other.plainName());
					if (second != null) {
						icon.lore("&eRight click for its recipe");
					}
				}
				set(slot + 9, icon, click -> {
					String item = click.isRight && second != null ? second : first;
					if (item != null) {
						ItemBrowser.openItem(player, item);
					}
				});
			}
			set(4, Icon.of(collection.icon()).name("&f" + collection.name()).lore("&7Collected: &f" + Txt.num(count)));
		}
	}
}
