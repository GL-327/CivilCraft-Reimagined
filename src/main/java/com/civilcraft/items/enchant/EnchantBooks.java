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
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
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
		// A book says what its enchant does; gear says it for each of the mod's enchants it carries, vanilla ones explain themselves.
		Tooltips.addSection(Tooltips.ENCHANTS + 1, (stack, item, viewer, out) -> {
			if (item.id().equals(ID)) {
				Contents book = read(stack);
				Enchant enchant = book == null ? null : Enchants.get(book.id());
				if (enchant != null && !enchant.text().isEmpty()) {
					out.add(Txt.of("&7" + enchant.describe(book.level())));
					if (enchant.registry()) {
						out.add(Txt.of("&8" + enchant.origin().where));
					}
				}
				return;
			}
			StackEnchants.of(stack).forEach((id, level) -> {
				Enchant enchant = Enchants.get(id);
				if (enchant != null && !enchant.text().isEmpty()) {
					out.add(Txt.of("&8" + enchant.name() + ": &7" + enchant.describe(level)));
				}
			});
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

	/**
	 * A book held at the Lectern: one of ours, or a vanilla enchanted book from a table, a villager or the sea that carries a
	 * single catalog enchant at a level it really has. Anything else is null.
	 */
	public static @Nullable Contents readHeld(ItemStack stack) {
		Contents own = read(stack);
		if (own != null || !stack.is(Items.ENCHANTED_BOOK)) {
			return own;
		}
		ItemEnchantments stored = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
		if (stored.size() != 1) {
			return null;
		}
		for (Object2IntMap.Entry<Holder<Enchantment>> entry : stored.entrySet()) {
			Identifier key = entry.getKey().unwrapKey().map(ResourceKey::identifier).orElse(null);
			Enchant enchant = key == null ? null : Enchants.get(key.getPath());
			int level = entry.getIntValue();
			if (enchant != null && !enchant.custom() && enchant.namespace().equals(key.getNamespace()) && level >= 1 && level <= enchant.max()) {
				return new Contents(enchant.id(), level);
			}
		}
		return null;
	}

	/** Loot ids such as {@code enchant_book:leeching:3}; null for any other id or a level the enchant does not have. */
	public static @Nullable ItemStack resolve(String id) {
		Contents book = parse(id);
		return book == null ? null : of(book.id(), book.level());
	}

	/** The id loot and recipes use for one book. */
	public static String key(String enchant, int level) {
		return ID + ":" + enchant + ":" + level;
	}

	/** True for anything that is written like a book id, whether or not it names a real enchant. */
	public static boolean isKey(String id) {
		return id.startsWith(ID + ":");
	}

	/** What a book id names, or null when it is not one or the enchant does not have that level. */
	public static @Nullable Contents parse(String id) {
		String[] parts = id.split(":");
		if (parts.length != 3 || !parts[0].equals(ID)) {
			return null;
		}
		Enchant enchant = Enchants.get(parts[1]);
		try {
			int level = Integer.parseInt(parts[2]);
			return enchant == null || level < 1 || level > enchant.max() ? null : new Contents(enchant.id(), level);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** "Ember Edge III Book". */
	public static String title(String key) {
		Contents book = parse(key);
		return book == null ? "Enchanted Book" : Enchants.label(book.id(), book.level()) + " Book";
	}

	/** The rarity colour of a book's level: I and II uncommon, III rare, IV epic, V legendary. */
	public static Rarity rarity(int level) {
		return level <= 2 ? Rarity.UNCOMMON : level == 3 ? Rarity.RARE : level == 4 ? Rarity.EPIC : Rarity.LEGENDARY;
	}
}
