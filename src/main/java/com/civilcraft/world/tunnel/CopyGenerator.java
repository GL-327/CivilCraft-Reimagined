package com.civilcraft.world.tunnel;

import com.civilcraft.world.drift.Drift;
import com.civilcraft.world.drift.DriftChunk;
import com.civilcraft.world.drift.Shelter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import xyz.nucleoid.fantasy.util.TransientChunkGenerator;

/**
 * The original world's own generator with the copy's faults laid over it. The ground is made as normal, then {@link Drift}
 * lays on the faults of the copy's fidelity and the copy repaints and holes it; after the features go in, built things
 * crumble and wood comes out as the wrong tree. Everything is a function of position and the world seed, so a copy is the same each time.
 */
final class CopyGenerator extends TransientChunkGenerator {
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
	private static final Terrain.Kinds<BlockState> KINDS = DriftChunk.KINDS;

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

	/** How many times higher the land stands above the sea at most, in the last copy. */
	private static final double MOST_LIFT = 4.5;
	/** The most that is heaved up out of flat ground, in blocks, in the last copy. */
	private static final int MOST_HEAVE = 90;
	/** Only this much rock under the surface is stretched when the land is thrown up, and the top few blocks keep their thickness. */
	private static final int AMPLIFY_KEEP = 24;
	private static final int AMPLIFY_SKIN = 4;
	/** How many times copy 101 tries to put a herd in a new chunk. */
	private static final int HEAVEN_HERDS = 4;

	private final NoiseBasedChunkGenerator original;
	private final Wear wear;
	/** False makes the ground exactly the original world's: no warping, no bare chunks, no crumbling. */
	private final boolean faulted;
	private final Drift drift;
	/** Fidelity at each spot: the copy's own number, a little lower far from its point of entry. */
	private final Drift.Field field;

	CopyGenerator(BiomeSource biomes, Holder<NoiseGeneratorSettings> settings, Wear wear, boolean faulted) {
		this(biomes, settings, wear, faulted, (x, z) -> 99 - 97 * wear.at(x, z));
	}

	/** A copy whose fidelity is laid down by {@code field} instead of its depth, for tests. */
	CopyGenerator(BiomeSource biomes, Holder<NoiseGeneratorSettings> settings, Wear wear, boolean faulted, Drift.Field field) {
		super(biomes);
		this.original = new NoiseBasedChunkGenerator(biomes, settings);
		this.wear = wear;
		this.faulted = faulted;
		this.drift = new Drift(wear.seed());
		this.field = field;
	}

	@Override
	public CompletableFuture<ChunkAccess> createBiomes(NoiseBiomeResolver resolver, RandomState random, ChunkAccess chunk) {
		return original.createBiomes(resolver, random, chunk);
	}

	@Override
	public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess chunk, Blender blender, RandomState random, StructureManager structures,
		WorldGenRegion region, Set<Holder<Biome>> touched) {
		if (!faulted) {
			return original.buildTerrain(chunk, blender, random, structures, region, touched);
		}
		return original.buildTerrain(chunk, blender, random, structures, region, touched).thenApply(done -> {
			warp(done, region);
			return done;
		});
	}

	@Override
	public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
		if (!faulted) {
			original.applyBiomeDecoration(level, chunk, structures);
			if (Depth.heaven(wear.copy())) {
				HeavenBuilds.decorate(level, chunk, wear.seed());
			}
			return;
		}
		ChunkPos pos = chunk.getPos();
		Depth.Faults faults = faults(pos.getMiddleBlockX(), pos.getMiddleBlockZ());
		// A chunk that came through bare: no trees, no ores, no buildings.
		if (Depth.unit(Depth.hash(wear.seed(), pos.x(), pos.z(), 9)) < faults.bareChance()) {
			return;
		}
		original.applyBiomeDecoration(level, chunk, structures);
		crumble(chunk);
	}

	@Override
	public void spawnOriginalMobs(WorldGenRegion region) {
		// Copy 101 is full of gentle animals: a new chunk there gets four chances at a herd where the original gets one.
		int herds = Depth.heaven(wear.copy()) ? HEAVEN_HERDS : 1;
		for (int i = 0; i < herds; i++) {
			original.spawnOriginalMobs(region);
		}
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
	public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
		return original.getBaseColumn(x, z, level, random);
	}

	@Override
	public void addDebugScreenInfo(BiConsumer<String, String> info, RandomState random, BlockPos pos, SamplerContext context) {
		original.addDebugScreenInfo(info, random, pos, context);
		info.accept("Copy", wear.copy() + ", fidelity " + Math.round(field.at(pos.getX(), pos.getZ())) + "%");
	}

	/**
	 * The ground's faults come from the same model as the server world's far reaches, at this copy's fidelity. On top of
	 * that, a copy loses layers of rock and has patches of its ground repainted in the wrong material.
	 */
	private void warp(ChunkAccess chunk, WorldGenRegion region) {
		ChunkPos pos = chunk.getPos();
		int minY = chunk.getMinY();
		int height = chunk.getHeight();
		int sea = original.getSeaLevel();
		long seed = wear.seed();
		double[] shelter = Shelter.weights(region, pos, sea);
		DriftChunk.apply(chunk, drift, field, sea, shelter);
		LevelChunkSection[] sections = chunk.getSections();
		BlockState[] column = new BlockState[height];
		BlockState[] before = new BlockState[height];
		for (int lx = 0; lx < 16; lx++) {
			for (int lz = 0; lz < 16; lz++) {
				int x = pos.getMinBlockX() + lx;
				int z = pos.getMinBlockZ() + lz;
				Depth.Faults faults = faults(x, z);
				read(sections, lx, lz, column);
				int surface = Terrain.surface(column, KINDS);
				if (surface < 0) {
					continue;
				}
				System.arraycopy(column, 0, before, 0, height);
				surface = amplify(column, surface, x, z, shelter == null ? 1 : shelter[lz * 16 + lx], sea - minY);
				if (Depth.noise(seed ^ 5, x, z, 96) < faults.strataChance()) {
					int bottom = sea - minY - 40 + (int) (Depth.noise(seed ^ 6, x, z, 64) * 30);
					Terrain.gap(column, bottom, (int) Math.round(faults.strataThickness()), surface, KINDS);
				}
				Map<Block, BlockState> palette = palette(x, z, faults);
				if (palette != null) {
					// Only the ground near the top is repainted: a wrong patch is a skin, the rock under it came through.
					for (int y = Math.max(0, surface - 30); y < height; y++) {
						BlockState swapped = palette.get(column[y].getBlock());
						if (swapped != null) {
							column[y] = swapped;
						}
					}
				}
				write(sections, lx, lz, column, before);
			}
		}
		reprime(chunk);
	}

	/**
	 * Throws the land up. The further a copy is from the original the less it keeps the original's shape: what stands above
	 * the sea stands several times higher, what lies under it lies deeper and ridges heave up out of flat ground. All of it
	 * grows with the wear of the spot, so copy 1 is the original and the last copy is nothing like it, and it swells and
	 * falls away over a few hundred blocks so no two valleys are thrown about alike. The ground under and round a building
	 * stays where the building expects it ({@code weight} from {@link Shelter}). Returns the row the surface ends on.
	 */
	private int amplify(BlockState[] column, int surface, int x, int z, double weight, int seaRow) {
		double lost = Math.clamp((99 - field.at(x, z)) / 97, 0, 1) * weight;
		if (lost < 0.04) {
			return surface;
		}
		long seed = wear.seed();
		double swell = Depth.noise(seed ^ 21, x, z, 220) * 0.65 + Depth.noise(seed ^ 22, x, z, 70) * 0.35;
		// 1 along a ridge line and 0 half way to the next one.
		double ridge = 1 - Math.abs(2 * Depth.noise(seed ^ 23, x, z, 130) - 1);
		double lift = 1 + lost * MOST_LIFT * (0.2 + 1.6 * swell * swell);
		double heave = lost * lost * MOST_HEAVE * ridge * ridge * ridge * Depth.noise(seed ^ 24, x, z, 300);
		int above = surface - seaRow;
		// The sea bed is deepened but nothing is heaved up out of it, or every sea would be a field of spikes.
		int to = Math.clamp((int) Math.round(seaRow + above * lift + (above >= 0 ? heave : 0)), 6, column.length - 12);
		if (to == surface) {
			return surface;
		}
		boolean wet = surface + 1 < column.length && KINDS.water(column[surface + 1]);
		Terrain.reshapeUnderSkin(column, surface, to, Math.min(surface, to) - AMPLIFY_KEEP, AMPLIFY_SKIN, seaRow, wet || to < seaRow, KINDS);
		return to;
	}

	/** The copy's wear at a spot, read back from its fidelity so a test generator with a fixed fidelity agrees with itself. */
	private Depth.Faults faults(int x, int z) {
		return Depth.Faults.at(Math.clamp((99 - field.at(x, z)) / 97, 0, 1));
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
				Depth.Faults faults = faults(x, z);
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
