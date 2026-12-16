package com.civilcraft.automation.drill;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * A window onto the drill's beam slot, fuel and store, so a menu can use real slots on them. The drill's own record stays the only
 * place the items live: every take and put goes straight through, so closing the menu or a crash loses nothing.
 */
final class HoldContainer implements Container {
	static final int BEAM = 0;
	static final int FUEL = 1;
	static final int FUEL_SLOTS = 2;
	static final int NODE = FUEL + FUEL_SLOTS;
	static final int OUT = NODE + Nodes.SLOTS;

	private final LaserDrills.Rec rec;

	HoldContainer(LaserDrills.Rec rec) {
		this.rec = rec;
	}

	@Override
	public int getContainerSize() {
		return OUT + rec.out.size();
	}

	@Override
	public boolean isEmpty() {
		return rec.beam.isEmpty() && rec.fuel.isEmpty() && rec.nodes().isEmpty() && rec.out.isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		if (slot == BEAM) {
			return rec.beam.isEmpty() ? ItemStack.EMPTY : Stacks.of(rec.beam, 1);
		}
		Hold hold = hold(slot);
		int at = at(slot);
		return Stacks.of(hold.key(at), hold.count(at));
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		if (slot == BEAM) {
			return removeItemNoUpdate(slot);
		}
		Hold hold = hold(slot);
		int at = at(slot);
		String key = hold.key(at);
		int taken = hold.take(at, amount);
		setChanged();
		return Stacks.of(key, taken);
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		if (slot == BEAM) {
			ItemStack out = Stacks.of(rec.beam, 1);
			rec.beam = "";
			setChanged();
			return out;
		}
		Hold hold = hold(slot);
		int at = at(slot);
		String key = hold.key(at);
		int taken = hold.take(at, Integer.MAX_VALUE);
		setChanged();
		return Stacks.of(key, taken);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		if (slot == BEAM) {
			rec.beam = stack.isEmpty() ? "" : Stacks.key(stack);
		} else {
			hold(slot).set(at(slot), stack.isEmpty() ? null : Stacks.key(stack), stack.getCount());
		}
		setChanged();
	}

	@Override
	public int getMaxStackSize() {
		return 64;
	}

	@Override
	public void setChanged() {
		LaserDrills.changed();
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	@Override
	public void clearContent() {
		// The menu never clears the drill.
	}

	private Hold hold(int slot) {
		return slot >= OUT ? rec.out : slot >= NODE ? rec.nodes() : rec.fuel;
	}

	private static int at(int slot) {
		return slot >= OUT ? slot - OUT : slot >= NODE ? slot - NODE : slot - FUEL;
	}
}
