package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.StatMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** A G1 armor set. The pieces carry about 22%, 32%, 26% and 20% of the set's health and defense. */
final class Broodsilk {
	private static final int COLOR = 0x4A3566;
	private static final double UPGRADE_FACTOR = 1.5;

	private Broodsilk() {
	}

	static void register() {
		piece("broodsilk_hood", "Broodsilk Hood", ItemKind.HELMET, Items.LEATHER_HELMET, 48, 22, 24, 2);
		piece("broodsilk_robe", "Broodsilk Robe", ItemKind.CHESTPLATE, Items.LEATHER_CHESTPLATE, 70, 32, 40, 3);
		piece("broodsilk_leggings", "Broodsilk Leggings", ItemKind.LEGGINGS, Items.LEATHER_LEGGINGS, 57, 26, 32, 3);
		piece("broodsilk_boots", "Broodsilk Boots", ItemKind.BOOTS, Items.LEATHER_BOOTS, 44, 20, 20, 2);

		ArmorSet.of("broodsilk", "Broodsilk")
			.bonus(2, "Woven plates harden the cloth.", DEFENSE, 25)
			.bonus(4, "You move like something with too many legs, and regain 2 mana every second.", STRENGTH, 25, SPEED, 10)
			.passive(4, player -> Mana.restore(player, 2))
			.upgradedBonus(4, "The silk learned to hunt. You regain 2 mana every second.", STRENGTH, 45, SPEED, 15, CRIT_DAMAGE, 10)
			.register();
	}

	private static void piece(String id, String name, ItemKind kind, Item base, double health, double defense, int silk, int iron) {
		CustomItem.of(id, name, kind, Rarity.RARE)
			.look(Look.of(base).armor(ArmorLook.LEATHER, COLOR))
			.stats(HEALTH, health, DEFENSE, defense)
			.upgraded("Awakened", StatMap.of(HEALTH, Math.round(health * UPGRADE_FACTOR), DEFENSE, Math.round(defense * UPGRADE_FACTOR)))
			.set("broodsilk")
			.lore("&7Cloth that remembers every web it was spun in.")
			.tier(1).source(Source.CRAFTED).sell(6_000).register();
		Recipe.shapeless(id, 1).with("brood_silk", silk).with("enchanted_iron", iron).register();
		Recipe.upgrade(id).with("enchanted_diamond", iron + 2).with("brood_silk", 64).register();
	}
}
