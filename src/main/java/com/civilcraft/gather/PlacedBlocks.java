package com.civilcraft.gather;

import com.civilcraft.core.Ids;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** Remembers which farmable blocks were put in the world rather than found there, saved with the chunk. */
public final class PlacedBlocks {
	private static final AttachmentType<PlacedMarks> MARKS = AttachmentRegistry.create(Ids.of("placed_blocks"),
		builder -> builder.persistent(PlacedMarks.CODEC));

	private PlacedBlocks() {
	}

	public static boolean isPlaced(Level level, BlockPos pos) {
		PlacedMarks marks = level.getChunkAt(pos).getAttached(MARKS);
		return marks != null && marks.has(pos.getX(), pos.getY(), pos.getZ());
	}

	/** Called when a player places a block. Blocks that cannot be farmed are not worth remembering. */
	public static void placed(Level level, BlockPos pos, BlockState state) {
		if (level.isClientSide() || !GatherBlocks.tracksPlacement(state)) {
			return;
		}
		LevelChunk chunk = level.getChunkAt(pos);
		PlacedMarks marks = chunk.getAttached(MARKS);
		if (marks == null) {
			marks = new PlacedMarks();
			chunk.setAttached(MARKS, marks);
		}
		marks.add(pos.getX(), pos.getY(), pos.getZ());
	}

	/** Called for every block change in a chunk, so it returns early unless the chunk has marks or a piston just landed a block. */
	public static void changed(LevelChunk chunk, BlockPos pos, BlockState old, BlockState now) {
		if (chunk.getLevel().isClientSide()) {
			return;
		}
		PlacedMarks marks = chunk.getAttached(MARKS);
		boolean fromPiston = old.is(Blocks.MOVING_PISTON);
		if (marks == null && !fromPiston) {
			return;
		}
		boolean marked = marks != null && marks.has(pos.getX(), pos.getY(), pos.getZ());
		switch (PlacedMarks.onChange(marked, GatherBlocks.tracksPlacement(old), GatherBlocks.tracksPlacement(now), fromPiston)) {
			case SET -> {
				if (marks == null) {
					marks = new PlacedMarks();
					chunk.setAttached(MARKS, marks);
				}
				marks.add(pos.getX(), pos.getY(), pos.getZ());
			}
			case CLEAR -> {
				marks.remove(pos.getX(), pos.getY(), pos.getZ());
				if (marks.isEmpty()) {
					chunk.removeAttached(MARKS);
				}
			}
			case KEEP -> {
			}
		}
	}
}
