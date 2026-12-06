package com.civilcraft.settlement;

import com.civilcraft.settlement.scan.Cell;
import com.civilcraft.settlement.scan.Feature;
import com.civilcraft.settlement.scan.Kind;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.AbstractBannerBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Turns a vanilla block state into what the scanner needs to know about it. Stateless, so results are kept per state. */
public final class BlockClasses {
	/** Every job block, plus the other tables a home can have. A crafting table is a workstation to the scanner even without a job. */
	private static final Set<String> WORKSTATIONS = Set.of(
		"minecraft:composter", "minecraft:smithing_table", "minecraft:brewing_stand", "minecraft:lectern",
		"minecraft:cartography_table", "minecraft:blast_furnace", "minecraft:smoker", "minecraft:stonecutter",
		"minecraft:fletching_table", "minecraft:loom", "minecraft:grindstone", "minecraft:crafting_table",
		"minecraft:furnace", "minecraft:enchanting_table", "minecraft:anvil", "minecraft:chipped_anvil", "minecraft:damaged_anvil");
	private static final Set<String> CONTAINERS = Set.of("minecraft:chest", "minecraft:trapped_chest", "minecraft:barrel");
	private static final Set<String> SHELVES = Set.of("minecraft:bookshelf", "minecraft:chiseled_bookshelf");
	/** Blocks you can stand on that are lower than half a block: carpets, snow layers. */
	private static final double THIN = 0.5;

	private static final Map<BlockState, Cell> CACHE = new IdentityHashMap<>();

	private BlockClasses() {
	}

	public static Cell of(BlockState state) {
		return CACHE.computeIfAbsent(state, BlockClasses::classify);
	}

	private static Cell classify(BlockState state) {
		if (state.isAir()) {
			return Cell.AIR;
		}
		String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
		if (state.getBlock() instanceof LiquidBlock) {
			return Cell.of(Kind.FLUID, id);
		}
		Block block = state.getBlock();
		if (block instanceof DoorBlock || block instanceof TrapDoorBlock || block instanceof FenceGateBlock) {
			return Cell.of(Kind.PASSAGE, id);
		}
		if (block instanceof FenceBlock || block instanceof WallBlock) {
			return Cell.of(Kind.FENCE, id);
		}
		if (block instanceof BedBlock) {
			boolean head = state.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD;
			return new Cell(Kind.OPEN, id, head ? Feature.BED : Feature.NONE, true);
		}
		if (block instanceof CropBlock || block instanceof StemBlock) {
			return new Cell(Kind.OPEN, id, Feature.CROP, false);
		}
		if (block instanceof CarpetBlock) {
			return new Cell(Kind.OPEN, id, Feature.DECORATION, true);
		}
		if (block instanceof CandleBlock || block instanceof AbstractBannerBlock || block instanceof FlowerPotBlock || block instanceof LanternBlock) {
			return new Cell(Kind.OPEN, id, Feature.DECORATION, false);
		}
		if (WORKSTATIONS.contains(id)) {
			return new Cell(Kind.SOLID, id, Feature.WORKSTATION, false);
		}
		if (CONTAINERS.contains(id)) {
			return new Cell(Kind.SOLID, id, Feature.CONTAINER, false);
		}
		if (SHELVES.contains(id)) {
			return new Cell(Kind.SOLID, id, Feature.DECORATION, false);
		}
		var shape = state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
		if (shape.isEmpty()) {
			return Cell.of(Kind.OPEN, id);
		}
		if (shape.max(Direction.Axis.Y) < THIN) {
			return new Cell(Kind.OPEN, id, Feature.NONE, true);
		}
		return Cell.solid(id);
	}
}
