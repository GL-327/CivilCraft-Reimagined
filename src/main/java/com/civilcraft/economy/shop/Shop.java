package com.civilcraft.economy.shop;

import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.bazaar.Products;
import com.civilcraft.economy.market.MarketMaker;
import com.civilcraft.economy.shop.ShopCatalog.Category;
import com.civilcraft.economy.shop.ShopCatalog.Entry;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.politics.Perk;
import com.civilcraft.politics.Perks;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The site stores. Shopkeepers stand in the Capitol, and the chip carries an order line to the same stores, so
 * {@code /shop} and {@code /sell} work from anywhere. Buying is at the list price. Selling is at the floor price, with a
 * daily limit per item past which the stores pay half.
 */
public final class Shop {
	/** What one item stands for toward the daily limit: {@code units} of the raw catalog item {@code id}. */
	record Raw(String id, long units) {
	}

	/** What a purchase came to: items handed over and coins kept, or why nothing happened. */
	record Bought(int items, long paid, @Nullable String error) {
	}

	static class Day {
		long day;
		Map<String, Long> sold = new HashMap<>();
	}

	static class State {
		Map<UUID, Day> days = new HashMap<>();
	}

	private static final JsonStore<State> STORE = JsonStore.open("shop.json", State.class, State::new);
	private static final Set<String> PRODUCTS = Products.all().stream().map(Products.Product::id).collect(Collectors.toUnmodifiableSet());
	/** The most packs one click can buy, far below anything that could overflow a price. */
	static final int MAX_PACKS = 64 * Inventory.INVENTORY_SIZE;

	static LongSupplier today = () -> LocalDate.now().toEpochDay();

	private Shop() {
	}

	public static void init() {
		ItemDiscovery.init();
		ChipBuffs.init();
		for (Category category : Category.values()) {
			StationTypes.register(StationType.of(category.stationId, category.title + " &8Shop")
				.npc(profession(category))
				.prompt("Trade")
				.dress((host, station) -> Dressing.label(host, 2.6, List.of(Txt.of(category.title), Txt.of("&8Site Market"))))
				.onUse((player, station) -> new ShopMenu(player, category).open()));
		}
		MainMenu.add(11, Icon.of(Items.BARREL).name("&6Site Market").lore("&7Combined Shop & Bazaar:", "&7buy, sell and order books"), MarketMenu::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			LiteralArgumentBuilder<CommandSourceStack> shop = Commands.literal("shop")
				.executes(c -> open(c.getSource(), MarketMenu::open));
			for (Category category : Category.values()) {
				shop.then(Commands.literal(category.key()).executes(c -> open(c.getSource(), player -> new ShopMenu(player, category).open())));
			}
			shop.then(Commands.literal("all").executes(c -> open(c.getSource(), player -> new ShopMenu(player, null).open())));
			dispatcher.register(shop);
			for (String alias : new String[] {"market", "store"}) {
				dispatcher.register(Commands.literal(alias).executes(c -> open(c.getSource(), MarketMenu::open)));
			}
			dispatcher.register(Commands.literal("sell")
				.executes(c -> open(c.getSource(), SellMenu::open))
				.then(Commands.literal("hand").executes(c -> Selling.sellHand(c.getSource().getPlayerOrException())))
				.then(Commands.literal("all")
					.executes(c -> Selling.askSellAll(c.getSource().getPlayerOrException(), false))
					.then(Commands.literal("hotbar").executes(c -> Selling.askSellAll(c.getSource().getPlayerOrException(), true))))
				.then(Commands.literal("recent").executes(c -> open(c.getSource(), RecentSalesMenu::open))));
		});
	}

	private static int open(CommandSourceStack source, Consumer<ServerPlayer> opener) throws CommandSyntaxException {
		opener.accept(source.getPlayerOrException());
		return 1;
	}

	/** Price of {@code packs} packs of an entry, rounded up; {@code permille} is 1000 normally and less with the Night Market. */
	public static long buyCost(long price, int packs, int permille) {
		return Math.floorDiv(Math.multiplyExact(Math.multiplyExact(price, (long) packs), (long) permille) + 999, 1000);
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
		return Math.addExact(Math.multiplyExact(unit, full), Math.multiplyExact(unit, count - full) * overPercent / 100);
	}

	/** The raw catalog item this stands for and how many of it, or null if it does not count toward a cap. */
	static @Nullable Raw raw(String id) {
		Raw packed = ShopCatalog.packed(id);
		if (packed != null) {
			return packed;
		}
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
		// Items paid at a derived price each have a daily limit of their own, so a floor price cannot add up.
		return explicitPrice(id) <= 0 && DerivedPrices.price(id) > 0 ? new Raw("derived:" + id, 1) : null;
	}

	/** The price somebody set: the catalog's, or a custom item's own. 0 when the item has none. */
	private static long explicitPrice(String id) {
		Entry entry = ShopCatalog.find(id);
		if (entry != null && entry.sell() > 0) {
			return entry.sell();
		}
		CustomItem custom = CustomItems.find(id);
		return custom == null ? 0 : custom.sellPrice();
	}

	/**
	 * What the shop pays per item: the catalog price, or a custom item's NPC sell price, or for anything nobody priced a
	 * derived one that is under every price it could be bought or made at ({@link DerivedPrices}). 0 if it will not buy it. A custom
	 * item that store goods can make is paid at most half of what making it costs ({@link StoreCosts}), and a Bazaar
	 * product at most one coin under its lowest ask, so buying in either place to sell here never pays.
	 */
	public static long sellPrice(String id) {
		Entry entry = ShopCatalog.find(id);
		if (entry != null && entry.sell() > 0) {
			return entry.sell();
		}
		CustomItem custom = CustomItems.find(id);
		long price = custom == null ? 0 : custom.sellPrice();
		if (price > 0) {
			price = Math.min(price, StoreCosts.ceiling(id));
		} else {
			// Nobody priced it: derive one that no buying, crafting or selling loop can turn into coins.
			price = DerivedPrices.price(id);
		}
		if (price <= 0) {
			return 0;
		}
		long ask = lowestAsk.applyAsLong(id);
		return ask > 0 ? Math.max(0, Math.min(price, ask - 1)) : price;
	}

	/** The lowest Bazaar ask for a product, or 0 when there is none or it is not a product. */
	static ToLongFunction<String> lowestAsk = Shop::bazaarAsk;

	private static long bazaarAsk(String id) {
		if (!PRODUCTS.contains(id)) {
			return 0;
		}
		try {
			MarketMaker maker = MarketMakerService.maker();
			return maker == null ? 0 : maker.book(id).bestAsk();
		} catch (RuntimeException e) {
			return 0;
		}
	}

	public static long soldToday(UUID player, String rawId) {
		Day day = STORE.get().days.get(player);
		return day == null || day.day != today.getAsLong() ? 0 : day.sold.getOrDefault(rawId, 0L);
	}

	/** Counts {@code units} toward the day's limit; negative takes them off again when a sale is taken back. */
	static void countSold(UUID player, String rawId, long units) {
		Day day = STORE.get().days.computeIfAbsent(player, key -> new Day());
		if (day.day != today.getAsLong()) {
			day.day = today.getAsLong();
			day.sold.clear();
		}
		long now = Math.max(0, day.sold.getOrDefault(rawId, 0L) + units);
		if (now == 0) {
			day.sold.remove(rawId);
		} else {
			day.sold.put(rawId, now);
		}
		STORE.markDirty();
	}

	/** True when the entry's item exists in this build. */
	static boolean available(Entry entry) {
		return CustomItems.exists(entry.id());
	}

	/** How many more of {@code template} the main inventory slots can take. Offhand and armour are not counted. */
	static int room(Container inventory, int slots, ItemStack template) {
		int room = 0;
		for (int slot = 0; slot < slots; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.isEmpty()) {
				room += template.getMaxStackSize();
			} else if (ItemStack.isSameItemSameComponents(stack, template)) {
				room += Math.max(0, stack.getMaxStackSize() - stack.getCount());
			}
		}
		return room;
	}

	/** Puts {@code count} copies of {@code template} in the inventory and returns how many went in. Nothing is dropped. */
	static int deliver(ServerPlayer player, ItemStack template, int count) {
		int given = 0;
		while (given < count) {
			int chunk = Math.min(count - given, template.getMaxStackSize());
			ItemStack stack = template.copyWithCount(chunk);
			player.getInventory().add(stack);
			given += chunk - stack.getCount();
			if (!stack.isEmpty()) {
				break;
			}
		}
		return given;
	}

	/**
	 * Buys up to {@code packs} packs, only as many as fit in the inventory. The coins are taken first and the goods
	 * handed over after; anything that does not go in is refunded, so the player pays exactly for what arrived.
	 */
	static Bought buy(ServerPlayer player, Entry entry, int packs) {
		if (!entry.sold() || !available(entry) || ShopCatalog.isBlock(entry.id())) {
			return new Bought(0, 0, "The stores do not sell that.");
		}
		String why = ItemDiscovery.lock(player, entry.id());
		if (why != null) {
			return new Bought(0, 0, why);
		}
		ItemStack template = CustomItems.resolve(entry.id(), 1);
		int fit = room(player.getInventory(), Inventory.INVENTORY_SIZE, template) / entry.per();
		int wanted = Math.clamp(packs, 1, MAX_PACKS);
		int bought = Math.min(wanted, fit);
		if (bought <= 0) {
			return new Bought(0, 0, "No room in your pack.");
		}
		int permille = buyPermille();
		long cost = buyCost(entry.buy(), bought, permille);
		UUID uuid = player.getUUID();
		int count = bought * entry.per();
		if (!Coins.take(uuid, cost, Reason.SHOP_PURCHASE, entry.id() + " x" + count)) {
			return new Bought(0, 0, "You need &6" + Txt.num(cost) + " &ccoins for that.");
		}
		int given = deliver(player, template, count);
		long kept = buyCost(entry.buy(), Math.ceilDiv(given, entry.per()), permille);
		if (kept < cost) {
			Coins.give(uuid, cost - kept, Reason.SHOP_REFUND, entry.id() + " x" + (count - given) + " not delivered");
		}
		return new Bought(given, kept, given == 0 ? "No room in your pack." : null);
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
