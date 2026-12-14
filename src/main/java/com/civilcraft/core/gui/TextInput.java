package com.civilcraft.core.gui;

import com.civilcraft.core.text.Txt;
import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.gui.AnvilInputGui;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.OptionalLong;
import java.util.function.Consumer;
import java.util.function.LongConsumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Asks for a line of text with an anvil: type the name, then click the result. Closing the anvil cancels. */
public final class TextInput {
	private TextInput() {
	}

	public static void ask(ServerPlayer player, String title, String initial, Consumer<String> onText) {
		AnvilInputGui gui = new AnvilInputGui(player, false);
		gui.setTitle(Txt.of(title)); // an anvil has no chest panel to keep
		gui.setDefaultInputValue(initial);
		// The same paper again as a menu button, or its tooltip says what kind of material it is.
		ItemStack paper = Icon.of(Items.PAPER).stack();
		paper.set(DataComponents.CUSTOM_NAME, Component.literal(initial).withStyle(style -> style.withItalic(false)));
		gui.setSlot(0, paper);
		gui.setSlot(2, new GuiElementBuilder(Icon.gui("confirm").name("&aConfirm").stack())
			.setCallback((index, type, action, clicked) -> {
				String text = gui.getInput().trim();
				gui.close();
				onText.accept(text);
			})
			.build());
		gui.open();
	}

	/** Asks until the player types a valid amount such as "1500", "1.5k" or "2m". */
	public static void askAmount(ServerPlayer player, String title, String initial, LongConsumer onAmount) {
		ask(player, title, initial, text -> {
			OptionalLong amount = parseAmount(text);
			if (amount.isPresent()) {
				onAmount.accept(amount.getAsLong());
			} else {
				Txt.send(player, "&cEnter a number like 1500, 1.5k or 2m.");
				askAmount(player, title, text, onAmount);
			}
		});
	}

	// The most a purse can hold. Nothing a player types should be larger, and sums built from typed amounts stay far from overflow.
	private static final BigDecimal MAX_AMOUNT = BigDecimal.valueOf(10_000_000_000_000L);

	/** Whole numbers, optionally with separators and a k, m, b or t suffix. Empty when invalid, negative or absurdly large. */
	public static OptionalLong parseAmount(String text) {
		String clean = text.trim().toLowerCase().replace(",", "").replace("_", "").replace(" ", "");
		if (clean.isEmpty()) {
			return OptionalLong.empty();
		}
		long multiplier = switch (clean.charAt(clean.length() - 1)) {
			case 'k' -> 1_000L;
			case 'm' -> 1_000_000L;
			case 'b' -> 1_000_000_000L;
			case 't' -> 1_000_000_000_000L;
			default -> 1L;
		};
		String number = multiplier == 1 ? clean : clean.substring(0, clean.length() - 1);
		try {
			BigDecimal value = new BigDecimal(number).multiply(BigDecimal.valueOf(multiplier)).setScale(0, RoundingMode.DOWN);
			return value.signum() < 0 || value.compareTo(MAX_AMOUNT) > 0 ? OptionalLong.empty() : OptionalLong.of(value.longValueExact());
		} catch (NumberFormatException | ArithmeticException e) {
			return OptionalLong.empty();
		}
	}
}
