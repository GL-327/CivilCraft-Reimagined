package com.civilcraft.world.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.TestItems;
import com.google.gson.JsonParser;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.Half;
import org.junit.jupiter.api.Test;

/** Bars, panes and stairs named bare take their joins from their neighbours. Joins a spec spells out are kept as written. */
class SpecJoinsTest {
	@Test
	void bareJoinsAreWorkedOutAndSpelledOnesKept() {
		TestItems.bootstrap();
		StructureSpec spec = StructureSpec.parse("joins", JsonParser.parseString("""
			{"size": [5, 1, 1],
			 "palette": {"bars": "iron_bars", "shut": "iron_bars[north=false,east=false,south=false,west=false]",
			             "stair": "oak_stairs[facing=east,half=top]", "stone": "stone"},
			 "ops": [{"op": "set", "pos": [0, 0, 0], "block": "bars"}, {"op": "set", "pos": [1, 0, 0], "block": "shut"},
			         {"op": "set", "pos": [2, 0, 0], "block": "stair"}, {"op": "set", "pos": [3, 0, 0], "block": "stone"}]}
			""").getAsJsonObject());
		assertTrue(spec.joins(0, 0, 0));
		// The same state as the bare bars, but spelled out, so it stays a lone post.
		assertEquals(spec.state(0, 0, 0), spec.state(1, 0, 0));
		assertFalse(spec.joins(1, 0, 0));
		// A stair's facing and half are the spec's; only its corner shape is worked out.
		assertTrue(spec.joins(2, 0, 0));
		assertEquals(Direction.EAST, spec.state(2, 0, 0).getValue(StairBlock.FACING));
		assertEquals(Half.TOP, spec.state(2, 0, 0).getValue(StairBlock.HALF));
		assertFalse(spec.joins(3, 0, 0));
		assertFalse(spec.joins(4, 0, 0));
	}
}
