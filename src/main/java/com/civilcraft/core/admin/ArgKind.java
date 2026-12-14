package com.civilcraft.core.admin;

import com.civilcraft.mixin.BrigadierWrapperAccessor;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import java.util.function.Supplier;
import net.minecraft.commands.arguments.BrigadierWrapperArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The sort of value an argument takes, which decides how the player is asked for it. */
enum ArgKind {
	/** Someone on the server: picked from the heads of the players online. */
	PLAYER(() -> Items.PLAYER_HEAD),
	/** A number: typed. */
	NUMBER(() -> Items.NAME_TAG),
	/** True or false: two buttons. */
	BOOLEAN(() -> Items.REDSTONE_TORCH),
	/** Anything else: picked from what the command suggests or typed when it suggests nothing. */
	TEXT(() -> Items.WRITABLE_BOOK);

	// A supplier, so that telling the kinds apart never needs the game's items to be loaded.
	private final Supplier<Item> item;

	ArgKind(Supplier<Item> item) {
		this.item = item;
	}

	Item item() {
		return item.get();
	}

	/** What an argument is under the wrapper the game puts round it: the Brigadier type of a plain one, the game's own argument otherwise. */
	static Object plain(ArgumentType<?> type) {
		if (!(type instanceof SerializableArgument.BrigadierWrapper<?> wrapper)) {
			return type;
		}
		return wrapper.argument() instanceof BrigadierWrapperArgument<?, ?> inner ? ((BrigadierWrapperAccessor) inner).civilcraft$original() : wrapper.argument();
	}

	static ArgKind of(ArgumentType<?> type) {
		return switch (plain(type)) {
			case EntityArgument _, GameProfileArgument _ -> PLAYER;
			case IntegerArgumentType _, LongArgumentType _, FloatArgumentType _, DoubleArgumentType _ -> NUMBER;
			case BoolArgumentType _ -> BOOLEAN;
			default -> TEXT;
		};
	}

	/** The limits of a number in words, such as "1 to 5" or "0 or more". Empty for a number without limits and for anything else. */
	static String range(ArgumentType<?> type) {
		return switch (plain(type)) {
			case IntegerArgumentType t -> range(t.getMinimum() > Integer.MIN_VALUE, t.getMaximum() < Integer.MAX_VALUE,
				Integer.toString(t.getMinimum()), Integer.toString(t.getMaximum()));
			case LongArgumentType t -> range(t.getMinimum() > Long.MIN_VALUE, t.getMaximum() < Long.MAX_VALUE,
				Long.toString(t.getMinimum()), Long.toString(t.getMaximum()));
			case FloatArgumentType t -> range(t.getMinimum() > -Float.MAX_VALUE, t.getMaximum() < Float.MAX_VALUE,
				Float.toString(t.getMinimum()), Float.toString(t.getMaximum()));
			case DoubleArgumentType t -> range(t.getMinimum() > -Double.MAX_VALUE, t.getMaximum() < Double.MAX_VALUE,
				Double.toString(t.getMinimum()), Double.toString(t.getMaximum()));
			default -> "";
		};
	}

	private static String range(boolean hasLowest, boolean hasHighest, String lowest, String highest) {
		if (hasLowest && hasHighest) {
			return whole(lowest) + " to " + whole(highest);
		}
		if (hasLowest) {
			return whole(lowest) + " or more";
		}
		return hasHighest ? "up to " + whole(highest) : "";
	}

	/** "5.0" reads better as "5". */
	private static String whole(String number) {
		return number.endsWith(".0") ? number.substring(0, number.length() - 2) : number;
	}
}
