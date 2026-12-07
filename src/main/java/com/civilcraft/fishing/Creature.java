package com.civilcraft.fishing;

import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.slayer.Gear;
import com.civilcraft.slayer.MoveSpec;
import org.jspecify.annotations.Nullable;

/** One sea or lava creature as the catalog lists it. {@code signature} is null for the ones that only bite. */
public record Creature(MobType type, boolean lava, int minLevel, int weight, boolean rare, Gear matched, @Nullable MoveSpec signature, Loot loot, int xp) {
	public String id() {
		return type.id();
	}
}
