package com.civilcraft.items;

import java.util.Locale;

/** Where players get an item from; used by the item browser tabs. */
public enum Source {
	CRAFTED,
	MOB_DROP,
	SLAYER,
	BOSS,
	FISHING,
	SHOP,
	AUCTION,
	EVENT;

	public String displayName() {
		String lower = name().toLowerCase(Locale.ROOT).replace('_', ' ');
		return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
	}
}
