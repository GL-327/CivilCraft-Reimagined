package com.civilcraft.world.boss;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.slayer.Body;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.world.miscopy.Miscopies;
import com.civilcraft.world.structure.Arenas;
import com.civilcraft.world.structure.StructureSpec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
import net.minecraft.world.phys.Vec3;

/**
 * The Second Sun: the second sunrise, come down to the ground. It circles above the rim of the Sundial Court and the gnomon
 * throws a wedge of shadow across the dial on the far side, drawn in dark stone that follows the sun. Standing in light builds
 * Glare, which cuts the damage a fighter deals, and the shadow is the only safe ground. Each phase takes more of the dial away
 * from the outside in.
 */
final class SecondSun extends ArenaFight {
	static final double RAW_PER_PERCENT = 40;
	static final MoveSpec FLARE = new MoveSpec("Flare", 40, 40, 16);
	static final MoveSpec NOON = new MoveSpec("Noon", 100, 50, 40);
	static final MoveSpec RAYS = new MoveSpec("Rays", 40, 40, 12);
	static final MoveSpec TWO_SHADOWS = new MoveSpec("Two-Shadows", 40, 0, 26);
	static final double BASIC_PERCENT = 12;
	/** What a hit does while the sun is up in the sky. It comes down for ten seconds at the end of each Noon. */
	static final double ALOFT = 0.25;
	/** The half width of the shadow wedge in each phase, in degrees: 60, 40 and 30 across. */
	static final double[] WEDGE_HALF_DEGREES = {30, 20, 15};
	static final double[] SUN_PHASES = {0.66, 0.33};
	static final String[] PHASE_NAMES = {"The Second Sun", "The Second Sun: afternoon", "The Second Sun: last light"};
	static final double NOON_RADIUS = 3;
	static final int GLARE_MAX = 10;
	/** Each point of Glare takes this share off the damage a fighter deals. */
	static final double GLARE_CUT = 0.05;
	static final String SPEC = "sundial_court";

	static final MobType TYPE = MobType.define("second_sun", EntityTypes.PHANTOM)
		.name("The Second Sun").family(Family.of(EntityTypes.PHANTOM)).level(42).hp(150_000)
		.damage(RAW_PER_PERCENT * BASIC_PERCENT).defense(30).scale(3);

	static final Rewards.Table TABLE = new Rewards.Table("noon_brass", new int[] {3, 2, 1}, new double[] {1, 1, 1},
		new long[] {40_000, 25_000, 10_000}, List.of(
			new Rewards.Rare("second_shadow_charm", 0.06, 0), new Rewards.Rare("hour_hand", 0.04, 0), new Rewards.Rare("gnomon_helmet", 0.05, 0)));

	private static final int COLOUR = 0xF5D142;
	private static final double RIM = 19.5;
	private static final double ORBIT_RADIUS = 19;
	private static final double HOVER = 13;
	private static final double NOON_HEIGHT = 30;
	private static final int SET_TICKS = 200;
	private static final double[] SUN_SPEED = {0.012, 0.018, 0.03};
	private static final double HOT_PERCENT_PER_SECOND = 6;
	private static final double PULSE_PERCENT_PER_SECOND = 8;
	private static final int PULSE_PERIOD = 260;
	private static final int PULSE_WARNING = 40;
	private static final int PULSE_TICKS = 80;
	private static final int GLARE_PERIOD = 20;
	private static final double RAY_WIDTH = 2.2;
	private static final int WALKER_CAP = 6;
	private static final double PATCH_RADIUS = 1.6;
	private static final double PATCH_DEPTH = 6;
	private static final int SWEEP_STEPS = 40;
	private static final int FORCED_NOON_TICKS = 1800;
	private static final BlockState DARK = Blocks.BLACKSTONE.defaultBlockState();

	private final List<Mob> walkers = new ArrayList<>();
	private final Map<UUID, Integer> glare = new HashMap<>();
	private final List<Vec3> patches = new ArrayList<>();
	private BlockPos[] floor = new BlockPos[0];
	private BlockState[] original = new BlockState[0];
	private double[] angle = new double[0];
	private double[] dist = new double[0];
	private boolean[] drawn = new boolean[0];
	private boolean[] patched = new boolean[0];
	private Flight flight;
	private StructureSpec.Dial dial;
	private Vec3 middle = Vec3.ZERO;
	private List<BlockPos> hours = List.of();
	private BlockPos tip = BlockPos.ZERO;
	private double sunAngle;
	private double shadowAngle = Math.PI;
	private boolean noon;
	private boolean outerHot;
	private int heatUntil;
	private int direction = 1;
	private int turnIn;
	private int clock;
	private int lastNoon;
	private boolean won;
	private final Move noonMove;

	SecondSun(ServerLevel level, Vec3 centre, int participants) {
		super(TYPE, TABLE, COLOUR, SPEC, level, centre, participants);
		selfMoving();
		basicAttack(raw(RAW_PER_PERCENT, BASIC_PERCENT), 1.8);
		noonMove = NOON.move(this::noon).range(0, 90);
		move(FLARE.move(this::flare).range(0, 90));
		move(noonMove);
		move(RAYS.move(this::rays).range(0, 90));
		move(TWO_SHADOWS.move(this::twoShadows).range(0, 90));
		phase(SUN_PHASES[0], this::afternoon);
		phase(SUN_PHASES[1], this::lastLight);
	}

	// The ground.

	@Override
	protected void dressArena() {
		Arenas.Arena arena = arena();
		dial = arena.dial();
		middle = Vec3.atCenterOf(arena.dialCentre());
		hours = arena.hours();
		tip = arena.gnomonTip();
		survey(arena);
		boss().setNoAi(true);
		boss().setNoGravity(true);
		hideBody(boss());
		boss().setPos(middle.x, middle.y + 30, middle.z);
		flight = new Flight(boss(), level, middle, ORBIT_RADIUS, HOVER);
		barColour(BossEvent.BossBarColor.YELLOW);
		Body orb = Body.on(boss())
			.block(Blocks.GLOWSTONE.defaultBlockState(), 0, 1.6, 0, 2.6f, 2.6f, 2.6f)
			.block(Blocks.SHROOMLIGHT.defaultBlockState(), 0, 1.6, 0, 3.4f, 3.4f, 3.4f)
			.block(Displays.glass(0xFFE680), 0, 1.6, 0, 4.4f, 4.4f, 4.4f);
		orb.start();
		onCleanup(() -> {
			orb.stop();
			walkers.forEach(Mob::discard);
			if (!won) {
				restoreFloor();
			}
		});
		turnIn = 200;
	}

	/** Which floor cells of the dial can take a shadow, and what each one was. Cells under a stone or the gnomon are left alone. */
	private void survey(Arenas.Arena arena) {
		StructureSpec spec = arena.spec();
		List<BlockPos> at = new ArrayList<>();
		List<BlockState> was = new ArrayList<>();
		BlockPos centre = arena.dialCentre();
		int reach = (int) Math.ceil(RIM);
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				int x = dial.centreX() + dx;
				int z = dial.centreZ() + dz;
				if (x < 0 || z < 0 || x >= spec.sizeX() || z >= spec.sizeZ()) {
					continue;
				}
				BlockPos pos = arena.cell(x, dial.floorY(), z);
				BlockState state = level.getBlockState(pos);
				double distance = Math.hypot(pos.getX() - centre.getX(), pos.getZ() - centre.getZ());
				if (distance <= RIM && state.isCollisionShapeFullBlock(level, pos) && level.getBlockState(pos.above()).isAir()) {
					at.add(pos);
					was.add(state);
				}
			}
		}
		floor = at.toArray(BlockPos[]::new);
		original = was.toArray(BlockState[]::new);
		angle = new double[floor.length];
		dist = new double[floor.length];
		drawn = new boolean[floor.length];
		patched = new boolean[floor.length];
		for (int i = 0; i < floor.length; i++) {
			double dx = floor[i].getX() + 0.5 - middle.x;
			double dz = floor[i].getZ() + 0.5 - middle.z;
			angle[i] = Math.atan2(dz, dx);
			dist[i] = Math.hypot(dx, dz);
		}
	}

	// Light and shadow.

	private double halfWedge() {
		return Math.toRadians(WEDGE_HALF_DEGREES[Math.min(phase(), WEDGE_HALF_DEGREES.length) - 1]);
	}

	private static double between(double a, double b) {
		return Math.abs(Math.IEEEremainder(a - b, Math.PI * 2));
	}

	private double angleOf(Vec3 at) {
		double dx = at.x - middle.x;
		double dz = at.z - middle.z;
		return Math.hypot(dx, dz) < 4 ? sunAngle : Math.atan2(dz, dx);
	}

	/** Whether a point on the dial is out of the light: in the wedge, in the disc at Noon or in a patch of shade. */
	boolean shaded(double x, double z) {
		double dx = x - middle.x;
		double dz = z - middle.z;
		double distance = Math.hypot(dx, dz);
		if (noon) {
			return distance <= NOON_RADIUS;
		}
		for (Vec3 patch : patches) {
			if (Math.hypot(x - patch.x, z - patch.z) <= PATCH_RADIUS) {
				return true;
			}
		}
		return distance <= RIM && (distance < 0.6 || between(Math.atan2(dz, dx), shadowAngle) <= halfWedge());
	}

	private boolean wantsDark(int i) {
		if (noon) {
			return dist[i] <= NOON_RADIUS;
		}
		return patched[i] || between(angle[i], shadowAngle) <= halfWedge();
	}

	/**
	 * Draws the shadow for a sun at {@code sun} radians: the wedge on the far side. Only the cells that enter or leave it are
	 * written. Returns how many it wrote.
	 */
	int redraw(double sun) {
		sunAngle = sun;
		shadowAngle = sun + Math.PI;
		int written = 0;
		for (int i = 0; i < floor.length; i++) {
			boolean want = wantsDark(i);
			if (want != drawn[i]) {
				drawn[i] = want;
				level.setBlock(floor[i], want ? DARK : original[i], Block.UPDATE_CLIENTS);
				written++;
			}
		}
		return written;
	}

	/** How many floor cells are in shadow now. */
	int darkCells() {
		int count = 0;
		for (boolean each : drawn) {
			count += each ? 1 : 0;
		}
		return count;
	}

	/** The cell of the dial floor under {@code x}, {@code z}, or -1 when there is none. */
	int cellAt(double x, double z) {
		for (int i = 0; i < floor.length; i++) {
			if (floor[i].getX() == (int) Math.floor(x) && floor[i].getZ() == (int) Math.floor(z)) {
				return i;
			}
		}
		return -1;
	}

	boolean isDark(int cell) {
		return drawn[cell];
	}

	/** Every floor cell goes back to what it was. */
	private void restoreFloor() {
		for (int i = 0; i < floor.length; i++) {
			drawn[i] = false;
			if (level.getBlockState(floor[i]) != original[i]) {
				level.setBlock(floor[i], original[i], Block.UPDATE_CLIENTS);
			}
		}
	}

	int glare(ServerPlayer player) {
		return glare.getOrDefault(player.getUUID(), 0);
	}

	/** One second of light or shade for a fighter: Glare builds a point in light and drains two in shadow. */
	void glareTick(ServerPlayer player) {
		int now = glare(player);
		int next = shaded(player.getX(), player.getZ()) ? Math.max(0, now - 2) : Math.min(GLARE_MAX, now + 1);
		glare.put(player.getUUID(), next);
		if (next > 0) {
			Txt.actionBar(player, "&e" + (next >= GLARE_MAX ? "Glare at its worst" : "Glare " + next) + " &7(" + Math.round(next * GLARE_CUT * 100) + "% less damage)");
		}
	}

	@Override
	protected void struck(Strike strike) {
		if (isBody(strike.victim())) {
			strike.multiply(flight != null && flight.down() ? 1 : ALOFT);
		}
		ServerPlayer player = strike.player();
		if (player != null && glare.containsKey(player.getUUID())) {
			strike.multiply(1 - GLARE_CUT * glare(player));
		}
	}

	@Override
	protected void tickBody() {
		clock++;
		if (flight == null) {
			return;
		}
		sun();
		if (clock % 2 == 0) {
			redraw(angleOf(boss().position()));
		}
		if (clock % GLARE_PERIOD == 0) {
			for (ServerPlayer player : present()) {
				glareTick(player);
			}
			scorch();
		}
		if (phase() == 3 && clock % PULSE_PERIOD == 0) {
			pulse();
		}
		if (clock - lastNoon > FORCED_NOON_TICKS && casting() == null && !flight.down()) {
			lastNoon = clock;
			castNext(noonMove);
		}
	}

	/** Moves the sun round the rim. From the second phase it turns back on itself now and then. */
	private void sun() {
		if (phase() >= 2 && --turnIn <= 0) {
			direction = -direction;
			turnIn = 160 + level.getRandom().nextInt(140);
			Sfx.play(level, boss().position(), SoundEvents.BELL_BLOCK, 2f, 1.6f);
		}
		flight.speed(SUN_SPEED[Math.min(phase(), SUN_SPEED.length) - 1] * direction);
		flight.tick(null);
	}

	private void scorch() {
		Vec3 flames = middle.add(0, 0.2, 0);
		if (outerHot) {
			Sfx.circle(level, flames, dial.rings().get(1) + 1.5, ParticleTypes.FLAME, 36);
			Sfx.circle(level, flames, dial.rings().get(2) - 0.5, ParticleTypes.FLAME, 48);
			double raw = raw(RAW_PER_PERCENT, HOT_PERCENT_PER_SECOND);
			for (ServerPlayer player : present()) {
				double distance = Math.hypot(player.getX() - middle.x, player.getZ() - middle.z);
				if (distance > dial.rings().get(1)) {
					Damage.deal(player, boss(), Hit.mob(damage(raw)).knockback(0));
				}
			}
		}
		if (clock < heatUntil) {
			Sfx.circle(level, flames, dial.rings().get(0) + 1.5, ParticleTypes.FLAME, 24);
			Sfx.circle(level, flames, dial.rings().get(1) - 1, ParticleTypes.FLAME, 36);
			double raw = raw(RAW_PER_PERCENT, PULSE_PERCENT_PER_SECOND);
			for (ServerPlayer player : present()) {
				double distance = Math.hypot(player.getX() - middle.x, player.getZ() - middle.z);
				if (distance > dial.rings().get(0) && distance <= dial.rings().get(1)) {
					Damage.deal(player, boss(), Hit.mob(damage(raw)).knockback(0));
				}
			}
		}
	}

	// Phases.

	/** Phase 2: the outer ring is marked, then stays hot even in shadow. */
	private void afternoon() {
		rename(PHASE_NAMES[1]);
		turnIn = 120;
		mark(Telegraph.ring(level, middle, dial.rings().get(1), dial.rings().get(2) + 2, 60, Moves.ORANGE), () -> outerHot = true);
		for (ServerPlayer player : present()) {
			Txt.title(player, "&6THE EDGE IS HOT", "&7Stay off the outer ring", 5, 40, 10);
		}
	}

	/** Phase 3: the hour stones fall in, each with a small shadow of its own. The middle ring heats in pulses from now on. */
	private void lastLight() {
		rename(PHASE_NAMES[2]);
		for (BlockPos hour : hours) {
			Vec3 from = Vec3.atCenterOf(hour);
			Vec3 inward = middle.subtract(from).multiply(1, 0, 1);
			Vec3 patch = from.add(inward.normalize().scale(Math.min(PATCH_DEPTH, inward.length())));
			patches.add(patch);
			Sfx.burst(level, patch.add(0, 1, 0), ParticleTypes.POOF, 12, 0.1);
		}
		markPatches();
		Sfx.play(level, middle, SoundEvents.ANVIL_LAND, 2f, 0.5f);
		for (ServerPlayer player : present()) {
			Txt.title(player, "&6THE HOURS FALL", "&7Each stone casts its own shade", 5, 40, 10);
		}
	}

	private void markPatches() {
		for (int i = 0; i < floor.length; i++) {
			patched[i] = false;
			for (Vec3 patch : patches) {
				if (Math.hypot(floor[i].getX() + 0.5 - patch.x, floor[i].getZ() + 0.5 - patch.z) <= PATCH_RADIUS) {
					patched[i] = true;
				}
			}
		}
	}

	/** The middle ring is marked and then hot for four seconds. */
	private void pulse() {
		mark(Telegraph.ring(level, middle, dial.rings().get(0), dial.rings().get(1), PULSE_WARNING, Moves.RED), () -> heatUntil = clock + PULSE_TICKS);
	}

	// Moves.

	/** Everyone outside the shadow is burned when the wind-up ends, and the shade of the fallen stones burns away. */
	private void flare(BossFight fight, LivingEntity target, int windup) {
		fight.cue(SoundEvents.BLAZE_SHOOT.value(), 0.5f);
		double raw = raw(RAW_PER_PERCENT, FLARE.percent());
		for (ServerPlayer player : present()) {
			Txt.actionBar(player, "&6Flare. Get into the shadow.");
		}
		fight.mark(Telegraph.circle(level, middle, dial.rings().get(2) + 2, windup, Moves.RED), () -> {
			Sfx.play(level, middle.add(0, 3, 0), SoundEvents.GENERIC_EXPLODE.value(), 2f, 1.4f);
			for (ServerPlayer player : present()) {
				if (!shaded(player.getX(), player.getZ())) {
					Damage.deal(player, boss(), Hit.mob(damage(raw)).knockback(0));
					Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.FLAME, 20, 0.1);
				}
			}
			if (!patches.isEmpty()) {
				for (Vec3 patch : patches) {
					Sfx.burst(level, patch.add(0, 0.5, 0), ParticleTypes.LAVA, 16, 0.2);
				}
				patches.clear();
				markPatches();
			}
		});
	}

	/** The sun climbs overhead and the shadow shrinks to a disc at the gnomon. Whoever is outside it is burned. Then it sets. */
	private void noon(BossFight fight, LivingEntity target, int windup) {
		lastNoon = clock;
		noon = true;
		flight.rise(NOON_HEIGHT);
		Sfx.risingChime(level, middle.add(0, 2, 0), 6, Math.max(1, windup / 6), 0.6f);
		double raw = raw(RAW_PER_PERCENT, NOON.percent());
		for (ServerPlayer player : present()) {
			Txt.title(player, "&e&lNOON", "&7Get to the gnomon", 5, 50, 10);
		}
		fight.mark(Telegraph.ring(level, middle, NOON_RADIUS, dial.rings().get(2) + 2, windup, Moves.RED), () -> {
			Sfx.play(level, middle.add(0, 3, 0), SoundEvents.GENERIC_EXPLODE.value(), 2.5f, 0.8f);
			for (ServerPlayer player : present()) {
				if (!shaded(player.getX(), player.getZ())) {
					Damage.deal(player, boss(), Hit.mob(damage(raw)).knockback(0));
				}
			}
			noon = false;
			set();
		});
	}

	/** It comes down to one hour stone and can be hit in full for ten seconds. */
	private void set() {
		BlockPos hour = hours.get(level.getRandom().nextInt(hours.size()));
		Vec3 spot = Vec3.atCenterOf(hour).add(0, 2.5, 0);
		flight.dive(spot, SET_TICKS);
		Sfx.play(level, spot, SoundEvents.RAID_HORN.value(), 4f, 0.5f);
		for (ServerPlayer player : present()) {
			Txt.actionBar(player, "&6The sun is down. Hit it.");
		}
	}

	/** Lines of light across the dial, each through a fighter. Shadow stops them. */
	private void rays(BossFight fight, LivingEntity target, int windup) {
		fight.cue(SoundEvents.BLAZE_SHOOT.value(), 0.8f);
		double raw = raw(RAW_PER_PERCENT, RAYS.percent());
		List<ServerPlayer> picks = new ArrayList<>(present());
		java.util.Collections.shuffle(picks, new java.util.Random(level.getRandom().nextLong()));
		int count = Math.min(phase() + 1, picks.size());
		double reach = dial.rings().get(2) + 2;
		for (int i = 0; i < count; i++) {
			Vec3 through = picks.get(i).position();
			double turn = level.getRandom().nextDouble() * Math.PI;
			Vec3 along = new Vec3(Math.cos(turn), 0, Math.sin(turn));
			Vec3 from = through.subtract(along.scale(reach)).add(0, 0.1, 0);
			Vec3 to = through.add(along.scale(reach)).add(0, 0.1, 0);
			fight.mark(Telegraph.line(level, from, to, RAY_WIDTH, windup, Moves.ORANGE), () -> {
				Sfx.line(level, from.add(0, 0.8, 0), to.add(0, 0.8, 0), ParticleTypes.END_ROD, 0.6);
				Sfx.play(level, through, SoundEvents.BEACON_POWER_SELECT, 2f, 1.6f);
				for (ServerPlayer player : present()) {
					if (!shaded(player.getX(), player.getZ()) && distanceToLine(player.position(), from, to) <= RAY_WIDTH / 2 + 0.3) {
						Damage.deal(player, boss(), Hit.mob(damage(raw)).knockback(0));
					}
				}
			});
		}
	}

	private static double distanceToLine(Vec3 point, Vec3 from, Vec3 to) {
		Vec3 line = to.subtract(from);
		double t = Math.clamp(point.subtract(from).dot(line) / line.lengthSqr(), 0, 1);
		Vec3 nearest = from.add(line.scale(t));
		return Math.hypot(point.x - nearest.x, point.z - nearest.z);
	}

	/** Two-Shadows walk in from hour stones. Each stone is marked first. */
	private void twoShadows(BossFight fight, LivingEntity target, int windup) {
		fight.cue(SoundEvents.BELL_BLOCK, 1.4f);
		walkers.removeIf(mob -> !mob.isAlive());
		int count = Math.min(phase() + 1, WALKER_CAP - walkers.size());
		List<BlockPos> stones = new ArrayList<>(hours);
		for (int i = 0; i < count && !stones.isEmpty(); i++) {
			Vec3 at = Vec3.atCenterOf(stones.remove(level.getRandom().nextInt(stones.size()))).add(0, 1, 0);
			fight.mark(Telegraph.circle(level, at, 1.6, windup, Moves.ORANGE), () -> {
				Mob walker = Miscopies.guard(Miscopies.TWO_SHADOW, level, at);
				if (walker != null) {
					walkers.add(walker);
				}
			});
		}
	}

	// The end.

	/** The sun sinks into the tip of the gnomon, the shadow sweeps once round the dial and the title says DUSK. */
	@Override
	protected void onDefeat() {
		won = true;
		patches.clear();
		markPatches();
		for (ServerPlayer player : present()) {
			Txt.title(player, "&6&lDUSK", "", 5, 50, 20);
		}
		Vec3 sinking = Vec3.atCenterOf(tip);
		Sfx.line(level, boss().position(), sinking, ParticleTypes.END_ROD, 0.7);
		Sfx.burst(level, sinking, ParticleTypes.END_ROD, 30, 0.3);
		Sfx.play(level, sinking, SoundEvents.RAID_HORN.value(), 4f, 0.5f);
		double start = shadowAngle;
		for (int step = 1; step <= SWEEP_STEPS; step++) {
			int at = step;
			Tasks.later(step * 2, () -> {
				shadowAngle = start + Math.PI * 2 * at / SWEEP_STEPS;
				redrawAt(shadowAngle);
			});
		}
		Tasks.later((SWEEP_STEPS + 6) * 2, this::restoreFloor);
	}

	/** Draws the shadow at {@code shadow} radians whatever the sun is doing, for the sweep at the end. */
	private void redrawAt(double shadow) {
		for (int i = 0; i < floor.length; i++) {
			boolean want = between(angle[i], shadow) <= Math.toRadians(WEDGE_HALF_DEGREES[2]);
			if (want != drawn[i]) {
				drawn[i] = want;
				level.setBlock(floor[i], want ? DARK : original[i], Block.UPDATE_CLIENTS);
			}
		}
	}
}
