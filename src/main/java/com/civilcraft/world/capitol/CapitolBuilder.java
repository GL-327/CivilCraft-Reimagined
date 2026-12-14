package com.civilcraft.world.capitol;

import com.civilcraft.world.season.Season;
import com.civilcraft.world.season.Seasons;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Constructs an environment-adaptive Capitol building (Rotunda + 4 Arched Wings) whose architectural palette adapts
 * automatically to the surrounding biome AND whose planters, lights and banners update live when Seasons change!
 */
public final class CapitolBuilder {
	private record Palette(Block foundation, Block floorA, Block floorB, Block pillar, Block wall, Block roof, Block trim, Block glass) {
	}

	record SeasonDecor(Block foliage, Block accent, Block light, Block carpet) {
	}

	private static final int RADIUS = 19;
	private static final int WING_HALF = 5;
	private static final int WALL_H = 8;

	private CapitolBuilder() {
	}

	private static Palette paletteFor(ServerLevel level, BlockPos center) {
		Holder<Biome> biome = level.getBiome(center);
		if (biome.is(BiomeTags.IS_BADLANDS)) {
			return new Palette(Blocks.RED_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE, Blocks.TERRACOTTA,
				Blocks.CUT_RED_SANDSTONE, Blocks.TERRACOTTA, Blocks.DARK_OAK_PLANKS, Blocks.GOLD_BLOCK, Blocks.STAINED_GLASS.orange());
		}
		if (biome.is(Biomes.DESERT) || biome.is(BiomeTags.IS_SAVANNA)) {
			return new Palette(Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE,
				Blocks.CHISELED_SANDSTONE, Blocks.SANDSTONE, Blocks.ACACIA_PLANKS, Blocks.GOLD_BLOCK, Blocks.STAINED_GLASS.yellow());
		}
		if (biome.is(Biomes.SNOWY_PLAINS) || biome.is(Biomes.SNOWY_TAIGA) || biome.is(Biomes.ICE_SPIKES)
			|| biome.is(Biomes.FROZEN_PEAKS) || biome.is(Biomes.JAGGED_PEAKS) || biome.is(BiomeTags.IS_TAIGA)) {
			return new Palette(Blocks.DEEPSLATE_BRICKS, Blocks.POLISHED_DEEPSLATE, Blocks.SPRUCE_PLANKS,
				Blocks.SPRUCE_LOG, Blocks.STONE_BRICKS, Blocks.DARK_OAK_PLANKS, Blocks.PACKED_ICE, Blocks.STAINED_GLASS.lightBlue());
		}
		if (biome.is(BiomeTags.IS_JUNGLE) || biome.is(Biomes.SWAMP) || biome.is(Biomes.MANGROVE_SWAMP)) {
			return new Palette(Blocks.MOSSY_STONE_BRICKS, Blocks.MUD_BRICKS, Blocks.BAMBOO_PLANKS,
				Blocks.MANGROVE_LOG, Blocks.MOSSY_COBBLESTONE, Blocks.DARK_PRISMARINE, Blocks.MOSS_BLOCK, Blocks.STAINED_GLASS.lime());
		}
		if (biome.is(Biomes.CHERRY_GROVE) || biome.is(Biomes.BIRCH_FOREST) || biome.is(Biomes.OLD_GROWTH_BIRCH_FOREST) || biome.is(Biomes.PALE_GARDEN)) {
			return new Palette(Blocks.POLISHED_DIORITE, Blocks.CALCITE, Blocks.SMOOTH_QUARTZ,
				Blocks.CHERRY_LOG, Blocks.QUARTZ_BRICKS, Blocks.CHERRY_PLANKS, Blocks.AMETHYST_BLOCK, Blocks.STAINED_GLASS.pink());
		}
		// Default temperate Plains / Forest / Meadow
		return new Palette(Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.OAK_PLANKS,
			Blocks.QUARTZ_PILLAR, Blocks.STONE_BRICKS, Blocks.SPRUCE_PLANKS, Blocks.CHISELED_STONE_BRICKS, Blocks.STAINED_GLASS.white());
	}

	static SeasonDecor decorFor(@org.jspecify.annotations.Nullable Season season) {
		Season s = season == null ? Season.BLOOMTIDE : season;
		return switch (s) {
			case BLOOMTIDE -> new SeasonDecor(Blocks.FLOWERING_AZALEA_LEAVES, Blocks.PINK_PETALS, Blocks.LANTERN, Blocks.CARPET.lime());
			case HIGHSUN -> new SeasonDecor(Blocks.OAK_LEAVES, Blocks.GOLD_BLOCK, Blocks.GLOWSTONE, Blocks.CARPET.yellow());
			case EMBERFALL -> new SeasonDecor(Blocks.MANGROVE_LEAVES, Blocks.JACK_O_LANTERN, Blocks.SHROOMLIGHT, Blocks.CARPET.orange());
			case DEEPFROST -> new SeasonDecor(Blocks.SPRUCE_LEAVES, Blocks.BLUE_ICE, Blocks.SOUL_LANTERN, Blocks.CARPET.lightBlue());
		};
	}

	/** Every block any season puts down, so a season can tell its own pieces from a player's. */
	static java.util.Set<Block> decorBlocks() {
		java.util.Set<Block> blocks = new java.util.HashSet<>();
		for (Season season : Season.values()) {
			SeasonDecor decor = decorFor(season);
			blocks.add(decor.foliage());
			blocks.add(decor.accent());
			blocks.add(decor.light());
			blocks.add(decor.carpet());
		}
		return blocks;
	}

	/** Builds the full Capitol Rotunda + 4 Wings at {@code center} and seats all Capitol NPCs & stations neatly inside. */
	public static int build(ServerLevel level, BlockPos center) {
		Palette p = paletteFor(level, center);
		SeasonDecor d = decorFor(Seasons.current());
		int cx = center.getX(), cy = center.getY() - 1, cz = center.getZ();

		// 1. Clear interior volume & build terrain-blended floor + foundation skirts
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dz = -RADIUS; dz <= RADIUS; dz++) {
				boolean inRotunda = dx * dx + dz * dz <= 11 * 11;
				boolean inNS = Math.abs(dx) <= WING_HALF && Math.abs(dz) <= RADIUS;
				boolean inEW = Math.abs(dz) <= WING_HALF && Math.abs(dx) <= RADIUS;
				if (!inRotunda && !inNS && !inEW) {
					continue;
				}
				int wx = cx + dx, wz = cz + dz;
				// Clear headroom inside the structure
				for (int dy = 1; dy <= WALL_H + 5; dy++) {
					set(level, wx, cy + dy, wz, Blocks.AIR.defaultBlockState());
				}
				// Checkerboard / ringed floor
				boolean border = (Math.abs(dx) == WING_HALF && Math.abs(dz) >= 10) || (Math.abs(dz) == WING_HALF && Math.abs(dx) >= 10)
					|| Math.abs(dx) == RADIUS || Math.abs(dz) == RADIUS;
				Block floor = border ? p.foundation : ((dx + dz) & 1) == 0 ? p.floorA : p.floorB;
				set(level, wx, cy, wz, floor.defaultBlockState());
				// Solid foundation skirt down into natural terrain (max 10 blocks deep so slopes never float!)
				for (int down = 1; down <= 10; down++) {
					BlockPos below = new BlockPos(wx, cy - down, wz);
					if (!level.getBlockState(below).isAir() && level.getBlockState(below).getFluidState().isEmpty()
						&& !level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
						break;
					}
					set(level, wx, cy - down, wz, p.foundation.defaultBlockState());
				}
			}
		}

		// 2. Pillars & Arched Perimeter Walls (open grand entrances at the 4 cardinal ends!)
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dz = -RADIUS; dz <= RADIUS; dz++) {
				boolean onWingWall = (Math.abs(dx) == WING_HALF && Math.abs(dz) >= 11 && Math.abs(dz) <= RADIUS)
					|| (Math.abs(dz) == WING_HALF && Math.abs(dx) >= 11 && Math.abs(dx) <= RADIUS);
				boolean onRotundaRim = Math.abs(Math.hypot(dx, dz) - 11.0) <= 0.65
					&& Math.abs(dx) > WING_HALF - 1 && Math.abs(dz) > WING_HALF - 1;
				if (!onWingWall && !onRotundaRim) {
					continue;
				}
				int wx = cx + dx, wz = cz + dz;
				boolean isPillar = (Math.abs(dx) % 4 == 1 || Math.abs(dz) % 4 == 1);
				for (int dy = 1; dy <= WALL_H; dy++) {
					Block b;
					if (isPillar || dy == 1 || dy == WALL_H) {
						b = isPillar ? p.pillar : p.wall;
					} else if (dy >= 3 && dy <= 5) {
						b = p.glass;
					} else {
						b = p.wall;
					}
					set(level, wx, cy + dy, wz, b.defaultBlockState());
				}
			}
		}

		// 3. Wing roofs & Domed Skylight Rotunda Roof
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dz = -RADIUS; dz <= RADIUS; dz++) {
				double dist = Math.hypot(dx, dz);
				boolean inRotunda = dist <= 11.5;
				boolean inWing = (Math.abs(dx) <= WING_HALF && Math.abs(dz) <= RADIUS) || (Math.abs(dz) <= WING_HALF && Math.abs(dx) <= RADIUS);
				if (!inRotunda && !inWing) {
					continue;
				}
				int wx = cx + dx, wz = cz + dz;
				if (inRotunda) {
					int domeY = cy + WALL_H + 1 + (int) Math.round(Math.max(0, 4.0 * Math.cos(dist / 11.5 * Math.PI / 2.0)));
					Block roofBlock = dist <= 4.0 ? p.glass : (dist >= 9.5 ? p.trim : p.roof);
					set(level, wx, domeY, wz, roofBlock.defaultBlockState());
				} else {
					set(level, wx, cy + WALL_H + 1, wz, p.roof.defaultBlockState());
				}
			}
		}

		// 4. Central Spawn Plinth + Seasonal Decor (planters, carpets, lights)
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				set(level, cx + dx, cy, cz + dz, (Math.abs(dx) == 2 || Math.abs(dz) == 2 ? p.trim : p.floorA).defaultBlockState());
			}
		}
		applySeasonDecor(level, center, d);

		// 5. Place Capitol NPCs & Admin Stations cleanly inside the 4 Wings & Rotunda!
		return placeStations(level, center);
	}

	/** Updates seasonal planters, carpets and lighting inside an already-built Capitol when the Season shifts! */
	public static void refreshSeason(ServerLevel level, BlockPos center) {
		if (!level.hasChunkAt(center.getX(), center.getZ())) {
			return;
		}
		applySeasonDecor(level, center, decorFor(Seasons.current()));
	}

	private static void applySeasonDecor(ServerLevel level, BlockPos center, SeasonDecor d) {
		int cx = center.getX(), cy = center.getY() - 1, cz = center.getZ();
		// Four seasonal corner planters inside the Rotunda
		int[][] planters = {{-6, -6}, {6, -6}, {-6, 6}, {6, 6}};
		for (int[] xy : planters) {
			int wx = cx + xy[0], wz = cz + xy[1];
			set(level, wx, cy + 1, wz, Blocks.MOSS_BLOCK.defaultBlockState());
			set(level, wx, cy + 2, wz, d.foliage.defaultBlockState());
			set(level, wx, cy + 3, wz, d.light.defaultBlockState());
		}
		// Seasonal walkway carpets down all 4 wings
		for (int dist = 3; dist <= RADIUS - 1; dist++) {
			set(level, cx, cy + 1, cz - dist, d.carpet.defaultBlockState());
			set(level, cx, cy + 1, cz + dist, d.carpet.defaultBlockState());
			set(level, cx - dist, cy + 1, cz, d.carpet.defaultBlockState());
			set(level, cx + dist, cy + 1, cz, d.carpet.defaultBlockState());
		}
		// Accent beacons on cardinal entrance columns
		int[][] gates = {{-WING_HALF, -RADIUS}, {WING_HALF, -RADIUS}, {-WING_HALF, RADIUS}, {WING_HALF, RADIUS},
			{-RADIUS, -WING_HALF}, {-RADIUS, WING_HALF}, {RADIUS, -WING_HALF}, {RADIUS, WING_HALF}};
		for (int[] g : gates) {
			set(level, cx + g[0], cy + WALL_H + 1, cz + g[1], d.accent.defaultBlockState());
			set(level, cx + g[0], cy + WALL_H + 2, cz + g[1], d.light.defaultBlockState());
		}
		// Central chandelier
		set(level, cx, cy + WALL_H + 3, cz, d.light.defaultBlockState());
	}

	private static int placeStations(ServerLevel level, BlockPos center) {
		int cx = center.getX(), cy = center.getY(), cz = center.getZ();
		// Curated bays inside the 4 Wings:
		// South Wing (+Z): Quest & Bounty Hall (Quest Master, Mining Foreman, Combat Instructor, Relic Curator, Slayer)
		// East Wing (+X): Site Market Hall (Market Clerk, Auction, Bank, Stock/Shopkeepers)
		// West Wing (-X): Forge & Craft Hall (Reforge, Enchanter, Runic Altar, Librarian)
		// North Wing (-Z): Civic Hall (Notice Board, Ballot Box, other admin stations)
		List<Bay> bays = new ArrayList<>();
		// South Wing bays (Quest Wing)
		bays.add(new Bay("quest_master", cx - 3, cy, cz + 12, Direction.EAST));
		bays.add(new Bay("mining_foreman", cx + 3, cy, cz + 12, Direction.WEST));
		bays.add(new Bay("combat_instructor", cx - 3, cy, cz + 15, Direction.EAST));
		bays.add(new Bay("relic_curator", cx + 3, cy, cz + 15, Direction.WEST));
		// East Wing bays (Market)
		bays.add(new Bay("bazaar_clerk", cx + 12, cy, cz - 3, Direction.SOUTH));
		bays.add(new Bay("banker", cx + 12, cy, cz + 3, Direction.NORTH));
		bays.add(new Bay("auction_master", cx + 15, cy, cz - 3, Direction.SOUTH));
		bays.add(new Bay("shop_stations", cx + 15, cy, cz + 3, Direction.NORTH));
		// West Wing bays (Forge & Enchanting)
		bays.add(new Bay("librarian", cx - 12, cy, cz - 3, Direction.SOUTH));
		bays.add(new Bay("enchanting_lectern", cx - 12, cy, cz + 3, Direction.NORTH));
		bays.add(new Bay("reforge_anvil", cx - 15, cy, cz - 3, Direction.SOUTH));
		bays.add(new Bay("runic_altar", cx - 15, cy, cz + 3, Direction.NORTH));

		int placed = 0;
		for (Bay bay : bays) {
			StationType type = StationTypes.get(bay.typeId);
			if (type == null || Stations.nearest(level, center, type, Capitol.radius()) != null) {
				continue;
			}
			BlockPos pos = new BlockPos(bay.x, bay.y, bay.z);
			if (Stations.at(level, pos) == null && Stations.place(type, level, pos, bay.facing, null) != null) {
				placed++;
			}
		}
		// Place remaining admin stations cleanly around the North Wing & Rotunda alcoves
		List<BlockPos> extras = List.of(
			new BlockPos(cx - 3, cy, cz - 12), new BlockPos(cx + 3, cy, cz - 12),
			new BlockPos(cx - 3, cy, cz - 15), new BlockPos(cx + 3, cy, cz - 15),
			new BlockPos(cx - 8, cy, cz - 4), new BlockPos(cx + 8, cy, cz - 4),
			new BlockPos(cx - 8, cy, cz + 4), new BlockPos(cx + 8, cy, cz + 4),
			new BlockPos(cx - 4, cy, cz - 8), new BlockPos(cx + 4, cy, cz - 8),
			new BlockPos(cx - 4, cy, cz + 8), new BlockPos(cx + 4, cy, cz + 8));
		int extraIdx = 0;
		for (StationType type : StationTypes.all()) {
			if (type.settlementsMayPlace() || Stations.nearest(level, center, type, Capitol.radius()) != null) {
				continue;
			}
			if (extraIdx >= extras.size()) {
				break;
			}
			BlockPos pos = extras.get(extraIdx++);
			if (Stations.at(level, pos) == null && Stations.place(type, level, pos, Direction.SOUTH, null) != null) {
				placed++;
			}
		}
		return placed;
	}

	private record Bay(String typeId, int x, int y, int z, Direction facing) {
	}

	private static void set(ServerLevel level, int x, int y, int z, BlockState state) {
		level.setBlock(new BlockPos(x, y, z), state, Block.UPDATE_CLIENTS);
	}
}
