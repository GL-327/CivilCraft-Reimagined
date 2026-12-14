package com.civilcraft.world.tunnel;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class TerrainTest {
	private static final Terrain.Kinds<String> KINDS = new Terrain.Kinds<>() {
		@Override
		public boolean solid(String block) {
			return !block.equals("air") && !block.equals("water");
		}

		@Override
		public boolean water(String block) {
			return block.equals("water");
		}

		@Override
		public String air() {
			return "air";
		}

		@Override
		public String water() {
			return "water";
		}
	};

	/** Stone to 19, dirt 20 to 22, grass at 23, air above. */
	private static String[] hill() {
		String[] column = new String[64];
		Arrays.fill(column, "air");
		Arrays.fill(column, 0, 20, "stone");
		Arrays.fill(column, 20, 23, "dirt");
		column[23] = "grass";
		return column;
	}

	@Test
	void findsTheSurface() {
		assertEquals(23, Terrain.surface(hill(), KINDS));
		String[] empty = new String[8];
		Arrays.fill(empty, "air");
		assertEquals(-1, Terrain.surface(empty, KINDS));
	}

	@Test
	void stretchingKeepsOneSurfaceBlockOnTop() {
		String[] column = hill();
		Terrain.reshape(column, 23, 35, 10, 0, false, KINDS);
		assertEquals(35, Terrain.surface(column, KINDS));
		assertEquals("grass", column[35]);
		assertEquals(1, Arrays.stream(column).filter("grass"::equals).count());
		assertEquals("stone", column[10]);
		assertEquals("air", column[36]);
	}

	@Test
	void loweredGroundUnderTheSeaFillsWithWater() {
		String[] column = hill();
		Terrain.reshape(column, 23, 15, 5, 20, true, KINDS);
		assertEquals(15, Terrain.surface(column, KINDS));
		assertEquals("water", column[16]);
		assertEquals("water", column[20]);
		assertEquals("air", column[21]);
	}

	@Test
	void aMissingLayerLeavesACrust() {
		String[] column = hill();
		Terrain.gap(column, 2, 40, 23, KINDS);
		assertEquals("stone", column[1]);
		assertEquals("air", column[2]);
		assertEquals("air", column[14]);
		assertEquals("stone", column[15]);
		assertEquals("grass", column[23]);
	}

	@Test
	void aLiftedPieceHangsAboveItsHole() {
		String[] column = hill();
		Terrain.lift(column, 23, 4, 10, KINDS);
		assertEquals("grass", column[33]);
		assertEquals("dirt", column[30]);
		assertEquals("air", column[23]);
		assertEquals("air", column[20]);
		assertEquals("stone", column[19]);
	}

	@Test
	void stretchingUnderTheSkinKeepsTheTopLayersThin() {
		String[] column = hill();
		Terrain.reshapeUnderSkin(column, 23, 50, 0, 4, 0, false, KINDS);
		assertEquals(50, Terrain.surface(column, KINDS));
		assertEquals("grass", column[50]);
		assertEquals(3, Arrays.stream(column).filter("dirt"::equals).count());
		assertEquals("stone", column[46]);
		assertEquals("air", column[51]);
	}

	@Test
	void squeezingUnderTheSkinKeepsTheTopLayersToo() {
		String[] column = hill();
		Terrain.reshapeUnderSkin(column, 23, 12, 0, 4, 15, true, KINDS);
		assertEquals(12, Terrain.surface(column, KINDS));
		assertEquals("grass", column[12]);
		assertEquals("dirt", column[9]);
		assertEquals("stone", column[8]);
		assertEquals("water", column[15]);
		assertEquals("air", column[16]);
	}
}
