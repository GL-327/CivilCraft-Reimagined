package com.civilcraft.core.text;

import net.minecraft.world.item.DyeColor;

/** The colours of the sixteen dyes, by {@link DyeColor#getId()}. Since 26.4 the game no longer keeps them on {@link DyeColor}. */
public final class DyeRgb {
	private static final int[] TEXT = {16777215, 16738335, 16711935, 10141901, 16776960, 12582656, 16738740, 8421504,
		13882323, 65535, 10494192, 255, 9127187, 65280, 16711680, 0};
	private static final int[] DIFFUSE = {16383998, 16351261, 13061821, 3847130, 16701501, 8439583, 15961002, 4673362,
		10329495, 1481884, 8991416, 3949738, 8606770, 6192150, 11546150, 1908001};

	private DyeRgb() {
	}

	/** The colour text in this dye is written in. */
	public static int text(DyeColor dye) {
		return TEXT[dye.getId()];
	}

	/** The colour of wool and whatever else is dyed with it. */
	public static int diffuse(DyeColor dye) {
		return DIFFUSE[dye.getId()];
	}
}