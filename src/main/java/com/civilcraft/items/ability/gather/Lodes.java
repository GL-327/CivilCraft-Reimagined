package com.civilcraft.items.ability.gather;

import com.civilcraft.core.Tasks;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Xf;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import eu.pb4.polymer.virtualentity.api.elements.DisplayElement;

/** Ores that glow through walls for a while, and the extra Mining Fortune they give while they do. */
public final class Lodes {
	private record Mark(long until, int fortune) {
	}

	private static final int MAX_GLOWS = 48;
	private static final PlayerState<Map<BlockPos, Mark>> MARKS = PlayerState.of(HashMap::new);
	private static boolean ready;

	private Lodes() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Gathering.addFortune(Lodes::fortune);
	}

	private static double fortune(Gathering.Harvest harvest) {
		Map<BlockPos, Mark> marks = MARKS.peek(harvest.player().getUUID());
		Mark mark = marks == null ? null : marks.get(harvest.pos());
		return mark != null && mark.until > Tasks.tick() ? mark.fortune : 0;
	}

	/** Loaded blocks within {@code radius} of the centre that match, nearest first. Never loads a chunk. */
	public static List<BlockPos> find(ServerLevel level, BlockPos centre, int radius, Predicate<BlockState> match) {
		List<BlockPos> found = new ArrayList<>();
		BlockPos.MutableBlockPos scratch = new BlockPos.MutableBlockPos();
		int minY = Math.max(level.getMinY(), centre.getY() - radius);
		int maxY = Math.min(level.getMaxY(), centre.getY() + radius);
		long reach = (long) radius * radius;
		for (int cx = (centre.getX() - radius) >> 4; cx <= (centre.getX() + radius) >> 4; cx++) {
			for (int cz = (centre.getZ() - radius) >> 4; cz <= (centre.getZ() + radius) >> 4; cz++) {
				if (!level.hasChunk(cx, cz)) {
					continue;
				}
				for (int x = Math.max(cx << 4, centre.getX() - radius); x <= Math.min((cx << 4) + 15, centre.getX() + radius); x++) {
					for (int z = Math.max(cz << 4, centre.getZ() - radius); z <= Math.min((cz << 4) + 15, centre.getZ() + radius); z++) {
						for (int y = minY; y <= maxY; y++) {
							scratch.set(x, y, z);
							if (centre.distSqr(scratch) <= reach && match.test(level.getBlockState(scratch))) {
								found.add(scratch.immutable());
							}
						}
					}
				}
			}
		}
		found.sort(Comparator.comparingDouble(pos -> pos.distSqr(centre)));
		return found;
	}

	/** Outlines the ores through walls for {@code ticks}; every one of them pays {@code fortune} extra while marked. */
	public static void reveal(ServerPlayer player, List<BlockPos> ores, int ticks, int colour, int fortune) {
		if (ores.isEmpty()) {
			return;
		}
		ServerLevel level = player.level();
		long until = Tasks.tick() + ticks;
		if (fortune > 0) {
			Map<BlockPos, Mark> marks = MARKS.get(player);
			ores.forEach(pos -> marks.put(pos, new Mark(until, fortune)));
			Tasks.later(ticks + 1, () -> {
				Map<BlockPos, Mark> now = MARKS.peek(player.getUUID());
				if (now != null) {
					now.values().removeIf(mark -> mark.until <= Tasks.tick());
				}
			});
		}
		outline(level, player.position(), ores.subList(0, Math.min(MAX_GLOWS, ores.size())), ticks, colour);
	}

	private static void outline(ServerLevel level, Vec3 anchor, List<BlockPos> ores, int ticks, int colour) {
		Scene scene = Scene.at(level, anchor).budget(SceneVfx.Kind.ESSENTIAL, ores.size()).lifetime(ticks);
		Map<BlockPos, DisplayElement> shown = new HashMap<>();
		Map<BlockPos, BlockState> states = new HashMap<>();
		for (BlockPos pos : ores) {
			BlockState state = level.getBlockState(pos);
			DisplayElement outline = Displays.glow(Displays.fullBright(Displays.block(state, Xf.identity().scale(1.02f).centered())), colour);
			shown.put(pos, scene.add(outline, Vec3.atCenterOf(pos).subtract(anchor)));
			states.put(pos, state);
		}
		// An ore that has been mined stops glowing.
		scene.every(10, () -> {
			for (Iterator<Map.Entry<BlockPos, DisplayElement>> it = shown.entrySet().iterator(); it.hasNext(); ) {
				Map.Entry<BlockPos, DisplayElement> entry = it.next();
				if (level.getBlockState(entry.getKey()) != states.get(entry.getKey())) {
					scene.remove(entry.getValue());
					it.remove();
				}
			}
		});
		scene.start();
	}
}
