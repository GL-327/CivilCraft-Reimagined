package com.civilcraft.world.ore;

import com.civilcraft.core.Ids;
import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.blocks.api.PolymerBlockModel;
import eu.pb4.polymer.blocks.api.PolymerBlockResourceUtils;
import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.jspecify.annotations.Nullable;

/**
 * The void ores as blocks of their own, each with its own face. A client without the mod cannot be sent a new block, so every
 * ore borrows one of the note block's many states that nobody hears the difference between, and the pack paints that state
 * with the ore's texture (tools/ore_blocks.py). To the server it is a plain block of rock that pickaxes cut.
 *
 * <p>Until this is registered, which tests never do, an ore wears the vanilla block in its table row instead.
 */
final class VoidOreBlocks {
	private static final Map<VoidOre, Block> BLOCKS = new EnumMap<>(VoidOre.class);

	private VoidOreBlocks() {
	}

	static void register() {
		for (VoidOre ore : VoidOre.values()) {
			Identifier id = Ids.of(ore.id + "_ore");
			BlockState shown = PolymerBlockResourceUtils.requestBlock(BlockModelType.FULL_BLOCK, PolymerBlockModel.of(Ids.of("block/" + ore.id + "_ore")));
			if (shown == null) {
				// No state left to borrow. The ore keeps the vanilla block it wore before.
				continue;
			}
			Block block = new OreBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id))
				.mapColor(MapColor.STONE).strength(2.5f + ore.tier, 3f), shown);
			BLOCKS.put(ore, Registry.register(BuiltInRegistries.BLOCK, id, block));
		}
	}

	/** The ore's own block, or null when it has none and wears its vanilla skin. */
	static @Nullable Block of(VoidOre ore) {
		return BLOCKS.get(ore);
	}

	private static final class OreBlock extends Block implements PolymerTexturedBlock {
		private final BlockState shown;

		OreBlock(Properties properties, BlockState shown) {
			super(properties);
			this.shown = shown;
		}

		@Override
		public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
			return shown;
		}
	}
}
