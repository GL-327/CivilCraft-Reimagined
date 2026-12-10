package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Station;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Powered armour scrapped from the dead of Division 13 and above, and the intelligence core that rides in it. The
 * Drius helm is not a member of the set: a set holds one piece per slot, so {@code com.civilcraft.drius} counts it as the helmet.
 */
public final class DivisionGear {
	public static final String SET = "division_plate";
	public static final String PLATE_HELM = "division_helmet";
	public static final String DRIUS_HELM = "drius_helm";
	/** Helmets from Division 13 and above that Drius can ride in besides his own: the Redoubt Frame and the Vane Rig. */
	private static final java.util.Set<String> DRIUS_HELMETS = java.util.Set.of(DRIUS_HELM, "redoubt_helmet", "vane_helmet");
	public static final String BONUS = "Mission assist: while on a mission you deal 15% more damage and take 15% less.";

	/** Whether Drius can be installed in the helmet with this id. */
	public static boolean carriesDrius(String helmetId) {
		return DRIUS_HELMETS.contains(helmetId);
	}

	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] IRON = {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS};

	private DivisionGear() {
	}

	public static void register() {
		CustomItem.of("division_scrap", "Division Scrap", ItemKind.MATERIAL, Rarity.RARE)
			.look(Look.of(Items.IRON_NUGGET).model("flat/division_scrap"))
			.lore("&7Scorched on one side. The serial number is still readable.")
			.source(Source.EVENT).sell(1_500).register();
		CustomItem.of("drius_core_fragment", "Drius Core Fragment", ItemKind.MATERIAL, Rarity.EPIC)
			.look(Look.of(Items.PRISMARINE_SHARD).model("flat/drius_core_fragment"))
			.lore("&7A piece of circuit board with a number printed on it.")
			.source(Source.EVENT).sell(12_000).register();
		CustomItem.of("drius_core", "Drius Core", ItemKind.MATERIAL, Rarity.EPIC)
			.look(Look.of(Items.HEART_OF_THE_SEA).model("flat/drius_core"))
			.lore("&7Four fragments pressed back into one. It is warm.")
			.source(Source.CRAFTED).sell(60_000).register();
		Recipe.shapeless("drius_core", 1).with("drius_core_fragment", 4).station(Station.ALTAR).register();

		piece(0, "division_helmet", "Division Helm", 110, 72, 6, 6, 6, 12, 6);
		piece(1, "division_chestplate", "Division Cuirass", 160, 105, 9, 9, 10, 20, 10);
		piece(2, "division_leggings", "Division Greaves", 130, 86, 7, 7, 8, 16, 8);
		piece(3, "division_boots", "Division Boots", 100, 66, 6, 6, 5, 10, 5);
		ArmorSet.of(SET, "Division Plate").bonus(4, BONUS).register();

		CustomItem.of(DRIUS_HELM, "Drius Helm", ItemKind.HELMET, Rarity.LEGENDARY)
			.look(look(0).worn("drius_helm"))
			.stats(HEALTH, 126, DEFENSE, 83, STRENGTH, 7, CRIT_DAMAGE, 7)
			.lore("&7The visor lights up when you put it on.", "&7Counts as a Division Plate helm.")
			.tier(3).source(Source.CRAFTED).sell(150_000).register();
		Recipe.shapeless(DRIUS_HELM, 1).with(PLATE_HELM, 1).with("drius_core", 1).station(Station.ALTAR).register();
	}

	private static final String[] ICON = {"division_helmet", "division_chestplate", "division_leggings", "division_boots"};

	private static Look look(int slot) {
		return Look.of(IRON[slot]).armor(ArmorLook.IRON).trim("vex", "netherite").model(ICON[slot]);
	}

	private static void piece(int slot, String id, String name, double health, double defense, double strength, double critDamage,
		int scrap, int iron, int redstone) {
		CustomItem.of(id, name, KIND[slot], Rarity.EPIC)
			.look(look(slot).worn(SET))
			.stats(HEALTH, health, DEFENSE, defense, STRENGTH, strength, CRIT_DAMAGE, critDamage)
			.set(SET)
			.lore("&7Somebody's issue. Nobody came back for it.")
			.tier(2).source(Source.CRAFTED).sell(25_000).register();
		Costs.of(Recipe.shapeless(id, 1), "division_scrap", scrap, "enchanted_iron", iron, "enchanted_redstone", redstone)
			.station(Station.ALTAR).register();
	}
}
