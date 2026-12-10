package com.civilcraft.economy.shop;

import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.CustomItems;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Each player's last few sales, so a mistake can be taken back at exactly what the stores paid. Only plain stacks are
 * ever sold, so an item id and a count describe what was sold completely. The list lives on the server only and is
 * cleared on restart; an entry leaves the list before anything is charged or handed over, so it can be used once.
 */
final class RecentSales {
	static final int KEEP = 5;

	/** {@code price} is what the stores paid before tax; taking it back costs the same. */
	record Entry(long serial, String id, int count, long price, @Nullable String rawId, long units) {
	}

	private static final Map<UUID, Deque<Entry>> BY_PLAYER = new HashMap<>();
	private static long serials;

	private RecentSales() {
	}

	static void add(UUID player, List<Selling.Line> lines) {
		Deque<Entry> list = BY_PLAYER.computeIfAbsent(player, key -> new ArrayDeque<>());
		for (Selling.Line line : lines) {
			list.addFirst(new Entry(++serials, line.id(), line.count(), line.gross(), line.rawId(), line.units()));
			while (list.size() > KEEP) {
				list.removeLast();
			}
		}
	}

	/** Newest first. */
	static List<Entry> of(UUID player) {
		Deque<Entry> list = BY_PLAYER.get(player);
		return list == null ? List.of() : new ArrayList<>(list);
	}

	static void clear() {
		BY_PLAYER.clear();
	}

	private static @Nullable Entry remove(UUID player, long serial) {
		Deque<Entry> list = BY_PLAYER.get(player);
		if (list == null) {
			return null;
		}
		for (Iterator<Entry> it = list.iterator(); it.hasNext();) {
			Entry entry = it.next();
			if (entry.serial() == serial) {
				it.remove();
				return entry;
			}
		}
		return null;
	}

	/** The coins handed back when only {@code given} of {@code count} items could be returned, rounded so the player never gains. */
	static long refund(long price, int count, int given) {
		if (given >= count) {
			return 0;
		}
		return Math.multiplyExact(price, (long) (count - given)) / count;
	}

	/** Hands a recent sale back for what it was paid. Returns why it could not, or null when it worked. */
	static @Nullable String takeBack(ServerPlayer player, long serial) {
		UUID uuid = player.getUUID();
		Entry entry = of(uuid).stream().filter(each -> each.serial() == serial).findFirst().orElse(null);
		if (entry == null) {
			return "That sale is no longer on the list.";
		}
		if (!CustomItems.exists(entry.id())) {
			return "The stores no longer stock that.";
		}
		String refusal = StoreSales.RETURN_CHECK.invoker().refusal(player, entry.id(), entry.count());
		if (refusal != null) {
			return refusal;
		}
		ItemStack template = CustomItems.resolve(entry.id(), 1);
		if (Shop.room(player.getInventory(), Inventory.INVENTORY_SIZE, template) < entry.count()) {
			return "Make room for " + entry.count() + " " + Selling.name(entry.id()) + " first.";
		}
		if (Coins.purse(uuid) < entry.price()) {
			return "You need &6" + com.civilcraft.core.text.Txt.num(entry.price()) + " &ccoins in your purse to take that back.";
		}
		if (remove(uuid, serial) == null) {
			return "That sale is no longer on the list.";
		}
		if (entry.price() > 0 && !Coins.take(uuid, entry.price(), Reason.SHOP_BUYBACK, entry.id() + " x" + entry.count())) {
			BY_PLAYER.computeIfAbsent(uuid, key -> new ArrayDeque<>()).addFirst(entry);
			return "You cannot afford that.";
		}
		int given = Shop.deliver(player, template, entry.count());
		long back = refund(entry.price(), entry.count(), given);
		if (back > 0) {
			Coins.give(uuid, back, Reason.SHOP_REFUND, entry.id() + " x" + (entry.count() - given) + " not returned");
		}
		if (entry.rawId() != null && given > 0) {
			Shop.countSold(uuid, entry.rawId(), -Math.multiplyExact(entry.units(), (long) given) / entry.count());
		}
		return null;
	}
}
