package com.civilcraft.core.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.GameProfileArgument;
import org.junit.jupiter.api.Test;

class ArgKindTest {
	@Test
	void playersArePicked() {
		assertEquals(ArgKind.PLAYER, ArgKind.of(EntityArgument.player()));
		assertEquals(ArgKind.PLAYER, ArgKind.of(EntityArgument.players()));
		assertEquals(ArgKind.PLAYER, ArgKind.of(GameProfileArgument.gameProfile()));
	}

	@Test
	void numbersAreTyped() {
		assertEquals(ArgKind.NUMBER, ArgKind.of(IntegerArgumentType.integer(1, 5)));
		assertEquals(ArgKind.NUMBER, ArgKind.of(LongArgumentType.longArg()));
		assertEquals(ArgKind.NUMBER, ArgKind.of(FloatArgumentType.floatArg()));
		assertEquals(ArgKind.NUMBER, ArgKind.of(DoubleArgumentType.doubleArg(-90, 500)));
	}

	@Test
	void trueOrFalseIsTwoButtons() {
		assertEquals(ArgKind.BOOLEAN, ArgKind.of(BoolArgumentType.bool()));
	}

	@Test
	void everythingElseIsText() {
		assertEquals(ArgKind.TEXT, ArgKind.of(StringArgumentType.word()));
		assertEquals(ArgKind.TEXT, ArgKind.of(StringArgumentType.string()));
		assertEquals(ArgKind.TEXT, ArgKind.of(StringArgumentType.greedyString()));
	}

	@Test
	void theLimitsOfANumberInWords() {
		assertEquals("1 to 5", ArgKind.range(IntegerArgumentType.integer(1, 5)));
		assertEquals("1 or more", ArgKind.range(IntegerArgumentType.integer(1)));
		assertEquals("up to 9", ArgKind.range(IntegerArgumentType.integer(Integer.MIN_VALUE, 9)));
		assertEquals("0 to 10000000000", ArgKind.range(LongArgumentType.longArg(0, 10_000_000_000L)));
		assertEquals("-90 to 500", ArgKind.range(DoubleArgumentType.doubleArg(-90, 500)));
		assertEquals("0 or more", ArgKind.range(DoubleArgumentType.doubleArg(0)));
		assertEquals("0.5 to 2", ArgKind.range(FloatArgumentType.floatArg(0.5f, 2)));
	}

	@Test
	void noLimitsNoWords() {
		assertEquals("", ArgKind.range(IntegerArgumentType.integer()));
		assertEquals("", ArgKind.range(LongArgumentType.longArg()));
		assertEquals("", ArgKind.range(FloatArgumentType.floatArg()));
		assertEquals("", ArgKind.range(DoubleArgumentType.doubleArg()));
		assertEquals("", ArgKind.range(StringArgumentType.word()));
		assertEquals("", ArgKind.range(BoolArgumentType.bool()));
	}
}
