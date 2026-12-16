package com.civilcraft.items;

import com.civilcraft.CivilCraft;
import com.civilcraft.mobs.Loot;
import com.civilcraft.world.station.Workbench;
import com.civilcraft.items.content.ItemContent;
import com.civilcraft.items.enchant.EnchantBooks;
import com.civilcraft.items.enchant.Enchants;
import com.civilcraft.items.pet.Pets;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.items.reforge.Reforges;
import com.civilcraft.items.station.ReforgeAnvil;
import com.civilcraft.items.station.RunicAltar;
import com.civilcraft.items.station.Sessions;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Every custom item, looked up by id or by a real stack. Items are declared in {@link ItemContent}. */
public final class CustomItems {
	private static final Map<String, CustomItem> BY_ID = new LinkedHashMap<>();
	private static final Map<Item, CustomItem> BY_ITEM = new IdentityHashMap<>();

	/** Creates the real item of a definition; tests swap in vanilla stand-ins because the item registry is frozen after bootstrap. */
	static Function<CustomItem, Item> factory = RealItems::register;

	private CustomItems() {
	}

	/** Registers all content, checks it, and starts the systems that act on items. Call from the mod initialiser after Core. */
	public static void init() {
		ItemContent.registerAll();
		validate();
		Pack.init();
		Equipment.init();
		VanillaGear.init();
		TableCrafting.init();
		Abilities.init();
		Gates.init();
		ItemCommands.init();
		Workbench.setOpener(CraftMenu::open);
		Reforges.init();
		RunicAltar.init();
		ReforgeAnvil.init();
		Sessions.init();
		Enchants.init();
		Relics.init();
		Pets.init();
		Loot.setCustomItems(id -> {
			ItemStack book = EnchantBooks.resolve(id);
			return book != null ? book : find(id) == null ? null : stack(id, 1);
		});
		CivilCraft.LOGGER.info("Registered {} custom items, {} sets and {} recipes", BY_ID.size(), Sets.all().size(), Recipes.all().size());
	}

	/** Fails startup with every problem found, so a typo in content is fixed before anyone plays. */
	static void validate() {
		List<String> problems = new ArrayList<>();
		problems.addAll(Sets.problems());
		problems.addAll(Recipes.problems());
		if (!problems.isEmpty()) {
			throw new IllegalStateException("Invalid item content:\n - " + String.join("\n - ", problems));
		}
	}

	static void register(CustomItem def) {
		if (BY_ID.containsKey(def.id())) {
			throw new IllegalStateException("Duplicate custom item id: " + def.id());
		}
		bind(def, factory.apply(def));
	}

	/** Connects a definition to its real item. Registration does this; tests use it with a vanilla stand-in. */
	static void bind(CustomItem def, Item item) {
		if (BY_ID.putIfAbsent(def.id(), def) != null) {
			throw new IllegalStateException("Duplicate custom item id: " + def.id());
		}
		if (BY_ITEM.putIfAbsent(item, def) != null) {
			BY_ID.remove(def.id());
			throw new IllegalStateException("Item already belongs to " + BY_ITEM.get(item).id() + ": " + def.id());
		}
		def.bind(item);
	}

	/** The definition with this id. Throws for an unknown id; use {@link #find} to ask. */
	public static CustomItem get(String id) {
		CustomItem item = BY_ID.get(id);
		if (item == null) {
			throw new IllegalArgumentException("Unknown custom item '" + id + "'");
		}
		return item;
	}

	public static @Nullable CustomItem find(String id) {
		return BY_ID.get(id);
	}

	/** The definition of a stack, or null for vanilla and empty stacks. */
	public static @Nullable CustomItem of(ItemStack stack) {
		return stack.isEmpty() ? null : BY_ITEM.get(stack.getItem());
	}

	public static ItemStack stack(String id, int count) {
		return new ItemStack(get(id).item(), count);
	}

	public static Collection<CustomItem> all() {
		return Collections.unmodifiableCollection(BY_ID.values());
	}

	/** Turns a custom id ("enchanted_iron") or a vanilla one ("minecraft:iron_ingot") into a stack, for recipes and loot. */
	public static ItemStack resolve(String id, int count) {
		if (EnchantBooks.isKey(id)) {
			ItemStack book = EnchantBooks.resolve(id);
			if (book == null) {
				throw new IllegalArgumentException("Unknown enchant book '" + id + "'");
			}
			book.setCount(count);
			return book;
		}
		Identifier vanilla = vanillaId(id);
		if (vanilla == null) {
			return stack(canonical(id), count);
		}
		Item item = BuiltInRegistries.ITEM.getOptional(vanilla).orElseThrow(() -> new IllegalArgumentException("Unknown item '" + id + "'"));
		return new ItemStack(item, count);
	}

	public static boolean exists(String id) {
		if (EnchantBooks.isKey(id)) {
			return EnchantBooks.parse(id) != null;
		}
		Identifier vanilla = vanillaId(id);
		return vanilla == null ? BY_ID.containsKey(canonical(id)) : BuiltInRegistries.ITEM.containsKey(vanilla);
	}

	/** The canonical id of a stack: the custom id, or the full vanilla identifier. Null for empty. */
	public static @Nullable String idOf(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		CustomItem custom = BY_ITEM.get(stack.getItem());
		return custom != null ? custom.id() : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	/**
	 * What a recipe calls the stack: its {@link #idOf id}, except that an enchant book is told apart by what it carries, as
	 * {@code enchant_book:ember_edge:3}. Vanilla enchanted books from a table or a villager count as the book they hold.
	 */
	public static @Nullable String recipeId(ItemStack stack) {
		EnchantBooks.Contents book = EnchantBooks.readHeld(stack);
		return book != null ? EnchantBooks.key(book.id(), book.level()) : idOf(stack);
	}

	/** The item a recipe result id makes: the book item for {@code enchant_book:x:n}, the id itself otherwise. */
	public static String itemId(String resultId) {
		return EnchantBooks.isKey(resultId) ? EnchantBooks.ID : resultId;
	}

	/** "civilcraft:x" and "x" are the same custom item; any other namespace is returned unchanged. */
	public static String canonical(String id) {
		return id.startsWith(CivilCraft.MOD_ID + ":") ? id.substring(CivilCraft.MOD_ID.length() + 1) : id;
	}

	private static @Nullable Identifier vanillaId(String id) {
		String canonical = canonical(id);
		return canonical.indexOf(':') < 0 ? null : Identifier.parse(canonical);
	}

	/** Clears everything; for tests. */
	static void reset() {
		factory = RealItems::register;
		BY_ID.clear();
		BY_ITEM.clear();
	}
}
