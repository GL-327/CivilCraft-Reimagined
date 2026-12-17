package com.civilcraft.world.structure;

import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.civilcraft.settlement.scan.Claim;
import com.civilcraft.world.capitol.Capitol;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.tunnel.Tunnel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Rotations;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ARGB;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Checks a place and puts a spec there, and puts the ground back. Spec y 0 is the ground course: it takes the place of the
 * top block of the ground and y 1 is the first layer above it. The structure stands level on the highest ground under it
 * and what it leaves hanging is filled down with its own blocks.
 */
public final class Placer {
	/** The ground under one site may differ by this many blocks. */
	static final int MAX_SLOPE = 3;
	/** The most blocks of fill under a column, so nothing floats on a slope. */
	static final int FILL_DEPTH = 6;
	/** Layers of a spec that count as the lowest for filling down. */
	static final int LOW_LAYERS = 3;
	/** Writes in one tick. A site with more is spread over ticks. */
	static final int BATCH = 4000;
	static final int CAPITOL_CLEARANCE = 200;
	static final int CLAIM_CLEARANCE = 96;
	static final int SITE_SPACING = 300;
	static final int PLAYER_SPACE = 48;
	/** Copy worlds copy the ground round the Capitol, so the tunnel mouth is kept clear as thin spots do. */
	static final int COPY_TUNNEL_CLEARANCE = 64;
	static final String TAG = "cc_site";
	private static final int NO_GROUND = Integer.MIN_VALUE;
	private static final int FLUID = Integer.MIN_VALUE + 1;

	/** Where a spec will go: its corner, its ground course height and the ground height of each column. */
	record Plan(StructureSpec spec, ServerLevel level, int rotation, int x, int z, int base, int width, int depth, int[] ground) {
		int centreX() {
			return x + width / 2;
		}

		int centreZ() {
			return z + depth / 2;
		}
	}

	/** Either a plan or the reason there is not one. */
	record Check(@Nullable Plan plan, @Nullable String refusal) {
	}

	/** Work that goes on over ticks. */
	interface Work {
		/** Does up to {@code budget} writes. True when finished. */
		boolean step(int budget);
	}

	private Placer() {
	}

	public static int width(StructureSpec spec, int rotation) {
		return (rotation & 1) == 0 ? spec.sizeX() : spec.sizeZ();
	}

	public static int depth(StructureSpec spec, int rotation) {
		return (rotation & 1) == 0 ? spec.sizeZ() : spec.sizeX();
	}

	/**
	 * Where a spec column lands inside the footprint after {@code rotation} quarter turns clockwise. It turns the same way
	 * as {@link #rotation}, so a stair keeps facing the cell it faced in the spec.
	 */
	public static int[] turn(StructureSpec spec, int rotation, int x, int z) {
		return turn(spec.sizeX(), spec.sizeZ(), rotation, x, z);
	}

	static int[] turn(int sizeX, int sizeZ, int rotation, int x, int z) {
		return switch (rotation & 3) {
			case 1 -> new int[] {sizeZ - 1 - z, x};
			case 2 -> new int[] {sizeX - 1 - x, sizeZ - 1 - z};
			case 3 -> new int[] {z, sizeX - 1 - x};
			default -> new int[] {x, z};
		};
	}

	/** The spec column that lands at ({@code x}, {@code z}) inside the footprint: {@link #turn} the other way. */
	public static int[] unturn(StructureSpec spec, int rotation, int x, int z) {
		return unturn(spec.sizeX(), spec.sizeZ(), rotation, x, z);
	}

	static int[] unturn(int sizeX, int sizeZ, int rotation, int x, int z) {
		return switch (rotation & 3) {
			case 1 -> new int[] {z, sizeZ - 1 - x};
			case 2 -> new int[] {sizeX - 1 - x, sizeZ - 1 - z};
			case 3 -> new int[] {sizeX - 1 - z, x};
			default -> new int[] {x, z};
		};
	}

	public static Rotation rotation(int rotation) {
		return Rotation.values()[rotation & 3];
	}

	// ------------------------------------------------------------------ checking

	/**
	 * Whether {@code spec} may stand with its middle at ({@code cx}, {@code cz}). A {@code wild} check is the scheduler's:
	 * it also wants nobody close by. Every other rule applies to both.
	 */
	static Check check(ServerLevel level, StructureSpec spec, int rotation, int cx, int cz, boolean wild) {
		return check(level, spec, rotation, cx, cz, wild, false);
	}

	/**
	 * A world boss's arena: it goes where the fight is, so the rules that only suit a random site are dropped (spacing between
	 * sites, nobody close by, the flat ground) and the ones that protect builds are kept. Slopes up to the fill depth are
	 * filled, and it may not overlap another site.
	 */
	static Check checkArena(ServerLevel level, StructureSpec spec, int rotation, int cx, int cz) {
		return check(level, spec, rotation, cx, cz, false, true);
	}

	private static Check check(ServerLevel level, StructureSpec spec, int rotation, int cx, int cz, boolean wild, boolean arena) {
		int width = width(spec, rotation);
		int depth = depth(spec, rotation);
		int x = cx - width / 2;
		int z = cz - depth / 2;
		for (int chunkX = x >> 4; chunkX <= (x + width - 1) >> 4; chunkX++) {
			for (int chunkZ = z >> 4; chunkZ <= (z + depth - 1) >> 4; chunkZ++) {
				if (level.getChunkSource().getChunkNow(chunkX, chunkZ) == null) {
					return refuse("The ground under it is not loaded.");
				}
			}
		}
		if (!level.getWorldBorder().isWithinBounds(x, z) || !level.getWorldBorder().isWithinBounds(x + width - 1, z + depth - 1)) {
			return refuse("It would cross the world border.");
		}
		double half = Math.hypot(width, depth) / 2;
		BlockPos capitol = Capitol.center();
		double fromCapitol = Math.hypot(cx - capitol.getX(), cz - capitol.getZ());
		if (Tunnel.isCopy(level)) {
			if (fromCapitol < COPY_TUNNEL_CLEARANCE + half) {
				return refuse("Too close to the tunnel mouth.");
			}
		} else if (fromCapitol - Capitol.radius() - half < CAPITOL_CLEARANCE) {
			return refuse("Too close to the Capitol.");
		}
		for (Settlement settlement : Settlements.all()) {
			if (settlement.dimension.equals(level.dimension())) {
				Claim claim = settlement.claim();
				if (Math.hypot(cx - claim.x(), cz - claim.z()) - claim.radius() - half < CLAIM_CLEARANCE) {
					return refuse("Too close to a settlement.");
				}
			}
		}
		int[] ground = new int[width * depth];
		int low = Integer.MAX_VALUE;
		int high = Integer.MIN_VALUE;
		for (int dx = 0; dx < width; dx++) {
			for (int dz = 0; dz < depth; dz++) {
				int y = ground(level, x + dx, z + dz);
				if (y == FLUID) {
					return refuse("There is water or lava at the surface.");
				}
				if (y == NO_GROUND) {
					return refuse("There is no ground under it.");
				}
				ground[dx * depth + dz] = y;
				low = Math.min(low, y);
				high = Math.max(high, y);
			}
		}
		if (high - low > (arena ? FILL_DEPTH - 1 : MAX_SLOPE)) {
			return refuse("The ground is too uneven.");
		}
		int minY = Math.max(level.getMinY(), high - FILL_DEPTH);
		int maxY = Math.min(level.getMinY() + level.getHeight() - 1, high + spec.sizeY() - 1);
		if (high + spec.sizeY() - 1 > maxY) {
			return refuse("It would stand above the top of the world.");
		}
		if (hasBlockEntity(level, x, z, width, depth, minY, maxY)) {
			return refuse("Something is already built there.");
		}
		BlockPos middle = new BlockPos(cx, high + 1, cz);
		if (!Protection.allowsExplosion(level, middle) || !Protection.allowsSpawn(level, middle)) {
			return refuse("The ground there is protected.");
		}
		for (PlacedSite other : Structures.sites()) {
			if (other.dimension.equals(Structures.key(level)) && arena && Math.hypot(cx - other.centreX(), cz - other.centreZ()) < Math.max(width, depth)) {
				return refuse("Another site is in the way.");
			}
			if (other.dimension.equals(Structures.key(level)) && !arena && Math.hypot(cx - other.centreX(), cz - other.centreZ()) < SITE_SPACING) {
				return refuse("Another site is within " + SITE_SPACING + " blocks.");
			}
		}
		if (wild) {
			for (ServerPlayer player : level.players()) {
				if (!player.isSpectator() && Math.hypot(player.getX() - cx, player.getZ() - cz) < PLAYER_SPACE) {
					return refuse("Someone is close by.");
				}
			}
		}
		return new Check(new Plan(spec, level, rotation & 3, x, z, high, width, depth, ground), null);
	}

	private static Check refuse(String why) {
		return new Check(null, why);
	}

	/** The top of the ground at a column: below any tree, or {@code FLUID} or {@code NO_GROUND}. */
	private static int ground(ServerLevel level, int x, int z) {
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int steps = 0; steps < 48 && y > level.getMinY(); steps++, y--) {
			BlockState state = level.getBlockState(pos.set(x, y, z));
			if (!state.getFluidState().isEmpty()) {
				return FLUID;
			}
			if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || !state.isSolid()) {
				continue;
			}
			return y;
		}
		return NO_GROUND;
	}

	private static boolean hasBlockEntity(ServerLevel level, int x, int z, int width, int depth, int minY, int maxY) {
		for (int chunkX = x >> 4; chunkX <= (x + width - 1) >> 4; chunkX++) {
			for (int chunkZ = z >> 4; chunkZ <= (z + depth - 1) >> 4; chunkZ++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
				if (chunk == null) {
					continue;
				}
				for (BlockPos at : chunk.getBlockEntities().keySet()) {
					if (at.getX() >= x && at.getX() < x + width && at.getZ() >= z && at.getZ() < z + depth && at.getY() >= minY && at.getY() <= maxY) {
						return true;
					}
				}
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ placing

	/**
	 * Saves what is there, starts the writes and records the site. The record is stored at once, so a site cut short by a
	 * stop can still be put back. When {@code now} is set, or the site is small, everything is done before this returns.
	 */
	static PlacedSite place(Plan plan, boolean now, @Nullable Runnable whenDone) {
		ServerLevel level = plan.level();
		StructureSpec spec = plan.spec();
		PlacedSite site = new PlacedSite();
		site.id = java.util.UUID.randomUUID().toString();
		site.spec = spec.id();
		site.dimension = Structures.key(level);
		site.x = plan.x();
		site.y = plan.base();
		site.z = plan.z();
		site.rotation = plan.rotation();
		site.width = plan.width();
		site.depth = plan.depth();
		site.minY = Math.max(level.getMinY(), plan.base() - FILL_DEPTH);
		site.maxY = Math.min(level.getMinY() + level.getHeight() - 1, plan.base() + spec.sizeY() - 1);
		site.placedTick = level.getGameTime();
		snapshot(level, site);
		Structures.add(site);

		List<BlockPos> positions = new ArrayList<>();
		List<BlockState> states = new ArrayList<>();
		List<BlockPos> joins = new ArrayList<>();
		writes(plan, positions, states, joins);
		Work work = new Work() {
			private int next;
			private boolean markers;

			@Override
			public boolean step(int budget) {
				int end = Math.min(positions.size(), next + budget);
				// Written as the spec has them: a neighbour update would undo joins it spells out and pop what is not held up yet.
				for (; next < end; next++) {
					level.setBlock(positions.get(next), states.get(next), Joins.FLAGS);
				}
				if (next < positions.size()) {
					return false;
				}
				if (!markers) {
					markers = true;
					Joins.settle(level, joins);
					furnish(plan, site);
					Structures.save();
					if (whenDone != null) {
						whenDone.run();
					}
				}
				return true;
			}
		};
		if (now || positions.size() <= BATCH) {
			work.step(Integer.MAX_VALUE);
		} else {
			Structures.queue(work);
		}
		return site;
	}

	/**
	 * Every block to write, with the fill under the low layers. Air above the ground course clears what stood there. The
	 * blocks that take their joins from their neighbours go in {@code joins} too.
	 */
	private static void writes(Plan plan, List<BlockPos> positions, List<BlockState> states, List<BlockPos> joins) {
		StructureSpec spec = plan.spec();
		ServerLevel level = plan.level();
		Rotation turn = rotation(plan.rotation());
		for (int y = 0; y < spec.sizeY(); y++) {
			for (int x = 0; x < spec.sizeX(); x++) {
				for (int z = 0; z < spec.sizeZ(); z++) {
					BlockState state = spec.state(x, y, z);
					int[] at = turn(spec, plan.rotation(), x, z);
					BlockPos pos = new BlockPos(plan.x() + at[0], plan.base() + y, plan.z() + at[1]);
					if (state.isAir()) {
						if (y > 0 && !level.getBlockState(pos).isAir()) {
							positions.add(pos);
							states.add(state);
						}
						continue;
					}
					positions.add(pos);
					states.add(state.rotate(turn));
					if (spec.joins(x, y, z)) {
						joins.add(pos);
					}
				}
			}
		}
		for (int x = 0; x < spec.sizeX(); x++) {
			for (int z = 0; z < spec.sizeZ(); z++) {
				for (int y = 0; y < Math.min(LOW_LAYERS, spec.sizeY()); y++) {
					BlockState state = spec.state(x, y, z);
					if (state.isAir() || !state.isSolid()) {
						continue;
					}
					int[] at = turn(spec, plan.rotation(), x, z);
					int ground = plan.ground()[at[0] * plan.depth() + at[1]];
					int top = plan.base() + y - 1;
					for (int fill = top; fill > ground && fill >= top - FILL_DEPTH + 1; fill--) {
						positions.add(new BlockPos(plan.x() + at[0], fill, plan.z() + at[1]));
						states.add(state.rotate(turn));
						if (spec.joins(x, y, z)) {
							joins.add(positions.getLast());
						}
					}
					break;
				}
			}
		}
	}

	/** Chests and barrels with their loot, and the armour stands. */
	private static void furnish(Plan plan, PlacedSite site) {
		ServerLevel level = plan.level();
		StructureSpec spec = plan.spec();
		Rotation turn = rotation(plan.rotation());
		for (StructureSpec.LootMarker marker : spec.loot()) {
			int[] at = turn(spec, plan.rotation(), marker.x(), marker.z());
			BlockPos pos = new BlockPos(plan.x() + at[0], plan.base() + marker.y(), plan.z() + at[1]);
			Direction named = Direction.byName(marker.facing());
			Direction facing = turn.rotate(named == null ? Direction.NORTH : named);
			BlockState state = marker.kind().equals("barrel") ? Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, facing)
				: Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing.getAxis().isHorizontal() ? facing : Direction.NORTH);
			level.setBlock(pos, state, Block.UPDATE_CLIENTS);
			BlockEntity entity = level.getBlockEntity(pos);
			if (entity instanceof Container container) {
				SiteLoot.fill(container, spec.id(), marker.table(), level.getRandom());
				entity.setChanged();
			}
			site.containers.add(pos.asLong());
		}
		for (StructureSpec.StandMarker marker : spec.stands()) {
			int[] at = turn(spec, plan.rotation(), marker.x(), marker.z());
			ArmorStand stand = new ArmorStand(EntityTypes.ARMOR_STAND, level);
			stand.setPos(plan.x() + at[0] + 0.5, plan.base() + marker.y(), plan.z() + at[1] + 0.5);
			stand.setYRot(marker.yaw() + 90 * plan.rotation());
			stand.setNoGravity(true);
			stand.setPermanentlyInvulnerable(true);
			stand.setShowArms(true);
			stand.setNoBasePlate(true);
			stand.addTag(TAG);
			stand.addTag(TAG + "_" + site.id);
			dress(stand, marker.look());
			if (level.addFreshEntity(stand)) {
				site.stands.add(stand.getUUID().toString());
			}
		}
	}

	private static void dress(ArmorStand stand, String look) {
		if (look.equals("plate")) {
			stand.setItemSlot(EquipmentSlot.HEAD, com.civilcraft.items.CustomItems.stack("division_helmet", 1));
			stand.setItemSlot(EquipmentSlot.CHEST, com.civilcraft.items.CustomItems.stack("division_chestplate", 1));
			stand.setItemSlot(EquipmentSlot.LEGS, com.civilcraft.items.CustomItems.stack("division_leggings", 1));
			stand.setItemSlot(EquipmentSlot.FEET, com.civilcraft.items.CustomItems.stack("division_boots", 1));
			return;
		}
		stand.setItemSlot(EquipmentSlot.HEAD, grey(Items.LEATHER_HELMET));
		stand.setItemSlot(EquipmentSlot.CHEST, grey(Items.LEATHER_CHESTPLATE));
		stand.setItemSlot(EquipmentSlot.LEGS, grey(Items.LEATHER_LEGGINGS));
		stand.setItemSlot(EquipmentSlot.FEET, grey(Items.LEATHER_BOOTS));
		// Caught mid-stride: one arm forward, the other back, the legs the other way round.
		stand.setRightArmPose(new Rotations(-40, 0, 0));
		stand.setLeftArmPose(new Rotations(30, 0, 0));
		stand.setRightLegPose(new Rotations(25, 0, 0));
		stand.setLeftLegPose(new Rotations(-20, 0, 0));
		stand.setHeadPose(new Rotations(8, 0, 0));
	}

	private static ItemStack grey(net.minecraft.world.item.Item item) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.DYED_COLOR, new DyedItemColor(ARGB.opaque(0x6E6E6E)));
		return stack;
	}

	// ------------------------------------------------------------------ putting back

	private static void snapshot(ServerLevel level, PlacedSite site) {
		Map<String, Integer> index = new HashMap<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int last = -1;
		int run = 0;
		for (int y = site.minY; y <= site.maxY; y++) {
			for (int dz = 0; dz < site.depth; dz++) {
				for (int dx = 0; dx < site.width; dx++) {
					String text = BlockStateParser.serialize(level.getBlockState(pos.set(site.x + dx, y, site.z + dz)));
					Integer at = index.get(text);
					if (at == null) {
						at = site.palette.size();
						site.palette.add(text);
						index.put(text, at);
					}
					if (at == last) {
						run++;
					} else {
						if (run > 0) {
							site.runs.add(last);
							site.runs.add(run);
						}
						last = at;
						run = 1;
					}
				}
			}
		}
		if (run > 0) {
			site.runs.add(last);
			site.runs.add(run);
		}
	}

	/** Puts the ground back as it was and removes the containers and stands. Finishes before it returns when {@code now} is set. */
	static void restore(ServerLevel level, PlacedSite site, boolean now) {
		AABB box = new AABB(site.x, site.minY, site.z, site.x + site.width, site.maxY + 1, site.z + site.depth);
		for (int chunkX = site.x >> 4; chunkX <= (site.x + site.width - 1) >> 4; chunkX++) {
			for (int chunkZ = site.z >> 4; chunkZ <= (site.z + site.depth - 1) >> 4; chunkZ++) {
				level.getChunk(chunkX, chunkZ);
			}
		}
		for (ArmorStand stand : level.getEntitiesOfClass(ArmorStand.class, box, each -> each.entityTags().contains(TAG + "_" + site.id))) {
			stand.discard();
		}
		List<BlockState> palette = new ArrayList<>();
		for (String text : site.palette) {
			palette.add(StructureSpec.block(text));
		}
		int volume = site.width * site.depth * (site.maxY - site.minY + 1);
		int[] saved = new int[volume];
		int fill = 0;
		for (int i = 0; i + 1 < site.runs.size(); i += 2) {
			for (int k = 0; k < site.runs.get(i + 1) && fill < volume; k++) {
				saved[fill++] = site.runs.get(i);
			}
		}
		Work work = new Work() {
			private int next;

			@Override
			public boolean step(int budget) {
				BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
				int end = Math.min(volume, next + Math.max(budget, 1));
				for (; next < end; next++) {
					int layer = site.width * site.depth;
					int y = site.minY + next / layer;
					int dz = next % layer / site.width;
					int dx = next % site.width;
					BlockState want = palette.get(saved[next]);
					pos.set(site.x + dx, y, site.z + dz);
					if (level.getBlockState(pos) != want) {
						level.setBlock(pos, want, Block.UPDATE_CLIENTS);
					}
				}
				if (next < volume) {
					return false;
				}
				Structures.remove(site);
				return true;
			}
		};
		if (now || volume <= BATCH) {
			work.step(Integer.MAX_VALUE);
		} else {
			Structures.queue(work);
		}
	}
}
