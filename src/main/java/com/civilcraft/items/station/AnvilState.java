package com.civilcraft.items.station;

import com.civilcraft.core.data.Json;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.reforge.Reforge;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** What one Reforge Anvil holds: the item and who put it there. Saved with the station like the altar's state. */
public final class AnvilState {
	private static final class Saved {
		String owner;
		String item = "";
		long touched;
	}

	private @Nullable UUID owner;
	private ItemStack item = ItemStack.EMPTY;
	private long touched;

	public static AnvilState fromJson(@Nullable String json) {
		AnvilState state = new AnvilState();
		if (json == null || json.isEmpty()) {
			return state;
		}
		Saved saved = Json.GSON.fromJson(json, Saved.class);
		state.owner = saved.owner == null ? null : UUID.fromString(saved.owner);
		state.item = StationItems.decode(saved.item);
		state.touched = saved.touched;
		return state;
	}

	public String toJson() {
		Saved saved = new Saved();
		saved.owner = owner == null ? null : owner.toString();
		saved.item = StationItems.encode(item);
		saved.touched = touched;
		return Json.GSON.toJson(saved);
	}

	public @Nullable UUID owner() {
		return owner;
	}

	public boolean idle() {
		return owner == null;
	}

	public ItemStack item() {
		return item;
	}

	public long touched() {
		return touched;
	}

	/** Takes one item out of the held stack. */
	public boolean place(UUID by, ItemStack held, long now) {
		if (!idle() || held.isEmpty()) {
			return false;
		}
		owner = by;
		item = held.split(1);
		touched = now;
		return true;
	}

	/** Marks the session as active, so the idle hand-back counts from now. */
	public void touch(long now) {
		touched = now;
	}

	/** Sets the reforge on the stored item. */
	public void apply(Reforge reforge, long now) {
		if (item.isEmpty()) {
			throw new IllegalStateException("The anvil is empty");
		}
		ItemData.setReforge(item, reforge.id());
		touched = now;
	}

	/** Gives the item back and empties the anvil. */
	public ItemStack take() {
		ItemStack out = item;
		owner = null;
		item = ItemStack.EMPTY;
		return out;
	}
}
