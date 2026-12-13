package com.civilcraft.economy.shop;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.Tester;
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
import com.civilcraft.items.Source;
import com.civilcraft.mobs.Loot;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Tracks every item a player has discovered (made, gathered, looted or held) and every item they have
 * stack-unlocked (paid 1 full stack to permanently buy from the Store at 10x+ sell price with strict anti-dupe pricing).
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
		return ALWAYS_BUYABLE.contains(id) || Tester.isActive(player) || Profiles.of(player).get(KEY).discovered.contains(id);
	}

	/** True when the player has made or found at least 1 of this item (or it is exempt, like the Cornerstone). */
	public static boolean canBuy(ServerPlayer player, String id) {
		return isDiscovered(player, id) || isStackUnlocked(player, id);
	}

	public static boolean isStackUnlocked(ServerPlayer player, String id) {
		return Profiles.of(player).get(KEY).stackUnlocked.contains(id);
	}

	public static List<String> stackUnlockedIds(ServerPlayer player) {
		List<String> list = new ArrayList<>(Profiles.of(player).get(KEY).stackUnlocked);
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

	/** Full stack size required to permanently unlock buying this item (64 for normal items, 16 for pearls/snowballs). */
	public static int stackUnlockCost(String id) {
		if (!CustomItems.exists(id)) {
			return 0;
		}
		return CustomItems.resolve(id, 1).getMaxStackSize();
	}

	/** Whether this item is eligible to be permanently unlocked for shop purchase by handing in 1 full stack. */
	public static boolean canStackUnlock(String id) {
		if (!CustomItems.exists(id) || Shop.sellPrice(id) <= 0) {
			return false;
		}
		CustomItem custom = CustomItems.find(id);
		if (custom != null && custom.source() == Source.AUCTION) {
			return false;
		}
		ItemStack sample = CustomItems.resolve(id, 1);
		if (sample.getMaxStackSize() < 16) {
			return false;
		}
		if (sample.has(DataComponents.CONTAINER) || sample.has(DataComponents.BUNDLE_CONTENTS)) {
			return false;
		}
		return true;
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

	/** Pays 1 full plain stack from the player's inventory to permanently unlock buying {@code id} at 10x+ sell price. */
	public static @Nullable String unlockWithStack(ServerPlayer player, String id) {
		if (!canStackUnlock(id)) {
			return "That item cannot be unlocked with a stack.";
		}
		if (isStackUnlocked(player, id)) {
			return "You have already unlocked " + Selling.name(id) + ".";
		}
		int needed = stackUnlockCost(id);
		List<Selling.Take> plan = Selling.plan(player.getInventory(), 0, Inventory.INVENTORY_SIZE, id, needed);
		int available = plan.stream().mapToInt(Selling.Take::count).sum();
		if (available < needed) {
			return "You need a full stack (" + needed + ") of plain " + Selling.name(id) + " (you have " + available + ").";
		}
		Selling.takeOut(player.getInventory(), Selling.check(player.getInventory(), plan));
		Data data = Profiles.of(player).get(KEY);
		data.discovered.add(id);
		data.stackUnlocked.add(id);
		Profiles.of(player).markDirty();
		long unit = stackUnlockBuyPrice(id);
		Txt.send(player, "&aUnlocked &f" + Selling.name(id) + " &ain the Market! You can now buy it anytime for &6" + Txt.num(unit) + " coins &aeach.");
		Sfx.play(player.level(), player.position(), SoundEvents.PLAYER_LEVELUP, 0.8f, 1.3f);
		return null;
	}

	/** Buys {@code count} of a stack-unlocked item directly at its anti-dupe 10x+ price. */
	public static Shop.Bought buyStackUnlocked(ServerPlayer player, String id, int count) {
		if (!isStackUnlocked(player, id)) {
			return new Shop.Bought(0, 0, "Unlock this item with a full stack first.");
		}
		long unit = stackUnlockBuyPrice(id);
		if (unit <= 0) {
			return new Shop.Bought(0, 0, "That item is not available for purchase.");
		}
		Entry synthetic = new Entry(ShopCatalog.Category.BUILDING, id, Shop.sellPrice(id), unit, 1);
		return Shop.buy(player, synthetic, count);
	}
}
