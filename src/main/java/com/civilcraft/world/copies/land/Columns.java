package com.civilcraft.world.copies.land;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Runs a {@link Land} over the columns of a chunk and writes what it laid. */
public final class Columns {
	private Columns() {
	}

	public static void lay(ChunkAccess chunk, Land land, int minY, int height) {
		Column column = new Column(minY, height);
		LevelChunkSection[] sections = chunk.getSections();
		int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
		BlockState[] before = new BlockState[height];
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				column.x = x0 + lx;
				column.z = z0 + lz;
				if (land.echo()) {
					for (int y = 0; y < height; y++) {
						column.blocks[y] = sections[y >> 4].getBlockState(lx, y & 15, lz);
					}
				} else {
					column.clear();
				}
				System.arraycopy(column.blocks, 0, before, 0, height);
				land.column(column);
				for (int y = 0; y < height; y++) {
					if (column.blocks[y] != before[y]) {
						sections[y >> 4].setBlockState(lx, y & 15, lz, column.blocks[y], false);
					}
				}
			}
		}
	}

	/** One column of a land that starts from nothing. */
	public static BlockState[] one(Land land, int x, int z, int minY, int height) {
		Column column = new Column(minY, height);
		column.x = x;
		column.z = z;
		column.clear();
		land.column(column);
		return column.blocks;
	}

	static BlockState air() {
		return Blocks.AIR.defaultBlockState();
	}
}
