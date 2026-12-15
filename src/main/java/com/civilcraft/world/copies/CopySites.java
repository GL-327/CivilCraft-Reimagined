package com.civilcraft.world.copies;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.CustomItems;
import com.civilcraft.world.copies.land.Land;
import com.civilcraft.world.copies.land.Noise;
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
import net.minecraft.world.entity.EquipmentSlot;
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
	private static final int BOSS_NEAREST = 1_000;
	private static final int BOSS_FURTHEST = 1_700;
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
	private final @Nullable Placed bossPlace;

	CopySites(Copy copy, Land land, long seed, Biomes biomes) {
		this.copy = copy;
		this.land = land;
		this.seed = seed;
		this.arrival = chooseArrival(biomes);
		this.bossPlace = chooseBossPlace();
	}

	public BlockPos arrival() {
		return arrival;
	}

	public @Nullable Placed bossPlace() {
		return bossPlace;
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

	private @Nullable Placed chooseBossPlace() {
		StructureSpec spec = copy.bossPlace().isEmpty() ? null : StructureSpec.load(copy.bossPlace());
		if (spec == null) {
			return null;
		}
		double turn = Noise.unit(Noise.hash(seed, 77, 3)) * Math.PI * 2;
		int bestX = 0, bestZ = 0;
		double bestScore = Double.MAX_VALUE;
		for (int i = 0; i < 48; i++) {
			double angle = turn + (i % 12 - 6) * 0.12, far = BOSS_NEAREST + (BOSS_FURTHEST - BOSS_NEAREST) * (i / 12) / 3.0;
			int x = arrival.getX() + (int) (Math.cos(angle) * far), z = arrival.getZ() + (int) (Math.sin(angle) * far);
			double score = steep(x, z, Math.max(spec.sizeX(), spec.sizeZ()) / 2) + (land.surface(x, z) <= land.seaLevel() ? 60 : 0);
			if (score < bestScore) {
				bestScore = score;
				bestX = x;
				bestZ = z;
			}
		}
		int rotation = (int) (Noise.unit(Noise.hash(seed, 78, 3)) * 4);
		return place("boss", copy.name, spec, bestX, bestZ, rotation, copy.bossSink(), List.of());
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
			if (best >= 100 || close(bestX, bestZ, arrival.getX(), arrival.getZ(), CLEAR)
				|| bossPlace != null && close(bestX, bestZ, bossPlace.middleX(), bossPlace.middleZ(), CLEAR + 60)) {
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
		if (bossPlace != null) {
			found.add(bossPlace);
		}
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
		for (int sx = 0; sx < spec.sizeX(); sx++) {
			for (int sz = 0; sz < spec.sizeZ(); sz++) {
				int[] turned = Placer.turn(spec, placed.rotation(), sx, sz);
				int x = placed.x() + turned[0], z = placed.z() + turned[1];
				if (x >> 4 != chunk.x() || z >> 4 != chunk.z()) {
					continue;
				}
				int lowest = -1, highest = -1;
				for (int sy = 0; sy < spec.sizeY(); sy++) {
					if (!spec.state(sx, sy, sz).isAir()) {
						lowest = lowest < 0 ? sy : lowest;
						highest = sy;
					}
				}
				if (highest < 0) {
					// A column with nothing in it is left as the ground was.
					continue;
				}
				for (int sy = lowest; sy < spec.sizeY(); sy++) {
					level.setBlock(at.set(x, placed.y() + sy, z), spec.state(sx, sy, sz).rotate(turn), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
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
		furnish(level, chunk, placed, turn, seed);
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
			String set = marker.look().equals("plate") || marker.look().equals("ash") ? "division" : marker.look();
			wear(stand, EquipmentSlot.HEAD, set + "_helmet");
			wear(stand, EquipmentSlot.CHEST, set + "_chestplate");
			wear(stand, EquipmentSlot.LEGS, set + "_leggings");
			wear(stand, EquipmentSlot.FEET, set + "_boots");
			level.addFreshEntity(stand);
		}
	}

	private static Direction facing(String name, Rotation turn) {
		Direction named = Direction.byName(name);
		return turn.rotate(named == null || !named.getAxis().isHorizontal() ? Direction.NORTH : named);
	}

	private static void wear(ArmorStand stand, EquipmentSlot slot, String item) {
		if (CustomItems.get(item) != null) {
			stand.setItemSlot(slot, CustomItems.stack(item, 1));
		}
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
