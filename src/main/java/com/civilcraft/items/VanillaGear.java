package com.civilcraft.items;

import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FEROCITY;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MAGIC_FIND;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.core.gui.Lore;
import com.civilcraft.items.content.GearPerks;
import com.civilcraft.items.content.GearPerks.Aura;
import com.civilcraft.items.content.GearPerks.Strike;
import com.civilcraft.items.content.GearPerks.When;
import com.civilcraft.stats.Fed;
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
import net.minecraft.util.Unit;
import net.minecraft.world.food.FoodProperties;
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
	private record Mat(String prefix, String armorPerk, String weaponPerk, String toolPerk, int tier, Rarity rarity,
			@Nullable Stat stat, int amount, @Nullable Stat stat2, int amount2, When when, Aura armorAura,
			@Nullable Strike strike, When toolWhen, Aura toolAura) {
	}

	private static final List<Mat> MATS = List.of(
		new Mat("leather", "Trailrunner", "Trailrunner", "Trailrunner", 0, Rarity.COMMON,
			SPEED, 6, CRIT_CHANCE, 2, When.ALWAYS, Aura.SWIFTNESS, null, When.ALWAYS, Aura.NONE),
		new Mat("chainmail", "Linked Mail", "Linked Mail", "Linked Mail", 1, Rarity.UNCOMMON,
			DEFENSE, 8, FEROCITY, 4, When.ALWAYS, Aura.NONE, null, When.ALWAYS, Aura.NONE),
		new Mat("wooden", "Splintering", "Splintering", "Light Grain", 0, Rarity.COMMON,
			null, 0, null, 0, When.ALWAYS, Aura.NONE, Strike.SPLINTER, When.OUTDOORS, Aura.SWIFTNESS),
		new Mat("stone", "Cragbreaker", "Cragbreaker", "Quarry Cut", 1, Rarity.COMMON,
			null, 0, null, 0, When.BELOW_SIXTY, Aura.NONE, Strike.STAGGER, When.BELOW_SIXTY, Aura.HASTE),
		new Mat("copper", "Storm Conductor", "Live Arc", "Quick Seam", 1, Rarity.UNCOMMON,
			DEFENSE, 8, SPEED, 6, When.WET, Aura.SWIFTNESS, Strike.SPARK, When.ALWAYS, Aura.HASTE),
		new Mat("golden", "Gilded Fortune", "Gilded Strike", "Midas Touch", 1, Rarity.UNCOMMON,
			MAGIC_FIND, 4, INTELLIGENCE, 16, When.ALWAYS, Aura.MANA_FLOW, Strike.GILDED, When.ALWAYS, Aura.HASTE),
		new Mat("iron", "Steady Resolve", "Steady Edge", "Steady Hand", 2, Rarity.UNCOMMON,
			DEFENSE, 10, HEALTH, 12, When.ALWAYS, Aura.IRON_WILL, Strike.IRON_CLEAVE, When.ALWAYS, Aura.HASTE),
		new Mat("diamond", "Hard Facet", "Crystal Rend", "Diamond Cut", 3, Rarity.RARE,
			CRIT_DAMAGE, 10, DEFENSE, 8, When.ALWAYS, Aura.NONE, Strike.CRYSTAL_REND, When.ALWAYS, Aura.HASTE),
		new Mat("netherite", "Unburnt", "Hellfire Edge", "Forge Drill", 4, Rarity.EPIC,
			STRENGTH, 12, DEFENSE, 12, When.ALWAYS, Aura.FIRE_WARD, Strike.HELLFIRE, When.ALWAYS, Aura.HASTE));

	private static final String[] ARMOUR = {"helmet", "chestplate", "leggings", "boots"};
	private static final ItemKind[] ARMOUR_KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final int[] ARMOUR_HEALTH = {6, 9, 8, 5};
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
						.ability(GearPerks.worn(mat.armorPerk, "vanilla_" + id, mat.when, mat.stat, mat.amount, mat.stat2, mat.amount2, mat.armorAura));
				}
			}
			if (mat.strike != null) {
				profile(mat.prefix + "_sword", ItemKind.SWORD, mat.rarity, STRENGTH, 4 + 5 * t, CRIT_DAMAGE, 6 + 6 * t)
					.ability(GearPerks.strike(mat.weaponPerk, mat.strike));
				// Vanilla spears have lower attack damage attributes than swords (wood/gold are 1 = 0 bonus); top them up cleanly.
				int spearBonus = switch (mat.prefix) {
					case "wooden" -> 16;
					case "golden" -> 20;
					case "stone" -> 17;
					case "copper" -> 19;
					case "iron" -> 18;
					case "diamond" -> 19;
					case "netherite" -> 20;
					default -> 16;
				};
				profile(mat.prefix + "_spear", ItemKind.SPEAR, mat.rarity, DAMAGE, spearBonus, STRENGTH, 3 + 5 * t, CRIT_CHANCE, 3 + t)
					.ability(GearPerks.strike(mat.weaponPerk, mat.strike));
				profile(mat.prefix + "_axe", ItemKind.TOOL_AXE, mat.rarity, STRENGTH, 3 + 4 * t, FORAGING_FORTUNE, 8 + 6 * t)
					.ability(GearPerks.strike(mat.weaponPerk, mat.strike));
				held(mat, "pickaxe", ItemKind.PICKAXE, MINING_FORTUNE, 8 + 5 * t, MINING_SPEED, 12 + 8 * t, MINING_SPEED, 15 + 12 * t);
				held(mat, "shovel", ItemKind.SHOVEL, MINING_SPEED, 18 + 8 * t, SPEED, 4 + 2 * t, MINING_SPEED, 18 + 12 * t);
				held(mat, "hoe", ItemKind.HOE, FARMING_FORTUNE, 8 + 6 * t, SPEED, 4 + 2 * t, FARMING_FORTUNE, 8 + 6 * t);
			}
		}
		profile("turtle_helmet", ItemKind.HELMET, Rarity.UNCOMMON, HEALTH, 16, DEFENSE, 10)
			.ability(GearPerks.worn("Tidal Shell", "vanilla_turtle_helmet", When.WET, HEALTH_REGEN, 8, DEFENSE, 12, Aura.WATER_GRACE));
		profile("bow", ItemKind.BOW, Rarity.UNCOMMON, CRIT_CHANCE, 4).ability(GearPerks.strike("Fletched Mark", Strike.GLOW));
		profile("crossbow", ItemKind.BOW, Rarity.UNCOMMON, CRIT_DAMAGE, 14).ability(GearPerks.strike("Heavy Bolt", Strike.STAGGER));
		profile("fishing_rod", ItemKind.FISHING_ROD, Rarity.COMMON);
		profile("trident", ItemKind.SWORD, Rarity.RARE, STRENGTH, 18)
			.ability(GearPerks.worn("Tide Call", "vanilla_trident", When.WET, STRENGTH, 24, SPEED, 12, Aura.WATER_GRACE));
		profile("mace", ItemKind.SWORD, Rarity.EPIC, STRENGTH, 24).ability(GearPerks.strike("Crater", Strike.LIFT));

		// Style every real vanilla item (excluding custom items and GUI menu buttons) to match CivilCraft's modded look.
		PolymerItemUtils.CONTEXT_ITEM_CHECK.register((instance, context) ->
			instance instanceof ItemStack stack && shouldStyleVanilla(stack));
		PolymerItemUtils.ITEM_MODIFICATION_EVENT.register((original, client, context) -> {
			if (!shouldStyleVanilla(original)) {
				return client;
			}
			stripDurability(original, client);
			makeFoodAlwaysEdible(original, client);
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

	/** Every vanilla item that has a gear profile, for lists of gear. */
	public static java.util.Collection<CustomItem> profiles() {
		return java.util.Collections.unmodifiableCollection(PROFILES.values());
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
		Rarity vanilla = switch (stack.getRarity()) {
			case UNCOMMON -> Rarity.UNCOMMON;
			case RARE -> Rarity.RARE;
			case EPIC -> Rarity.EPIC;
			default -> Rarity.COMMON;
		};
		if (stack.has(DataComponents.STORED_ENCHANTMENTS)) {
			return bookRarity(stack.get(DataComponents.STORED_ENCHANTMENTS));
		}
		String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		for (Map.Entry<String, Rarity> entry : BY_NAME) {
			if (path.contains(entry.getKey())) {
				return entry.getValue().ordinal() > vanilla.ordinal() ? entry.getValue() : vanilla;
			}
		}
		return vanilla;
	}

	/** How rare a plain vanilla item is, by the first word of its id that matches. Vanilla's own rarity wins when it is higher. */
	private static final List<Map.Entry<String, Rarity>> BY_NAME = List.of(
		Map.entry("command_block", Rarity.SOVEREIGN), Map.entry("structure_", Rarity.SOVEREIGN), Map.entry("jigsaw", Rarity.SOVEREIGN),
		Map.entry("barrier", Rarity.SOVEREIGN), Map.entry("debug_stick", Rarity.SOVEREIGN), Map.entry("dragon_egg", Rarity.MYTHIC),
		Map.entry("nether_star", Rarity.LEGENDARY), Map.entry("beacon", Rarity.LEGENDARY), Map.entry("elytra", Rarity.LEGENDARY),
		Map.entry("enchanted_golden_apple", Rarity.LEGENDARY), Map.entry("dragon_head", Rarity.EPIC), Map.entry("totem_of_undying", Rarity.EPIC),
		Map.entry("heavy_core", Rarity.EPIC), Map.entry("heart_of_the_sea", Rarity.EPIC), Map.entry("conduit", Rarity.EPIC),
		Map.entry("netherite", Rarity.EPIC), Map.entry("ancient_debris", Rarity.EPIC), Map.entry("spawn_egg", Rarity.RARE),
		Map.entry("music_disc", Rarity.RARE), Map.entry("shulker", Rarity.RARE), Map.entry("diamond", Rarity.RARE), Map.entry("emerald", Rarity.RARE),
		Map.entry("echo_shard", Rarity.RARE), Map.entry("sculk_catalyst", Rarity.RARE), Map.entry("sculk_shrieker", Rarity.RARE),
		Map.entry("end_crystal", Rarity.RARE), Map.entry("ender_eye", Rarity.RARE), Map.entry("ghast_tear", Rarity.RARE),
		Map.entry("wither_skeleton_skull", Rarity.RARE), Map.entry("trial_key", Rarity.RARE), Map.entry("ominous", Rarity.RARE),
		Map.entry("golden_apple", Rarity.UNCOMMON), Map.entry("gold", Rarity.UNCOMMON), Map.entry("iron", Rarity.UNCOMMON),
		Map.entry("lapis", Rarity.UNCOMMON), Map.entry("redstone_block", Rarity.UNCOMMON), Map.entry("amethyst", Rarity.UNCOMMON),
		Map.entry("quartz", Rarity.UNCOMMON), Map.entry("obsidian", Rarity.UNCOMMON), Map.entry("ender_pearl", Rarity.UNCOMMON),
		Map.entry("blaze", Rarity.UNCOMMON), Map.entry("prismarine", Rarity.UNCOMMON), Map.entry("_head", Rarity.UNCOMMON),
		Map.entry("skull", Rarity.UNCOMMON), Map.entry("chorus", Rarity.UNCOMMON), Map.entry("purpur", Rarity.UNCOMMON),
		Map.entry("enchanting_table", Rarity.UNCOMMON), Map.entry("experience_bottle", Rarity.UNCOMMON), Map.entry("name_tag", Rarity.UNCOMMON),
		Map.entry("saddle", Rarity.UNCOMMON));

	/**
	 * A book is as rare as its best enchant: half the vanilla maximum is uncommon, the maximum rare, a treasure enchant epic and a level
	 * past the maximum (only the deep table makes those) legendary. Three enchants or more on one book lift it one step.
	 */
	static Rarity bookRarity(net.minecraft.world.item.enchantment.ItemEnchantments stored) {
		int best = 0;
		for (var entry : stored.entrySet()) {
			var enchant = entry.getKey();
			int level = entry.getIntValue();
			int max = enchant.value().getMaxLevel();
			int score = level > max ? 4 : enchant.is(net.minecraft.tags.EnchantmentTags.TREASURE) && !enchant.is(net.minecraft.tags.EnchantmentTags.CURSE) ? 3
				: level >= max && max > 1 ? 2 : level * 2 >= max && max > 1 ? 1 : 0;
			best = Math.max(best, score);
		}
		if (stored.size() >= 3) {
			best++;
		}
		return Rarity.values()[Math.min(best, Rarity.LEGENDARY.ordinal())];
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

	private static void stripDurability(ItemStack original, ItemStack client) {
		if (!original.has(DataComponents.MAX_DAMAGE)) {
			return;
		}
		client.set(DataComponents.DAMAGE, 0);
		client.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
		client.set(DataComponents.TOOLTIP_DISPLAY, client.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT)
			.withHidden(DataComponents.UNBREAKABLE, true));
	}

	private static void makeFoodAlwaysEdible(ItemStack original, ItemStack client) {
		FoodProperties food = original.get(DataComponents.FOOD);
		if (food != null && !food.canAlwaysEat()) {
			client.set(DataComponents.FOOD, new FoodProperties(food.nutrition(), food.saturation(), true));
		}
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
		Lore.keepLines(client);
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
		// Books list what they hold in the same style as gear; the vanilla lines are hidden so nothing shows twice.
		var stored = original.get(DataComponents.STORED_ENCHANTMENTS);
		if (stored != null && !stored.isEmpty()) {
			for (var entry : stored.entrySet()) {
				entry.getKey().unwrapKey().ifPresent(key -> lines.add(com.civilcraft.core.text.Txt.of(
					"&#8c9eda" + com.civilcraft.items.enchant.Enchants.label(key.identifier().getPath(), entry.getIntValue()))));
			}
			lines.add(Component.empty());
			client.set(DataComponents.TOOLTIP_DISPLAY, client.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT)
				.withHidden(DataComponents.STORED_ENCHANTMENTS, true));
		}
		FoodProperties food = original.get(DataComponents.FOOD);
		if (food != null) {
			double share = Fed.foodHealShare(original, food);
			long pct = Math.max(1, Math.round(share * 100));
			lines.add(com.civilcraft.core.text.Txt.of("&7Restores &a+" + pct + "% ❤ Health &8(" + Fed.healWord(share) + ")"));
			lines.add(Component.empty());
		}
		lines.add(rarity.paint(rarity.label() + " " + plainCategory(original), true));
		client.set(DataComponents.LORE, new ItemLore(lines));
		Lore.keepLines(client);
	}

	private static void held(Mat mat, String piece, ItemKind kind, Stat perkStat, int perkAmount,
			@Nullable Stat perkStat2, int perkAmount2, Object... stats) {
		String id = mat.prefix + "_" + piece;
		profile(id, kind, mat.rarity, stats)
			.ability(GearPerks.worn(mat.toolPerk, "vanilla_" + id, mat.toolWhen, perkStat, perkAmount, perkStat2, perkAmount2, mat.toolAura));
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
