package com.civilcraft.social;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.economy.auction.StackCodec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Two lists kept on disk with the coins and claims, so they are saved at the same moments as inventories.
 *
 * <p>The open list mirrors the goods of every live deal. If the server stops without warning, the goods that were in a deal
 * are found there at the next start and held for whoever put them in. The held list is goods owed to someone who had no room
 * for them when a deal ended. They are handed over when that person joins, respawns or runs {@code /trade returns}, as far as
 * there is room, and never dropped on the ground.
 */
final class TradeVault {
	static final class State {
		Map<String, Open> open = new HashMap<>();
		Map<String, List<String>> held = new HashMap<>();
	}

	static final class Open {
		String a;
		String b;
		List<String> aGoods = new ArrayList<>();
		List<String> bGoods = new ArrayList<>();
	}

	private static final JsonStore<State> STORE = JsonStore.open("trades.json", State.class, State::new);

	private TradeVault() {
	}

	/** Writes down what a live deal holds right now. */
	static void mirror(Deal deal) {
		Open open = new Open();
		open.a = deal.player(0).toString();
		open.b = deal.player(1).toString();
		deal.goods(0).forEach(stack -> open.aGoods.add(StackCodec.encode(stack)));
		deal.goods(1).forEach(stack -> open.bGoods.add(StackCodec.encode(stack)));
		STORE.get().open.put(Integer.toString(deal.id()), open);
		STORE.markDirty();
	}

	static void forget(Deal deal) {
		if (STORE.get().open.remove(Integer.toString(deal.id())) != null) {
			STORE.markDirty();
		}
	}

	/** Writes the file now. For a deal that ended as someone left, whose inventory the game saves straight after. */
	static void saveNow() {
		STORE.save();
	}

	/** Goods of deals that were open when the server last stopped go to the held list of whoever put them in. */
	static void recover() {
		State state = STORE.get();
		if (state.open.isEmpty()) {
			return;
		}
		for (Map.Entry<String, Open> entry : state.open.entrySet()) {
			Open open = entry.getValue();
			state.held.computeIfAbsent(open.a, key -> new ArrayList<>()).addAll(open.aGoods);
			state.held.computeIfAbsent(open.b, key -> new ArrayList<>()).addAll(open.bGoods);
			CivilCraft.LOGGER.warn("Trade {} was open when the server stopped. Its goods are held for their owners.", entry.getKey());
		}
		state.open.clear();
		STORE.markDirty();
	}

	static void hold(UUID player, List<ItemStack> stacks) {
		if (stacks.isEmpty()) {
			return;
		}
		List<String> list = STORE.get().held.computeIfAbsent(player.toString(), key -> new ArrayList<>());
		for (ItemStack stack : stacks) {
			if (!stack.isEmpty()) {
				list.add(StackCodec.encode(stack));
			}
		}
		STORE.markDirty();
	}

	static int heldCount(UUID player) {
		List<String> list = STORE.get().held.get(player.toString());
		return list == null ? 0 : list.size();
	}

	/** Hands over as much of what is held for {@code player} as fits. Returns how many stacks are still held. */
	static int deliver(ServerPlayer player) {
		List<String> list = STORE.get().held.get(player.getUUID().toString());
		if (list == null || list.isEmpty()) {
			return 0;
		}
		Inventory inventory = player.getInventory();
		List<String> still = new ArrayList<>();
		for (String text : list) {
			ItemStack stack = StackCodec.decode(text);
			if (stack.isEmpty()) {
				CivilCraft.LOGGER.warn("A held trade item for {} could not be read and was kept as text", player.getPlainTextName());
				still.add(text);
				continue;
			}
			ItemStack rest = Deal.insert(inventory, 0, Inventory.INVENTORY_SIZE, stack);
			if (!rest.isEmpty()) {
				still.add(StackCodec.encode(rest));
			}
		}
		inventory.setChanged();
		if (still.isEmpty()) {
			STORE.get().held.remove(player.getUUID().toString());
		} else {
			STORE.get().held.put(player.getUUID().toString(), still);
		}
		STORE.markDirty();
		return still.size();
	}
}
