package com.civilcraft.economy.bazaar;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.economy.bazaar.Products.Category;
import com.civilcraft.economy.bazaar.Products.Product;
import com.civilcraft.economy.market.OrderBook;
import com.civilcraft.items.CustomItems;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import eu.pb4.sgui.api.ClickType;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The Bazaar counter: categories, and the commands, hub entry and clerk that open it. */
public final class BazaarMenu extends Menu {
	private BazaarMenu(ServerPlayer player) {
		super(player, "&8Bazaar", 5);
	}

	public static void init() {
		StationTypes.register(StationType.of("bazaar_clerk", "&6Market Clerk")
			.npc(VillagerProfession.LIBRARIAN)
			.prompt("Market")
			.dress((host, station) -> Dressing.label(host, 2.3, List.of(Txt.of("&6&lMarket Clerk"), Txt.of("&8Shop & Bazaar"))))
			.onUse((player, station) -> com.civilcraft.economy.shop.MarketMenu.open(player)));
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			for (String name : new String[] {"bazaar", "bz"}) {
				dispatcher.register(Commands.literal(name).executes(c -> {
					com.civilcraft.economy.shop.MarketMenu.open(c.getSource().getPlayerOrException());
					return 1;
				}));
			}
		});
	}

	public static void open(ServerPlayer player) {
		com.civilcraft.economy.shop.MarketMenu.open(player);
	}

	public static void openCategory(ServerPlayer player, @org.jspecify.annotations.Nullable Category category) {
		new ProductList(player, category).open();
	}

	public static void openOrders(ServerPlayer player) {
		new OrdersMenu(player).open();
	}

	public static void collectClaims(ServerPlayer player) {
		deliver(player);
	}

	@Override
	protected void draw() {
		Category[] categories = Category.values();
		int[] slots = Layout.grid(1, categories.length);
		for (int i = 0; i < slots.length; i++) {
			Category category = categories[i];
			set(slots[i], Icon.of(icon(category)).name("&6" + category.label)
				.lore("&7" + Products.all().stream().filter(p -> p.category() == category).count() + " products"),
				() -> new ProductList(player, category).open());
		}
		int[] actions = Layout.row(1 + Layout.rows(categories.length), 3);
		button(actions[0], Icon.gui("search").name("&eAll products").lore("&7Search by name"), () -> new ProductList(player, null).open());
		set(actions[1], Icon.of(Items.WRITABLE_BOOK).name("&eMy orders").lore("&7Open orders, claim and cancel"), () -> new OrdersMenu(player).open());
		Bazaar.Claim claim = Bazaar.claim(player.getUUID());
		Icon claimIcon = Icon.of(Items.HOPPER).name("&aClaim");
		if (claim.isEmpty()) {
			set(actions[2], claimIcon.lore("&7Nothing waiting"));
		} else {
			set(actions[2], claimIcon.lore("&7Coins: &6" + Txt.num(claim.refund + claim.proceeds), "&7Items: &f" + claim.items.values().stream().mapToInt(Integer::intValue).sum()).glint(),
				() -> {
					deliver(player);
					refresh();
				});
		}
	}

	private static net.minecraft.world.item.Item icon(Category category) {
		return switch (category) {
			case COPIES -> Items.ENDER_EYE;
			case MINING -> Items.IRON_PICKAXE;
			case FARMING -> Items.WHEAT;
			case FORAGING -> Items.OAK_LOG;
			case FISHING -> Items.COD;
			case MOB -> Items.BONE;
			case REFINED -> Items.IRON_BLOCK;
			case BOSS -> Items.NETHER_STAR;
			case SLAYER -> Items.ZOMBIE_HEAD;
			case RIFT -> Items.AMETHYST_SHARD;
		};
	}

	static ItemStack stack(String product, int count) {
		return CustomItems.stack(product, count);
	}

	// Counting and taking only look at the hotbar and backpack, never at what the player is wearing or holding in the off hand.
	static int count(ServerPlayer player, String product) {
		int total = 0;
		for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (product.equals(CustomItems.idOf(stack))) {
				total += stack.getCount();
			}
		}
		return total;
	}

	static void take(ServerPlayer player, String product, int amount) {
		int left = amount;
		for (int i = 0; i < Inventory.INVENTORY_SIZE && left > 0; i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (product.equals(CustomItems.idOf(stack))) {
				int used = Math.min(left, stack.getCount());
				stack.shrink(used);
				left -= used;
			}
		}
	}

	/** Gives items back to a player right away; what does not fit drops at their feet. */
	static void giveBack(ServerPlayer player, String product, int amount) {
		for (int left = amount; left > 0; ) {
			ItemStack stack = stack(product, Math.min(left, stack(product, 1).getMaxStackSize()));
			left -= stack.getCount();
			// add says yes when only part of a stack fitted, so what counts is whether anything is left.
			player.getInventory().add(stack);
			if (!stack.isEmpty()) {
				player.drop(stack, false, Prediction.PREDICTED);
			}
		}
	}

	/** Pays out the coins owed and hands over as many claimed items as fit. */
	static void deliver(ServerPlayer player) {
		UUID id = player.getUUID();
		Bazaar.Paid paid = Bazaar.claimCoins(id);
		if (paid.total() > 0) {
			Txt.send(player, "&aCollected &6" + Txt.num(paid.total()) + " &acoins" + (paid.tax() > 0 ? " &7(budget levy " + Txt.num(paid.tax()) + ")" : "") + ".");
		}
		for (Map.Entry<String, Integer> entry : List.copyOf(Bazaar.claim(id).items.entrySet())) {
			int max = stack(entry.getKey(), 1).getMaxStackSize();
			int given = 0;
			while (given < entry.getValue()) {
				ItemStack stack = stack(entry.getKey(), Math.min(max, entry.getValue() - given));
				int size = stack.getCount();
				player.getInventory().add(stack);
				given += size - stack.getCount();
				if (!stack.isEmpty()) {
					Txt.send(player, "&cYour inventory is full: the rest waits at the Bazaar.");
					break;
				}
			}
			if (given > 0) {
				Bazaar.itemsTaken(id, entry.getKey(), given);
				Txt.send(player, "&aReceived &f" + given + " " + stack(entry.getKey(), 1).getHoverName().getString() + "&a.");
			}
		}
	}

	static String quotaNote(UUID player, String product, boolean buying) {
		int left = MarketMakerService.maker().remainingQuota(player, product, buying, MarketMakerService.marketStep());
		return "The traders will " + (buying ? "sell you" : "buy from you") + " at most " + left + " more of this per hour.";
	}

	static String depthLine(OrderBook.Level level) {
		return "&f" + Txt.num(level.quantity()) + " &7at &6" + Txt.num(level.price());
	}

	/** One category (or everything) as a searchable list. */
	private static final class ProductList extends PagedMenu<Product> {
		private final Category category;

		ProductList(ServerPlayer player, Category category) {
			super(player, "&8Bazaar: " + (category == null ? "all" : category.label));
			this.category = category;
		}

		@Override
		protected List<Product> entries() {
			return Products.all().stream().filter(p -> category == null || p.category() == category).toList();
		}

		@Override
		protected boolean searchable() {
			return true;
		}

		@Override
		protected Icon icon(Product product) {
			OrderBook book = MarketMakerService.maker().book(product.id());
			return Icon.of(stack(product.id(), 1)).lore("&7Buy now: &6" + price(book.bestAsk()), "&7Sell now: &6" + price(book.bestBid()),
				"&7Base price: &f" + Txt.num(product.base()), "&8Click to trade");
		}

		@Override
		protected void clicked(Product product, ClickType click) {
			new ProductMenu(player, product).open();
		}

		@Override
		protected void draw() {
			super.draw();
			button(45, Icon.gui("back").name("&7Back to Market"), () -> com.civilcraft.economy.shop.MarketMenu.open(player));
		}

		private static String price(long price) {
			return price == 0 ? "none" : Txt.num(price);
		}
	}
}
