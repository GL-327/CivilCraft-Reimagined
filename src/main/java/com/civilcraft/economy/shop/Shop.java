package com.civilcraft.economy.shop;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.shop.ShopCatalog.Category;
import com.civilcraft.economy.shop.ShopCatalog.Entry;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.politics.Perk;
import com.civilcraft.politics.Perks;
import com.civilcraft.politics.Taxes;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Shopkeepers: buying at the list price, selling at the floor price with a daily cap per item. */
public final class Shop {
	/** What one item stands for toward the daily cap: {@code units} of the raw catalog item {@code id}. */
	record Raw(String id, long units) {
	}

	static class Day {
		long day;
		Map<String, Long> sold = new HashMap<>();
	}

	static class State {
		Map<UUID, Day> days = new HashMap<>();
	}

	private static final JsonStore<State> STORE = JsonStore.open("shop.json", State.class, State::new);

	static LongSupplier today = () -> LocalDate.now().toEpochDay();

	private Shop() {
	}

	public static void init() {
		ChipBuffs.init();
		for (Category category : Category.values()) {
			StationTypes.register(StationType.of(category.stationId, category.title + " &8Shop")
				.npc(profession(category))
				.prompt("Trade")
				.dress((host, station) -> Dressing.label(host, 2.6, List.of(Txt.of(category.title), Txt.of("&8Site Stores"))))
				.onUse((player, station) -> new ShopMenu(player, category).open()));
		}
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) ->
			dispatcher.register(Commands.literal("sell").executes(c -> sellHeld(c.getSource().getPlayerOrException()))));
	}

	/** Price of {@code packs} packs of an entry, rounded up; {@code permille} is 1000 normally and less with the Night Market. */
	public static long buyCost(long price, int packs, int permille) {
		return Math.floorDiv(price * packs * permille + 999, 1000);
	}

	public static int buyPermille() {
		return (int) Math.round(Perks.multiplier(Perk.NIGHT_MARKET) * 1000);
	}

	/**
	 * What the shop pays for {@code count} items. Items whose raw equivalent ({@code perItem} units each) is already
	 * past the day's cap are paid at the reduced rate; an item that straddles the cap still counts as full price.
	 */
	public static long sellGross(long unit, int count, long perItem, long soldBefore, long cap, int overPercent) {
		long full = count;
		if (perItem > 0) {
			full = soldBefore >= cap ? 0 : Math.min(count, Math.floorDiv(cap - soldBefore + perItem - 1, perItem));
		}
		return unit * full + unit * (count - full) * overPercent / 100;
	}

	/** The raw catalog item this stands for and how many of it, or null if it does not count toward a cap. */
	static @Nullable Raw raw(String id) {
		if (ShopCatalog.find(id) != null) {
			return new Raw(id, 1);
		}
		for (Recipe recipe : Recipes.byResult(id)) {
			String single = null;
			long count = 0;
			for (Recipe.Ingredient ingredient : recipe.ingredients()) {
				if (single != null && !single.equals(ingredient.id())) {
					single = null;
					break;
				}
				single = ingredient.id();
				count += ingredient.count();
			}
			Raw inner = single == null || recipe.resultCount() != 1 ? null : raw(single);
			if (inner != null) {
				return new Raw(inner.id(), inner.units() * count);
			}
		}
		return null;
	}

	/** What the shop pays per item: the catalog price, or a custom item's NPC sell price. 0 if it will not buy it. */
	public static long sellPrice(String id) {
		Entry entry = ShopCatalog.find(id);
		if (entry != null) {
			return entry.sell();
		}
		CustomItem custom = CustomItems.find(id);
		return custom == null ? 0 : custom.sellPrice();
	}

	public static long soldToday(UUID player, String rawId) {
		Day day = STORE.get().days.get(player);
		return day == null || day.day != today.getAsLong() ? 0 : day.sold.getOrDefault(rawId, 0L);
	}

	/** True when the entry's item exists in this build. */
	static boolean available(Entry entry) {
		return CustomItems.exists(entry.id());
	}

	/** Buys {@code packs} packs. Returns the cost, or -1 when the purse is short. */
	static long buy(ServerPlayer player, Entry entry, int packs) {
		long cost = buyCost(entry.buy(), packs, buyPermille());
		if (!Coins.take(player.getUUID(), cost, Reason.SHOP_PURCHASE, entry.id())) {
			return -1;
		}
		int left = entry.per() * packs;
		while (left > 0) {
			ItemStack stack = CustomItems.resolve(entry.id(), 1);
			stack.setCount(Math.min(left, stack.getMaxStackSize()));
			left -= stack.getCount();
			player.getInventory().placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		return cost;
	}

	/** Sells up to {@code limit} matching items from the inventory. Returns the coins received after tax, or -1 if nothing was sold. */
	static long sell(ServerPlayer player, String id, int limit) {
		long unit = sellPrice(id);
		if (unit <= 0) {
			return -1;
		}
		int count = 0;
		var inventory = player.getInventory();
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE && count < limit; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (id.equals(CustomItems.idOf(stack))) {
				int take = Math.min(limit - count, stack.getCount());
				stack.shrink(take);
				count += take;
			}
		}
		if (count == 0) {
			return -1;
		}
		UUID uuid = player.getUUID();
		Raw raw = raw(id);
		long gross = sellGross(unit, count, raw == null ? 0 : raw.units(), raw == null ? 0 : soldToday(uuid, raw.id()),
			Config.get().shopDailyCap, Config.get().shopOverCapPercent);
		if (raw != null) {
			Day day = STORE.get().days.computeIfAbsent(uuid, key -> new Day());
			if (day.day != today.getAsLong()) {
				day.day = today.getAsLong();
				day.sold.clear();
			}
			day.sold.merge(raw.id(), count * raw.units(), Long::sum);
			STORE.markDirty();
		}
		if (gross > 0) {
			Coins.give(uuid, gross, Reason.SHOP_SALE, id + " x" + count);
		}
		return gross - Taxes.onSale(uuid, gross, Taxes.Kind.SHOP_SELL);
	}

	static int count(ServerPlayer player, String id) {
		int count = 0;
		var inventory = player.getInventory();
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (id.equals(CustomItems.idOf(stack))) {
				count += stack.getCount();
			}
		}
		return count;
	}

	public static boolean nearShopkeeper(ServerPlayer player) {
		double radius = Config.get().serviceRadius;
		for (Category category : Category.values()) {
			if (Stations.nearest(player.level(), player.blockPosition(), StationTypes.get(category.stationId), radius) != null) {
				return true;
			}
		}
		return false;
	}

	static void report(ServerPlayer player, long received, int count) {
		Txt.send(player, received < 0 ? "&cThe shop does not buy that."
			: "&aSold for &6" + Txt.num(received) + " &acoins" + (count > 0 ? "." : ""));
	}

	/** {@code /sell}: the held stack, only next to a Shopkeeper. */
	static int sellHeld(ServerPlayer player) {
		if (!nearShopkeeper(player)) {
			Txt.send(player, "&cStand next to a Shopkeeper to sell.");
			return 0;
		}
		String id = CustomItems.idOf(player.getMainHandItem());
		long received = id == null ? -1 : sell(player, id, player.getMainHandItem().getCount());
		report(player, received, 1);
		return received < 0 ? 0 : 1;
	}

	private static net.minecraft.resources.ResourceKey<VillagerProfession> profession(Category category) {
		return switch (category) {
			case MINING -> VillagerProfession.TOOLSMITH;
			case FARMING -> VillagerProfession.FARMER;
			case FORAGING -> VillagerProfession.FLETCHER;
			case FISHING -> VillagerProfession.FISHERMAN;
			case MOB_DROPS -> VillagerProfession.BUTCHER;
			case BREWING -> VillagerProfession.CLERIC;
			case BUILDING -> VillagerProfession.MASON;
			case FOOD -> VillagerProfession.LEATHERWORKER;
			case TOOLS -> VillagerProfession.ARMORER;
			case STATIONS -> VillagerProfession.CARTOGRAPHER;
		};
	}
}
