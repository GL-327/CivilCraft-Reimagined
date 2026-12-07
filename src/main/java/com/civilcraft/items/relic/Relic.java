package com.civilcraft.items.relic;

import com.civilcraft.items.Rarity;
import com.civilcraft.items.Station;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

/**
 * One relic row. {@code stats} is stat and value pairs for the always-on part, {@code effect} the sentence that appears in the
 * tooltip, {@code cost} is item id and total pairs (empty for relics bought with tokens), {@code gate} is "type:argument:level".
 */
public record Relic(String id, String name, Rarity rarity, Item look, int tint, Object[] stats, String effect, Object[] cost,
	@Nullable Station station, @Nullable String gateType, @Nullable String gateArg) {
}
