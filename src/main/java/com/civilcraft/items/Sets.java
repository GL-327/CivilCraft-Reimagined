package com.civilcraft.items;

import com.civilcraft.items.gate.Gate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class Sets {
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final Map<String, ArmorSet> BY_ID = new LinkedHashMap<>();

	private Sets() {
	}

	static void register(ArmorSet set) {
		if (BY_ID.putIfAbsent(set.id(), set) != null) {
			throw new IllegalStateException("Duplicate armor set id: " + set.id());
		}
	}

	public static @Nullable ArmorSet find(String id) {
		return BY_ID.get(id);
	}

	public static Collection<ArmorSet> all() {
		return Collections.unmodifiableCollection(BY_ID.values());
	}

	/** Worn pieces of a set and how many of them are upgraded. */
	public record Worn(int count, int upgraded) {
		/** Set bonuses use their upgraded variant only when every worn piece is upgraded. */
		public boolean allUpgraded() {
			return count > 0 && upgraded == count;
		}
	}

	/** How many pieces of the set the player wears in their proper slots. */
	public static int worn(ServerPlayer player, ArmorSet set) {
		return state(player, set).count;
	}

	/** A piece the player may not use does not count. */
	public static Worn state(ServerPlayer player, ArmorSet set) {
		return state(Gate.usable(player), set);
	}

	static Worn state(Function<EquipmentSlot, ItemStack> slots, ArmorSet set) {
		int count = 0;
		int upgraded = 0;
		for (EquipmentSlot slot : ARMOR) {
			CustomItem piece = CustomItems.of(slots.apply(slot));
			if (piece != null && piece.kind().slot() == slot && set.id().equals(piece.set())) {
				count++;
				if (piece.isUpgraded(slots.apply(slot))) {
					upgraded++;
				}
			}
		}
		return new Worn(count, upgraded);
	}

	/** The set of the piece worn in this slot, or null when it is not a set piece. */
	static @Nullable ArmorSet wornSet(Function<EquipmentSlot, ItemStack> slots, EquipmentSlot slot) {
		CustomItem piece = CustomItems.of(slots.apply(slot));
		if (piece == null || piece.kind().slot() != slot || piece.set() == null) {
			return null;
		}
		return BY_ID.get(piece.set());
	}

	static List<String> problems() {
		List<String> problems = new ArrayList<>();
		for (CustomItem item : CustomItems.all()) {
			if (item.set() != null && !BY_ID.containsKey(item.set())) {
				problems.add(item.id() + " belongs to unknown set '" + item.set() + "'");
			}
		}
		for (ArmorSet set : BY_ID.values()) {
			List<CustomItem> pieces = set.pieces();
			EnumSet<EquipmentSlot> slots = EnumSet.noneOf(EquipmentSlot.class);
			for (CustomItem piece : pieces) {
				if (!piece.kind().isArmor()) {
					problems.add("Set " + set.id() + ": " + piece.id() + " is not armor");
				} else if (!slots.add(piece.kind().slot())) {
					problems.add("Set " + set.id() + ": two pieces for " + piece.kind().slot());
				}
			}
			if (pieces.size() < 2) {
				problems.add("Set " + set.id() + " needs at least two pieces, has " + pieces.size());
			}
			for (ArmorSet.Bonus bonus : set.bonuses()) {
				if (bonus.pieces() < 1 || bonus.pieces() > pieces.size()) {
					problems.add("Set " + set.id() + ": a " + bonus.pieces() + "-piece bonus with " + pieces.size() + " pieces");
				}
			}
		}
		return problems;
	}

	/** Clears the sets; for tests. */
	static void reset() {
		BY_ID.clear();
	}
}
