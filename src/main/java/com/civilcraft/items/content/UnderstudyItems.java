package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Source;
import com.civilcraft.mobs.Loot;
import net.minecraft.world.item.Items;

/**
 * What The Understudy leaves: a joint pin for crafting and its faceplate as a trophy. It also wears three pieces of its own
 * set as a skin. Those are never dropped or sold; they exist so the mob has something to wear.
 */
public final class UnderstudyItems {
	public static final String SET = "understudy";
	public static final String PIN = "understudy_pin";
	public static final String FACEPLATE = "understudy_faceplate";
	public static final String CARAPACE = "understudy_carapace";
	public static final String GREAVES = "understudy_greaves";
	public static final String TREADS = "understudy_treads";

	private static final double FACEPLATE_CHANCE = 0.25;

	public static final Loot LOOT = Loot.of(
		Loot.drop(PIN, 12, 20, 1),
		Loot.rare(FACEPLATE, FACEPLATE_CHANCE));

	private UnderstudyItems() {
	}

	static void register() {
		CustomItem.of(PIN, "Brass Joint Pin", ItemKind.MATERIAL, Rarity.EPIC)
			.look(Look.of(Items.GOLD_NUGGET).model("flat/" + PIN))
			.lore("&7Cut to fit one joint. It fits every joint you try it in.")
			.source(Source.BOSS).sell(150_000).stack(16).register();
		CustomItem.of(FACEPLATE, "Understudy Faceplate", ItemKind.HELMET, Rarity.LEGENDARY)
			.look(Look.of(Items.NETHERITE_HELMET).armor(ArmorLook.NETHERITE).model(FACEPLATE))
			.stats(HEALTH, 175, DEFENSE, 120, STRENGTH, 12, CRIT_DAMAGE, 12)
			.lore("&7One slit of light. It follows whatever you do with your hands.")
			.tier(4).source(Source.BOSS).sell(600_000).register();
		skin(CARAPACE, "Understudy Carapace", ItemKind.CHESTPLATE, Items.NETHERITE_CHESTPLATE);
		skin(GREAVES, "Understudy Greaves", ItemKind.LEGGINGS, Items.NETHERITE_LEGGINGS);
		skin(TREADS, "Understudy Treads", ItemKind.BOOTS, Items.NETHERITE_BOOTS);
		ItemTags.file("Subject remains | Project Charadrius, 1986", PIN, FACEPLATE, CARAPACE, GREAVES, TREADS);
	}

	private static void skin(String id, String name, ItemKind kind, net.minecraft.world.item.Item base) {
		CustomItem.of(id, name, kind, Rarity.LEGENDARY)
			.look(Look.of(base).armor(ArmorLook.NETHERITE).worn(SET).model(id))
			.lore("&7Made for one wearer. It is not issued.")
			.source(Source.BOSS).register();
	}
}
