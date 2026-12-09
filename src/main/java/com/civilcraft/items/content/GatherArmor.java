package com.civilcraft.items.content;

import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.stats.Stat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The four-piece armor sets of the gathering lines: stats per piece in the line's column order, a recipe each, one collection gate. */
final class GatherArmor {
	static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	static final Item[] IRON = {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS};
	static final Item[] CHAINMAIL = {Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS};
	static final Item[] GOLD = {Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS};

	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};

	/** One piece: its stat values in column order and its recipe as id and total pairs. */
	record Piece(String id, String name, double[] stats, Object[] cost) {
	}

	private GatherArmor() {
	}

	static double[] v(double... values) {
		return values;
	}

	static Look[] looks(Item[] material, Integer dye, String pattern, String trimMaterial) {
		ArmorLook worn = material == LEATHER ? ArmorLook.LEATHER : material == IRON ? ArmorLook.IRON : material == CHAINMAIL ? ArmorLook.CHAINMAIL : ArmorLook.GOLD;
		Look[] looks = new Look[KIND.length];
		for (int i = 0; i < looks.length; i++) {
			Look look = Look.of(material[i]);
			looks[i] = (dye == null ? look.armor(worn) : look.armor(worn, dye)).trim(pattern, trimMaterial);
		}
		return looks;
	}

	static Object[] pairs(Stat[] columns, double[] values) {
		Object[] pairs = new Object[columns.length * 2];
		for (int i = 0; i < columns.length; i++) {
			pairs[i * 2] = columns[i];
			pairs[i * 2 + 1] = values[i];
		}
		return pairs;
	}

	/** Registers the pieces of a set and their grid recipes, which unlock at {@code collectionTier} ("coal:3"). */
	static void register(String setId, Rarity rarity, int tier, long sellPerPiece, Stat[] columns, Look[] looks, String lore, String collectionTier, Piece... pieces) {
		for (int i = 0; i < pieces.length; i++) {
			Piece piece = pieces[i];
			CustomItem.of(piece.id(), piece.name(), KIND[i], rarity)
				.look(looks[i].worn(setId))
				.stats(pairs(columns, piece.stats()))
				.set(setId)
				.lore(lore)
				.tier(tier).source(Source.CRAFTED).sell(sellPerPiece).register();
			Costs.of(Recipe.shapeless(piece.id(), 1), piece.cost()).gate("collection", collectionTier).register();
		}
	}
}
