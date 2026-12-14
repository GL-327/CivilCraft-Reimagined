package com.civilcraft.world.boss;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.slayer.Body;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
import com.civilcraft.world.miscopy.Miscopies;
import com.civilcraft.world.structure.Arenas;
import com.civilcraft.world.structure.StructureSpec;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Benchmark: a survey pillar that does not walk, on the middle plot of the Levelling Ground. Every plot of the grid
 * stands sunk, level or raised and the pillar shows one of the three as its datum. A fighter on a plot at the datum hurts it
 * in full and anyone else does a quarter, so the fight is read from the ground. Each phase condemns one quarter of the grid.
 */
final class Benchmark extends ArenaFight {
	static final double RAW_PER_PERCENT = 40;
	static final MoveSpec LEVEL = new MoveSpec("Level", 60, 45, 16);
	static final MoveSpec RESURVEY = new MoveSpec("Re-survey", 40, 0, 20);
	static final MoveSpec CHAIN = new MoveSpec("Chain", 30, 40, 11);
	static final MoveSpec LEVELLERS = new MoveSpec("Levellers", 30, 0, 24);
	static final double BASIC_PERCENT = 12;
	static final double CONDEMNED_PERCENT_PER_SECOND = 6;
	/** A hit from anywhere but a plot at the datum does this much of its damage. */
	static final double OFF_DATUM = 0.25;
	static final double[] QUARTER_PHASES = {0.75, 0.5, 0.25};
	/** The quarter each phase condemns, by the name of its zone in the spec. */
	static final String[] CONDEMNED = {"north_east_quarter", "south_west_quarter", "north_west_quarter"};
	static final String[] QUARTERS_LEFT = {"three quarters", "two quarters", "last quarter"};
	static final String SPEC = "levelling_ground";

	static final MobType TYPE = MobType.define("benchmark", EntityTypes.IRON_GOLEM)
		.name("The Benchmark").family(Family.of(EntityTypes.IRON_GOLEM)).level(30).hp(150_000)
		.damage(RAW_PER_PERCENT * BASIC_PERCENT).defense(40).scale(2.5);

	static final Rewards.Table TABLE = new Rewards.Table("datum_pin", new int[] {3, 2, 1}, new double[] {1, 1, 1},
		new long[] {40_000, 25_000, 10_000}, List.of(
			new Rewards.Rare("theodolite", 0.06, 0), new Rewards.Rare("gunters_chain", 0.04, 0), new Rewards.Rare("chainman_helmet", 0.05, 0)));

	private static final int COLOUR = 0xE0A526;
	private static final int BRASS = 0xC9A227;
	private static final int SAFE_COLOUR = 0x55FF55;
	private static final int RESURVEY_COLOUR = 0xFFAA22;
	private static final int CHAIN_COLOUR = 0xFF3322;
	/** Blocks a plot moves at a time. A plot sits sunk, level or raised: two blocks apart. */
	private static final int STEP = 2;
	private static final int SLOW_STEP_TICKS = 6;
	private static final int STEP_TICKS = 3;
	private static final int SINK_STEP_TICKS = 5;
	private static final int SAFE_PLOTS = 4;
	private static final int LEVELLER_CAP = 6;
	private static final int HOP_PERIOD = 30;
	private static final double HOP_UP = 0.68;
	private static final double HOP_ALONG = 0.25;
	private static final int SECOND_LEVEL_WINDUP = 30;
	private static final double CHAIN_WIDTH = 1.6;
	private static final int PEG_HEIGHT = 3;
	private static final double LEVEL_KNOCKBACK = 0.5;
	/** Heights of the three bands on the pillar, from its foot. */
	private static final double[] BAND_AT = {2.0, 4.0, 6.0};

	/** One plot of the grid: where it is, what it is made of and how high it stands now. */
	static final class Plot {
		final Arenas.Box box;
		final BlockState[] top;
		final BlockState[] low1;
		final BlockState[] low2;
		/** Where it stands now and where it is going, as -1 sunk, 0 level and 1 raised. */
		int level;
		int goal;
		/** Blocks above the ground course right now. */
		int offset;
		boolean moving;
		boolean condemned;

		Plot(Arenas.Box box, ServerLevel world, int ground) {
			this.box = box;
			int size = (box.maxX() - box.minX() + 1) * (box.maxZ() - box.minZ() + 1);
			top = new BlockState[size];
			low1 = new BlockState[size];
			low2 = new BlockState[size];
			for (int x = box.minX(); x <= box.maxX(); x++) {
				for (int z = box.minZ(); z <= box.maxZ(); z++) {
					int i = index(x, z);
					top[i] = world.getBlockState(new BlockPos(x, ground, z));
					low1[i] = world.getBlockState(new BlockPos(x, ground - 1, z));
					low2[i] = world.getBlockState(new BlockPos(x, ground - 2, z));
				}
			}
		}

		int index(int x, int z) {
			return (x - box.minX()) * (box.maxZ() - box.minZ() + 1) + (z - box.minZ());
		}

		/** The block that belongs at {@code r} blocks from the ground course when the plot stands {@code at} blocks up. */
		BlockState want(int i, int r, int at) {
			if (r == at) {
				return top[i];
			}
			if (r > at) {
				return Blocks.AIR.defaultBlockState();
			}
			if (r < 0) {
				return r == -1 ? low1[i] : low2[i];
			}
			return top[i].is(Blocks.GRASS_BLOCK) ? Blocks.DIRT.defaultBlockState() : top[i];
		}

		double centreX() {
			return box.centreX();
		}

		double centreZ() {
			return box.centreZ();
		}
	}

	private final List<Plot> plots = new ArrayList<>();
	private final List<Mob> levellers = new ArrayList<>();
	private int datum;
	private int clock;
	private Body band;

	Benchmark(ServerLevel level, Vec3 centre, int participants) {
		super(TYPE, TABLE, COLOUR, SPEC, level, centre, participants);
		selfMoving();
		basicAttack(raw(RAW_PER_PERCENT, BASIC_PERCENT), 1.8);
		Move resurvey = RESURVEY.move(this::resurvey).range(0, 60);
		move(LEVEL.move(this::levelling).range(0, 60));
		move(resurvey);
		move(CHAIN.move(this::chain).range(0, 60));
		move(LEVELLERS.move(this::raiseLevellers).range(0, 60).fromPhase(2).when(fight -> levellers.stream().filter(Mob::isAlive).count() < LEVELLER_CAP - 2));
		castNext(resurvey);
		for (int i = 0; i < QUARTER_PHASES.length; i++) {
			int quarter = i;
			phase(QUARTER_PHASES[i], () -> condemn(quarter));
		}
	}

	// The ground.

	@Override
	protected void dressArena() {
		Arenas.Arena arena = arena();
		BlockPos plinth = arena.plinth();
		boss().teleportTo(plinth.getX() + 0.5, plinth.getY() + 1, plinth.getZ() + 0.5);
		boss().setNoAi(true);
		boss().setNoGravity(true);
		boss().setYRot(0);
		boss().setYBodyRot(0);
		hideBody(boss());
		barColour(BossEvent.BossBarColor.YELLOW);
		for (int row = 0; row < arena.plots(); row++) {
			for (int column = 0; column < arena.plots(); column++) {
				plots.add(new Plot(arena.plot(column, row), level, arena.ground()));
			}
		}
		BlockState brass = Displays.concrete(BRASS);
		BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
		Body pillar = Body.on(boss())
			.block(Blocks.SMOOTH_STONE.defaultBlockState(), 0, 0.5, 0, 3.0f, 1.0f, 3.0f)
			.block(stone, 0, 4.0, 0, 1.6f, 6.0f, 1.6f)
			.block(brass, 0, 7.5, 0, 2.2f, 0.9f, 2.2f)
			.block(brass, 0, 8.2, 0, 0.7f, 0.5f, 0.7f);
		pillar.start();
		onCleanup(pillar::stop);
		onCleanup(() -> {
			if (band != null) {
				band.stop();
			}
		});
		onCleanup(() -> levellers.forEach(Mob::discard));
		setDatum(0, false);
	}

	/** The plot a point is over, or null on a gutter, the bank or outside the grid. */
	@Nullable Plot plotAt(double x, double z) {
		for (Plot plot : plots) {
			if (plot.box.contains(x, z)) {
				return plot;
			}
		}
		return null;
	}

	/** Whether the plot is the one the pillar's own plinth stands on: it never moves. */
	private boolean fixed(Plot plot) {
		BlockPos plinth = arena().plinth();
		return plot.box.contains(plinth.getX() + 0.5, plinth.getZ() + 0.5);
	}

	private List<Plot> movable() {
		return plots.stream().filter(plot -> !plot.condemned && !fixed(plot)).toList();
	}

	private int stepTicks() {
		return phase() == 1 ? SLOW_STEP_TICKS : STEP_TICKS;
	}

	/** The levels a plot may stand at in this phase: sunk plots only come into play in the second. */
	private int lowest() {
		return phase() == 1 ? 0 : -1;
	}

	/**
	 * Moves a plot to {@code target} (-1, 0 or 1), a block at a time, carrying or dropping whoever stands on it. A plot that is
	 * already moving is sent to the new target from where it is.
	 */
	void shift(Plot plot, int target, int ticksPerBlock) {
		plot.goal = target;
		if (plot.moving) {
			return;
		}
		if (plot.offset == target * STEP) {
			plot.level = target;
			return;
		}
		plot.moving = true;
		step(plot, ticksPerBlock);
	}

	private void step(Plot plot, int ticksPerBlock) {
		int direction = Integer.signum(plot.goal * STEP - plot.offset);
		if (direction > 0) {
			carry(plot, 1);
		}
		plot.offset += direction;
		paint(plot);
		if (direction < 0) {
			carry(plot, 0);
		}
		if (plot.offset == plot.goal * STEP) {
			plot.moving = false;
			plot.level = plot.goal;
			Sfx.play(level, new Vec3(plot.centreX(), arena().ground() + plot.offset + 1, plot.centreZ()), SoundEvents.ANVIL_LAND, 0.6f, 1.4f);
			return;
		}
		Tasks.later(ticksPerBlock, () -> step(plot, ticksPerBlock));
	}

	/** Writes the five layers round the ground course for where the plot stands now. */
	private void paint(Plot plot) {
		int ground = arena().ground();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = plot.box.minX(); x <= plot.box.maxX(); x++) {
			for (int z = plot.box.minZ(); z <= plot.box.maxZ(); z++) {
				int i = plot.index(x, z);
				for (int r = -STEP; r <= STEP; r++) {
					BlockState want = plot.want(i, r, plot.offset);
					if (level.getBlockState(pos.set(x, ground + r, z)) != want) {
						level.setBlock(pos, want, Block.UPDATE_CLIENTS);
					}
				}
			}
		}
	}

	/** Lifts everything standing on the plot by {@code lift} blocks, or settles its fall when it is 0. */
	private void carry(Plot plot, int lift) {
		double top = arena().ground() + plot.offset + 1;
		AABB over = new AABB(plot.box.minX(), top - 1.0, plot.box.minZ(), plot.box.maxX() + 1, top + 3.0, plot.box.maxZ() + 1);
		for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, over, entity -> entity != boss() && !entity.isSpectator())) {
			if (lift > 0) {
				each.teleportTo(each.getX(), each.getY() + lift, each.getZ());
			}
			each.resetFallDistance();
		}
	}

	// The datum.

	/** Sets the datum and moves the band of light on the pillar to it. */
	private void setDatum(int height, boolean ring) {
		datum = height;
		if (band != null) {
			band.stop();
		}
		band = Body.on(boss()).block(Blocks.GLOWSTONE.defaultBlockState(), 0, BAND_AT[height + 1], 0, 1.9f, 0.4f, 1.9f);
		band.start();
		if (ring) {
			Sfx.play(level, boss().position().add(0, 4, 0), SoundEvents.ANVIL_USE, 2f, 1.2f);
		}
	}

	int datum() {
		return datum;
	}

	List<Plot> plots() {
		return plots;
	}

	/** Whether a fighter stands over a plot that is at the datum and not moving. */
	boolean onDatum(@Nullable ServerPlayer player) {
		if (player == null) {
			return false;
		}
		Plot plot = plotAt(player.getX(), player.getZ());
		return plot != null && !plot.moving && plot.level == datum;
	}

	@Override
	protected void struck(Strike strike) {
		if (isBody(strike.victim())) {
			strike.multiply(onDatum(strike.player()) ? 1 : OFF_DATUM);
		}
	}

	// Moves.

	/** After three seconds every plot off the datum jolts. The plots at the datum glow first. */
	private void levelling(BossFight fight, LivingEntity target, int windup) {
		hold(fight);
		fight.cue(SoundEvents.BELL_BLOCK, 0.7f);
		round(windup, phase() >= 3);
		if (phase() >= 4) {
			// Phase four: the ground is re-surveyed while the glow is up. The glowed plots stay where they are.
			Set<Plot> glowing = new HashSet<>(safe());
			fight.after(windup / 2, () -> reshuffle(3, glowing));
		}
	}

	private List<Plot> safe() {
		return plots.stream().filter(plot -> !plot.moving && plot.level == datum && !plot.condemned).toList();
	}

	/** One Level: the glow now, the jolt when it ends, and a second one at another height when {@code again}. */
	private void round(int windup, boolean again) {
		Set<Plot> glowing = new HashSet<>(safe());
		for (Plot plot : glowing) {
			mark(telegraph(plot, windup, SAFE_COLOUR), () -> {
			});
		}
		after(windup, () -> {
			Sfx.play(level, boss().position(), SoundEvents.ANVIL_LAND, 2f, 0.5f);
			double raw = raw(RAW_PER_PERCENT, LEVEL.percent());
			for (Plot plot : plots) {
				if (!glowing.contains(plot) && !plot.condemned) {
					Sfx.burst(level, new Vec3(plot.centreX(), arena().ground() + plot.offset + 1.2, plot.centreZ()), ParticleTypes.CRIT, 18, 0.25);
				}
			}
			for (ServerPlayer player : present()) {
				Plot at = plotAt(player.getX(), player.getZ());
				if (at != null && !at.condemned && !glowing.contains(at) && Damage.deal(player, boss(), Hit.mob(damage(raw)).knockback(0))) {
					Damage.knockback(player, boss().position(), LEVEL_KNOCKBACK);
				}
			}
			if (again) {
				int wait = retarget();
				after(wait, () -> round(SECOND_LEVEL_WINDUP, false));
			}
		});
	}

	private Telegraph telegraph(Plot plot, int ticks, int colour) {
		double y = arena().ground() + plot.offset + 1;
		Vec3 from = new Vec3(plot.box.minX(), y, plot.centreZ());
		Vec3 to = new Vec3(plot.box.maxX() + 1, y, plot.centreZ());
		return Telegraph.line(level, from, to, plot.box.maxZ() - plot.box.minZ() + 1, ticks, colour);
	}

	/** Changes the heights of three to five plots. The pegs round each one rise first. */
	private void resurvey(BossFight fight, LivingEntity target, int windup) {
		hold(fight);
		fight.cue(SoundEvents.ANVIL_LAND, 0.8f);
		int count = phase() == 1 ? 3 : phase() == 2 ? 4 : 5;
		List<Plot> picks = pick(count, Set.of());
		for (Plot plot : picks) {
			mark(telegraph(plot, windup, RESURVEY_COLOUR), () -> {
			});
			Sfx.helix(level, new Vec3(plot.centreX(), arena().ground() + plot.offset + 1, plot.centreZ()), 3.5, 3, 2, ParticleTypes.CRIT, 40);
		}
		after(windup, () -> {
			for (Plot plot : picks) {
				shift(plot, next(plot), stepTicks());
			}
			retarget();
		});
	}

	/** {@code count} active plots chosen at random, leaving out {@code except}. */
	private List<Plot> pick(int count, Set<Plot> except) {
		List<Plot> pool = new ArrayList<>(movable().stream().filter(plot -> !plot.moving && !except.contains(plot)).toList());
		List<Plot> chosen = new ArrayList<>();
		while (chosen.size() < count && !pool.isEmpty()) {
			chosen.add(pool.remove(level.getRandom().nextInt(pool.size())));
		}
		return chosen;
	}

	/** One step from where the plot stands: never more than two blocks. */
	private int next(Plot plot) {
		List<Integer> options = new ArrayList<>(List.of(plot.level - 1, plot.level + 1));
		options.removeIf(height -> height < lowest() || height > 1);
		return options.get(level.getRandom().nextInt(options.size()));
	}

	/** Moves some plots without moving the datum, for the overlap of the last phase. */
	private void reshuffle(int count, Set<Plot> keep) {
		for (Plot plot : pick(count, keep)) {
			shift(plot, next(plot), stepTicks());
		}
		Sfx.play(level, boss().position().add(0, 4, 0), SoundEvents.ANVIL_USE, 1.5f, 0.8f);
	}

	/**
	 * Picks the datum after plots have been sent somewhere: a height at least four plots are going to, another one than now
	 * if there is one, and brings in more plots a step at a time if there are too few. The anvil rings. Returns the ticks the
	 * moving takes.
	 */
	private int retarget() {
		int chosen = datum;
		List<Integer> heights = new ArrayList<>();
		for (int height = lowest(); height <= 1; height++) {
			if (goalCount(height) >= SAFE_PLOTS && height != datum) {
				heights.add(height);
			}
		}
		if (!heights.isEmpty()) {
			chosen = heights.get(level.getRandom().nextInt(heights.size()));
		} else {
			for (int height = lowest(); height <= 1; height++) {
				if (height != datum && goalCount(height) > goalCount(chosen)) {
					chosen = height;
				}
			}
		}
		int best = chosen;
		boolean moved = false;
		for (Plot plot : movable().stream().filter(each -> !each.moving && Math.abs(each.goal - best) == 1).toList()) {
			if (goalCount(best) >= SAFE_PLOTS) {
				break;
			}
			shift(plot, best, stepTicks());
			moved = true;
		}
		setDatum(best, true);
		return moved ? STEP * stepTicks() + 4 : 2;
	}

	private int goalCount(int height) {
		return (int) movable().stream().filter(plot -> plot.goal == height).count();
	}

	/** A line down one gutter, end to end. The first peg in its way stops it and is broken. */
	private void chain(BossFight fight, LivingEntity target, int windup) {
		hold(fight);
		fight.cue(SoundEvents.ANVIL_LAND, 1.3f);
		Arenas.Arena arena = arena();
		StructureSpec.Anchors anchors = arena.spec().anchors();
		int pitch = anchors.plot() + anchors.gutter();
		int firstX = anchors.originX();
		int firstZ = anchors.originZ();
		int lastX = firstX + arena.plots() * pitch - anchors.gutter() - 1;
		int lastZ = firstZ + arena.plots() * pitch - anchors.gutter() - 1;
		Vec3 best = null;
		Vec3 other = null;
		double nearest = Double.MAX_VALUE;
		int bestLine = 0;
		boolean along = true;
		for (int k = 0; k < arena.plots() - 1; k++) {
			int at = anchors.plot() + k * pitch;
			for (boolean vertical : new boolean[] {true, false}) {
				BlockPos a = vertical ? arena.cell(firstX + at, 0, firstZ) : arena.cell(firstX, 0, firstZ + at);
				BlockPos b = vertical ? arena.cell(firstX + at, 0, lastZ) : arena.cell(lastX, 0, firstZ + at);
				Vec3 from = new Vec3(a.getX() + 0.5, a.getY() + 1, a.getZ() + 0.5);
				Vec3 to = new Vec3(b.getX() + 0.5, b.getY() + 1, b.getZ() + 0.5);
				double distance = distanceToLine(target.position(), from, to);
				if (distance < nearest) {
					nearest = distance;
					best = from;
					other = to;
					bestLine = vertical ? firstX + at : firstZ + at;
					along = vertical;
				}
			}
		}
		if (best == null || other == null) {
			return;
		}
		boolean flip = level.getRandom().nextBoolean();
		Vec3 start = flip ? other : best;
		Vec3 end = flip ? best : other;
		int line = bestLine;
		boolean vertical = along;
		double raw = raw(RAW_PER_PERCENT, CHAIN.percent());
		fight.mark(Telegraph.line(level, start, end, CHAIN_WIDTH, windup, CHAIN_COLOUR), () -> fireChain(start, end, line, vertical, raw));
	}

	private void fireChain(Vec3 start, Vec3 end, int line, boolean vertical, double raw) {
		Arenas.Arena arena = arena();
		StructureSpec.Anchors anchors = arena.spec().anchors();
		int pitch = anchors.plot() + anchors.gutter();
		Vec3 direction = end.subtract(start).normalize();
		double length = start.distanceTo(end);
		double reach = length;
		BlockPos broken = null;
		double nearestPeg = Double.MAX_VALUE;
		for (int k = 0; k < arena.plots() - 1; k++) {
			int across = anchors.plot() + k * pitch;
			BlockPos peg = vertical ? arena.cell(line, 1, anchors.originZ() + across) : arena.cell(anchors.originX() + across, 1, line);
			Vec3 at = new Vec3(peg.getX() + 0.5, start.y, peg.getZ() + 0.5);
			double distance = at.subtract(start).dot(direction);
			if (!level.getBlockState(peg).isAir() && distance > 0 && distance < nearestPeg) {
				nearestPeg = distance;
				broken = peg;
			}
		}
		if (broken != null) {
			reach = nearestPeg + 0.5;
		}
		Vec3 stop = start.add(direction.scale(reach));
		Sfx.line(level, start.add(0, 0.8, 0), stop.add(0, 0.8, 0), ParticleTypes.CRIT, 0.6);
		Sfx.play(level, stop, SoundEvents.ANVIL_LAND, 2f, 0.6f);
		for (ServerPlayer player : present()) {
			Vec3 offset = player.position().subtract(start);
			double ahead = offset.dot(direction);
			double beside = Math.abs(offset.x * -direction.z + offset.z * direction.x);
			if (ahead >= -0.5 && ahead <= reach && beside <= CHAIN_WIDTH / 2 && Math.abs(player.getY() - start.y) < 3
				&& Damage.deal(player, boss(), Hit.mob(damage(raw)).knockback(0))) {
				Damage.knockback(player, start, 0.6);
			}
		}
		if (broken != null) {
			for (int up = 0; up < PEG_HEIGHT; up++) {
				level.setBlock(broken.above(up), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
			level.sendParticles(ParticleTypes.POOF, broken.getX() + 0.5, broken.getY() + 1, broken.getZ() + 0.5, 20, 0.3, 0.8, 0.3, 0.02);
		}
	}

	private static double distanceToLine(Vec3 point, Vec3 from, Vec3 to) {
		Vec3 line = to.subtract(from);
		double t = Math.clamp(point.subtract(from).dot(line) / line.lengthSqr(), 0, 1);
		Vec3 nearest = from.add(line.scale(t));
		return Math.hypot(point.x - nearest.x, point.z - nearest.z);
	}

	/** Two Levellers climb out of sunk plots, and hop toward the nearest fighter until they are out. */
	private void raiseLevellers(BossFight fight, LivingEntity target, int windup) {
		hold(fight);
		fight.cue(SoundEvents.SLIME_SQUISH, 0.6f);
		List<Plot> pits = new ArrayList<>(plots.stream().filter(plot -> !plot.moving && plot.level < 0).toList());
		for (int i = 0; i < 2 && !pits.isEmpty(); i++) {
			Plot pit = pits.remove(level.getRandom().nextInt(pits.size()));
			Vec3 at = new Vec3(pit.centreX(), arena().ground() + pit.offset + 1, pit.centreZ());
			fight.mark(telegraph(pit, windup, RESURVEY_COLOUR), () -> {
				Mob leveller = Miscopies.guard(Miscopies.LEVELLER, level, at);
				if (leveller != null) {
					levellers.add(leveller);
				}
			});
		}
	}

	private void hold(BossFight fight) {
		fight.face(boss().position().add(0, 0, 1));
	}

	// Phases.

	/** Phase {@code quarter + 2}: that quarter sinks for good and hurts to stand in. */
	private void condemn(int quarter) {
		rename("The Benchmark: " + QUARTERS_LEFT[quarter]);
		Arenas.Box zone = arena().zone(CONDEMNED[quarter]);
		if (zone == null) {
			return;
		}
		for (Plot plot : plots) {
			if (zone.contains(plot.centreX(), plot.centreZ()) && !fixed(plot)) {
				plot.condemned = true;
				shift(plot, -1, SINK_STEP_TICKS);
			}
		}
		Sfx.play(level, boss().position(), SoundEvents.ANVIL_LAND, 3f, 0.4f);
		for (ServerPlayer player : present()) {
			Txt.title(player, "&6CONDEMNED", "&7The ground in that quarter gives way", 5, 40, 10);
		}
		if (datum < lowest() || goalCount(datum) < SAFE_PLOTS) {
			after(SINK_STEP_TICKS * 4 + 4, this::retarget);
		}
	}

	@Override
	protected void tickBody() {
		clock++;
		if (plots.isEmpty()) {
			return;
		}
		if (clock % 20 == 0) {
			scorch();
		}
		if (clock % HOP_PERIOD == 0) {
			hop();
		}
	}

	/** Anyone standing in a condemned quarter is hurt, once a second. */
	private void scorch() {
		double raw = raw(RAW_PER_PERCENT, CONDEMNED_PERCENT_PER_SECOND);
		List<Arenas.Box> zones = new ArrayList<>();
		for (int i = 0; i < QUARTER_PHASES.length && i < phase() - 1; i++) {
			Arenas.Box zone = arena().zone(CONDEMNED[i]);
			if (zone != null) {
				zones.add(zone);
			}
		}
		for (ServerPlayer player : present()) {
			for (Arenas.Box zone : zones) {
				if (zone.contains(player.getX(), player.getZ())) {
					Damage.deal(player, boss(), Hit.mob(damage(raw)).knockback(0));
					break;
				}
			}
		}
	}

	/** A Leveller in a pit gets a hop that takes it up and toward the nearest fighter. */
	private void hop() {
		levellers.removeIf(mob -> !mob.isAlive());
		double floor = arena().ground() - 0.5;
		for (Mob mob : levellers) {
			ServerPlayer prey = null;
			for (ServerPlayer player : present()) {
				if (prey == null || player.distanceToSqr(mob) < prey.distanceToSqr(mob)) {
					prey = player;
				}
			}
			if (prey != null && mob.onGround() && mob.getY() < floor) {
				Vec3 toward = prey.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
				mob.setDeltaMovement(toward.x * HOP_ALONG, HOP_UP, toward.z * HOP_ALONG);
			}
		}
	}

	// The end.

	/** Every plot ripples back to level from the centre, the cap falls off the pillar and the title says LEVEL. */
	@Override
	protected void onDefeat() {
		for (ServerPlayer player : present()) {
			Txt.title(player, "&6&lLEVEL", "", 5, 50, 20);
		}
		BlockPos plinth = arena().plinth();
		Vec3 foot = new Vec3(plinth.getX() + 0.5, plinth.getY() + 1, plinth.getZ() + 0.5);
		Sfx.play(level, foot.add(0, 4, 0), SoundEvents.BELL_BLOCK, 3f, 0.6f);
		for (Plot plot : plots.stream().sorted(Comparator.comparingDouble(each -> Math.hypot(each.centreX() - foot.x, each.centreZ() - foot.z))).toList()) {
			int delay = 4 + (int) (Math.hypot(plot.centreX() - foot.x, plot.centreZ() - foot.z) * 1.5);
			Tasks.later(delay, () -> {
				plot.condemned = false;
				shift(plot, 0, STEP_TICKS);
			});
		}
		ruin(foot);
	}

	/** What stays of the pillar for the linger time: the shaft, and its cap on the ground beside it. */
	private void ruin(Vec3 foot) {
		Scene scene = Scene.at(level, foot).budget(SceneVfx.Kind.COSMETIC, 3);
		scene.add(Displays.block(Blocks.STONE_BRICKS.defaultBlockState(), Xf.at(0, 4.0, 0).scale(1.6f, 6.0f, 1.6f).centered()));
		scene.add(Displays.block(Blocks.SMOOTH_STONE.defaultBlockState(), Xf.at(0, 0.5, 0).scale(3.0f, 1.0f, 3.0f).centered()));
		var cap = scene.add(Displays.block(Displays.concrete(BRASS), Xf.at(0, 7.5, 0).scale(2.2f, 0.9f, 2.2f).centered()));
		scene.lifetime(LINGER_TICKS).start();
		Tasks.later(10, () -> scene.tween(cap, Xf.at(2.6, 0.45, 1.2).rotY(35).scale(2.2f, 0.9f, 2.2f).centered(), 12));
	}
}
