package com.civilcraft.items;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.gate.Gate;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.StatMap;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Feeds what a player holds and wears, and active set bonuses, into their stats. */
public final class Equipment {
	static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private static final Set<UUID> RESYNC = new HashSet<>();

	private Equipment() {
	}

	static void init() {
		Gate.init();
		PlayerStats.addSource(Equipment::contribute);
		ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, previous, current) -> {
			if (entity instanceof ServerPlayer player) {
				changed(player, previous, current);
			}
		});
		ServerPlayerEvents.LEAVE.register(player -> RESYNC.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RESYNC.clear());
	}

	static void contribute(ServerPlayer player, StatMap out) {
		// What the player may not use is left out here, so it adds no stats and counts towards no set.
		contribute(Gate.usable(player), out);
	}

	static void contribute(Function<EquipmentSlot, ItemStack> worn, StatMap out) {
		for (EquipmentSlot slot : SLOTS) {
			ItemStack stack = worn.apply(slot);
			CustomItem item = CustomItems.of(stack);
			if (item != null && counts(item, slot)) {
				out.addAll(ItemStats.of(stack, item));
			}
			CustomItem profile = VanillaGear.of(stack);
			if (profile != null && counts(profile, slot)) {
				out.addAll(profile.stats());
			}
		}
		for (int i = 1; i < SLOTS.length; i++) {
			ArmorSet set = Sets.wornSet(worn, SLOTS[i]);
			if (set != null && !seenEarlier(worn, i, set)) {
				Sets.Worn state = Sets.state(worn, set);
				for (ArmorSet.Bonus bonus : set.bonuses()) {
					if (state.count() >= bonus.pieces()) {
						out.addAll(bonus.stats(state.allUpgraded()));
					}
				}
			}
		}
	}

	/** Weapons and tools count in the main hand, armor in its own slot, nothing anywhere else. */
	static boolean counts(CustomItem item, EquipmentSlot slot) {
		return item.kind().slot() == slot && (slot != EquipmentSlot.MAINHAND || item.kind().statsWhileHeld());
	}

	/** Runs the once-a-second hooks of the set bonuses the player has active. */
	static void runSetPassives(ServerPlayer player) {
		Function<EquipmentSlot, ItemStack> worn = Gate.usable(player);
		for (int i = 1; i < SLOTS.length; i++) {
			ArmorSet set = Sets.wornSet(worn, SLOTS[i]);
			if (set == null || seenEarlier(worn, i, set)) {
				continue;
			}
			int count = Sets.state(worn, set).count();
			for (ArmorSet.Bonus bonus : set.bonuses()) {
				if (bonus.passive() != null && count >= bonus.pieces()) {
					bonus.passive().accept(player);
				}
			}
		}
	}

	private static boolean seenEarlier(Function<EquipmentSlot, ItemStack> worn, int index, ArmorSet set) {
		for (int i = 1; i < index; i++) {
			if (Sets.wornSet(worn, SLOTS[i]) == set) {
				return true;
			}
		}
		return false;
	}

	private static void changed(ServerPlayer player, ItemStack previous, ItemStack current) {
		PlayerStats.invalidate(player);
		Gate.tellIfBlocked(player, current);
		if (isSetPiece(previous) || isSetPiece(current)) {
			// Tooltips show how many pieces the viewer wears, so the ones already in the inventory need sending again.
			retell(player);
		}
	}

	private static boolean isSetPiece(ItemStack stack) {
		CustomItem item = CustomItems.of(stack);
		return item != null && item.set() != null;
	}

	/** Sends a player's pack again a tick later, for when something their tooltips say has changed and no item did. */
	public static void retell(ServerPlayer player) {
		if (RESYNC.isEmpty()) {
			Tasks.later(1, Equipment::resync);
		}
		RESYNC.add(player.getUUID());
	}

	private static void resync() {
		List<UUID> waiting = new ArrayList<>();
		for (UUID id : RESYNC) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
			if (player != null && player.containerMenu != player.inventoryMenu) {
				// A menu is in the way, such as the research screen that set this off. Asked again until it is closed.
				waiting.add(id);
			} else if (player != null) {
				player.inventoryMenu.sendAllDataToRemote();
			}
		}
		RESYNC.clear();
		if (!waiting.isEmpty()) {
			RESYNC.addAll(waiting);
			Tasks.later(10, Equipment::resync);
		}
	}
}
