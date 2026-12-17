package com.civilcraft.world.copies;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.text.Txt;
import com.civilcraft.world.copies.land.Land;
import com.civilcraft.world.copies.land.Noise;
import com.civilcraft.world.structure.Joins;
import com.civilcraft.world.structure.Placer;
import com.civilcraft.world.structure.SiteLoot;
import com.civilcraft.world.structure.StructureSpec;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

/**
 * Where a copy's structures stand. The world is cut into cells and each cell has at most one, at a spot worked out from the
 * seed, so there is no list of them and no limit on how many there are. A structure is built piece by piece as the chunks it
 * crosses are made. Two places are fixed: where people come out, and the boss's place, which holds the way down.
 */
public final class CopySites {
	/** The furthest a structure may reach from its low corner, in chunks. */
	private static final int REACH = 8;
	private static final int FOUNDATION = 28;
	/** The boss's place is a short walk from the arrival, so a visit is about the copy and not the trek. */
	static final int BOSS_NEAREST = 160;
	static final int BOSS_FURTHEST = 280;
	/** How far out the copy's further copies of the boss's place may stand. */
	static final int ROOM_FURTHEST = 400;
	static final int BOSS_CLEAR = 80;
	/** Kept clear round the arrival and the boss's place. */
	private static final int CLEAR = 70;

	/** A structure that stands, or will once its ground is made. {@code x}, {@code y} and {@code z} are its low corner. */
	public record Placed(String key, String name, StructureSpec spec, int x, int y, int z, int rotation, List<String> guards) {
		public int width() {
			return Placer.width(spec, rotation);
		}

		public int depth() {
			return Placer.depth(spec, rotation);
		}

		public int middleX() {
			return x + width() / 2;
		}

		public int middleZ() {
			return z + depth() / 2;
		}

		/** Where a block of the spec ends up. */
		public BlockPos at(int sx, int sy, int sz) {
			int[] turned = Placer.turn(spec, rotation, sx, sz);
			return new BlockPos(x + turned[0], y + sy, z + turned[1]);
		}

		/** The middle of a named zone's floor, or the middle of the structure when it has none of that name. */
		public BlockPos zone(String zone) {
			StructureSpec.Zone box = spec.zone(zone);
			return box == null ? new BlockPos(middleX(), y + 1, middleZ())
				: at((box.minX() + box.maxX()) / 2, box.minY(), (box.minZ() + box.maxZ()) / 2);
		}
	}

	/** Tells biomes apart, so the arrival can be put where several meet. */
	@FunctionalInterface
	public interface Biomes {
		Object at(int x, int z);
	}

	private final Copy copy;
	private final Land land;
	private final long seed;
	private final Map<Long, List<Placed>> cells = new ConcurrentHashMap<>();
	private final BlockPos arrival;
	private final List<Placed> bossPlaces;

	CopySites(Copy copy, Land land, long seed, Biomes biomes) {
		this.copy = copy;
		this.land = land;
		this.seed = seed;
		this.arrival = chooseArrival(biomes);
		this.bossPlaces = chooseBossPlaces();
	}

	public BlockPos arrival() {
		return arrival;
	}

	/** The first of the boss's places, the one the compasses and the teams go by. Null where there is no boss. */
	public @Nullable Placed bossPlace() {
		return bossPlaces.isEmpty() ? null : bossPlaces.getFirst();
	}

	/** Every place the boss can be woken in, each with a way down. */
	public List<Placed> bossPlaces() {
		return bossPlaces;
	}

	/** The boss's place nearest a spot, or null where there is no boss. */
	public @Nullable Placed nearestBossPlace(double x, double z) {
		Placed best = null;
		for (Placed place : bossPlaces) {
			if (best == null || Math.hypot(place.middleX() - x, place.middleZ() - z) < Math.hypot(best.middleX() - x, best.middleZ() - z)) {
				best = place;
			}
		}
		return best;
	}

	/** Somewhere dry and fairly level where as many biomes as can be meet, within two thousand blocks of the middle. */
	private BlockPos chooseArrival(Biomes biomes) {
		BlockPos hint = copy.arrivalHint();
		if (hint != null) {
			return new BlockPos(hint.getX(), land.surface(hint.getX(), hint.getZ()) + 1, hint.getZ());
		}
		BlockPos best = null;
		double bestScore = -Double.MAX_VALUE;
		for (int i = 0; i < 160; i++) {
			double angle = i * 2.399963, far = 140 * Math.sqrt(i);
			int x = (int) Math.round(Math.cos(angle) * far), z = (int) Math.round(Math.sin(angle) * far);
			int y = land.surface(x, z);
			if (y <= land.seaLevel()) {
				continue;
			}
			Set<Object> near = new HashSet<>();
			for (int ring = 120; ring <= 480; ring += 120) {
				for (int a = 0; a < 8; a++) {
					near.add(biomes.at(x + (int) (Math.cos(a * Math.PI / 4) * ring), z + (int) (Math.sin(a * Math.PI / 4) * ring)));
				}
			}
			double score = Math.min(near.size(), 6) * 10 - steep(x, z, 8) * 2 - far / 400;
			if (score > bestScore) {
				bestScore = score;
				best = new BlockPos(x, y + 1, z);
			}
		}
		return best != null ? best : new BlockPos(0, Math.max(land.surface(0, 0), land.seaLevel()) + 1, 0);
	}

	/** How many blocks the ground rises and falls within {@code reach} of a spot. */
	private int steep(int x, int z, int reach) {
		int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
		for (int dx = -reach; dx <= reach; dx += reach) {
			for (int dz = -reach; dz <= reach; dz += reach) {
				int y = land.surface(x + dx, z + dz);
				low = Math.min(low, y);
				high = Math.max(high, y);
			}
		}
		return high - low;
	}

	/** The boss's places round the arrival, each in a slice of its own so no two crowd. The first is the nearest. */
	private List<Placed> chooseBossPlaces() {
		StructureSpec spec = copy.bossPlace().isEmpty() ? null : StructureSpec.load(copy.bossPlace());
		if (spec == null) {
			return List.of();
		}
		int rooms = Math.max(1, copy.bossRooms());
		double turn = Noise.unit(Noise.hash(seed, 77, 3)) * Math.PI * 2, step = Math.min(0.12, Math.PI * 2 / rooms * 0.35 / 6);
		// Its edge stays well clear of the arrival, however wide the place is.
		double nearest = Math.max(BOSS_NEAREST, Math.max(spec.sizeX(), spec.sizeZ()) / 2.0 + BOSS_CLEAR);
		List<Placed> places = new ArrayList<>();
		for (int room = 0; room < rooms; room++) {
			double furthest = Math.max(room == 0 ? BOSS_FURTHEST : ROOM_FURTHEST, nearest), from = room == 0 ? nearest : (nearest + furthest) / 2;
			double toward = turn + room * Math.PI * 2 / rooms;
			int bestX = 0, bestZ = 0;
			double bestScore = Double.MAX_VALUE;
			for (int i = 0; i < 48; i++) {
				double angle = toward + (i % 12 - 6) * step, far = from + (furthest - from) * (i / 12) / 3.0;
				int x = arrival.getX() + (int) (Math.cos(angle) * far), z = arrival.getZ() + (int) (Math.sin(angle) * far);
				double score = steep(x, z, Math.max(spec.sizeX(), spec.sizeZ()) / 2) + (land.surface(x, z) <= land.seaLevel() ? 60 : 0);
				if (score < bestScore) {
					bestScore = score;
					bestX = x;
					bestZ = z;
				}
			}
			int rotation = (int) (Noise.unit(Noise.hash(seed, 78, 3 + room)) * 4);
			places.add(place(room == 0 ? "boss" : "boss_" + room, copy.name, spec, bestX, bestZ, rotation, copy.bossSink(), List.of()));
		}
		return List.copyOf(places);
	}

	/**
	 * Builds what is missing of one of the boss's places in ground that was made before the place stood there, as in a world made
	 * before the places moved. Only chunks that are loaded are looked at. True once every chunk it crosses has it standing.
	 */
	boolean mend(net.minecraft.server.level.ServerLevel level, Placed placed) {
		boolean whole = true;
		for (int cx = placed.x() >> 4; cx <= placed.x() + placed.width() - 1 >> 4; cx++) {
			for (int cz = placed.z() >> 4; cz <= placed.z() + placed.depth() - 1 >> 4; cz++) {
				if (!level.hasChunkAt(cx << 4, cz << 4)) {
					whole = false;
					continue;
				}
				ChunkPos chunk = new ChunkPos(cx, cz);
				if (!standing(level, chunk, placed)) {
					build(level, chunk, placed, Blk.of(copy.rock().getFirst()), copy.floats(), seed);
				}
			}
		}
		return whole;
	}

	/** Whether most of the place's floor in a chunk is there, from a sample of its columns. */
	private static boolean standing(net.minecraft.server.level.ServerLevel level, ChunkPos chunk, Placed placed) {
		StructureSpec spec = placed.spec();
		int seen = 0, there = 0;
		for (int sx = 1; sx < spec.sizeX(); sx += 3) {
			for (int sz = 1; sz < spec.sizeZ(); sz += 3) {
				BlockPos pos = placed.at(sx, 0, sz);
				if (!in(chunk, pos)) {
					continue;
				}
				for (int sy = 0; sy < spec.sizeY(); sy++) {
					BlockState want = spec.state(sx, sy, sz);
					if (!want.isAir()) {
						seen++;
						there += level.getBlockState(placed.at(sx, sy, sz)).is(want.getBlock()) ? 1 : 0;
						break;
					}
				}
			}
		}
		return there * 2 >= seen;
	}

	private Placed place(String key, String name, StructureSpec spec, int middleX, int middleZ, int rotation, int sink, List<String> guards) {
		int x = middleX - Placer.width(spec, rotation) / 2, z = middleZ - Placer.depth(spec, rotation) / 2;
		int w = Placer.width(spec, rotation), d = Placer.depth(spec, rotation), sum = 0, count = 0;
		for (int i = 0; i <= 4; i++) {
			for (int j = 0; j <= 4; j++) {
				sum += land.surface(x + w * i / 4, z + d * j / 4);
				count++;
			}
		}
		int y = copy.level(Math.max(Math.round(sum / (float) count), copy.floats() ? Integer.MIN_VALUE : land.seaLevel())) - sink;
		return new Placed(key, name, spec, x, y, z, rotation, guards);
	}

	private List<Placed> cell(int cx, int cz) {
		return cells.computeIfAbsent((long) cx << 32 | cz & 0xFFFFFFFFL, key -> {
			int size = copy.siteSpacing();
			long hash = Noise.hash(seed, cx, cz, 88);
			double total = 0;
			for (Copy.Site site : copy.sites()) {
				total += site.weight();
			}
			if (total <= 0) {
				return List.of();
			}
			double roll = Noise.unit(Noise.mix(hash + 1)) * total;
			Copy.Site site = copy.sites().getLast();
			for (Copy.Site each : copy.sites()) {
				if ((roll -= each.weight()) < 0) {
					site = each;
					break;
				}
			}
			StructureSpec spec = StructureSpec.load(site.spec());
			if (spec == null) {
				return List.of();
			}
			// Four tries in the cell, and the one on the most level ground is taken.
			int bestX = 0, bestZ = 0, best = Integer.MAX_VALUE;
			int half = Math.max(spec.sizeX(), spec.sizeZ()) / 2;
			for (int i = 0; i < 4; i++) {
				int x = (int) ((cx + 0.2 + 0.6 * Noise.unit(Noise.mix(hash + 10 + i))) * size), z = (int) ((cz + 0.2 + 0.6 * Noise.unit(Noise.mix(hash + 20 + i))) * size);
				int score = steep(x, z, half) + (land.surface(x, z) < land.seaLevel() && !copy.floats() ? 100 : 0);
				if (score < best) {
					best = score;
					bestX = x;
					bestZ = z;
				}
			}
			int siteX = bestX, siteZ = bestZ;
			if (best >= 100 || close(bestX, bestZ, arrival.getX(), arrival.getZ(), CLEAR)
				|| bossPlaces.stream().anyMatch(boss -> close(siteX, siteZ, boss.middleX(), boss.middleZ(), CLEAR + 60))) {
				return List.of();
			}
			int rotation = (int) (Noise.unit(Noise.mix(hash + 3)) * 4);
			return List.of(place(cx + "," + cz, site.name(), spec, bestX, bestZ, rotation, site.sink(), site.guards()));
		});
	}

	private static boolean close(int x, int z, int otherX, int otherZ, int range) {
		return Math.abs(x - otherX) < range && Math.abs(z - otherZ) < range;
	}

	/** Every structure whose middle is within {@code range} blocks of a spot. */
	public List<Placed> near(int x, int z, int range) {
		List<Placed> found = new ArrayList<>();
		int size = copy.siteSpacing();
		for (int cx = Math.floorDiv(x - range, size); cx <= Math.floorDiv(x + range, size); cx++) {
			for (int cz = Math.floorDiv(z - range, size); cz <= Math.floorDiv(z + range, size); cz++) {
				found.addAll(cell(cx, cz));
			}
		}
		found.addAll(bossPlaces);
		found.removeIf(placed -> Math.hypot(placed.middleX() - x, placed.middleZ() - z) > range);
		return found;
	}

	/** Builds the part of every structure that crosses this chunk. */
	void build(WorldGenLevel level, ChunkPos chunk) {
		for (Placed placed : near(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), REACH * 16)) {
			if (placed.x() > chunk.getMaxBlockX() || placed.z() > chunk.getMaxBlockZ() || placed.x() + placed.width() <= chunk.getMinBlockX()
				|| placed.z() + placed.depth() <= chunk.getMinBlockZ()) {
				continue;
			}
			try {
				build(level, chunk, placed, Blk.of(copy.rock().getFirst()), copy.floats(), seed);
			} catch (RuntimeException error) {
				CivilCraft.LOGGER.error("Could not build {} in {}", placed.spec().id(), copy.path(), error);
			}
		}
	}

	/** Builds what of one structure lies in one chunk, with {@code fill} under it down to the ground unless it may hang in the air. */
	static void build(WorldGenLevel level, ChunkPos chunk, Placed placed, BlockState fill, boolean floats, long seed) {
		StructureSpec spec = placed.spec();
		Rotation turn = Placer.rotation(placed.rotation());
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		List<BlockPos> joins = new ArrayList<>();
		for (int sx = 0; sx < spec.sizeX(); sx++) {
			for (int sz = 0; sz < spec.sizeZ(); sz++) {
				int[] turned = Placer.turn(spec, placed.rotation(), sx, sz);
				int x = placed.x() + turned[0], z = placed.z() + turned[1];
				if (x >> 4 != chunk.x() || z >> 4 != chunk.z()) {
					continue;
				}
				int lowest = spec.lowest(sx, sz);
				if (lowest < 0) {
					// A column with nothing in it is left as the ground was.
					continue;
				}
				for (int sy = lowest; sy < spec.sizeY(); sy++) {
					level.setBlock(at.set(x, placed.y() + sy, z), spec.state(sx, sy, sz).rotate(turn), Joins.FLAGS);
					if (spec.joins(sx, sy, sz)) {
						joins.add(at.immutable());
					}
				}
				if (lowest <= 1 && !floats) {
					// Nothing hangs in the air over a slope: its footing goes down to the ground.
					for (int y = placed.y() + lowest - 1, n = 0; n < FOUNDATION && y > level.getMinY(); y--, n++) {
						if (level.getBlockState(at.set(x, y, z)).isSolid()) {
							break;
						}
						level.setBlock(at, fill, Block.UPDATE_CLIENTS);
					}
				}
			}
		}
		// A neighbour in a chunk that is not built yet is read from the spec, so a fence on a chunk line joins up the same.
		for (BlockPos pos : joins) {
			BlockState now = level.getBlockState(pos);
			BlockState joined = Joins.join(now, level, pos, next -> around(level, placed, next));
			if (joined != now) {
				level.setBlock(pos, joined, Joins.FLAGS);
			}
		}
		furnish(level, chunk, placed, turn, seed);
	}

	/** What stands at a spot once the structure is built: its own block from the lowest of a column up, or else the world's. */
	private static BlockState around(WorldGenLevel level, Placed placed, BlockPos pos) {
		StructureSpec spec = placed.spec();
		int dx = pos.getX() - placed.x(), dz = pos.getZ() - placed.z(), sy = pos.getY() - placed.y();
		if (dx >= 0 && dz >= 0 && dx < placed.width() && dz < placed.depth() && sy >= 0 && sy < spec.sizeY()) {
			int[] cell = Placer.unturn(spec, placed.rotation(), dx, dz);
			int lowest = spec.lowest(cell[0], cell[1]);
			if (lowest >= 0 && sy >= lowest) {
				return spec.state(cell[0], sy, cell[1]).rotate(Placer.rotation(placed.rotation()));
			}
		}
		return level.getBlockState(pos);
	}

	private static boolean in(ChunkPos chunk, BlockPos pos) {
		return pos.getX() >> 4 == chunk.x() && pos.getZ() >> 4 == chunk.z();
	}

	private static void furnish(WorldGenLevel level, ChunkPos chunk, Placed placed, Rotation turn, long seed) {
		StructureSpec spec = placed.spec();
		RandomSource random = RandomSource.create(Noise.hash(seed, placed.x(), placed.z(), chunk.x() * 31L + chunk.z()));
		for (StructureSpec.LootMarker marker : spec.loot()) {
			BlockPos pos = placed.at(marker.x(), marker.y(), marker.z());
			if (!in(chunk, pos)) {
				continue;
			}
			Direction facing = facing(marker.facing(), turn);
			level.setBlock(pos, marker.kind().equals("barrel") ? Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, facing)
				: Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing), Block.UPDATE_CLIENTS);
			if (level.getBlockEntity(pos) instanceof Container container) {
				SiteLoot.fill(container, spec.id(), marker.table(), random);
			}
		}
		for (StructureSpec.NoteMarker note : spec.notes()) {
			BlockPos pos = placed.at(note.x(), note.y(), note.z());
			if (!in(chunk, pos)) {
				continue;
			}
			level.setBlock(pos, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, facing(note.facing(), turn)).setValue(LecternBlock.HAS_BOOK, true), Block.UPDATE_CLIENTS);
			if (level.getBlockEntity(pos) instanceof LecternBlockEntity lectern) {
				lectern.setBook(book(note.title(), note.pages()));
			}
		}
		for (StructureSpec.StandMarker marker : spec.stands()) {
			BlockPos pos = placed.at(marker.x(), marker.y(), marker.z());
			if (!in(chunk, pos)) {
				continue;
			}
			ArmorStand stand = new ArmorStand(EntityTypes.ARMOR_STAND, level.getLevel());
			stand.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			stand.setYRot(marker.yaw() + 90 * placed.rotation());
			stand.setPermanentlyInvulnerable(true);
			stand.setShowArms(true);
			stand.setNoBasePlate(true);
			// Stands go up bare: the copy kept the frame and forgot what hung on it. Its armour is made from what is dug here.
			level.addFreshEntity(stand);
		}
	}

	private static Direction facing(String name, Rotation turn) {
		Direction named = Direction.byName(name);
		return turn.rotate(named == null || !named.getAxis().isHorizontal() ? Direction.NORTH : named);
	}

	static ItemStack book(String title, List<String> pages) {
		ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
		List<Filterable<Component>> text = pages.stream().map(page -> Filterable.passThrough((Component) Component.literal(page))).toList();
		stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title.length() > 32 ? title.substring(0, 32) : title),
			"unsigned", 0, text, true));
		stack.set(DataComponents.CUSTOM_NAME, Txt.of("&f" + title));
		return stack;
	}
}
