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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;

/**
 * Vanilla armour, weapons and tools get a stat row, a passive and full CivilCraft-styled tooltips (rarity name,
 * Damage/Defense stats, Roman-numeral enchants, abilities and rarity footer) so they match modded items seamlessly.
 * Non-gear vanilla items also get CivilCraft rarity styling on their name and footer without touching GUI menu icons.
 */
public final class VanillaGear {
	private record Mat(String prefix, String perk, int tier, Rarity rarity, Stat stat, int amount, When when, Strike strike) {
	}

	private static final List<Mat> MATS = List.of(
		new Mat("leather", "Supple", 0, Rarity.COMMON, SPEED, 2, When.ALWAYS, null),
		new Mat("chainmail", "Rings", 1, Rarity.UNCOMMON, DEFENSE, 3, When.SNEAKING, null),
		new Mat("wooden", "Splinter", 0, Rarity.COMMON, null, 0, When.ALWAYS, Strike.SHOVE),
		new Mat("stone", "Blunt", 1, Rarity.COMMON, null, 0, When.DEEP, Strike.SLOW),
		new Mat("copper", "Patina", 1, Rarity.UNCOMMON, DEFENSE, 3, When.WET, Strike.SHOVE),
		new Mat("golden", "Gleam", 1, Rarity.UNCOMMON, MAGIC_FIND, 1, When.NETHER, Strike.WEAKEN),
		new Mat("iron", "Steady", 2, Rarity.UNCOMMON, DEFENSE, 4, When.HURT, Strike.SLOW),
		new Mat("diamond", "Hard Facet", 3, Rarity.RARE, CRIT_DAMAGE, 5, When.ALWAYS, Strike.GLOW),
		new Mat("netherite", "Unburnt", 4, Rarity.EPIC, STRENGTH, 5, When.BURNING, Strike.BURN));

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
					profile(id, ARMOUR_KIND[i], mat.rarity, HEALTH, ARMOUR_HEALTH[i] * (t + 1))
						.ability(GearPerks.worn(mat.perk, "vanilla_" + id, mat.when, mat.stat, mat.amount));
				}
			}
			if (mat.strike != null) {
				profile(mat.prefix + "_sword", ItemKind.SWORD, mat.rarity, STRENGTH, 3 + 4 * t, CRIT_DAMAGE, 5 + 5 * t)
					.ability(GearPerks.strike(mat.perk, mat.strike));
				profile(mat.prefix + "_axe", ItemKind.TOOL_AXE, mat.rarity, STRENGTH, 2 + 3 * t, FORAGING_FORTUNE, 5 + 5 * t)
					.ability(GearPerks.strike(mat.perk, mat.strike));
				held(mat, "pickaxe", ItemKind.PICKAXE, MINING_FORTUNE, 3 + 3 * t, MINING_SPEED, 10 + 10 * t);
				held(mat, "shovel", ItemKind.SHOVEL, MINING_SPEED, 10 + 5 * t, MINING_SPEED, 15 + 10 * t);
				held(mat, "hoe", ItemKind.HOE, FARMING_FORTUNE, 3 + 3 * t, FARMING_FORTUNE, 5 + 5 * t);
			}
		}
		profile("turtle_helmet", ItemKind.HELMET, Rarity.UNCOMMON, HEALTH, 8)
			.ability(GearPerks.worn("Shell", "vanilla_turtle_helmet", When.WET, HEALTH_REGEN, 3));
		profile("bow", ItemKind.BOW, Rarity.UNCOMMON, CRIT_CHANCE, 3).ability(GearPerks.strike("Fletched", Strike.SLOW));
		profile("crossbow", ItemKind.BOW, Rarity.UNCOMMON, CRIT_DAMAGE, 10).ability(GearPerks.strike("Bolt", Strike.SHOVE));
		profile("fishing_rod", ItemKind.FISHING_ROD, Rarity.COMMON);
		profile("trident", ItemKind.SWORD, Rarity.RARE, STRENGTH, 15)
			.ability(GearPerks.worn("Tide Call", "vanilla_trident", When.WET, STRENGTH, 15));
		profile("mace", ItemKind.SWORD, Rarity.EPIC, STRENGTH, 20).ability(GearPerks.strike("Crater", Strike.LIFT));

		// Style every real vanilla item (excluding custom items and GUI menu buttons) to match CivilCraft's modded look.
		PolymerItemUtils.CONTEXT_ITEM_CHECK.register((instance, context) ->
			instance instanceof ItemStack stack && shouldStyleVanilla(stack));
		PolymerItemUtils.ITEM_MODIFICATION_EVENT.register((original, client, context) -> {
			if (!shouldStyleVanilla(original)) {
				return client;
			}
			CustomItem profile = of(original);
			if (profile != null) {
				styleGear(original, client, profile);
			} else {
				stylePlainVanilla(original, client);
			}
			return client;
		});
	}

	/** The profile of a plain vanilla stack, or null. */
	public static @Nullable CustomItem of(ItemStack stack) {
		return stack.isEmpty() || CustomItems.of(stack) != null ? null : PROFILES.get(stack.getItem());
	}

	/** True for real vanilla stacks (never custom items, never empty, never menu icons built with plainTooltip). */
	static boolean shouldStyleVanilla(ItemStack stack) {
		if (stack.isEmpty() || CustomItems.of(stack) != null) {
			return false;
		}
		TooltipDisplay display = stack.get(DataComponents.TOOLTIP_DISPLAY);
		return display == null || display.shows(DataComponents.MAX_STACK_SIZE);
	}

	/** Maps a vanilla item's Minecraft rarity component into CivilCraft's matching {@link Rarity}. */
	static Rarity rarityOf(ItemStack stack) {
		CustomItem profile = of(stack);
		if (profile != null) {
			return profile.rarity();
		}
		return switch (stack.getRarity()) {
			case UNCOMMON -> Rarity.UNCOMMON;
			case RARE -> Rarity.RARE;
			case EPIC -> Rarity.EPIC;
			default -> Rarity.COMMON;
		};
	}

	/** Category footer word for non-gear vanilla items, matching {@link ItemKind#footer()} style. */
	static String plainCategory(ItemStack stack) {
		if (stack.is(Items.ENCHANTED_BOOK)) {
			return "ENCHANTED BOOK";
		}
		if (stack.is(Items.SHIELD)) {
			return "SHIELD";
		}
		if (stack.is(Items.ELYTRA)) {
			return "WINGS";
		}
		if (stack.has(DataComponents.FOOD) || stack.has(DataComponents.POTION_CONTENTS)) {
			return "CONSUMABLE";
		}
		if (stack.getItem() instanceof BlockItem) {
			return "BLOCK";
		}
		return "MATERIAL";
	}

	private static void styleGear(ItemStack original, ItemStack client, CustomItem profile) {
		// Hide vanilla "When in Main Hand: 6 Attack Damage" and duplicate vanilla enchant lines.
		TooltipDisplay display = client.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT)
			.withHidden(DataComponents.ATTRIBUTE_MODIFIERS, true)
			.withHidden(DataComponents.ENCHANTMENTS, true);
		client.set(DataComponents.TOOLTIP_DISPLAY, display);

		// Rarity-coloured name (keeps an anvil custom name if the player renamed the item).
		if (!original.has(DataComponents.CUSTOM_NAME)) {
			client.set(DataComponents.ITEM_NAME, Tooltips.vanillaName(original, profile));
		}

		// Full CivilCraft tooltip layout, keeping any extra lore (such as recipe-checker hints) at the bottom.
		List<Component> lines = new ArrayList<>(Tooltips.vanillaLines(original, profile));
		ItemLore extra = original.get(DataComponents.LORE);
		if (extra != null && !extra.lines().isEmpty()) {
			lines.add(Component.empty());
			lines.addAll(extra.lines());
		}
		client.set(DataComponents.LORE, new ItemLore(lines));
	}

	private static void stylePlainVanilla(ItemStack original, ItemStack client) {
		Rarity rarity = rarityOf(original);
		if (!original.has(DataComponents.CUSTOM_NAME)) {
			client.set(DataComponents.ITEM_NAME, rarity.paint(original.getItem().getName(original).getString(), false));
		}
		List<Component> lines = new ArrayList<>();
		ItemLore existing = original.get(DataComponents.LORE);
		if (existing != null && !existing.lines().isEmpty()) {
			lines.addAll(existing.lines());
			lines.add(Component.empty());
		}
		lines.add(rarity.paint(rarity.label() + " " + plainCategory(original), true));
		client.set(DataComponents.LORE, new ItemLore(lines));
	}

	private static void held(Mat mat, String piece, ItemKind kind, Stat perkStat, int perkAmount, Object... stats) {
		String id = mat.prefix + "_" + piece;
		profile(id, kind, mat.rarity, stats).ability(GearPerks.worn(mat.perk, "vanilla_" + id, mat.when, perkStat, perkAmount));
	}

	private static CustomItem profile(String path, ItemKind kind, Rarity rarity, Object... stats) {
		Item item = BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(path)).orElse(Items.AIR);
		CustomItem profile = CustomItem.of("vanilla_" + path, path, kind, rarity).look(Look.of(item)).stats(stats);
		if (item != Items.AIR) {
			PROFILES.put(item, profile);
		}
		return profile;
	}
}
