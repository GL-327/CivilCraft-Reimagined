package com.civilcraft.automation.drill;

import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.text.Txt;
import com.civilcraft.gather.GatherBlocks;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.CustomItems;
import com.civilcraft.vfx.Clickable;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import com.civilcraft.world.ore.VoidOre;
import com.civilcraft.world.ore.VoidOres;
import com.civilcraft.world.protect.Protection;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import com.civilcraft.vfx.Billboard;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Laser Drill: a machine placed on the ground that takes one HPEBM as its beam and bores a straight tunnel in the way it
 * faces. It cuts block by block at a steady rate, takes every ore in the bore and every ore touching its walls into its own
 * store, and stops, saying why, whenever the way ahead is not its to take. The rules live in the plain classes beside this one;
 * this class asks the world the questions they need.
 *
 * <p>A drill runs while its owner is online, because every block it cuts is checked against what the owner may break.
 */
public final class LaserDrills {
	public static final String ITEM = "laser_drill";
	/** Kept as a constant: a Laser Drill is placed by players, so the Capitol kit has no anchor for it. */
	private static final String STATION = ITEM;
	static final int OUT_SLOTS = 27;
	/** Cells passed over in one tick when they are empty, so a long open stretch cannot stall the server. */
	private static final int SKIPS_PER_TICK = 256;
	/** Work saved up while the block budget was spent is capped at this many seconds of cutting. */
	private static final double BANK_SECONDS = 1.5;

	/** One placed drill, saved as it is. */
	public static final class Rec {
		public String id;
		public UUID owner;
		public String dimension;
		public int x, y, z;
		public boolean on;
		public boolean keepStone;
		/** The beam item as text, or empty. */
		public String beam = "";
		public Hold fuel = new Hold(HoldContainer.FUEL_SLOTS);
		public Hold out = new Hold(OUT_SLOTS);
		public Power.State power = new Power.State();
		/** Slices finished and cells done in the one being cut. */
		public int depth;
		public int cell;
		/** The slice whose walls are being checked for ore, or 0, and how far through them. */
		public int wallDepth;
		public int wallCursor;
		public double work;
		public String shape = "";
		public String stop = Stop.OFF.name();
		public transient int soundGap;

		BlockPos pos() {
			return new BlockPos(x, y, z);
		}

		public Stop stop() {
			try {
				return Stop.valueOf(stop);
			} catch (IllegalArgumentException e) {
				return Stop.OFF;
			}
		}
	}

	static final class StoreData {
		List<Rec> drills = new ArrayList<>();
	}

	private static final JsonStore<StoreData> STORE = JsonStore.open("laser_drills.json", StoreData.class, StoreData::new);
	private static StationType stationType;

	private LaserDrills() {
	}

	public static void init() {
		stationType = StationTypes.register(StationType.of(STATION, "&bLaser Drill")
			.block(Blocks.BARRIER)
			.prompt("Open the drill")
			.dress(LaserDrills::dress)
			.onUse(LaserDrills::useDrill)
			.onPickUp(LaserDrills::pickUp));
		UseBlockCallback.EVENT.register(LaserDrills::place);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(1, LaserDrills::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> Stacks.clear());
	}

	private static void useDrill(ServerPlayer player, Station station) {
		Rec rec = byStation(station);
		if (rec == null) {
			Txt.actionBar(player, "&cThis drill is empty.");
		} else if (!player.getUUID().equals(rec.owner)) {
			Txt.actionBar(player, "&cThis drill belongs to another player.");
		} else {
			new DrillMenu(player, rec).open();
		}
	}

	static void changed() {
		STORE.markDirty();
	}

	static @Nullable Rec byId(@Nullable String id) {
		if (id != null) {
			for (Rec rec : STORE.get().drills) {
				if (id.equals(rec.id)) {
					return rec;
				}
			}
		}
		return null;
	}

	private static @Nullable Rec byStation(Station station) {
		return byId(station.get("drill"));
	}

	// ---------------------------------------------------------------- placing and picking up

	private static InteractionResult place(net.minecraft.world.entity.player.Player player, Level level, InteractionHand hand,
		net.minecraft.world.phys.BlockHitResult hit) {
		if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl) || hand != InteractionHand.MAIN_HAND || sp.isSpectator()) {
			return InteractionResult.PASS;
		}
		if (!ITEM.equals(CustomItems.idOf(sp.getMainHandItem()))) {
			return InteractionResult.PASS;
		}
		if (!Config.get().laserDrill) {
			Txt.actionBar(sp, "&cLaser Drills are switched off on this server.");
			return InteractionResult.SUCCESS;
		}
		BlockState clicked = sl.getBlockState(hit.getBlockPos());
		BlockPos target = clicked.canBeReplaced() ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
		if (!sl.getBlockState(target).canBeReplaced() || Stations.at(sl, target) != null) {
			Txt.actionBar(sp, "&cNo room to place a drill there.");
			return InteractionResult.SUCCESS;
		}
		if (!Protection.allow(sp, Protection.Action.PLACE, target)) {
			return InteractionResult.SUCCESS;
		}
		int cap = Config.get().drillsPerPlayer;
		long owned = STORE.get().drills.stream().filter(d -> sp.getUUID().equals(d.owner)).count();
		if (owned >= cap) {
			Txt.actionBar(sp, "&cDrill cap reached (" + owned + "/" + cap + ")!");
			return InteractionResult.SUCCESS;
		}
		Rec rec = new Rec();
		rec.id = UUID.randomUUID().toString().substring(0, 8);
		rec.owner = sp.getUUID();
		rec.dimension = sl.dimension().identifier().toString();
		rec.x = target.getX();
		rec.y = target.getY();
		rec.z = target.getZ();
		Station station = Stations.place(stationType, sl, target, sp.getDirection(), sp.getUUID());
		if (station == null) {
			Txt.actionBar(sp, "&cNo room to place a drill there.");
			return InteractionResult.SUCCESS;
		}
		sp.getMainHandItem().shrink(1);
		STORE.get().drills.add(rec);
		STORE.markDirty();
		station.put("drill", rec.id);
		Sfx.play(sl, Vec3.atCenterOf(target), SoundEvents.PLAYER_LEVELUP, 0.8f, 0.7f);
		Txt.send(sp, "&bPlaced a Laser Drill (" + (owned + 1) + "/" + cap + "). Right-click it, put an HPEBM in the mount and switch it on.");
		return InteractionResult.SUCCESS;
	}

	/** Everything a drill holds goes to the player once: the record is taken out of the store before anything is handed over. */
	private static void pickUp(ServerPlayer player, Station station) {
		Rec rec = byStation(station);
		if (rec == null) {
			return;
		}
		STORE.get().drills.remove(rec);
		STORE.markDirty();
		Gathering.give(player, CustomItems.stack(ITEM, 1));
		for (ItemStack stack : contents(rec)) {
			Gathering.give(player, stack);
		}
		Txt.send(player, "&aPicked up your Laser Drill.");
	}

	/** Every item in a drill, split into stacks. Empties the drill. */
	static List<ItemStack> contents(Rec rec) {
		List<ItemStack> out = new ArrayList<>();
		if (!rec.beam.isEmpty()) {
			out.add(Stacks.of(rec.beam, 1));
			rec.beam = "";
		}
		for (Hold hold : new Hold[] {rec.fuel, rec.out}) {
			for (int slot = 0; slot < hold.size(); slot++) {
				String key = hold.key(slot);
				int count = hold.take(slot, Integer.MAX_VALUE);
				if (key != null && count > 0) {
					out.add(Stacks.of(key, count));
				}
			}
		}
		out.removeIf(ItemStack::isEmpty);
		return out;
	}

	/** A record whose station is gone, removed by an admin or by the world: its contents are put on the ground once. */
	private static void orphan(Rec rec, ServerLevel level) {
		STORE.get().drills.remove(rec);
		STORE.markDirty();
		Vec3 at = Vec3.atCenterOf(rec.pos());
		for (ItemStack stack : contents(rec)) {
			net.minecraft.world.entity.item.ItemEntity entity = new net.minecraft.world.entity.item.ItemEntity(level, at.x, at.y, at.z, stack);
			level.addFreshEntity(entity);
		}
	}

	// ---------------------------------------------------------------- how it looks

	private static void dress(com.civilcraft.vfx.Scene host, Station station) {
		float turn = 180f - station.facing.toYRot();
		host.add(Displays.item(CustomItems.stack(ITEM, 1), Xf.identity().rotY(turn).move(0, -0.5, 0)), 0, 0, 0);
		Vec3 front = new Vec3(station.facing.getStepX(), 0, station.facing.getStepZ());
		ItemDisplayElement beam = host.add(Displays.item(ItemStack.EMPTY, Xf.identity().scale(0.5f).move(front.x * 0.3, -0.2, front.z * 0.3)), 0, 0, 0);
		// The block is a barrier, which cannot be broken to pick the drill up, so a box a little bigger than the block takes the clicks.
		Clickable.attach(host, new Vec3(0, -1.01, 0), 1.02f, 1.02f, (player, attack) -> {
			boolean mine = station.owner != null && station.owner.equals(player.getUUID()) || Perms.isAdmin(player);
			if (!attack) {
				useDrill(player, station);
			} else if (player.isShiftKeyDown() && mine) {
				Stations.pickUp(player, station);
			} else {
				Txt.actionBar(player, mine ? "&7Sneak and hit to pick it up" : "&cThis drill belongs to another player.");
			}
		});
		Billboard label = Dressing.label(host, 1.0, lines(byStation(station)));
		host.every(20, () -> {
			Rec rec = byStation(station);
			label.setLines(lines(rec));
			beam.setItem(rec == null || rec.beam.isEmpty() ? ItemStack.EMPTY : Stacks.of(rec.beam, 1));
		});
	}

	private static List<net.minecraft.network.chat.Component> lines(@Nullable Rec rec) {
		if (rec == null) {
			return List.of(Txt.of("&bLaser Drill"));
		}
		DrillMark mark = DrillMark.of(Stacks.idOf(rec.beam));
		String head = "&b&lLaser Drill" + (mark == null ? "" : " &7Mk" + mark.mark());
		return List.of(Txt.of(head), Txt.of(rec.stop().text));
	}

	// ---------------------------------------------------------------- running

	private static void tick() {
		if (STORE.get().drills.isEmpty()) {
			return;
		}
		int[] budget = {Math.max(1, Config.get().drillBlocksPerTick)};
		for (Rec rec : new ArrayList<>(STORE.get().drills)) {
			try {
				run(rec, budget);
			} catch (RuntimeException e) {
				com.civilcraft.CivilCraft.LOGGER.error("Laser drill {} failed and is switched off", rec.id, e);
				rec.on = false;
				rec.stop = Stop.OFF.name();
				STORE.markDirty();
			}
		}
	}

	private static void run(Rec rec, int[] budget) {
		ServerLevel level = levelOf(rec.dimension);
		if (level == null || !level.hasChunkAt(rec.pos())) {
			return;
		}
		Station station = Stations.at(level, rec.pos());
		if (station == null || !STATION.equals(station.type) || !rec.id.equals(station.get("drill"))) {
			orphan(rec, level);
			return;
		}
		DrillMark mark = DrillMark.of(Stacks.idOf(rec.beam));
		Stop stop;
		ServerPlayer owner = Tasks.server().getPlayerList().getPlayer(rec.owner);
		if (!Config.get().laserDrill) {
			stop = Stop.DISABLED;
		} else if (mark == null) {
			stop = Stop.NO_BEAM;
		} else if (!rec.on) {
			stop = Stop.OFF;
		} else if (owner == null) {
			stop = Stop.OWNER_AWAY;
		} else {
			stop = bore(rec, level, owner, mark, station.facing, budget);
		}
		// A drill that found no power has already had this tick's charge in Power.step.
		if (mark != null && !stop.running() && stop != Stop.NO_POWER) {
			Power.idle(rec.power, mark);
		}
		if (!rec.stop.equals(stop.name())) {
			rec.stop = stop.name();
			STORE.markDirty();
		}
	}

	/** One tick of a drill that is switched on, has a beam and an owner. */
	private static Stop bore(Rec rec, ServerLevel level, ServerPlayer owner, DrillMark mark, Direction face, int[] budget) {
		Bore bore = Bore.of(mark);
		String shape = mark.width() + "x" + mark.height();
		if (!shape.equals(rec.shape)) {
			// A new beam may bore a different shape, so the slice in hand is started again.
			rec.shape = shape;
			rec.cell = 0;
			rec.wallDepth = 0;
			rec.wallCursor = 0;
			rec.work = 0;
		}
		Target target = target(rec, level, owner, mark, bore, face);
		if (target.stop != null) {
			return target.stop;
		}
		Power.Source source = Power.step(rec.power, mark, () -> takeFuel(rec));
		if (source == Power.Source.NONE) {
			return Stop.NO_POWER;
		}
		rec.work = Math.min(rec.work + mark.rate() / 20.0, mark.rate() * BANK_SECONDS);
		while (target.stop == null && budget[0] > 0 && rec.work >= target.cost) {
			Stop failed = cut(rec, level, owner, target);
			if (failed != null) {
				return failed;
			}
			rec.work -= target.cost;
			budget[0]--;
			beamEffects(rec, level, face, target.pos);
			advance(rec, bore, target.wall);
			target = target(rec, level, owner, mark, bore, face);
		}
		return target.stop != null ? target.stop : Stop.RUNNING;
	}

	/** The next block to cut, or the reason there is none. Cells that need nothing done are passed over on the way. */
	private record Target(@Nullable Stop stop, BlockPos pos, BlockState state, double cost, boolean wall) {
		static Target stopped(Stop stop) {
			return new Target(stop, BlockPos.ZERO, Blocks.AIR.defaultBlockState(), 0, false);
		}
	}

	private static Target target(Rec rec, ServerLevel level, ServerPlayer owner, DrillMark mark, Bore bore, Direction face) {
		for (int skips = 0; skips < SKIPS_PER_TICK; skips++) {
			if (rec.wallDepth > 0) {
				List<Bore.Offset> walls = bore.walls(rec.wallDepth);
				if (rec.wallCursor >= walls.size()) {
					rec.wallDepth = 0;
					rec.wallCursor = 0;
					continue;
				}
				BlockPos pos = at(rec, face, walls.get(rec.wallCursor));
				Cut.Cell cell = cell(level, owner, pos);
				BlockState state = cell.loaded() && cell.inWorld() ? level.getBlockState(pos) : Blocks.AIR.defaultBlockState();
				// A wall block is only taken when it is ore and nothing stands against it: otherwise it is left alone.
				if (!isOre(level, pos, state) || !Cut.judge(cell, mark).cut()) {
					rec.wallCursor++;
					continue;
				}
				return new Target(null, pos, state, DrillMark.work(state.getDestroySpeed(level, pos)), true);
			}
			if (rec.depth >= bore.reach()) {
				return Target.stopped(Stop.REACH);
			}
			BlockPos pos = at(rec, face, bore.cell(rec.depth * bore.slice() + rec.cell));
			Cut.Cell cell = cell(level, owner, pos);
			Cut.Verdict verdict = Cut.judge(cell, mark);
			if (verdict.stop() != null) {
				return Target.stopped(verdict.stop());
			}
			if (!verdict.cut()) {
				advance(rec, bore, false);
				continue;
			}
			BlockState state = level.getBlockState(pos);
			return new Target(null, pos, state, DrillMark.work(state.getDestroySpeed(level, pos)), false);
		}
		return Target.stopped(Stop.RUNNING);
	}

	private static void advance(Rec rec, Bore bore, boolean wall) {
		if (wall) {
			rec.wallCursor++;
			return;
		}
		rec.cell++;
		if (rec.cell >= bore.slice()) {
			rec.cell = 0;
			rec.depth++;
			rec.wallDepth = rec.depth;
			rec.wallCursor = 0;
		}
	}

	private static BlockPos at(Rec rec, Direction face, Bore.Offset offset) {
		int[] p = Bore.place(face.getStepX(), face.getStepZ(), rec.x, rec.y, rec.z, offset);
		return new BlockPos(p[0], p[1], p[2]);
	}

	/** The facts the rules need about one cell. */
	private static Cut.Cell cell(ServerLevel level, ServerPlayer owner, BlockPos pos) {
		boolean inWorld = pos.getY() >= level.getMinY() && pos.getY() < level.getMaxY();
		if (!inWorld || !loadedAround(level, pos)) {
			return new Cut.Cell(inWorld, false, true, false, false, false, false, true, 0);
		}
		BlockState state = level.getBlockState(pos);
		boolean liquidBeside = false;
		for (Direction side : Direction.values()) {
			liquidBeside |= !level.getFluidState(pos.relative(side)).isEmpty();
		}
		VoidOre ore = VoidOres.at(level, pos);
		boolean blocked = state.hasBlockEntity() || Stations.at(level, pos) != null;
		boolean allowed = !Protection.evaluate(new Protection.Query(Protection.Action.BREAK, level, pos, owner, null, null)).denied();
		return new Cut.Cell(true, true, state.isAir(), !state.getFluidState().isEmpty(), liquidBeside, blocked,
			state.getDestroySpeed(level, pos) < 0, allowed, ore != null ? ore.tier : VoidOres.tierOf(state));
	}

	/** The block and the six round it are all in loaded chunks, so what is beside it can be known. */
	private static boolean loadedAround(ServerLevel level, BlockPos pos) {
		if (!level.hasChunkAt(pos)) {
			return false;
		}
		for (Direction side : Direction.values()) {
			if (!level.hasChunkAt(pos.relative(side))) {
				return false;
			}
		}
		return true;
	}

	private static boolean isOre(ServerLevel level, BlockPos pos, BlockState state) {
		return VoidOres.at(level, pos) != null || !VoidOres.isSkin(state.getBlock()) && GatherBlocks.isOre(state);
	}

	/** Takes the block. Ore and, when asked, stone go into the store first; if they do not fit nothing is broken. */
	private static @Nullable Stop cut(Rec rec, ServerLevel level, ServerPlayer owner, Target target) {
		BlockPos pos = target.pos;
		VoidOre voidOre = VoidOres.at(level, pos);
		List<Hold.Entry> entries = new ArrayList<>();
		if (voidOre != null || target.wall || isOre(level, pos, target.state) || rec.keepStone) {
			List<ItemStack> drops = voidOre != null ? VoidOres.drops(voidOre, level.getRandom())
				: Block.getDrops(target.state, level, pos, null, owner, ItemStack.EMPTY);
			for (ItemStack drop : drops) {
				if (!drop.isEmpty()) {
					entries.add(new Hold.Entry(Stacks.key(drop), drop.getCount(), drop.getMaxStackSize()));
				}
			}
			if (!rec.out.fitsAll(entries)) {
				return Stop.STORE_FULL;
			}
		}
		level.destroyBlock(pos, false);
		if (voidOre != null) {
			VoidOres.forget(level, pos);
		}
		rec.out.addAll(entries);
		STORE.markDirty();
		return null;
	}

	/** Burns one item of fuel from the first slot that has any, and says how many ticks it lasts. */
	private static int takeFuel(Rec rec) {
		for (int slot = 0; slot < rec.fuel.size(); slot++) {
			int ticks = DrillFuel.burnTicks(Stacks.idOf(rec.fuel.key(slot)));
			if (ticks > 0 && rec.fuel.take(slot, 1) == 1) {
				STORE.markDirty();
				return ticks;
			}
		}
		return 0;
	}

	private static void beamEffects(Rec rec, ServerLevel level, Direction face, BlockPos cut) {
		Vec3 from = Vec3.atCenterOf(rec.pos()).add(face.getStepX() * 0.55, 0.15, face.getStepZ() * 0.55);
		Vec3 to = Vec3.atCenterOf(cut);
		Sfx.line(level, from, to, ParticleTypes.ELECTRIC_SPARK, 0.7);
		Sfx.burst(level, to, ParticleTypes.END_ROD, 2, 0.05);
		if (rec.soundGap-- <= 0) {
			rec.soundGap = 8;
			Sfx.play(level, from, SoundEvents.BEACON_AMBIENT, 0.5f, 1.6f);
		}
	}

	private static @Nullable ServerLevel levelOf(String dimension) {
		Identifier id = Identifier.tryParse(dimension);
		return id == null ? null : Tasks.server().getLevel(ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, id));
	}
}
