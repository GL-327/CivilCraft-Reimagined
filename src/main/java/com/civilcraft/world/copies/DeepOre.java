package com.civilcraft.world.copies;

import com.civilcraft.CivilCraft;
import com.civilcraft.world.ore.VoidOre;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Takes one of the old void ores into a copy's four. The ore keeps the items and the block it already has, so a copy that holds it
 * makes no second one: the copy only says where in its rock the ore sits and how much of it there is.
 */
public final class DeepOre {
	private DeepOre() {
	}

	/** Lists {@code ore} as the next of the copy's ores. Call it in rank order with the copy's own {@code kit.ore} calls. */
	public static void take(Copy copy, VoidOre ore) {
		take(copy, ore, ore.minY, ore.maxY);
	}

	/** The same between heights of its own, for a copy whose land is not where the ore lies at home. */
	public static void take(Copy copy, VoidOre ore, int minY, int maxY) {
		int rank = copy.ores().size();
		double veins = new double[] {7, 5, 3, 1.6}[Math.min(3, rank)];
		int size = new int[] {7, 6, 5, 4}[Math.min(3, rank)];
		copy.ore(new Copy.Ore(ore.id, ore.displayName, minY, maxY, veins, size, Math.min(3, (int) Math.round(copy.depth() * 2 + rank * 0.5))));
	}

	/** The ore of this copy that an old void ore's block is here, or null. At home those blocks answer to the void ores' own rules. */
	static Copy.@Nullable Ore at(Level level, BlockState state) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		if (!id.getNamespace().equals(CivilCraft.MOD_ID) || !(level instanceof ServerLevel server)) {
			return null;
		}
		Copy copy = Copies.of(server);
		return copy == null ? null : copy.ores().stream().filter(ore -> ore.blockId().equals(id.getPath())).findFirst().orElse(null);
	}
}
