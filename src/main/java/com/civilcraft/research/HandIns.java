package com.civilcraft.research;

import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.CustomItems;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Handing items in towards a research need ahead of time, so a node that asks for more than a pack holds can be
 * filled over several trips. What is handed in goes on the player's file as a count and stays theirs: it can be
 * taken back until the node is researched, and whatever a node did not use comes back by itself.
 *
 * <p>Everything here runs on the server against the pack as it is at that moment. A tray is only a list of what
 * the player has set to go. Nothing leaves the pack until {@link #commit}, which moves each stack out and onto the
 * file in the same step, so there is no moment where an item is in both places or in neither.
 *
 * <p>The file keeps a count and nothing else, so it only takes an item as it was issued or found. A stack that was
 * renamed, enchanted or worn would come back as a new one. Those stay in the pack and still count from there.
 */
public final class HandIns {
	/** How far one hand-in reaches into the pack. */
	public enum Reach {
		/** The one pack slot that was clicked. */
		SLOT,
		/** Up to one full stack, from wherever it lies. */
		STACK,
		/** Every matching item in the pack. */
		ALL
	}

	/** The pack: the hotbar and the three rows above it. Armour and the off hand are never taken from. */
	static final int PACK_SLOTS = 36;
	private static final int HOTBAR = 9;

	private HandIns() {
	}

	/** Whether a need takes hand-ins. Something that is only scanned stays with the player. */
	public static boolean takes(ResearchNode.Req req) {
		return !req.scanned();
	}

	/** The file entry for one item as it was handed in. A wood need keeps each species apart so each comes back as it went in. */
	private static String key(ResearchNode node, String itemId) {
		return node.id() + "|" + CustomItems.canonical(itemId);
	}

	/** The file entries of a node that count towards a need: its own item, or for a wood need any species of it. */
	private static List<String> keysFor(ServerPlayer player, ResearchNode node, ResearchNode.Req req) {
		List<String> keys = new ArrayList<>();
		String prefix = node.id() + "|";
		for (String key : file(player).keySet()) {
			if (key.startsWith(prefix) && Wood.matches(req.itemId(), key.substring(prefix.length()))) {
				keys.add(key);
			}
		}
		return keys;
	}

	private static Map<String, Integer> file(ServerPlayer player) {
		ResearchData data = Research.data(player);
		if (data.handedIn == null) {
			data.handedIn = new LinkedHashMap<>();
		}
		return data.handedIn;
	}

	/** How many of a need this player has handed in so far. */
	public static int onFile(ServerPlayer player, ResearchNode node, ResearchNode.Req req) {
		if (!takes(req)) {
			return 0;
		}
		int total = 0;
		for (String key : keysFor(player, node, req)) {
			total += file(player).getOrDefault(key, 0);
		}
		return total;
	}

	/** How many more of a need the file still takes. */
	public static int owed(ServerPlayer player, ResearchNode node, ResearchNode.Req req) {
		return takes(req) ? Math.max(0, Research.need(player, req) - onFile(player, node, req)) : 0;
	}

	/** Whether a stack is this item just as it was issued or found. */
	static boolean asIssued(ItemStack stack, String itemId) {
		return !stack.isEmpty() && CustomItems.exists(itemId) && ItemStack.isSameItemSameComponents(stack, CustomItems.resolve(itemId, 1));
	}

	/** Whether a pack stack counts towards a need and is the item as it was issued or found. */
	private static boolean fits(ItemStack stack, ResearchNode.Req req) {
		String id = CustomItems.idOf(stack);
		return id != null && Wood.matches(req.itemId(), stack) && asIssued(stack, id);
	}

	/** The need of this node a pack slot can go towards, or null. */
	static ResearchNode.@Nullable Req needFor(ServerPlayer player, ResearchNode node, int slot) {
		if (slot < 0 || slot >= PACK_SLOTS) {
			return null;
		}
		ItemStack stack = player.getInventory().getItem(slot);
		String id = CustomItems.idOf(stack);
		if (id == null) {
			return null;
		}
		for (ResearchNode.Req req : node.requirements()) {
			if (takes(req) && fits(stack, req)) {
				return req;
			}
		}
		return null;
	}

	/** Why a pack slot cannot go on the tray, in words for the player. Null when it can, or when the slot is empty. */
	static @Nullable String refusal(ServerPlayer player, ResearchNode node, int slot, Map<Integer, Integer> tray) {
		ItemStack stack = slot >= 0 && slot < PACK_SLOTS ? player.getInventory().getItem(slot) : ItemStack.EMPTY;
		String id = CustomItems.idOf(stack);
		if (id == null) {
			return null;
		}
		for (ResearchNode.Req req : node.requirements()) {
			if (!Wood.matches(req.itemId(), stack) && !(req.altItemId() != null && CustomItems.canonical(req.altItemId()).equals(id))) {
				continue;
			}
			if (!takes(req)) {
				return "&7That one is only checked. It stays with you.";
			}
			if (!asIssued(stack, id)) {
				return "&cOnly an item as it was issued or found can be handed in. This one still counts from your pack.";
			}
			return owed(player, node, req) - staged(player, node, req, tray) <= 0 ? "&7That need is already covered." : null;
		}
		return "&7This node does not ask for that.";
	}

	/** How many items on a tray are set to go towards a need. */
	static int staged(ServerPlayer player, ResearchNode node, ResearchNode.Req req, Map<Integer, Integer> tray) {
		int total = 0;
		for (Map.Entry<Integer, Integer> entry : tray.entrySet()) {
			if (needFor(player, node, entry.getKey()) == req) {
				total += entry.getValue();
			}
		}
		return total;
	}

	/**
	 * Sets more of a need to go. {@code tray} maps a pack slot to how many of its stack are set to go. SLOT adds the
	 * slot that was clicked. STACK adds up to one full stack and ALL adds everything, both from the three rows above
	 * the hotbar first so what is in hand goes last. Nothing is moved. Returns how many were added.
	 */
	static int stage(ServerPlayer player, ResearchNode node, ResearchNode.Req req, Reach reach, int fromSlot, Map<Integer, Integer> tray) {
		prune(player, node, tray);
		int room = owed(player, node, req) - staged(player, node, req, tray);
		if (reach == Reach.STACK) {
			room = Math.min(room, CustomItems.resolve(req.itemId(), 1).getMaxStackSize());
		}
		int added = 0;
		for (int slot : reach == Reach.SLOT ? List.of(fromSlot) : packOrder()) {
			if (room <= 0) {
				break;
			}
			if (needFor(player, node, slot) != req) {
				continue;
			}
			int already = tray.getOrDefault(slot, 0);
			int more = Math.min(room, player.getInventory().getItem(slot).getCount() - already);
			if (more > 0) {
				tray.put(slot, already + more);
				room -= more;
				added += more;
			}
		}
		return added;
	}

	private static List<Integer> packOrder() {
		List<Integer> order = new ArrayList<>(PACK_SLOTS);
		for (int slot = HOTBAR; slot < PACK_SLOTS; slot++) {
			order.add(slot);
		}
		for (int slot = 0; slot < HOTBAR; slot++) {
			order.add(slot);
		}
		return order;
	}

	/** Takes off a tray whatever the pack no longer backs: a slot that changed, or more than a need still takes. */
	static void prune(ServerPlayer player, ResearchNode node, Map<Integer, Integer> tray) {
		Map<ResearchNode.Req, Integer> room = new LinkedHashMap<>();
		for (Iterator<Map.Entry<Integer, Integer>> it = tray.entrySet().iterator(); it.hasNext();) {
			Map.Entry<Integer, Integer> entry = it.next();
			ResearchNode.Req req = needFor(player, node, entry.getKey());
			if (req == null) {
				it.remove();
				continue;
			}
			int left = room.computeIfAbsent(req, r -> owed(player, node, r));
			int count = Math.min(entry.getValue(), Math.min(left, player.getInventory().getItem(entry.getKey()).getCount()));
			if (count <= 0) {
				it.remove();
				continue;
			}
			entry.setValue(count);
			room.put(req, left - count);
		}
	}

	/**
	 * Moves what is on a tray out of the pack and onto the file, checked against the pack as it is now, and empties
	 * the tray. Returns how many items moved.
	 */
	static int commit(ServerPlayer player, ResearchNode node, Map<Integer, Integer> tray) {
		int moved = 0;
		if (!Research.unlocked(player, node.id())) {
			prune(player, node, tray);
			Inventory pack = player.getInventory();
			for (Map.Entry<Integer, Integer> entry : tray.entrySet()) {
				ResearchNode.Req req = needFor(player, node, entry.getKey());
				if (req == null) {
					continue;
				}
				ItemStack stack = pack.getItem(entry.getKey());
				String id = CustomItems.idOf(stack);
				int take = Math.min(entry.getValue(), Math.min(stack.getCount(), owed(player, node, req)));
				if (take > 0) {
					// Out of the pack and onto the file in one step.
					stack.shrink(take);
					file(player).merge(key(node, id), take, Integer::sum);
					moved += take;
				}
			}
		}
		tray.clear();
		if (moved > 0) {
			player.getInventory().setChanged();
			Profiles.of(player).markDirty();
		}
		return moved;
	}

	/** Uses up to {@code most} of what is on file for a need, when its node is researched. Returns how many it used. */
	static int spend(ServerPlayer player, ResearchNode node, ResearchNode.Req req, int most) {
		int used = Math.min(most, onFile(player, node, req));
		int left = used;
		for (String key : keysFor(player, node, req)) {
			int part = Math.min(left, file(player).getOrDefault(key, 0));
			if (part > 0) {
				lower(player, key, part);
				left -= part;
			}
		}
		return used - left;
	}

	/** Gives back what was handed in towards a need, as much of it as the pack has room for. Returns how many came back. */
	static int takeBack(ServerPlayer player, ResearchNode node, ResearchNode.Req req) {
		int back = 0;
		for (String key : keysFor(player, node, req)) {
			back += giveBack(player, key, key.substring(key.indexOf('|') + 1), file(player).getOrDefault(key, 0));
		}
		return back;
	}

	/**
	 * Gives back whatever is on file and no longer wanted: for a node that has been researched, a need the tree no
	 * longer has, or more than a need asks for. Runs when a player joins, opens the tree or gains a node. What the
	 * pack has no room for stays on file for the next time.
	 */
	public static void settle(ServerPlayer player) {
		int returned = 0;
		int held = 0;
		// What one need still keeps is shared between the species handed in towards it.
		Map<String, Integer> kept = new LinkedHashMap<>();
		for (Map.Entry<String, Integer> entry : List.copyOf(file(player).entrySet())) {
			int cut = entry.getKey().indexOf('|');
			ResearchNode node = cut < 0 ? null : ResearchTree.get(entry.getKey().substring(0, cut));
			String itemId = entry.getKey().substring(cut + 1);
			int keep = 0;
			if (node != null && !Research.unlocked(player, node.id())) {
				for (ResearchNode.Req req : node.requirements()) {
					if (takes(req) && Wood.matches(req.itemId(), itemId)) {
						String need = node.id() + "|" + req.itemId();
						int left = kept.computeIfAbsent(need, n -> Research.need(player, req));
						keep = Math.min(entry.getValue(), left);
						kept.put(need, left - keep);
					}
				}
			}
			int surplus = entry.getValue() - keep;
			if (surplus > 0 && CustomItems.exists(itemId)) {
				int back = giveBack(player, entry.getKey(), itemId, surplus);
				returned += back;
				held += surplus - back;
			}
		}
		if (returned > 0) {
			Txt.send(player, "&7Research returned &f" + returned + " &7handed in " + (returned == 1 ? "item" : "items") + " it did not use.");
		}
		if (held > 0) {
			Txt.send(player, "&7Research is holding &f" + held + " &7more for you. Make room and open &f/research &7to get them back.");
		}
	}

	private static int giveBack(ServerPlayer player, String key, String itemId, int count) {
		int back = Math.min(count, room(player, itemId));
		int left = back;
		while (left > 0) {
			ItemStack stack = CustomItems.resolve(itemId, Math.min(left, CustomItems.resolve(itemId, 1).getMaxStackSize()));
			left -= stack.getCount();
			player.getInventory().add(stack);
		}
		if (back > 0) {
			lower(player, key, back);
		}
		return back;
	}

	/** How many more of an item, as issued, the pack has room for. Counted here because a full pack must never drop or lose one. */
	static int room(ServerPlayer player, String itemId) {
		ItemStack issued = CustomItems.resolve(itemId, 1);
		int max = issued.getMaxStackSize();
		int room = 0;
		for (int slot = 0; slot < PACK_SLOTS; slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (stack.isEmpty()) {
				room += max;
			} else if (ItemStack.isSameItemSameComponents(stack, issued)) {
				room += Math.max(0, max - stack.getCount());
			}
		}
		return room;
	}

	private static void lower(ServerPlayer player, String key, int by) {
		Map<String, Integer> file = file(player);
		int left = file.getOrDefault(key, 0) - by;
		if (left > 0) {
			file.put(key, left);
		} else {
			file.remove(key);
		}
		Profiles.of(player).markDirty();
	}
}
