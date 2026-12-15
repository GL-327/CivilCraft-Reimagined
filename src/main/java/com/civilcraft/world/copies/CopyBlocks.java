package com.civilcraft.world.copies;

import com.civilcraft.core.Ids;
import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.blocks.api.PolymerBlockModel;
import eu.pb4.polymer.blocks.api.PolymerBlockResourceUtils;
import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.jspecify.annotations.Nullable;

/**
 * Blocks that belong to one copy: its own ground and its ores. Each borrows a note block state no client hears the difference
 * between and the pack paints that state, the way {@code VoidOreBlocks} does. There is room for about a thousand.
 */
public final class CopyBlocks {
	private static final Map<Block, Copy.Ore> ORES = new IdentityHashMap<>();
	private static final Map<Block, String> GROUND = new IdentityHashMap<>();

	private CopyBlocks() {
	}

	/** A block of the copy's own ground. Mined, it drops {@code item}. */
	static void ground(String id, float hardness, int light, String item) {
		GROUND.put(register(id, hardness, light), item);
	}

	static void ore(Copy.Ore ore, int light) {
		ORES.put(register(ore.blockId(), 2.5f + ore.tier() * 0.8f, light), ore);
	}

	private static Block register(String name, float hardness, int light) {
		Identifier id = Ids.of(name);
		if (BuiltInRegistries.BLOCK.containsKey(id)) {
			return BuiltInRegistries.BLOCK.getValue(id);
		}
		BlockState shown = PolymerBlockResourceUtils.requestBlock(BlockModelType.FULL_BLOCK, PolymerBlockModel.of(Ids.of("block/" + name)));
		if (shown == null) {
			throw new IllegalStateException("No block state is left to show " + name);
		}
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id))
			.mapColor(MapColor.STONE).strength(hardness, hardness * 2).lightLevel(state -> light);
		return Registry.register(BuiltInRegistries.BLOCK, id, new Shown(properties, shown));
	}

	static Copy.@Nullable Ore oreOf(Block block) {
		return ORES.get(block);
	}

	static @Nullable String itemOf(Block block) {
		return GROUND.get(block);
	}

	/** Whether an item is one of the ground blocks, so it can be put down again. */
	static boolean isGround(String item) {
		return GROUND.containsValue(item);
	}

	/** Whether a tool is hard enough for an ore of this tier, going by the vanilla block that asks for the same. */
	static boolean cuts(ItemStack tool, int tier) {
		return tool.isCorrectToolForDrops((switch (tier) {
			case 0 -> Blocks.COAL_ORE;
			case 1 -> Blocks.IRON_ORE;
			case 2 -> Blocks.DIAMOND_ORE;
			default -> Blocks.ANCIENT_DEBRIS;
		}).defaultBlockState());
	}

	/** Whether a block is one of the copies' ores, for everything that treats ore apart from rock. */
	public static boolean isOre(Block block) {
		return ORES.containsKey(block);
	}

	static boolean isOurs(Block block) {
		return ORES.containsKey(block) || GROUND.containsKey(block);
	}

	private static final class Shown extends Block implements PolymerTexturedBlock {
		private final BlockState shown;

		Shown(Properties properties, BlockState shown) {
			super(properties);
			this.shown = shown;
		}

		@Override
		public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
			return shown;
		}
	}
}
