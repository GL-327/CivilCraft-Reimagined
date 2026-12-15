package com.civilcraft.economy.shop;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.Tester;
import com.civilcraft.core.player.Pool;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.economy.bazaar.Products;
import com.civilcraft.economy.market.MarketMaker;
import com.civilcraft.economy.shop.ShopCatalog.Entry;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.Crafted;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.mobs.Loot;
import com.civilcraft.research.ResearchPerk;
import com.civilcraft.research.ResearchPerks;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Tracks every item a player has discovered (made, gathered, looted or held) and every item a Supply Line in the
 * research tree has opened for them in the Store, at ten times its sell price or more so that no profit loop exists.
 */
public final class ItemDiscovery {
	public static final class Data {
		public Set<String> discovered = new LinkedHashSet<>();
		public Set<String> stackUnlocked = new LinkedHashSet<>();
	}

	private static final ProfileKey<Data> KEY = ProfileKey.of("item_discovery", Data.class, Data::new);
	/** Items always buyable from day one (such as the Settlement Cornerstone so /claim always works). */
	private static final Set<String> ALWAYS_BUYABLE = Set.of("settlement_cornerstone");

	private ItemDiscovery() {
	}

	public static void init() {
		Pool.track("Store finds", player -> shared(player).size());
		Crafted.EVENT.register((player, itemId, count) -> recordId(player, itemId));
		Gathering.HARVEST.register(harvest -> {
			for (ItemStack drop : harvest.drops()) {
				record(harvest.player(), drop);
			}
		});
		Loot.onDrop(ItemDiscovery::record);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> scanInventory(handler.player));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(60, () -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				scanInventory(player);
			}
		}));
	}

	public static void record(ServerPlayer player, ItemStack stack) {
		if (stack.isEmpty()) {
			return;
		}
		String id = CustomItems.idOf(stack);
		if (id != null) {
			recordId(player, id);
		}
	}

	/** Everything the player's team has found or opened, each item once. */
	private static Set<String> shared(UUID player) {
		Set<String> all = new LinkedHashSet<>();
		for (UUID member : Pool.members(player)) {
			Data data = Profiles.of(member).get(KEY);
			all.addAll(data.discovered);
			all.addAll(data.stackUnlocked);
		}
		return all;
	}

	public static void recordId(ServerPlayer player, String id) {
		Data data = Profiles.of(player).get(KEY);
		if (data.discovered.add(id)) {
			Profiles.of(player).markDirty();
		}
	}

	public static void scanInventory(ServerPlayer player) {
		Inventory inv = player.getInventory();
		Data data = Profiles.of(player).get(KEY);
		boolean changed = false;
		for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty()) {
				String id = CustomItems.idOf(stack);
				if (id != null && data.discovered.add(id)) {
					changed = true;
				}
			}
		}
		if (changed) {
			Profiles.of(player).markDirty();
		}
	}

	public static boolean isDiscovered(ServerPlayer player, String id) {
		return ALWAYS_BUYABLE.contains(id) || Tester.isActive(player)
			|| Pool.any(player.getUUID(), KEY, data -> data.discovered.contains(id));
	}

	/** True when the player has made or found at least 1 of this item (or it is exempt, like the Cornerstone). */
	public static boolean canBuy(ServerPlayer player, String id) {
		return isDiscovered(player, id) || isStackUnlocked(player, id);
	}

	/** True for the mod's enchanted (compressed) materials, the bulk goods the shop opens up one player at a time. */
	public static boolean isEnchanted(String id) {
		return id.startsWith("enchanted_") && CustomItems.find(id) != null;
	}

	/**
	 * Why this player cannot buy the item from the stores right now, or null when they can. Blocks are never sold. An
	 * enchanted material needs one made or found by this player and, where the research tree has a node for it, that node
	 * done (the tree is shared by team). Anything else needs one made or found, or its Supply Line. The menus read this
	 * to say why a shelf is locked and {@link Shop#buy} asks it again, so a click that skips the menu gets nowhere.
	 */
	public static @Nullable String lock(ServerPlayer player, String id) {
		if (ShopCatalog.isBlock(id)) {
			return "The stores do not sell blocks.";
		}
		String name = Selling.name(id);
		if (isEnchanted(id)) {
			if (!isDiscovered(player, id)) {
				return "Make or find 1 " + name + " first.";
			}
			ResearchPerk node = ResearchPerks.supplyFor(id);
			return node == null || ResearchPerks.owned(player, node) ? null : "Research " + node.name() + " first.";
		}
		return canBuy(player, id) ? null : "Make or find 1 " + name + " first to unlock buying it!";
	}

	/** One shelf row for every enchanted material, priced as a Supply Line good, in the shelf of the raw goods it is made from. */
	public static List<Entry> enchantedEntries() {
		List<Entry> entries = new ArrayList<>();
		for (CustomItem item : CustomItems.all()) {
			String id = item.id();
			if (isEnchanted(id) && Shop.sellPrice(id) > 0) {
				entries.add(new Entry(shelfOf(id), id, Shop.sellPrice(id), stackUnlockBuyPrice(id), 1));
			}
		}
		return entries;
	}

	private static ShopCatalog.Category shelfOf(String id) {
		for (Recipe recipe : Recipes.byResult(id)) {
			for (Recipe.Ingredient ingredient : recipe.ingredients()) {
				Entry raw = ShopCatalog.find(ingredient.id());
				if (raw != null) {
					return raw.category();
				}
			}
		}
		return ShopCatalog.Category.BUILDING;
	}

	/** Buys enchanted material at its Supply Line price, once {@link #lock} lets this player. */
	public static Shop.Bought buyEnchanted(ServerPlayer player, String id, int count) {
		String why = lock(player, id);
		long unit = isEnchanted(id) ? stackUnlockBuyPrice(id) : 0;
		if (why != null || unit <= 0) {
			return new Shop.Bought(0, 0, why != null ? why : "The stores do not sell that.");
		}
		return Shop.buy(player, new Entry(shelfOf(id), id, Shop.sellPrice(id), unit, 1), count);
	}

	public static boolean isStackUnlocked(ServerPlayer player, String id) {
		return Pool.any(player.getUUID(), KEY, data -> data.stackUnlocked.contains(id) || data.discovered.contains(id) && isBlock(id));
	}

	private static final Map<String, Boolean> BLOCKS = new HashMap<>();

	/**
	 * Whether this is a vanilla block the Store can sell. A player who has had one of a block can buy more of it, at the
	 * same price a Supply Line gives: ten times what the Store pays or more, so it is for building with and not for profit.
	 */
	public static boolean isBlock(String id) {
		return BLOCKS.computeIfAbsent(id, key -> {
			if (!key.startsWith("minecraft:")) {
				return false;
			}
			try {
				return CustomItems.resolve(key, 1).getItem() instanceof BlockItem && stackUnlockBuyPrice(key) > 0;
			} catch (IllegalArgumentException unknown) {
				return false;
			}
		});
	}

	/** The blocks this player has had at least one of that no shelf of the Store lists, by name. They go on the Building shelf. */
	public static List<String> discoveredBlocks(ServerPlayer player) {
		List<String> blocks = new ArrayList<>();
		Set<String> found = new LinkedHashSet<>();
		Pool.members(player.getUUID()).forEach(member -> found.addAll(Profiles.of(member).get(KEY).discovered));
		for (String id : found) {
			if (isBlock(id) && ShopCatalog.find(id) == null) {
				blocks.add(id);
			}
		}
		blocks.sort(Comparator.comparing(Selling::name));
		return blocks;
	}

	public static List<String> stackUnlockedIds(ServerPlayer player) {
		Set<String> unlocked = new LinkedHashSet<>();
		Pool.members(player.getUUID()).forEach(member -> unlocked.addAll(Profiles.of(member).get(KEY).stackUnlocked));
		List<String> list = new ArrayList<>(unlocked);
		list.sort(Comparator.comparing(Selling::name));
		return list;
	}

	/** Opens an item in the Store for this player without a stack handed in, for research that pays for it another way. */
	public static void grant(ServerPlayer player, String id) {
		Data data = Profiles.of(player).get(KEY);
		if (data.discovered.add(id) | data.stackUnlocked.add(id)) {
			Profiles.of(player).markDirty();
		}
	}

	/**
	 * Anti-dupe buy price for a stack-unlocked item: at least 10x its NPC sell price, and strictly above any
	 * crafting cost, Bazaar best ask, existing catalog price or uncraft/smelt output value so no profit loop can exist.
	 */
	public static long stackUnlockBuyPrice(String id) {
		long sell = Shop.sellPrice(id);
		if (sell <= 0) {
			return 0;
		}
		long price = Math.multiplyExact(sell, 10L);
		Entry catalog = ShopCatalog.find(id);
		if (catalog != null && catalog.sold() && catalog.per() > 0) {
			long existingUnit = Math.ceilDiv(catalog.buy(), catalog.per());
			price = Math.max(price, existingUnit);
		}
		Double craftCost = StoreCosts.cost(id);
		if (craftCost != null && craftCost > 0) {
			price = Math.max(price, (long) Math.ceil(craftCost * 2.0));
		}
		// Never cheaper than 2x Bazaar ask or base price so players cannot buy in Store to dump into Bazaar.
		Products.Product prod = Products.all().stream().filter(p -> p.id().equals(id)).findFirst().orElse(null);
		if (prod != null) {
			price = Math.max(price, Math.multiplyExact(prod.base(), 3L));
			try {
				MarketMaker maker = MarketMakerService.maker();
				if (maker != null) {
					long ask = maker.book(id).bestAsk();
					if (ask > 0) {
						price = Math.max(price, Math.multiplyExact(ask, 2L));
					}
				}
			} catch (RuntimeException ignored) {
			}
		}
		// Never cheaper than 2x what single-input recipes/uncrafts from this item could sell for (even under 10% Night Market).
		for (StoreCosts.Make make : StoreCosts.all()) {
			if (make.in().size() == 1 && make.in().containsKey(id)) {
				int used = make.in().get(id);
				long outSell = Shop.sellPrice(make.out());
				if (used > 0 && outSell > 0) {
					long outputPerInput = Math.ceilDiv(Math.multiplyExact(outSell, (long) make.outCount()), used);
					price = Math.max(price, Math.multiplyExact(outputPerInput, 3L));
				}
			}
		}
		return price;
	}

	/** Buys {@code count} of a stack-unlocked item directly at its anti-dupe 10x+ price. */
	public static Shop.Bought buyStackUnlocked(ServerPlayer player, String id, int count) {
		if (!isStackUnlocked(player, id)) {
			return new Shop.Bought(0, 0, "Research its Supply Line first.");
		}
		long unit = stackUnlockBuyPrice(id);
		if (unit <= 0) {
			return new Shop.Bought(0, 0, "That item is not available for purchase.");
		}
		Entry synthetic = new Entry(ShopCatalog.Category.BUILDING, id, Shop.sellPrice(id), unit, 1);
		return Shop.buy(player, synthetic, count);
	}
}
