package com.civilcraft.core.anticheat;

import com.civilcraft.core.config.Config;
import com.civilcraft.gather.GatherBlocks;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jspecify.annotations.Nullable;

/**
 * Hides ore from a client that sees through stone. An ore with solid rock on all six sides cannot be seen by an honest
 * player, so the chunk that is sent says it is the rock it sits in: stone, deepslate or netherrack. The world itself is
 * not touched, only what goes down the wire. The moment a block beside such an ore stops being solid, the ore is sent
 * as what it really is, so a tunnel or a cave shows its ore exactly as it always did.
 *
 * <p>An ore at the edge of a chunk whose neighbour is not loaded is left as it is. Hiding it could leave a visible ore
 * looking like stone for someone standing in the cave next door.
 */
public final class OreVeil {
	/** What each ore block is sent as while it is buried. Built once the tags are there. */
	private static @Nullable Map<Block, BlockState> covers;

	/** The sections worked out for the size of a chunk packet, kept for the write that follows straight after on the same thread. */
	private record Last(LevelChunk chunk, LevelChunkSection[] sections) {
	}

	private static final ThreadLocal<@Nullable Last> LAST = new ThreadLocal<>();

	private OreVeil() {
	}

	/**
	 * The sections of a chunk as a client is to see them. A chunk packet asks twice, first to size its buffer and then to
	 * fill it, and both must get the same answer: {@code sizing} is true for the first.
	 */
	public static LevelChunkSection[] veiled(LevelChunk chunk, boolean sizing) {
		Last last = LAST.get();
		if (!sizing && last != null && last.chunk == chunk) {
			LAST.remove();
			return last.sections;
		}
		LevelChunkSection[] sections = veil(chunk);
		if (sizing) {
			LAST.set(new Last(chunk, sections));
		}
		return sections;
	}

	static LevelChunkSection[] veil(LevelChunk chunk) {
		LevelChunkSection[] sections = chunk.getSections();
		if (!Config.get().antiXray || !(chunk.getLevel() instanceof ServerLevel level)) {
			return sections;
		}
		Map<Block, BlockState> cover = covers();
		LevelChunkSection[] out = null;
		for (int index = 0; index < sections.length; index++) {
			LevelChunkSection section = sections[index];
			if (section.hasOnlyAir() || !section.maybeHas(state -> cover.containsKey(state.getBlock()))) {
				continue;
			}
			LevelChunkSection copy = null;
			for (int y = 0; y < 16; y++) {
				for (int z = 0; z < 16; z++) {
					for (int x = 0; x < 16; x++) {
						BlockState rock = cover.get(section.getBlockState(x, y, z).getBlock());
						if (rock == null || exposed(level, chunk, sections, index, x, y, z)) {
							continue;
						}
						if (copy == null) {
							copy = section.copy();
						}
						copy.setBlockState(x, y, z, rock, false);
					}
				}
			}
			if (copy != null) {
				if (out == null) {
					out = sections.clone();
				}
				out[index] = copy;
			}
		}
		return out == null ? sections : out;
	}

	/** Whether any of the six blocks round this one lets light through, so the block could be seen. */
	private static boolean exposed(ServerLevel level, LevelChunk chunk, LevelChunkSection[] sections, int index, int x, int y, int z) {
		for (Direction side : Direction.values()) {
			int nx = x + side.getStepX();
			int ny = y + side.getStepY();
			int nz = z + side.getStepZ();
			BlockState beside;
			if (ny < 0 || ny > 15) {
				int other = index + side.getStepY();
				if (other < 0) {
					// Under the bottom of the world there is nothing to look in from.
					continue;
				}
				if (other >= sections.length) {
					return true;
				}
				beside = sections[other].getBlockState(nx, ny & 15, nz);
			} else if (nx < 0 || nx > 15 || nz < 0 || nz > 15) {
				LevelChunk next = level.getChunkSource().getChunkNow(chunk.getPos().x() + side.getStepX(), chunk.getPos().z() + side.getStepZ());
				if (next == null) {
					return true;
				}
				beside = next.getSections()[index].getBlockState(nx & 15, ny, nz & 15);
			} else {
				beside = sections[index].getBlockState(nx, ny, nz);
			}
			if (!beside.isSolidRender()) {
				return true;
			}
		}
		return false;
	}

	/** A block changed. If it stopped being solid, any ore beside it can be seen now and is sent as itself. */
	public static void changed(LevelChunk chunk, BlockPos pos, BlockState old, BlockState now) {
		if (!(chunk.getLevel() instanceof ServerLevel level) || !Config.get().antiXray || !old.isSolidRender() || now.isSolidRender()) {
			return;
		}
		Map<Block, BlockState> cover = covers();
		BlockPos.MutableBlockPos beside = new BlockPos.MutableBlockPos();
		for (Direction side : Direction.values()) {
			beside.setWithOffset(pos, side);
			if (level.isLoaded(beside) && cover.containsKey(level.getBlockState(beside).getBlock())) {
				level.getChunkSource().blockChanged(beside.immutable());
			}
		}
	}

	private static Map<Block, BlockState> covers() {
		Map<Block, BlockState> map = covers;
		if (map == null) {
			map = new IdentityHashMap<>();
			for (Block block : BuiltInRegistries.BLOCK) {
				if (!GatherBlocks.isOre(block.defaultBlockState())) {
					continue;
				}
				String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
				Block rock = name.startsWith("deepslate_") ? Blocks.DEEPSLATE : name.startsWith("nether_") || block == Blocks.ANCIENT_DEBRIS ? Blocks.NETHERRACK : Blocks.STONE;
				map.put(block, rock.defaultBlockState());
			}
			covers = map;
		}
		return map;
	}
}
