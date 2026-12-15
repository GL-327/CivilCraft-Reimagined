package com.civilcraft.world.ore;

import com.civilcraft.core.Ids;
import com.civilcraft.items.CustomItems;
import com.civilcraft.gather.Gathering;
import com.civilcraft.orders.Orders;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.Skills;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The void ores in the running game: which blocks are ore, what they drop when a player cuts one and what that is worth.
 *
 * <p>A client only ever sees the vanilla block an ore wears. The chunk remembers the real ore in an attachment, so a calcite
 * block in a geode is calcite and a calcite block marked as Kerrite is an element. A block is only believed while it still wears
 * its skin, so a stale note left by an explosion never turns a placed block into ore.
 */
public final class VoidOres {
	private static final AttachmentType<OreMarks> MARKS = AttachmentRegistry.create(Ids.of("void_ore_marks"), builder -> builder.persistent(OreMarks.CODEC));
	private static final Identifier EARLY = Ids.of("void_ore_early");
	/** One notebook for the whole of world generation, which may touch a neighbouring chunk from two threads. */
	private static final Object CREATE = new Object();

	/** Worked out once, on first use, when the block registry is there. Class loading makes that safe across threads. */
	private static final class Index {
		static final Map<Block, VoidOre> BY_SKIN = new IdentityHashMap<>();
		static final Map<VoidOre, Block> SKIN_OF = new java.util.EnumMap<>(VoidOre.class);

		static {
			for (VoidOre ore : VoidOre.values()) {
				// Its own block where there is one (VoidOreBlocks), else the vanilla block it wears.
				Block own = VoidOreBlocks.of(ore);
				Block block = own != null ? own : BuiltInRegistries.BLOCK.getValue(Identifier.parse(ore.skin));
				BY_SKIN.put(block, ore);
				SKIN_OF.put(ore, block);
			}
		}
	}

	/** The block a player is cutting, noted before it goes so its drops can be told from vanilla ones. */
	private static final class Cutting {
		private final ServerPlayer player;
		private final BlockPos pos;
		private final VoidOre ore;
		private boolean paid;

		Cutting(ServerPlayer player, BlockPos pos, VoidOre ore) {
			this.player = player;
			this.pos = pos;
			this.ore = ore;
		}
	}

	private static @Nullable Cutting cutting;

	private VoidOres() {
	}

	public static void init() {
		VoidOreBlocks.register();
		VoidOreGen.init();
		OreRelics.init();
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			cutting = null;
			if (player instanceof ServerPlayer sp && !sp.isCreative()) {
				VoidOre ore = at(level, pos);
				if (ore != null) {
					cutting = new Cutting(sp, pos.immutable(), ore);
				}
			}
			return true;
		});
		PlayerBlockBreakEvents.CANCELED.register((level, player, pos, state, blockEntity) -> cutting = null);
		// AFTER fires before the block's loot is rolled, so the note of what is being cut stays until destroyBlock returns
		// (ServerPlayerGameModeMixin calls doneCutting).
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> forget(level, pos));
		LootTableEvents.MODIFY_DROPS.addPhaseOrdering(EARLY, Event.DEFAULT_PHASE);
		LootTableEvents.MODIFY_DROPS.register(EARLY, (table, context, drops) -> {
			Cutting now = cutting;
			if (now == null || !(context.getOptional(LootContextParams.THIS_ENTITY) instanceof ServerPlayer player) || player != now.player) {
				return;
			}
			Vec3 origin = context.getOptional(LootContextParams.ORIGIN);
			if (origin == null || !BlockPos.containing(origin).equals(now.pos)) {
				return;
			}
			drops.clear();
			ItemStack tool = context.getOptional(LootContextParams.TOOL) instanceof ItemStack stack ? stack : ItemStack.EMPTY;
			if (canCut(tool, now.ore)) {
				drops.addAll(drops(now.ore, context.getRandom()));
				now.paid = true;
			}
		});
		Gathering.HARVEST.register(harvest -> {
			Cutting now = cutting;
			if (now != null && now.paid && now.player == harvest.player() && now.pos.equals(harvest.pos())) {
				now.paid = false;
				Skills.addXp(harvest.player(), Skill.MINING, now.ore.xp);
				Orders.gathered(harvest.player(), "elements");
			}
		});
		ServerPlayerEvents.LEAVE.register(player -> cutting = null);
	}

	/** Ends a cut once destroyBlock has returned, drops and all. */
	public static void doneCutting() {
		cutting = null;
	}

	/** Whether a block is the skin of some ore. Such blocks count as ore for mining and are hidden from x-ray like any other. */
	public static boolean isSkin(Block block) {
		return Index.BY_SKIN.containsKey(block);
	}

	public static BlockState skin(VoidOre ore) {
		return Index.SKIN_OF.get(ore).defaultBlockState();
	}

	/** The ore at a loaded spot, or null for anything else, including a block that has lost its skin. */
	public static @Nullable VoidOre at(Level level, BlockPos pos) {
		if (!level.hasChunkAt(pos)) {
			return null;
		}
		VoidOre skinned = Index.BY_SKIN.get(level.getBlockState(pos).getBlock());
		if (skinned == null) {
			return null;
		}
		OreMarks marks = level.getChunkAt(pos).getAttached(MARKS);
		VoidOre marked = marks == null ? null : marks.get(pos.getX(), pos.getY(), pos.getZ());
		return marked == skinned ? marked : null;
	}

	/** Notes that the block at {@code pos} of a chunk being made is an ore. The block itself is set by the caller. */
	static void mark(ChunkAccess chunk, BlockPos pos, VoidOre ore) {
		OreMarks marks;
		synchronized (CREATE) {
			marks = chunk.getAttached(MARKS);
			if (marks == null) {
				marks = new OreMarks();
				chunk.setAttached(MARKS, marks);
			}
		}
		marks.put(pos.getX(), pos.getY(), pos.getZ(), ore);
	}

	/** Called for every block change in a chunk in play: an ore that is blown up or otherwise replaced loses its note with it. */
	public static void changed(LevelChunk chunk, BlockPos pos, BlockState old, BlockState now) {
		if (old.getBlock() == now.getBlock() || !isSkin(old.getBlock())) {
			return;
		}
		OreMarks marks = chunk.getAttached(MARKS);
		if (marks != null) {
			marks.remove(pos.getX(), pos.getY(), pos.getZ());
			if (marks.isEmpty()) {
				chunk.removeAttached(MARKS);
			}
		}
	}

	/** Takes the note away, for whatever reason the ore is gone. */
	public static void forget(Level level, BlockPos pos) {
		if (!level.hasChunkAt(pos)) {
			return;
		}
		ChunkAccess chunk = level.getChunkAt(pos);
		OreMarks marks = chunk.getAttached(MARKS);
		if (marks == null) {
			return;
		}
		marks.remove(pos.getX(), pos.getY(), pos.getZ());
		if (marks.isEmpty()) {
			chunk.removeAttached(MARKS);
		}
	}

	/** What one block of this ore gives. */
	public static List<ItemStack> drops(VoidOre ore, RandomSource random) {
		List<ItemStack> out = new ArrayList<>(1);
		out.add(CustomItems.stack(ore.rawId(), OreRules.drop(ore, random.nextDouble())));
		return out;
	}

	/** Whether a tool is hard enough for the ore. The reference blocks are the vanilla ones that ask for the same tier. */
	public static boolean canCut(ItemStack tool, VoidOre ore) {
		return switch (ore.tier) {
			case 0 -> tool.isCorrectToolForDrops(Blocks.COAL_ORE.defaultBlockState());
			case 1 -> tool.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState());
			case 2 -> tool.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState());
			default -> tool.isCorrectToolForDrops(Blocks.ANCIENT_DEBRIS.defaultBlockState());
		};
	}

	/** The highest ore tier a vanilla block asks for, by the tool tags: 0 none, 1 stone, 2 iron, 3 diamond. */
	public static int tierOf(BlockState state) {
		if (state.is(net.minecraft.tags.BlockTags.NEEDS_DIAMOND_TOOL)) {
			return 3;
		}
		if (state.is(net.minecraft.tags.BlockTags.NEEDS_IRON_TOOL)) {
			return 2;
		}
		return state.is(net.minecraft.tags.BlockTags.NEEDS_STONE_TOOL) ? 1 : 0;
	}
}
