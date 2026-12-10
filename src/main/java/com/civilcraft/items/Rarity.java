package com.civilcraft.items;

import com.civilcraft.core.text.Txt;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

public enum Rarity {
	COMMON(0xB8B2A0),
	UNCOMMON(0xA3B86C),
	RARE(0x4FB0C6),
	EPIC(0x9B8AE0),
	LEGENDARY(0xE8B04A),
	MYTHIC(0xE0607E),
	SOVEREIGN(0xFF4F5E, 0xFFE08A);

	private final int color;
	private final int colorEnd;

	Rarity(int color) {
		this(color, -1);
	}

	Rarity(int color, int colorEnd) {
		this.color = color;
		this.colorEnd = colorEnd;
	}

	/** The solid colour, or the first colour of the gradient. */
	public int color() {
		return color;
	}

	/** Upper case, as shown in the item footer. */
	public String label() {
		return name();
	}

	/** One step higher, for upgraded items; the top rarity stays. */
	public Rarity next() {
		return values()[Math.min(ordinal() + 1, values().length - 1)];
	}

	public String displayName() {
		return name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT);
	}

	public Component paint(String text, boolean bold) {
		if (colorEnd < 0) {
			return Txt.of(String.format("&#%06x%s%s", color, bold ? "&l" : "", text));
		}
		Component gradient = Txt.gradient(text, color, colorEnd);
		return bold ? Component.empty().withStyle(Style.EMPTY.withItalic(false).withBold(true)).append(gradient) : gradient;
	}
}
