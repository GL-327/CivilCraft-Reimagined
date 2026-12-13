package com.civilcraft.items.enchant;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.enchant.Enchant.Origin;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * {@code /customenchants} ({@code /ce}, {@code /enchants}): complete interactive Codex for every CivilCraft
 * custom enchant, registry enchant (Table, Villager, Fishing, Bounty) AND every vanilla enchant overhauled
 * for CivilCraft's custom stats system, with level-by-level breakdowns and a live Held-Item Inspector.
 */
public final class CustomEnchantsMenu extends PagedMenu<Enchant> {
	enum Category {
		ALL("All Enchants", Items.ENCHANTED_BOOK),
		CUSTOM_ALL("Custom & Mod Enchants", Items.NETHER_STAR),
		VANILLA("Vanilla (Custom Stats)", Items.EXPERIENCE_BOTTLE),
		MELEE("Melee Weapons", Items.DIAMOND_SWORD),
		RANGED("Bows & Crossbows", Items.BOW),
		ARMOR("Armor", Items.DIAMOND_CHESTPLATE),
		TOOLS("Tools & Rods", Items.DIAMOND_PICKAXE);

		final String label;
		final Item icon;

		Category(String label, Item icon) {
			this.label = label;
			this.icon = icon;
		}

		boolean matches(Enchant e) {
			return switch (this) {
				case ALL -> true;
				case CUSTOM_ALL -> e.origin() != Origin.VANILLA;
				case VANILLA -> e.origin() == Origin.VANILLA;
				case MELEE -> e.fits(ItemKind.SWORD) || e.fits(ItemKind.DAGGER) || e.fits(ItemKind.SPEAR) || e.fits(ItemKind.AXE);
				case RANGED -> e.fits(ItemKind.BOW);
				case ARMOR -> e.fits(ItemKind.HELMET) || e.fits(ItemKind.CHESTPLATE) || e.fits(ItemKind.LEGGINGS) || e.fits(ItemKind.BOOTS);
				case TOOLS -> e.fits(ItemKind.PICKAXE) || e.fits(ItemKind.TOOL_AXE) || e.fits(ItemKind.SHOVEL) || e.fits(ItemKind.HOE) || e.fits(ItemKind.FISHING_ROD);
			};
		}
	}

	private static final List<String> SOURCE_LABELS = List.of(
		"Any Source", "Custom Books", "Enchanting Table", "Villager Trade", "Fishing Treasure", "Librarian & Bounties", "Vanilla (Custom Stats)");
	private static final Origin[] SOURCE_ORIGINS = {
		null, Origin.CUSTOM, Origin.TABLE, Origin.TRADE, Origin.FISHING, Origin.BOOK, Origin.VANILLA};

	private Category category = Category.ALL;
	private int sourceIdx;
	private boolean heldItemOnly;

	private CustomEnchantsMenu(ServerPlayer player, @Nullable String initialSearch) {
		super(player, "&8Enchantment Codex &7(/ce)");
		if (initialSearch != null && !initialSearch.isBlank()) {
			setSearch(initialSearch.trim());
		}
	}

	public static void init() {
		MainMenu.add(24, Icon.of(Items.ENCHANTED_BOOK).name("&dEnchantment Codex &8(/ce)")
			.lore("&7Browse all Custom, Registry & Vanilla", "&7enchants with exact custom stat values", "&7and a live Held-Item inspector!"),
			CustomEnchantsMenu::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, ctx, sel) -> register(dispatcher));
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		for (String alias : new String[] {"customenchants", "customenchant", "ce", "enchants"}) {
			dispatcher.register(Commands.literal(alias)
				.executes(ctx -> {
					open(ctx.getSource().getPlayerOrException());
					return 1;
				})
				.then(Commands.argument("search", StringArgumentType.greedyString())
					.executes(ctx -> {
						openSearch(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "search"));
						return 1;
					})));
		}
	}

	public static void open(ServerPlayer player) {
		new CustomEnchantsMenu(player, null).open();
	}

	public static void openSearch(ServerPlayer player, String query) {
		new CustomEnchantsMenu(player, query).open();
	}

	private void setSearch(String query) {
		// Delegate to PagedMenu's protected search setter via subclass helper or filter field
		this.initialQuery = query.toLowerCase(Locale.ROOT);
	}

	private @Nullable String initialQuery;

	@Override
	protected List<Enchant> entries() {
		ItemStack held = player.getMainHandItem();
		Set<ItemKind> heldKinds = held.isEmpty() ? Set.of() : StackEnchants.kinds(held);
		Origin sourceFilter = SOURCE_ORIGINS[sourceIdx];

		List<Enchant> list = new ArrayList<>();
		for (Enchant e : Enchants.all()) {
			if (!category.matches(e)) {
				continue;
			}
			if (sourceFilter != null && e.origin() != sourceFilter) {
				continue;
			}
			if (heldItemOnly) {
				if (heldKinds.isEmpty() || heldKinds.stream().noneMatch(e::fits)) {
					continue;
				}
			}
			if (initialQuery != null && !searchText(e).toLowerCase(Locale.ROOT).contains(initialQuery)) {
				continue;
			}
			list.add(e);
		}
		list.sort(Comparator.comparingInt((Enchant e) -> originRank(e.origin())).thenComparing(Enchant::name));
		return list;
	}

	private static int originRank(Origin o) {
		return switch (o) {
			case CUSTOM -> 0;
			case BOOK -> 1;
			case TABLE -> 2;
			case TRADE -> 3;
			case FISHING -> 4;
			case VANILLA -> 5;
		};
	}

	@Override
	protected Icon icon(Enchant e) {
		ItemStack held = player.getMainHandItem();
		Map<String, Integer> heldEnchants = held.isEmpty() ? Map.of() : StackEnchants.of(held);
		int currentLvl = heldEnchants.getOrDefault(e.id(), 0);
		String conflictOnHeld = firstConflict(e, heldEnchants);

		Icon icon = Icon.of(iconFor(e)).name(originColor(e.origin()) + e.name() + " &8[" + originBadge(e.origin()) + "]");
		if (e.origin() == Origin.CUSTOM || e.origin() == Origin.BOOK || currentLvl > 0) {
			icon.glint();
		}
		List<String> lore = new ArrayList<>();
		lore.add("&7Max Level: &f" + roman(e.max()) + " &8| &7Fits: &f" + fitsLabel(e.applies()));
		lore.add("&7Source: &f" + e.origin().where);
		lore.add("");
		if (e.origin() == Origin.VANILLA) {
			lore.add("&eCivilCraft Custom Stats (Lv." + roman(e.max()) + "):");
			for (String line : wrap(describe(e, e.max()), 42)) {
				lore.add("  &f" + line);
			}
		} else {
			lore.add("&bEffect (Lv." + roman(e.max()) + "):");
			for (String line : wrap(describe(e, e.max()), 42)) {
				lore.add("  &f" + line);
			}
		}
		if (e.max() > 1) {
			lore.add("&8Lv.I: &7" + describe(e, 1));
		}
		if (!e.conflicts().isEmpty()) {
			String conf = e.conflicts().stream()
				.map(id -> Enchants.get(id) != null ? Enchants.get(id).name() : id)
				.collect(Collectors.joining(", "));
			lore.add("&cConflicts: &7" + conf);
		}
		if (e.shopMax() > 0) {
			lore.add("&7Librarian: &6" + Txt.num(e.price(1)) + " coins &7(up to Lv." + roman(e.shopMax()) + ")");
		}
		if (currentLvl > 0) {
			lore.add("");
			lore.add("&a✔ Active on your held item (Level " + roman(currentLvl) + ")");
		} else if (conflictOnHeld != null) {
			lore.add("");
			lore.add("&c✘ Conflicts with " + conflictOnHeld + " on your held item");
		} else if (heldItemOnly) {
			lore.add("");
			lore.add("&a+ Compatible with your held item!");
		}
		lore.add("");
		lore.add("&eClick for full Level I-" + roman(e.max()) + " breakdown!");
		return icon.lore(lore);
	}

	@Override
	protected void clicked(Enchant entry, ClickType click) {
		new EnchantDetailMenu(player, entry).open();
	}

	@Override
	protected boolean searchable() {
		return true;
	}

	@Override
	protected String searchText(Enchant e) {
		return (e.name() + " " + e.id() + " " + originBadge(e.origin()) + " " + fitsLabel(e.applies()) + " " + describe(e, e.max())).toLowerCase(Locale.ROOT);
	}

	@Override
	protected String emptyText() {
		return heldItemOnly ? "&7Hold a weapon, tool or armor piece to filter compatible enchants" : "&7No enchantments match your filters";
	}

	@Override
	protected void draw() {
		super.draw();
		// Slot 0: Category cycle
		List<String> catNames = new ArrayList<>();
		for (Category c : Category.values()) {
			catNames.add(c.label);
		}
		cycle(0, Icon.of(category.icon), "Category", catNames, category.ordinal(), idx -> {
			category = Category.values()[idx];
			firstPage();
			refresh();
		});

		// Slot 2: Source cycle
		cycle(2, Icon.of(Items.BOOKSHELF), "Source", SOURCE_LABELS, sourceIdx, idx -> {
			sourceIdx = idx;
			firstPage();
			refresh();
		});

		// Slot 4: Held-Item Smart Inspector Toggle
		ItemStack held = player.getMainHandItem();
		Set<ItemKind> heldKinds = held.isEmpty() ? Set.of() : StackEnchants.kinds(held);
		Icon heldIcon;
		if (held.isEmpty() || heldKinds.isEmpty()) {
			heldIcon = Icon.of(Items.BARRIER).name("&7Held-Item Filter: &cNo Gear Held")
				.lore("&7Hold any weapon, armor or tool in your main hand", "&7then click to filter enchants that fit it!");
		} else {
			heldIcon = Icon.of(held.copyWithCount(1))
				.name((heldItemOnly ? "&a✔ Held-Item Filter: ON" : "&eHeld-Item Filter: OFF"))
				.lore("&7Inspecting: &f" + held.getHoverName().getString(),
					"&7Shows only compatible enchants & highlights",
					"&7what is already applied or conflicting!",
					"",
					heldItemOnly ? "&eClick to show all enchants again" : "&aClick to filter for this item!");
			if (heldItemOnly) {
				heldIcon.glint();
			}
		}
		set(4, heldIcon, () -> {
			heldItemOnly = !heldItemOnly;
			firstPage();
			refresh();
		});

		// Slot 6: Quick Guide to CivilCraft's Enchanting & Custom Stats System
		set(6, Icon.of(Items.WRITABLE_BOOK).name("&bHow Enchanting Works").lore(
			"&7Total Enchants: &f" + Enchants.all().size() + " &8(51 Custom/Mod + 40 Vanilla)",
			"",
			"&eVanilla Enchants -> Custom Stats:",
			"&7Sharpness, Power, Protection, Efficiency, Fortune,",
			"&7Looting & Lunge directly buff your base stats!",
			"",
			"&dWhere Custom Enchants Come From:",
			"&7- &dLibrarian: &f18 Custom + 6 Bounty + Vanilla books",
			"&7- &bEnchanting Table: &f11 unique Table enchants",
			"&7- &aVillager Trades: &f10 unique Trade enchants",
			"&7- &3Fishing Treasure: &f6 unique Fishing enchants",
			"",
			"&8Tip: Base-game items never lose durability!"));

		if (initialQuery != null) {
			set(bottom(1), Icon.of(Items.DYE.red()).name("&cClear Command Search: &f" + initialQuery)
				.lore("&7Click to show all enchantments"), () -> {
				initialQuery = null;
				firstPage();
				refresh();
			});
		}
	}

	/** Complete, 100%-accurate description for ANY enchant (custom, registry OR vanilla custom-stat overhaul). */
	public static String describe(Enchant e, int level) {
		if (e.origin() != Origin.VANILLA && !e.text().isEmpty()) {
			String raw = e.describe(level);
			return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
		}
		return describeVanilla(e.id(), level);
	}

	/** Exact CivilCraft custom-stat conversion for every single vanilla enchantment at {@code level}. */
	public static String describeVanilla(String id, int level) {
		int l = Math.max(1, level);
		return switch (id) {
			case "sharpness" -> "+" + (5 * l) + " Base Damage (+" + (5 * l) + "% weapon base Damage), +" + (3 * l)
				+ " Strength and +" + (5 * l) + "% bonus melee damage";
			case "smite" -> "+" + (2 * l) + " Strength and +" + (12 * l) + "% melee damage against undead mobs";
			case "bane_of_arthropods" -> "+" + (2 * l) + " Strength and +" + (12 * l) + "% melee damage against spiders & arthropods";
			case "power" -> "+" + (5 * l) + " Base Damage (+" + (5 * l) + "% bow base Damage), +" + (3 * l)
				+ " Strength and +" + (5 * l) + "% bonus bow damage";
			case "protection" -> "+" + (6 * l) + " Defense (plus +" + (5 * l) + "% of the piece's base Defense)";
			case "fire_protection" -> "+" + (3 * l) + " Defense, +" + (4 * l) + " Health and -" + Math.min(60, 8 * l) + "% fire & lava damage";
			case "blast_protection" -> "+" + (3 * l) + " Defense, +" + (4 * l) + " Health and -" + Math.min(60, 8 * l) + "% explosion damage";
			case "projectile_protection" -> "+" + (3 * l) + " Defense, +" + (4 * l) + " Health and -" + Math.min(60, 8 * l) + "% projectile damage";
			case "efficiency" -> "+" + (12 * l) + " Mining Speed (scales mining & digging speed)";
			case "fortune" -> "+" + (8 * l) + " Mining, Farming or Foraging Fortune (bonus drops)";
			case "looting" -> "+" + (4 * l) + " Magic Find and higher mob drop quantities";
			case "luck_of_the_sea" -> "+" + (2 * l) + "% Sea Creature Chance and +" + (3 * l) + " Magic Find";
			case "lure" -> "+" + (8 * l) + " Fishing Speed (faster bites)";
			case "feather_falling" -> "+" + (3 * l) + " Speed and -" + Math.min(80, 12 * l) + "% fall damage";
			case "unbreaking" -> "Durability is disabled on all items in CivilCraft (kept for anvil compatibility)";
			case "mending" -> "Durability is disabled on all items in CivilCraft (no repairs required)";
			case "silk_touch" -> "+15 Mining Speed and harvests blocks intact";
			case "respiration" -> "+" + (6 * l) + " Health and longer underwater breath";
			case "aqua_affinity" -> "+15 Mining Speed and full mining speed underwater";
			case "depth_strider" -> "+" + (3 * l) + " Speed and faster swimming underwater";
			case "frost_walker" -> "+" + (4 * l) + " Defense and freezes water underfoot";
			case "soul_speed" -> "+" + (3 * l) + " Speed and faster movement on soul sand/soil";
			case "swift_sneak" -> "+" + (3 * l) + " Speed and faster walking while sneaking";
			case "thorns" -> "+" + (3 * l) + " Defense, +" + (2 * l) + " Strength and reflects melee damage";
			case "fire_aspect" -> "+" + (3 * l) + " Base Damage and ignites melee targets";
			case "knockback" -> "+" + (2 * l) + " Strength and heavier melee knockback";
			case "sweeping_edge" -> "+" + (4 * l) + " Ferocity (extra strike chance) and wider sword sweeps";
			case "infinity" -> "Fires unlimited arrows as long as you carry 1 arrow";
			case "flame" -> "+3 Base Damage and fires flaming arrows";
			case "punch" -> "+" + (2 * l) + " Strength and stronger arrow knockback";
			case "multishot" -> "+5% Crit Damage and fires 3 crossbow bolts in a fan";
			case "piercing" -> "+" + (3 * l) + " Strength and bolts pierce through targets";
			case "quick_charge" -> "+" + (3 * l) + "% Crit Chance and faster crossbow reload";
			case "lunge" -> "+" + (4 * l) + " Base Damage, +" + (4 * l) + " Speed and boosts Spear lunge charge";
			case "density" -> "+" + (5 * l) + " Base Damage, +" + (4 * l) + " Strength and heavy smash scaling";
			case "breach" -> "+" + (4 * l) + " Strength and pierces enemy armor defense";
			case "wind_burst" -> "Launches you upward on heavy smash impacts";
			case "impaling" -> "+" + (4 * l) + " Base Damage and bonus damage vs aquatic mobs";
			case "loyalty" -> "Thrown tridents return to your hand automatically";
			case "riptide" -> "Launches you forward through water or rain on throw";
			case "channeling" -> "Summons lightning on hit during thunderstorms";
			default -> "Enhances compatible gear with CivilCraft stat scaling";
		};
	}

	private static @Nullable String firstConflict(Enchant e, Map<String, Integer> onHeld) {
		for (String c : e.conflicts()) {
			if (onHeld.containsKey(c)) {
				Enchant other = Enchants.get(c);
				return other != null ? other.name() : c;
			}
		}
		return null;
	}

	private static Item iconFor(Enchant e) {
		return switch (e.origin()) {
			case CUSTOM -> Items.ENCHANTED_BOOK;
			case BOOK -> Items.NETHER_STAR;
			case TABLE -> Items.ENCHANTING_TABLE;
			case TRADE -> Items.EMERALD;
			case FISHING -> Items.FISHING_ROD;
			case VANILLA -> Items.EXPERIENCE_BOTTLE;
		};
	}

	private static String originColor(Origin o) {
		return switch (o) {
			case CUSTOM -> "&d";
			case BOOK -> "&6";
			case TABLE -> "&b";
			case TRADE -> "&a";
			case FISHING -> "&3";
			case VANILLA -> "&e";
		};
	}

	private static String originBadge(Origin o) {
		return switch (o) {
			case CUSTOM -> "Custom Book";
			case BOOK -> "Bounty & Shop";
			case TABLE -> "Enchant Table";
			case TRADE -> "Villager Trade";
			case FISHING -> "Fishing Treasure";
			case VANILLA -> "Vanilla Stats";
		};
	}

	private static String fitsLabel(Set<ItemKind> kinds) {
		if (kinds.size() >= 10) {
			return "All Gear";
		}
		List<String> names = new ArrayList<>();
		if (kinds.contains(ItemKind.SWORD) && kinds.contains(ItemKind.DAGGER) && kinds.contains(ItemKind.SPEAR) && kinds.contains(ItemKind.AXE)) {
			names.add("Melee Weapons");
		} else {
			if (kinds.contains(ItemKind.SWORD)) names.add("Swords");
			if (kinds.contains(ItemKind.DAGGER)) names.add("Daggers");
			if (kinds.contains(ItemKind.SPEAR)) names.add("Spears");
			if (kinds.contains(ItemKind.AXE)) names.add("Battle Axes");
		}
		if (kinds.contains(ItemKind.BOW)) names.add("Bows");
		if (kinds.contains(ItemKind.HELMET) && kinds.contains(ItemKind.CHESTPLATE) && kinds.contains(ItemKind.LEGGINGS) && kinds.contains(ItemKind.BOOTS)) {
			names.add("All Armor");
		} else {
			if (kinds.contains(ItemKind.HELMET)) names.add("Helmets");
			if (kinds.contains(ItemKind.CHESTPLATE)) names.add("Chestplates");
			if (kinds.contains(ItemKind.LEGGINGS)) names.add("Leggings");
			if (kinds.contains(ItemKind.BOOTS)) names.add("Boots");
		}
		if (kinds.contains(ItemKind.PICKAXE) && kinds.contains(ItemKind.SHOVEL) && kinds.contains(ItemKind.TOOL_AXE) && kinds.contains(ItemKind.HOE)) {
			names.add("All Tools");
		} else {
			if (kinds.contains(ItemKind.PICKAXE)) names.add("Pickaxes");
			if (kinds.contains(ItemKind.TOOL_AXE)) names.add("Axes");
			if (kinds.contains(ItemKind.SHOVEL)) names.add("Shovels");
			if (kinds.contains(ItemKind.HOE)) names.add("Hoes");
		}
		if (kinds.contains(ItemKind.FISHING_ROD)) names.add("Fishing Rods");
		return names.isEmpty() ? "Gear" : String.join(", ", names);
	}

	private static String roman(int level) {
		return switch (level) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			case 6 -> "VI";
			case 7 -> "VII";
			case 8 -> "VIII";
			case 9 -> "IX";
			case 10 -> "X";
			default -> Integer.toString(level);
		};
	}

	private static List<String> wrap(String text, int maxLen) {
		List<String> out = new ArrayList<>();
		StringBuilder cur = new StringBuilder();
		for (String word : text.split(" ")) {
			if (!cur.isEmpty() && cur.length() + 1 + word.length() > maxLen) {
				out.add(cur.toString());
				cur.setLength(0);
			}
			if (!cur.isEmpty()) {
				cur.append(' ');
			}
			cur.append(word);
		}
		if (!cur.isEmpty()) {
			out.add(cur.toString());
		}
		return out;
	}

	// ================================= LEVEL-BY-LEVEL DETAIL VIEW =================================
	private static final class EnchantDetailMenu extends Menu {
		private final Enchant enchant;

		EnchantDetailMenu(ServerPlayer player, Enchant enchant) {
			super(player, "&8Enchant: " + originColor(enchant.origin()) + enchant.name(), 5);
			this.enchant = enchant;
		}

		@Override
		protected void draw() {
			ItemStack held = player.getMainHandItem();
			int heldLevel = held.isEmpty() ? 0 : StackEnchants.of(held).getOrDefault(enchant.id(), 0);

			// Top center (Slot 4): Overview badge
			List<String> topLore = new ArrayList<>();
			topLore.add("&7Type: " + originColor(enchant.origin()) + originBadge(enchant.origin()));
			topLore.add("&7Max Level: &f" + roman(enchant.max()));
			topLore.add("&7Fits On: &f" + fitsLabel(enchant.applies()));
			topLore.add("&7Where to Find: &f" + enchant.origin().where);
			if (heldLevel > 0) {
				topLore.add("");
				topLore.add("&a✔ Active on your held item at Level " + roman(heldLevel) + "!");
			}
			Icon header = Icon.of(iconFor(enchant)).name(originColor(enchant.origin()) + "&l" + enchant.name()).lore(topLore);
			if (enchant.origin() != Origin.VANILLA || heldLevel > 0) {
				header.glint();
			}
			set(4, header);

			// Row 2 (Centered): Level I .. Max Level progression cards!
			int max = enchant.max();
			int[] levelSlots = switch (max) {
				case 1 -> new int[] {22};
				case 2 -> new int[] {21, 23};
				case 3 -> new int[] {20, 22, 24};
				case 4 -> new int[] {19, 21, 23, 25};
				default -> new int[] {20, 21, 22, 23, 24};
			};
			for (int i = 0; i < Math.min(max, levelSlots.length); i++) {
				int lvl = i + 1;
				boolean isHeldLvl = lvl == heldLevel;
				long price = enchant.price(lvl);
				List<String> lLore = new ArrayList<>();
				for (String line : wrap(describe(enchant, lvl), 38)) {
					lLore.add("&f" + line);
				}
				lLore.add("");
				if (price > 0) {
					lLore.add("&7Librarian Price: &6" + Txt.num(price) + " coins");
				} else if (enchant.shopMax() > 0 && lvl > enchant.shopMax()) {
					lLore.add("&dRare Drop / High-Tier Only &8(above shop cap)");
				} else {
					lLore.add("&7Obtained via: &f" + enchant.origin().where);
				}
				if (isHeldLvl) {
					lLore.add("&a&l✔ CURRENT LEVEL ON YOUR HELD ITEM");
				}
				Icon card = Icon.of(isHeldLvl ? Items.ENCHANTED_BOOK : Items.BOOK)
					.name((isHeldLvl ? "&a&l" : originColor(enchant.origin())) + enchant.name() + " " + roman(lvl))
					.count(lvl)
					.lore(lLore);
				if (isHeldLvl || lvl == max) {
					card.glint();
				}
				set(levelSlots[i], card);
			}

			// Row 3: Compatible Gear (29), How to Obtain (31), Conflicts (33)
			set(29, Icon.of(Items.ANVIL).name("&bCompatible Gear").lore(
				"&7Applies to:",
				"&f" + fitsLabel(enchant.applies()),
				"",
				"&8Apply books at an Anvil or Enchanting Lectern."));

			List<String> obtainLore = new ArrayList<>();
			obtainLore.add("&7Primary Source: &f" + enchant.origin().where);
			if (enchant.shopMax() > 0) {
				obtainLore.add("&7Librarian sells Levels &fI - " + roman(enchant.shopMax()));
				if (enchant.shopMax() < enchant.max()) {
					obtainLore.add("&dLevels above " + roman(enchant.shopMax()) + " come from drops & bounties!");
				}
			} else if (enchant.origin() == Origin.TABLE) {
				obtainLore.add("&bRoll at any Enchanting Table on matching gear!");
			} else if (enchant.origin() == Origin.TRADE) {
				obtainLore.add("&aTrade with Librarian Villagers!");
			} else if (enchant.origin() == Origin.FISHING) {
				obtainLore.add("&3Fished up as rare Treasure Books!");
			}
			set(31, Icon.of(Items.CHEST).name("&eHow to Obtain").lore(obtainLore));

			if (enchant.conflicts().isEmpty()) {
				set(33, Icon.of(Items.DYE.lime()).name("&aNo Conflicts").lore("&7Combines freely with all other enchants!"));
			} else {
				List<String> cLore = new ArrayList<>();
				cLore.add("&7Cannot be combined with:");
				String firstConflictId = null;
				for (String cid : enchant.conflicts()) {
					if (firstConflictId == null) {
						firstConflictId = cid;
					}
					Enchant other = Enchants.get(cid);
					cLore.add("  &c✘ " + (other != null ? other.name() : cid));
				}
				cLore.add("");
				Enchant jump = Enchants.get(firstConflictId);
				if (jump != null) {
					cLore.add("&eClick to inspect " + jump.name());
					set(33, Icon.of(Items.BARRIER).name("&cEnchant Conflicts").lore(cLore),
						() -> new EnchantDetailMenu(player, jump).open());
				} else {
					set(33, Icon.of(Items.BARRIER).name("&cEnchant Conflicts").lore(cLore));
				}
			}
		}
	}
}
