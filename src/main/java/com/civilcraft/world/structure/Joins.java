package com.civilcraft.world.structure;

import java.util.Collection;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Fences, walls, bars, panes, stairs and wire take their look from the blocks next to them. A spec names them bare and its
 * blocks go in one at a time, so each one's joins are worked out once everything round it stands.
 */
public final class Joins {
	private static final Direction[] ORDER = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH, Direction.DOWN, Direction.UP};
	private static final Set<Property<?>> SHAPED = Set.of(BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH,
		BlockStateProperties.WEST, BlockStateProperties.UP, BlockStateProperties.DOWN, BlockStateProperties.NORTH_WALL, BlockStateProperties.EAST_WALL,
		BlockStateProperties.SOUTH_WALL, BlockStateProperties.WEST_WALL, BlockStateProperties.NORTH_REDSTONE, BlockStateProperties.EAST_REDSTONE,
		BlockStateProperties.SOUTH_REDSTONE, BlockStateProperties.WEST_REDSTONE, BlockStateProperties.STAIRS_SHAPE, BlockStateProperties.IN_WALL,
		BlockStateProperties.SNOWY);
	/** Written over a block whose joins changed: nothing round it is told and nothing drops. */
	public static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private Joins() {
	}

	/** Whether any of these properties is one a block works out from its neighbours. */
	public static boolean shaped(Collection<Property<?>> properties) {
		for (Property<?> property : properties) {
			if (SHAPED.contains(property)) {
				return true;
			}
		}
		return false;
	}

	public static boolean joins(BlockState state) {
		return shaped(state.getProperties());
	}

	/**
	 * The state with its joins worked out from {@code around}, which answers for each neighbour. A block that would not
	 * stand there, like a door without its other half, is kept as the spec has it rather than lost.
	 */
	public static BlockState join(BlockState state, LevelAccessor level, BlockPos pos, Function<BlockPos, BlockState> around) {
		BlockState joined = state;
		BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
		for (Direction direction : ORDER) {
			next.setWithOffset(pos, direction);
			joined = joined.updateShape(level, level, pos, direction, next, around.apply(next), level.getRandom());
		}
		return joined.is(state.getBlock()) ? joined : state;
	}

	/** Works out the joins of the blocks at {@code positions} from the world round them. */
	public static void settle(LevelAccessor level, Iterable<BlockPos> positions) {
		for (BlockPos pos : positions) {
			BlockState now = level.getBlockState(pos);
			if (!joins(now)) {
				continue;
			}
			BlockState joined = join(now, level, pos, level::getBlockState);
			if (joined != now) {
				level.setBlock(pos, joined, FLAGS);
			}
		}
	}
}
