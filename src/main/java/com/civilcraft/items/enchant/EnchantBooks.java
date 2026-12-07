package com.civilcraft.items.enchant;

import com.civilcraft.core.text.Txt;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Source;
import com.civilcraft.items.Tooltips;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** The {@code enchant_book} item: one enchant at one level, kept in the stack's enchant data like gear keeps its own. */
public final class EnchantBooks {
	public static final String ID = "enchant_book";

	public record Contents(String id, int level) {
	}

	private EnchantBooks() {
	}

	/** Declares the item; called from the item content list. */
	public static void register() {
		CustomItem.of(ID, "Enchanted Book", ItemKind.STATION, Rarity.UNCOMMON)
			.look(Look.of(Items.ENCHANTED_BOOK).glint())
			.lore("&7Take it to an Enchanting Lectern", "&7to bind it to your gear.")
			.stack(1)
			.source(Source.SHOP)
			.register();
		Tooltips.addSection(Tooltips.ENCHANTS + 1, (stack, item, viewer, out) -> {
			Contents book = item.id().equals(ID) ? read(stack) : null;
			Enchant enchant = book == null ? null : Enchants.get(book.id());
			if (enchant != null && enchant.custom()) {
				out.add(Txt.of("&7" + enchant.describe(book.level())));
			}
		});
	}

	public static ItemStack of(String id, int level) {
		ItemStack book = CustomItems.stack(ID, 1);
		ItemData.setEnchant(book, id, level);
		return book;
	}

	/** The enchant a book carries, or null for anything that is not a valid book. */
	public static @Nullable Contents read(ItemStack stack) {
		CustomItem item = CustomItems.of(stack);
		if (item == null || !item.id().equals(ID)) {
			return null;
		}
		for (Map.Entry<String, Integer> entry : ItemData.of(stack).enchants().entrySet()) {
			return new Contents(entry.getKey(), entry.getValue());
		}
		return null;
	}

	/** Loot ids such as {@code enchant_book:leeching:3}; null for any other id or a level the enchant does not have. */
	public static @Nullable ItemStack resolve(String id) {
		String[] parts = id.split(":");
		if (parts.length != 3 || !parts[0].equals(ID)) {
			return null;
		}
		Enchant enchant = Enchants.get(parts[1]);
		try {
			int level = Integer.parseInt(parts[2]);
			return enchant == null || level < 1 || level > enchant.max() ? null : of(enchant.id(), level);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** The rarity colour of a book's level: I and II uncommon, III rare, IV epic, V legendary. */
	public static Rarity rarity(int level) {
		return level <= 2 ? Rarity.UNCOMMON : level == 3 ? Rarity.RARE : level == 4 ? Rarity.EPIC : Rarity.LEGENDARY;
	}
}
