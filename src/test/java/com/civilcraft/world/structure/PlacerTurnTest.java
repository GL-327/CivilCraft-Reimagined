package com.civilcraft.world.structure;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import org.junit.jupiter.api.Test;

/** A turned spec must turn its cells and its block states the same way, or every stair ends up facing away from its next step. */
class PlacerTurnTest {
	private static final int SIZE_X = 3;
	private static final int SIZE_Z = 5;
	private static final Direction[] WAYS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

	@Test
	void cellsAndFacingsTurnTogether() {
		for (int r = 0; r < 4; r++) {
			Rotation turn = Placer.rotation(r);
			for (Direction facing : WAYS) {
				int[] from = Placer.turn(SIZE_X, SIZE_Z, r, 1, 2);
				int[] to = Placer.turn(SIZE_X, SIZE_Z, r, 1 + facing.getStepX(), 2 + facing.getStepZ());
				Direction turned = turn.rotate(facing);
				assertEquals(turned.getStepX(), to[0] - from[0], facing + " after " + r + " turns");
				assertEquals(turned.getStepZ(), to[1] - from[1], facing + " after " + r + " turns");
			}
		}
	}

	@Test
	void aQuarterTurnIsClockwise() {
		assertEquals(Rotation.CLOCKWISE_90, Placer.rotation(1));
		assertEquals(Direction.EAST, Placer.rotation(1).rotate(Direction.NORTH));
		// The spec's north-west corner ends up north-east.
		assertArrayEquals(new int[] {SIZE_Z - 1, 0}, Placer.turn(SIZE_X, SIZE_Z, 1, 0, 0));
	}

	@Test
	void unturnFindsTheSpecCell() {
		for (int r = 0; r < 4; r++) {
			for (int x = 0; x < SIZE_X; x++) {
				for (int z = 0; z < SIZE_Z; z++) {
					int[] at = Placer.turn(SIZE_X, SIZE_Z, r, x, z);
					assertArrayEquals(new int[] {x, z}, Placer.unturn(SIZE_X, SIZE_Z, r, at[0], at[1]));
				}
			}
		}
	}
}
