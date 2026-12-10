package com.civilcraft.world.tunnel;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import xyz.nucleoid.fantasy.util.TransientChunkGenerator;

/**
 * The original world's own generator with the copy's faults laid over it. The ground is made as normal, then each column is
 * stretched, stepped, shifted, holed and repainted by the copy's wear; after the features go in, built things crumble and
 * wood comes out as the wrong tree. Everything is a function of position and the world seed, so a copy is the same each time.
 */
final class CopyGenerator extends TransientChunkGenerator {
	/** Floating and sunken pieces sit at most one per cell of this many blocks. */
	private static final int PIECE_CELL = 48;
	private static final int PIECE_REACH = 16;
	/** Wrong ground, mildest first. A patch picks among more of them the deeper the copy is. */
	private static final String[][] PALETTES = {
		{"grass_block", "moss_block", "dirt", "rooted_dirt"},
		{"grass_block", "mycelium", "dirt", "coarse_dirt", "stone", "tuff", "sand", "red_sand", "sandstone", "red_sandstone"},
		{"grass_block", "podzol", "stone", "andesite", "sand", "gravel"},
		{"grass_block", "stone", "dirt", "stone", "sand", "stone", "sandstone", "stone", "gravel", "stone"},
		{"grass_block", "terracotta", "dirt", "orange_terracotta", "stone", "brown_terracotta", "sand", "red_sand"},
		{"grass_block", "snow_block", "dirt", "calcite", "stone", "diorite", "sand", "white_terracotta"},
		{"grass_block", "sculk", "dirt", "deepslate", "stone", "deepslate", "sand", "tuff"},
		{"grass_block", "stone", "dirt", "stone", "stone", "dirt", "deepslate", "dirt"},
		{"grass_block", "netherrack", "dirt", "soul_soil", "stone", "blackstone", "sand", "soul_sand"},
		{"grass_block", "green_stained_glass", "dirt", "brown_stained_glass", "stone", "light_gray_stained_glass", "sand", "yellow_stained_glass"},
	};
	private static final String[] WOODS = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "pale_oak"};
	private static final List<Map<Block, BlockState>> GROUND = new ArrayList<>();
	private static final Map<Block, Integer> LOGS = new IdentityHashMap<>();
	private static final Map<Block, Integer> LEAVES = new IdentityHashMap<>();
	private static final Set<Block> BUILT = Set.of(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.BRICKS, Blocks.GLASS, Blocks.GLASS_PANE,
		Blocks.SMOOTH_STONE, Blocks.BOOKSHELF, Blocks.HAY_BLOCK, Blocks.TORCH, Blocks.WALL_TORCH, Blocks.LANTERN, Blocks.CUT_SANDSTONE,
		Blocks.SMOOTH_SANDSTONE, Blocks.CHISELED_SANDSTONE, Blocks.POLISHED_ANDESITE, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES,
		Blocks.POLISHED_DEEPSLATE, Blocks.STRIPPED_OAK_LOG, Blocks.STRIPPED_SPRUCE_LOG, Blocks.STRIPPED_ACACIA_LOG);
	private static final Terrain.Kinds<BlockState> KINDS = new Terrain.Kinds<>() {
		private final BlockState air = Blocks.AIR.defaultBlockState();
		private final BlockState water = Blocks.WATER.defaultBlockState();

		@Override
		public boolean solid(BlockState block) {
			return !block.isAir() && block.getFluidState().isEmpty();
		}

		@Override
		public boolean water(BlockState block) {
			return block.is(Blocks.WATER);
		}

		@Override
		public BlockState air() {
			return air;
		}

		@Override
		public BlockState water() {
			return water;
		}
	};

	static {
		for (String[] pairs : PALETTES) {
			Map<Block, BlockState> map = new IdentityHashMap<>();
			for (int i = 0; i < pairs.length; i += 2) {
				Block from = block(pairs[i]), to = block(pairs[i + 1]);
				// A name this version does not know comes back as air, and air must never replace ground.
				if (from != Blocks.AIR && to != Blocks.AIR) {
					map.put(from, to.defaultBlockState());
				}
			}
			GROUND.add(map);
		}
		for (int i = 0; i < WOODS.length; i++) {
			LOGS.put(block(WOODS[i] + "_log"), i);
			LEAVES.put(block(WOODS[i] + "_leaves"), i);
		}
	}

	private record Piece(int x, int z, double radius, int shift, int thickness, boolean floating) {
	}

	private final NoiseBasedChunkGenerator original;
	private final Wear wear;
	/** False makes the ground exactly the original world's: no warping, no bare chunks, no crumbling. */
	private final boolean faulted;

	CopyGenerator(BiomeSource biomes, Holder<NoiseGeneratorSettings> settings, Wear wear, boolean faulted) {
		super(biomes);
		this.original = new NoiseBasedChunkGenerator(biomes, settings);
		this.wear = wear;
		this.faulted = faulted;
	}

	@Override
	public CompletableFuture<ChunkAccess> createBiomes(RandomState random, Blender blender, StructureManager structures, ChunkAccess chunk) {
		return original.createBiomes(random, blender, structures, chunk);
	}

	@Override
	public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess chunk, Blender blender, RandomState random, StructureManager structures,
		BiomeManager biomes, WorldGenRegion region, Set<Holder<Biome>> touched) {
		if (!faulted) {
			return original.buildTerrain(chunk, blender, random, structures, biomes, region, touched);
		}
		return original.buildTerrain(chunk, blender, random, structures, biomes, region, touched).thenApply(done -> {
			warp(done);
			return done;
		});
	}

	@Override
	public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
		if (!faulted) {
			original.applyBiomeDecoration(level, chunk, structures);
			return;
		}
		ChunkPos pos = chunk.getPos();
		Depth.Faults faults = Depth.Faults.at(wear.at(pos.getMiddleBlockX(), pos.getMiddleBlockZ()));
		// A chunk that came through bare: no trees, no ores, no buildings.
		if (Depth.unit(Depth.hash(wear.seed(), pos.x(), pos.z(), 9)) < faults.bareChance()) {
			return;
		}
		original.applyBiomeDecoration(level, chunk, structures);
		crumble(chunk);
	}

	@Override
	public void spawnOriginalMobs(WorldGenRegion region) {
		original.spawnOriginalMobs(region);
	}

	@Override
	public int getGenDepth() {
		return original.getGenDepth();
	}

	@Override
	public int getSeaLevel() {
		return original.getSeaLevel();
	}

	@Override
	public int getMinY() {
		return original.getMinY();
	}

	@Override
	public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
		return original.getBaseHeight(x, z, type, level, random);
	}

	@Override
	public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
		return original.getBaseColumn(x, z, level, random);
	}

	@Override
	public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos, SamplerContext context) {
		original.addDebugScreenInfo(info, random, pos, context);
		info.add("Copy " + wear.copy() + ", wear " + Math.round(wear.at(pos.getX(), pos.getZ()) * 100) + "%");
	}

	private void warp(ChunkAccess chunk) {
		ChunkPos pos = chunk.getPos();
		int minY = chunk.getMinY();
		int height = chunk.getHeight();
		int sea = original.getSeaLevel();
		long seed = wear.seed();
		LevelChunkSection[] sections = chunk.getSections();
		Depth.Faults here = Depth.Faults.at(wear.at(pos.getMiddleBlockX(), pos.getMiddleBlockZ()));
		long chunkHash = Depth.hash(seed, pos.x(), pos.z(), 2);
		int misalign = 0;
		if (Depth.unit(chunkHash) < here.misalignChance()) {
			misalign = (int) Math.round((Depth.unit(Depth.mix(chunkHash)) * 2 - 1) * here.misalignMax());
		}
		List<Piece> pieces = pieces(pos);
		BlockState[] column = new BlockState[height];
		BlockState[] before = new BlockState[height];
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				int x = pos.getMinBlockX() + lx;
				int z = pos.getMinBlockZ() + lz;
				read(sections, lx, lz, column);
				System.arraycopy(column, 0, before, 0, height);
				Depth.Faults faults = Depth.Faults.at(wear.at(x, z));
				int surface = Terrain.surface(column, KINDS);
				if (surface < 0) {
					continue;
				}
				int ground = surface + minY;
				boolean wet = surface + 1 < height && KINDS.water(column[surface + 1]);
				double target = sea + (ground - sea) * faults.stretch();
				double step = faults.terraceStep();
				target += (Math.floor(target / step) * step - target) * faults.terraceWeight();
				target += misalign;
				for (Piece piece : pieces) {
					if (!piece.floating() && covers(piece, x, z)) {
						target -= piece.shift();
					}
				}
				int to = Math.clamp((int) Math.round(target) - minY, 4, height - 12);
				int waterTop = sea - minY + (int) Math.round(faults.seaTilt() * (Depth.noise(seed ^ 3, x, z, 160) * 2 - 1));
				if (wet && Depth.noise(seed ^ 4, x, z, 200) < faults.dryChance()) {
					wet = false;
				}
				Terrain.reshape(column, surface, to, Math.min(surface, to) - 24, waterTop, wet, KINDS);
				if (Depth.noise(seed ^ 5, x, z, 96) < faults.strataChance()) {
					int bottom = sea - minY - 40 + (int) (Depth.noise(seed ^ 6, x, z, 64) * 30);
					Terrain.gap(column, bottom, (int) Math.round(faults.strataThickness()), to, KINDS);
				}
				for (Piece piece : pieces) {
					if (piece.floating() && covers(piece, x, z)) {
						Terrain.lift(column, Terrain.surface(column, KINDS), piece.thickness(), piece.shift(), KINDS);
					}
				}
				Map<Block, BlockState> palette = palette(x, z, faults);
				if (palette != null) {
					// Only the ground near the top is repainted: a wrong patch is a skin, the rock under it came through.
					for (int y = Math.max(0, Terrain.surface(column, KINDS) - 30); y < height; y++) {
						BlockState swapped = palette.get(column[y].getBlock());
						if (swapped != null) {
							column[y] = swapped;
						}
					}
				}
				write(sections, lx, lz, column, before);
			}
		}
		if (Depth.unit(Depth.hash(seed, pos.x(), pos.z(), 3)) < here.repeatChance()) {
			repeat(sections, (int) (Depth.mix(chunkHash) & 3), height, column);
		}
		reprime(chunk);
	}

	/** One quarter of the chunk comes out four times. */
	private static void repeat(LevelChunkSection[] sections, int quarter, int height, BlockState[] column) {
		int ox = (quarter & 1) * 8, oz = (quarter >> 1) * 8;
		BlockState[] target = new BlockState[height];
		for (int lx = 0; lx < 8; lx++) {
			for (int lz = 0; lz < 8; lz++) {
				read(sections, ox + lx, oz + lz, column);
				for (int q = 0; q < 4; q++) {
					int tx = (q & 1) * 8 + lx, tz = (q >> 1) * 8 + lz;
					if (q != quarter) {
						read(sections, tx, tz, target);
						write(sections, tx, tz, column, target);
					}
				}
			}
		}
	}

	private List<Piece> pieces(ChunkPos pos) {
		List<Piece> found = new ArrayList<>(2);
		int fromX = Math.floorDiv(pos.getMinBlockX() - PIECE_REACH, PIECE_CELL), toX = Math.floorDiv(pos.getMaxBlockX() + PIECE_REACH, PIECE_CELL);
		int fromZ = Math.floorDiv(pos.getMinBlockZ() - PIECE_REACH, PIECE_CELL), toZ = Math.floorDiv(pos.getMaxBlockZ() + PIECE_REACH, PIECE_CELL);
		for (int cx = fromX; cx <= toX; cx++) {
			for (int cz = fromZ; cz <= toZ; cz++) {
				long hash = Depth.hash(wear.seed(), cx, cz, 7);
				int x = cx * PIECE_CELL + 12 + (int) (Depth.unit(Depth.mix(hash + 1)) * (PIECE_CELL - 24));
				int z = cz * PIECE_CELL + 12 + (int) (Depth.unit(Depth.mix(hash + 2)) * (PIECE_CELL - 24));
				Depth.Faults faults = Depth.Faults.at(wear.at(x, z));
				double roll = Depth.unit(hash);
				double size = 0.6 + 0.4 * Depth.unit(Depth.mix(hash + 3));
				if (roll < faults.floatChance()) {
					double radius = Math.min(PIECE_REACH - 1, faults.floatRadius() * size);
					int lift = (int) Math.round(faults.floatLift() * (0.5 + 0.5 * Depth.unit(Depth.mix(hash + 4))));
					found.add(new Piece(x, z, radius, lift, 3 + (int) (radius * 0.6), true));
				} else if (roll < faults.floatChance() + faults.sinkChance()) {
					double radius = Math.min(PIECE_REACH - 1, faults.floatRadius() * size);
					found.add(new Piece(x, z, radius, (int) Math.round(faults.sinkDepth() * size), 0, false));
				}
			}
		}
		return found;
	}

	private boolean covers(Piece piece, int x, int z) {
		double dx = x - piece.x(), dz = z - piece.z();
		double edge = piece.radius() + (Depth.noise(wear.seed() ^ 8, x, z, 3) - 0.5) * 3;
		return dx * dx + dz * dz <= edge * edge;
	}

	private Map<Block, BlockState> palette(int x, int z, Depth.Faults faults) {
		if (Depth.noise(wear.seed() ^ 10, x, z, 72) >= faults.paletteChance()) {
			return null;
		}
		long cell = Depth.hash(wear.seed(), Math.floorDiv(x, 72), Math.floorDiv(z, 72), 10);
		int reach = Math.min(GROUND.size(), 1 + (int) (wear.copyWear() * GROUND.size()));
		return GROUND.get((int) (Depth.unit(cell) * reach));
	}

	/** After the features: built things lose blocks, and inside a wrong patch wood and ground come out as something else. */
	private void crumble(ChunkAccess chunk) {
		ChunkPos pos = chunk.getPos();
		LevelChunkSection[] sections = chunk.getSections();
		int minY = chunk.getMinY();
		long seed = wear.seed();
		BlockState air = Blocks.AIR.defaultBlockState();
		boolean changed = false;
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				int x = pos.getMinBlockX() + lx, z = pos.getMinBlockZ() + lz;
				Depth.Faults faults = Depth.Faults.at(wear.at(x, z));
				Map<Block, BlockState> palette = palette(x, z, faults);
				int woodShift = palette == null ? 0 : 1 + (int) (Depth.unit(Depth.hash(seed, Math.floorDiv(x, 72), Math.floorDiv(z, 72), 12)) * (WOODS.length - 1));
				for (int s = 0; s < sections.length; s++) {
					LevelChunkSection section = sections[s];
					if (section.hasOnlyAir()) {
						continue;
					}
					for (int ly = 0; ly < 16; ly++) {
						BlockState state = section.getBlockState(lx, ly, lz);
						if (state.isAir() || state.hasBlockEntity()) {
							continue;
						}
						BlockState next = state;
						if (built(state)) {
							int y = minY + s * 16 + ly;
							if (Depth.unit(Depth.hash(seed, x, y, z)) < faults.decayChance()) {
								next = air;
							}
						} else if (palette != null) {
							next = wrongWood(state, woodShift);
							BlockState ground = palette.get(state.getBlock());
							if (ground != null) {
								next = ground;
							}
						}
						if (next != state) {
							section.setBlockState(lx, ly, lz, next, false);
							changed = true;
						}
					}
				}
			}
		}
		if (changed) {
			reprime(chunk);
		}
	}

	private static BlockState wrongWood(BlockState state, int shift) {
		Integer log = LOGS.get(state.getBlock());
		Integer leaves = LEAVES.get(state.getBlock());
		Block wrong = log != null ? block(WOODS[(log + shift) % WOODS.length] + "_log")
			: leaves != null ? block(WOODS[(leaves + shift) % WOODS.length] + "_leaves") : Blocks.AIR;
		return wrong == Blocks.AIR ? state : wrong.withPropertiesOf(state);
	}

	private static boolean built(BlockState state) {
		return BUILT.contains(state.getBlock()) || state.is(BlockTags.PLANKS) || state.is(BlockTags.STAIRS) || state.is(BlockTags.SLABS)
			|| state.is(BlockTags.WALLS) || state.is(BlockTags.FENCES) || state.is(BlockTags.STONE_BRICKS) || state.is(BlockTags.WOOL)
			|| state.is(BlockTags.DOORS) || state.is(BlockTags.BEDS);
	}

	private static void read(LevelChunkSection[] sections, int x, int z, BlockState[] column) {
		for (int y = 0; y < column.length; y++) {
			column[y] = sections[y >> 4].getBlockState(x, y & 15, z);
		}
	}

	private static void write(LevelChunkSection[] sections, int x, int z, BlockState[] column, BlockState[] before) {
		for (int y = 0; y < column.length; y++) {
			if (column[y] != before[y]) {
				sections[y >> 4].setBlockState(x, y & 15, z, column[y], false);
			}
		}
	}

	private static void reprime(ChunkAccess chunk) {
		EnumSet<Heightmap.Types> types = EnumSet.noneOf(Heightmap.Types.class);
		for (Map.Entry<Heightmap.Types, Heightmap> entry : chunk.getHeightmaps()) {
			types.add(entry.getKey());
		}
		if (!types.isEmpty()) {
			Heightmap.primeHeightmaps(chunk, types);
		}
	}

	private static Block block(String id) {
		return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(id));
	}
}
