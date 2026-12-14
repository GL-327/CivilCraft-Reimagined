package com.civilcraft.economy.shop;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.CustomItems;
import com.civilcraft.politics.Taxes;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToLongFunction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Selling to the stores: which stacks they take, what they pay and the one step that takes the items and pays.
 *
 * <p>Only plain stacks are bought: nothing renamed, enchanted, worn, holding other items or carrying data a fresh
 * stack of that item would not have. A plain stack is fully described by its item and count, which is what makes a
 * recent sale safe to hand back. Every sale runs in one go on the server thread: it checks what each slot still holds,
 * takes the items out, then pays for exactly what came out. Nothing is paid from a total worked out earlier, and the
 * cursor stack is never touched because only container slots are read.
 */
public final class Selling {
	/** Up to {@code count} items from {@code slot}, which must still hold a plain stack of {@code item}. */
	record Take(int slot, Item item, int count) {
	}

	/** One kind of item in a sale. {@code rawId} and {@code units} are what it adds to the daily limit. */
	record Line(String id, int count, long gross, @Nullable String rawId, long units) {
	}

	/** A finished sale, or why there was none. */
	record Sale(List<Line> lines, long gross, long tax, @Nullable String error) {
		static Sale failed(String error) {
			return new Sale(List.of(), 0, 0, error);
		}

		int items() {
			int items = 0;
			for (Line line : lines) {
				items += line.count();
			}
			return items;
		}
	}

	static final String NOT_BOUGHT = "The stores do not buy that.";
	static final int HOTBAR = 9;

	private Selling() {
	}

	/** Why this stack cannot be sold, or null when it can. */
	static @Nullable String refusal(ItemStack stack) {
		if (stack.isEmpty()) {
			return "There is nothing to sell.";
		}
		if (stack.hasNonDefault(DataComponents.CUSTOM_NAME)) {
			return "Renamed items are not bought.";
		}
		if (stack.isEnchanted() || stack.hasNonDefault(DataComponents.STORED_ENCHANTMENTS)) {
			return "Enchanted items are not bought.";
		}
		if (stack.isDamaged()) {
			return "Worn items are not bought.";
		}
		if (stack.hasNonDefault(DataComponents.CONTAINER) || stack.hasNonDefault(DataComponents.BUNDLE_CONTENTS)) {
			return "Empty it out first. The stores do not buy what is inside.";
		}
		if (!stack.getComponentsPatch().isEmpty()) {
			return "Only plain items are bought. This one has been changed.";
		}
		String id = CustomItems.idOf(stack);
		boolean custom = CustomItems.of(stack) != null;
		if (id == null || !custom && !"minecraft".equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace())) {
			return NOT_BOUGHT;
		}
		return Shop.sellPrice(id) > 0 ? null : NOT_BOUGHT;
	}

	/** The id the stores know this stack by, or null if they will not buy it. */
	static @Nullable String sellableId(ItemStack stack) {
		return refusal(stack) == null ? CustomItems.idOf(stack) : null;
	}

	/** Every sellable stack in slots {@code first} to {@code end - 1}, optionally of one item only, up to {@code limit} items. */
	static List<Take> plan(Container from, int first, int end, @Nullable String onlyId, int limit) {
		List<Take> plan = new ArrayList<>();
		int left = limit;
		for (int slot = Math.max(0, first); slot < Math.min(end, from.getContainerSize()) && left > 0; slot++) {
			ItemStack stack = from.getItem(slot);
			String id = sellableId(stack);
			if (id == null || onlyId != null && !onlyId.equals(id)) {
				continue;
			}
			int count = Math.min(left, stack.getCount());
			plan.add(new Take(slot, stack.getItem(), count));
			left -= count;
		}
		return plan;
	}

	/**
	 * The takes that still hold right now: each slot once, only if it still holds a sellable stack of the planned item,
	 * and never more than it holds or than was planned.
	 */
	static List<Take> check(Container from, List<Take> plan) {
		List<Take> ready = new ArrayList<>();
		Set<Integer> seen = new HashSet<>();
		for (Take take : plan) {
			if (take.count() <= 0 || take.slot() < 0 || take.slot() >= from.getContainerSize() || !seen.add(take.slot())) {
				continue;
			}
			ItemStack stack = from.getItem(take.slot());
			if (stack.getItem() != take.item() || sellableId(stack) == null) {
				continue;
			}
			ready.add(new Take(take.slot(), take.item(), Math.min(take.count(), stack.getCount())));
		}
		return ready;
	}

	/** How many of each item checked takes would sell. */
	static Map<String, Integer> counts(Container from, List<Take> ready) {
		Map<String, Integer> counts = new LinkedHashMap<>();
		for (Take take : ready) {
			String id = sellableId(from.getItem(take.slot()));
			if (id != null) {
				counts.merge(id, take.count(), Math::addExact);
			}
		}
		return counts;
	}

	/** Takes the checked items out of the container and returns how many of each actually came out. */
	static Map<String, Integer> takeOut(Container from, List<Take> ready) {
		Map<String, Integer> taken = new LinkedHashMap<>();
		for (Take take : ready) {
			// Read the real slot once more at the moment of taking, so nothing that changed since the check is taken.
			ItemStack now = from.getItem(take.slot());
			if (now.getItem() != take.item() || sellableId(now) == null) {
				continue;
			}
			ItemStack removed = from.removeItem(take.slot(), Math.min(take.count(), now.getCount()));
			String id = CustomItems.idOf(removed);
			if (id != null) {
				taken.merge(id, removed.getCount(), Math::addExact);
			}
		}
		from.setChanged();
		return taken;
	}

	/**
	 * What each kind of item fetches. Items of the same raw kind share the daily limit in the order given, so a sale of
	 * iron ingots and iron blocks together cannot pass the limit twice.
	 */
	static List<Line> lines(Map<String, Integer> counts, ToLongFunction<String> soldBefore, long cap, int overPercent) {
		List<Line> lines = new ArrayList<>();
		Map<String, Long> inThisSale = new HashMap<>();
		for (Map.Entry<String, Integer> each : counts.entrySet()) {
			String id = each.getKey();
			int count = each.getValue();
			// Every item taken out gets a line, even at no price, so it shows up in recent sales and can be taken back.
			long unit = Math.max(0, Shop.sellPrice(id));
			if (count <= 0) {
				continue;
			}
			Shop.Raw raw = Shop.raw(id);
			long perItem = raw == null ? 0 : raw.units();
			long before = raw == null ? 0 : Math.addExact(soldBefore.applyAsLong(raw.id()), inThisSale.getOrDefault(raw.id(), 0L));
			long gross = Shop.sellGross(unit, count, perItem, before, cap, overPercent);
			long units = Math.multiplyExact(perItem, (long) count);
			if (raw != null) {
				inThisSale.merge(raw.id(), units, Math::addExact);
			}
			lines.add(new Line(id, count, gross, raw == null ? null : raw.id(), units));
		}
		return lines;
	}

	static long total(List<Line> lines) {
		long total = 0;
		for (Line line : lines) {
			total = Math.addExact(total, line.gross());
		}
		return total;
	}

	private static List<Line> linesFor(UUID player, Map<String, Integer> counts) {
		return lines(counts, raw -> Shop.soldToday(player, raw), Config.get().shopDailyCap, Config.get().shopOverCapPercent);
	}

	/** What the plan would fetch right now, without selling anything. */
	static List<Line> quote(UUID player, Container from, List<Take> plan) {
		try {
			return linesFor(player, counts(from, check(from, plan)));
		} catch (ArithmeticException e) {
			return List.of();
		}
	}

	/** Sells what the plan still holds, in one step: the items come out first, then exactly what came out is paid. */
	static Sale sell(ServerPlayer player, Container from, List<Take> plan) {
		UUID uuid = player.getUUID();
		List<Take> ready = check(from, plan);
		if (ready.isEmpty()) {
			return Sale.failed("Nothing there the stores buy.");
		}
		try {
			long expected = total(linesFor(uuid, counts(from, ready)));
			if (expected <= 0) {
				// Half of one coin rounds down to none. Nobody should lose an item for that.
				return Sale.failed("The stores have had enough of that today. Sell a few at once or come back tomorrow.");
			}
			if (expected > Coins.MAX_BALANCE - Coins.purse(uuid)) {
				return Sale.failed("Your purse cannot hold that much. Bank some coins first.");
			}
		} catch (ArithmeticException e) {
			return Sale.failed("That is too much to sell at once.");
		}
		List<Line> lines = linesFor(uuid, takeOut(from, ready));
		long gross = total(lines);
		for (Line line : lines) {
			if (line.rawId() != null) {
				Shop.countSold(uuid, line.rawId(), line.units());
			}
			if (line.gross() > 0) {
				Coins.give(uuid, line.gross(), Reason.SHOP_SALE, line.id() + " x" + line.count());
			}
		}
		long tax = gross > 0 ? Taxes.onSale(uuid, gross, Taxes.Kind.SHOP_SELL) : 0;
		RecentSales.add(uuid, lines);
		for (Line line : lines) {
			StoreSales.SOLD.invoker().sold(player, line.id(), line.count(), line.gross());
		}
		return new Sale(lines, gross, tax, null);
	}

	static void report(ServerPlayer player, Sale sale) {
		if (sale.error() != null) {
			fail(player, sale.error());
			return;
		}
		Line only = sale.lines().size() == 1 ? sale.lines().get(0) : null;
		String what = only != null ? Txt.num(only.count()) + " " + name(only.id()) : Txt.num(sale.items()) + " items";
		Txt.send(player, "&aSold &f" + what + " &afor &6" + Txt.num(sale.gross()) + (sale.gross() == 1 ? " &acoin" : " &acoins")
			+ (sale.tax() > 0 ? " &8(" + Txt.num(sale.tax()) + " tax)" : "") + "&a.");
		Sfx.playTo(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6f, 1.3f);
	}

	static void fail(ServerPlayer player, String why) {
		Txt.send(player, "&c" + why);
		Sfx.playTo(player, SoundEvents.VILLAGER_NO, 0.6f, 1f);
	}

	/** {@code /sell hand}: the stack in the main hand, all of it. */
	static int sellHand(ServerPlayer player) {
		Inventory inventory = player.getInventory();
		int slot = inventory.getSelectedSlot();
		ItemStack held = inventory.getItem(slot);
		String why = refusal(held);
		if (why != null) {
			fail(player, held.isEmpty() ? "Hold the stack you want to sell." : why);
			return 0;
		}
		Sale sale = sell(player, inventory, List.of(new Take(slot, held.getItem(), held.getCount())));
		report(player, sale);
		return sale.error() == null ? 1 : 0;
	}

	/**
	 * {@code /sell all}: every sellable stack in the inventory, the hotbar only when asked. It shows the total first and
	 * sells on Confirm. What was shown is the most that can go: a slot changed since then sells only what still matches.
	 */
	static int askSellAll(ServerPlayer player, boolean hotbar) {
		Inventory inventory = player.getInventory();
		List<Take> plan = plan(inventory, hotbar ? 0 : HOTBAR, Inventory.INVENTORY_SIZE, null, Integer.MAX_VALUE);
		List<Line> lines = quote(player.getUUID(), inventory, plan);
		if (lines.isEmpty()) {
			fail(player, hotbar ? "Nothing in your inventory the stores buy."
				: "Nothing outside your hotbar the stores buy. Try /sell all hotbar.");
			return 0;
		}
		long gross = total(lines);
		List<String> lore = new ArrayList<>(summary(lines, 10));
		lore.add("");
		lore.add("&7Total &6" + Txt.num(gross) + " &8(less " + Txt.num(Taxes.amount(player.getUUID(), gross, Taxes.Kind.SHOP_SELL)) + " tax)");
		lore.add(hotbar ? "&8Your hotbar is included." : "&8Your hotbar is left alone.");
		lore.add("&8Changed your mind later? /sell recent");
		int items = 0;
		for (Line line : lines) {
			items += line.count();
		}
		Icon summary = Icon.of(Items.HOPPER).name("&aSell " + Txt.num(items) + " items for &6" + Txt.num(gross)).lore(lore);
		Confirm.ask(player, "&8Sell all of it?", summary, () -> report(player, sell(player, player.getInventory(), plan)));
		return 1;
	}

	/** Lore lines for a list of sale lines, best paid first. */
	static List<String> summary(List<Line> lines, int max) {
		List<Line> sorted = new ArrayList<>(lines);
		sorted.sort(Comparator.comparingLong(Line::gross).reversed());
		List<String> out = new ArrayList<>();
		for (int i = 0; i < Math.min(max, sorted.size()); i++) {
			Line line = sorted.get(i);
			out.add("&f" + name(line.id()) + " &7x" + Txt.num(line.count()) + " &6" + Txt.num(line.gross()));
		}
		if (sorted.size() > max) {
			out.add("&8and " + (sorted.size() - max) + " more");
		}
		return out;
	}

	/** The display name of a shop id. */
	static String name(String id) {
		try {
			return CustomItems.resolve(id, 1).getHoverName().getString();
		} catch (IllegalArgumentException e) {
			return id;
		}
	}
}
