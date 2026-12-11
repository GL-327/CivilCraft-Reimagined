package com.civilcraft.items;

import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
import static com.civilcraft.stats.Stat.MAGIC_FIND;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.content.GearPerks;
import com.civilcraft.items.content.GearPerks.Strike;
import com.civilcraft.items.content.GearPerks.When;
import com.civilcraft.stats.Stat;
import eu.pb4.polymer.core.api.item.PolymerItemUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import org.jspecify.annotations.Nullable;

/**
 * Vanilla armour, weapons and tools get a stat row and a passive of their own on top of the Defense and Damage they already
 * give. The copies made these too; some of the copy stays in them. Nothing changes on the stack: a profile is looked up by
 * item, and its lines are added to what the client is sent.
 */
public final class VanillaGear {
	private record Mat(String prefix, String perk, int tier, Stat stat, int amount, When when, Strike strike) {
	}

	private static final List<Mat> MATS = List.of(
		new Mat("leather", "Supple", 0, SPEED, 2, When.ALWAYS, null),
		new Mat("chainmail", "Rings", 1, DEFENSE, 3, When.SNEAKING, null),
		new Mat("wooden", "Splinter", 0, null, 0, When.ALWAYS, Strike.SHOVE),
		new Mat("stone", "Blunt", 1, null, 0, When.DEEP, Strike.SLOW),
		new Mat("copper", "Patina", 1, DEFENSE, 3, When.WET, Strike.SHOVE),
		new Mat("golden", "Gleam", 1, MAGIC_FIND, 1, When.NETHER, Strike.WEAKEN),
		new Mat("iron", "Steady", 2, DEFENSE, 4, When.HURT, Strike.SLOW),
		new Mat("diamond", "Hard Facet", 3, CRIT_DAMAGE, 5, When.ALWAYS, Strike.GLOW),
		new Mat("netherite", "Unburnt", 4, STRENGTH, 5, When.BURNING, Strike.BURN));

	private static final String[] ARMOUR = {"helmet", "chestplate", "leggings", "boots"};
	private static final ItemKind[] ARMOUR_KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final int[] ARMOUR_HEALTH = {4, 6, 5, 3};
	private static final Map<Item, CustomItem> PROFILES = new HashMap<>();

	private VanillaGear() {
	}

	static void init() {
		for (Mat mat : MATS) {
			int t = mat.tier;
			if (mat.stat != null) {
				for (int i = 0; i < 4; i++) {
					String id = mat.prefix + "_" + ARMOUR[i];
					profile(id, ARMOUR_KIND[i], HEALTH, ARMOUR_HEALTH[i] * (t + 1))
						.ability(GearPerks.worn(mat.perk, "vanilla_" + id, mat.when, mat.stat, mat.amount));
				}
			}
			if (mat.strike != null) {
				profile(mat.prefix + "_sword", ItemKind.SWORD, STRENGTH, 3 + 4 * t, CRIT_DAMAGE, 5 + 5 * t).ability(GearPerks.strike(mat.perk, mat.strike));
				profile(mat.prefix + "_axe", ItemKind.TOOL_AXE, STRENGTH, 2 + 3 * t, FORAGING_FORTUNE, 5 + 5 * t).ability(GearPerks.strike(mat.perk, mat.strike));
				held(mat, "pickaxe", ItemKind.PICKAXE, MINING_FORTUNE, 3 + 3 * t, MINING_SPEED, 10 + 10 * t);
				held(mat, "shovel", ItemKind.SHOVEL, MINING_SPEED, 10 + 5 * t, MINING_SPEED, 15 + 10 * t);
				held(mat, "hoe", ItemKind.HOE, FARMING_FORTUNE, 3 + 3 * t, FARMING_FORTUNE, 5 + 5 * t);
			}
		}
		profile("turtle_helmet", ItemKind.HELMET, HEALTH, 8).ability(GearPerks.worn("Shell", "vanilla_turtle_helmet", When.WET, HEALTH_REGEN, 3));
		profile("bow", ItemKind.BOW, CRIT_CHANCE, 3).ability(GearPerks.strike("Fletched", Strike.SLOW));
		profile("crossbow", ItemKind.BOW, CRIT_DAMAGE, 10).ability(GearPerks.strike("Bolt", Strike.SHOVE));
		profile("trident", ItemKind.SWORD, STRENGTH, 15).ability(GearPerks.worn("Tide Call", "vanilla_trident", When.WET, STRENGTH, 15));
		profile("mace", ItemKind.SWORD, STRENGTH, 20).ability(GearPerks.strike("Crater", Strike.LIFT));

		PolymerItemUtils.CONTEXT_ITEM_CHECK.register((instance, context) -> instance instanceof ItemStack stack && PROFILES.containsKey(stack.getItem()));
		PolymerItemUtils.ITEM_MODIFICATION_EVENT.register((original, client, context) -> {
			CustomItem profile = of(original);
			if (profile != null) {
				List<Component> lines = new ArrayList<>(client.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
				lines.addAll(Tooltips.profileLines(profile));
				client.set(DataComponents.LORE, new ItemLore(lines));
			}
			return client;
		});
	}

	/** The profile of a plain vanilla stack, or null. */
	public static @Nullable CustomItem of(ItemStack stack) {
		return stack.isEmpty() || CustomItems.of(stack) != null ? null : PROFILES.get(stack.getItem());
	}

	private static void held(Mat mat, String piece, ItemKind kind, Stat perkStat, int perkAmount, Object... stats) {
		String id = mat.prefix + "_" + piece;
		profile(id, kind, stats).ability(GearPerks.worn(mat.perk, "vanilla_" + id, mat.when, perkStat, perkAmount));
	}

	private static CustomItem profile(String path, ItemKind kind, Object... stats) {
		Item item = BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(path)).orElse(Items.AIR);
		CustomItem profile = CustomItem.of("vanilla_" + path, path, kind, Rarity.COMMON).look(Look.of(item)).stats(stats);
		if (item != Items.AIR) {
			PROFILES.put(item, profile);
		}
		return profile;
	}
}
