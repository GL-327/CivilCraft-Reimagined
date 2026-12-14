package com.civilcraft.world.boss;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.slayer.Body;
import com.civilcraft.slayer.Kit;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.world.miscopy.Miscopies;
import com.civilcraft.world.structure.Arenas;
import com.civilcraft.world.structure.StructureSpec;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/**
 * Highwater: a tidal flat that came through with its tide and no sea. Real water rises and falls in the basin of the Dry
 * Harbour a layer at a time, a bell ahead of every change. In the water the boss takes a tenth of what hits it and on ground
 * the tide has left it takes all of it. It follows the water, so fighters make it fast at a bollard and wait for the ebb.
 * Each phase is fought one terrace lower.
 */
final class Highwater extends ArenaFight {
	static final double RAW_PER_PERCENT = 40;
	static final MoveSpec BREAKER = new MoveSpec("Breaker", 40, 45, 14);
	static final MoveSpec UNDERTOW = new MoveSpec("Undertow", 30, 25, 18);
	static final MoveSpec TIDEWALKERS = new MoveSpec("Tidewalkers", 40, 0, 28);
	static final double BASIC_PERCENT = 12;
	/** What a hit does while the boss stands in water. */
	static final double IN_WATER = 0.1;
	static final double[] TIDE_PHASES = {0.66, 0.33};
	/** The terrace each phase is fought on, which is also the name of its zone in the spec. */
	static final String[] TERRACES = {"quay", "shelf", "floor"};
	static final String[] PHASE_NAMES = {"Highwater", "Highwater: the shelf", "Highwater: the floor"};
	static final String SPEC = "dry_harbour";

	static final MobType TYPE = MobType.define("highwater", EntityTypes.DROWNED)
		.name("Highwater").family(Family.of(EntityTypes.DROWNED)).level(34).hp(150_000)
		.damage(RAW_PER_PERCENT * BASIC_PERCENT).defense(30).scale(3);

	static final Rewards.Table TABLE = new Rewards.Table("tide_glass", new int[] {3, 2, 1}, new double[] {1, 1, 1},
		new long[] {40_000, 25_000, 10_000}, List.of(
			new Rewards.Rare("tide_table", 0.06, 0), new Rewards.Rare("breaker_cutlass", 0.04, 0), new Rewards.Rare("slackwater_chestplate", 0.05, 0)));

	/** Where the water stands: dry, to the top of the shelf, to the top of the quay, and the same height reached fast. */
	enum Mark {
		DRY, FLOOR, SHELF, SPRING;

		/** The y, in spec cells, of the top layer of water at this mark. */
		int top(StructureSpec.Harbour harbour) {
			return switch (this) {
				case DRY -> harbour.floorY();
				case FLOOR -> harbour.shelfY();
				default -> harbour.quayY();
			};
		}
	}

	private static final int COLOUR = 0x3A8DDE;
	private static final int BELL_TICKS = 60;
	private static final int LAYER_TICKS = 60;
	private static final int SPRING_LAYER_TICKS = 40;
	private static final int[] HOLD_TICKS = {500, 400, 300, 140};
	private static final int MOOR_TICKS = 400;
	private static final double MOOR_REACH = 40;
	private static final double SWIM_SPEED = 0.22;
	private static final double SURFACE = 0.89;
	private static final double BREAKER_WIDTH = 5;
	private static final double BREAKER_KNOCKBACK = 1.1;
	private static final double UNDERTOW_PULL = 1.1;
	private static final double UNDERTOW_LIFT = 0.45;
	private static final int WALKER_CAP = 6;
	private static final int DRAIN_STEPS = 10;
	private static final int DRAIN_STEP_TICKS = 5;
	private static final List<Highwater> LIVE = new ArrayList<>();

	private final List<List<BlockPos>> water = new ArrayList<>();
	private final List<List<BlockPos>> plugs = new ArrayList<>();
	private final List<List<BlockPos>> cells = new ArrayList<>();
	private final List<List<BlockState>> saved = new ArrayList<>();
	private final List<Mob> walkers = new ArrayList<>();
	private final Set<Integer> lines = new HashSet<>();
	private final Move walkersMove;
	private int[][] stand = new int[0][0];
	private Arenas.Box basin;
	private StructureSpec.Harbour harbour;
	private List<Arenas.Bollard> bollards = List.of();
	private int top;
	private int goal;
	private Mark mark = Mark.DRY;
	private Mark pending = Mark.DRY;
	private int bellLeft = -1;
	private int stepWait;
	private int pace = LAYER_TICKS;
	private int hold = 1;
	private boolean moored;
	private int mooredFor;
	private Vec3 held = Vec3.ZERO;
	private boolean won;
	private int clock;

	Highwater(ServerLevel level, Vec3 centre, int participants) {
		super(TYPE, TABLE, COLOUR, SPEC, level, centre, participants);
		selfMoving();
		basicAttack(raw(RAW_PER_PERCENT, BASIC_PERCENT), 1.8);
		walkersMove = TIDEWALKERS.move(this::raiseWalkers).range(0, 60);
		move(BREAKER.move(this::breaker).range(0, 60));
		move(UNDERTOW.move(this::undertow).range(0, 60).fromPhase(2).when(fight -> top > harbour.floorY()));
		move(walkersMove);
		for (int i = 0; i < TIDE_PHASES.length; i++) {
			int next = i + 1;
			phase(TIDE_PHASES[i], () -> rename(PHASE_NAMES[next]));
		}
	}

	/** One bollard for up to four fighters, two for up to eight, three beyond. */
	static int bollardsNeeded(int fighters) {
		return fighters <= 4 ? 1 : fighters <= 8 ? 2 : 3;
	}

	/** Lets a player make the boss fast by using a bollard. Registered once. */
	static void hook() {
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
			if (!(player instanceof ServerPlayer fighter) || hand != InteractionHand.MAIN_HAND || LIVE.isEmpty()) {
				return InteractionResult.PASS;
			}
			for (Highwater fight : List.copyOf(LIVE)) {
				if (fight.level == world && fight.moor(fighter, hit.getBlockPos())) {
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		});
	}

	// The ground.

	@Override
	protected void dressArena() {
		Arenas.Arena arena = arena();
		harbour = arena.harbour();
		basin = arena.basin();
		bollards = arena.bollards();
		survey(arena);
		BlockPos spawn = arena.cell(22, 1, 18);
		boss().teleportTo(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5);
		boss().setNoAi(true);
		boss().setNoGravity(true);
		hideBody(boss());
		barColour(BossEvent.BossBarColor.BLUE);
		Body body = Body.on(boss())
			.block(Blocks.DARK_PRISMARINE.defaultBlockState(), 0, 1.2, 0, 3.2f, 2.4f, 3.2f)
			.block(Blocks.PRISMARINE_BRICKS.defaultBlockState(), 0, 3.4, 0, 2.2f, 2.2f, 2.2f)
			.block(Blocks.SEA_LANTERN.defaultBlockState(), 0, 5.0, 0, 1.0f, 1.0f, 1.0f)
			.block(Blocks.DRIED_KELP_BLOCK.defaultBlockState(), 1.9, 2.2, 0, 0.8f, 3.0f, 0.8f)
			.block(Blocks.DRIED_KELP_BLOCK.defaultBlockState(), -1.9, 2.2, 0.6, 0.8f, 3.4f, 0.8f);
		body.start();
		LIVE.add(this);
		onCleanup(() -> {
			LIVE.remove(this);
			body.stop();
			walkers.forEach(Mob::discard);
			if (!won) {
				empty();
			}
		});
	}

	/**
	 * Reads the harbour once: which cells the water may fill, what stands in each column and what every cell of the footprint
	 * was. Air next to the basin that the water could run out through gets a structure void for as long as water stands at
	 * that height, so none leaves the ground the arena covers.
	 */
	private void survey(Arenas.Arena arena) {
		StructureSpec spec = arena.spec();
		int low = harbour.floorY() + 1;
		int layers = harbour.quayY() - harbour.floorY();
		stand = new int[basin.maxX() - basin.minX() + 1][basin.maxZ() - basin.minZ() + 1];
		for (int[] column : stand) {
			java.util.Arrays.fill(column, -1);
		}
		boolean[][][] fill = new boolean[layers][spec.sizeX()][spec.sizeZ()];
		for (int i = 0; i < layers; i++) {
			water.add(new ArrayList<>());
			plugs.add(new ArrayList<>());
			cells.add(new ArrayList<>());
			saved.add(new ArrayList<>());
		}
		for (int x = 0; x < spec.sizeX(); x++) {
			for (int z = 0; z < spec.sizeZ(); z++) {
				boolean inside = x >= harbour.minX() && x <= harbour.maxX() && z >= harbour.minZ() && z <= harbour.maxZ();
				for (int i = 0; i < layers; i++) {
					BlockPos at = arena.cell(x, low + i, z);
					BlockState state = level.getBlockState(at);
					cells.get(i).add(at);
					saved.get(i).add(state);
					if (inside && state.isAir()) {
						fill[i][x][z] = true;
						water.get(i).add(at);
					}
				}
				if (inside) {
					for (int y = harbour.quayY() + 1; y >= harbour.floorY(); y--) {
						BlockPos at = arena.cell(x, y, z);
						if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
							stand[at.getX() - basin.minX()][at.getZ() - basin.minZ()] = y + 1 - harbour.floorY();
							break;
						}
					}
				}
			}
		}
		for (int i = 0; i < layers; i++) {
			for (int x = 0; x < spec.sizeX(); x++) {
				for (int z = 0; z < spec.sizeZ(); z++) {
					if (fill[i][x][z] || !level.getBlockState(arena.cell(x, low + i, z)).isAir() || !touches(fill[i], x, z)) {
						continue;
					}
					plugs.get(i).add(arena.cell(x, low + i, z));
				}
			}
		}
	}

	private static boolean touches(boolean[][] layer, int x, int z) {
		return x > 0 && layer[x - 1][z] || x + 1 < layer.length && layer[x + 1][z] || z > 0 && layer[x][z - 1] || z + 1 < layer[x].length && layer[x][z + 1];
	}

	// The tide.

	int top() {
		return top;
	}

	Mark mark() {
		return mark;
	}

	/** Puts the water at {@code to} at once, a layer at a time and without the bell. */
	void setTop(int to) {
		while (top < to && top < harbour.quayY()) {
			rise();
		}
		while (top > to && top > harbour.floorY()) {
			fall();
		}
		goal = top;
	}

	private void rise() {
		int layer = top - harbour.floorY();
		top++;
		for (BlockPos at : plugs.get(layer)) {
			level.setBlock(at, Blocks.STRUCTURE_VOID.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		BlockState wet = Blocks.WATER.defaultBlockState();
		for (BlockPos at : water.get(layer)) {
			level.setBlock(at, wet, Block.UPDATE_CLIENTS);
		}
	}

	private void fall() {
		top--;
		putBack(top - harbour.floorY());
	}

	/** Every cell of one layer of the footprint goes back to what it was: the water, the plugs and anything it waterlogged. */
	private void putBack(int layer) {
		List<BlockPos> at = cells.get(layer);
		List<BlockState> was = saved.get(layer);
		for (int i = 0; i < at.size(); i++) {
			if (level.getBlockState(at.get(i)) != was.get(i)) {
				level.setBlock(at.get(i), was.get(i), Block.UPDATE_CLIENTS);
			}
		}
	}

	/** Takes all the water out now. */
	private void empty() {
		for (int layer = 0; layer < cells.size(); layer++) {
			putBack(layer);
		}
		top = harbour.floorY();
		goal = top;
	}

	private void tide() {
		if (bellLeft >= 0) {
			if (bellLeft-- == 0) {
				change();
			}
			return;
		}
		if (top != goal) {
			if (--stepWait <= 0) {
				if (top < goal) {
					rise();
				} else {
					fall();
				}
				stepWait = pace;
			}
			return;
		}
		if (--hold <= 0) {
			ring(following());
		}
	}

	/** The mark that comes next: each phase has its own turn of the tide. */
	private Mark following() {
		return switch (phase()) {
			case 1 -> mark == Mark.SHELF ? Mark.FLOOR : Mark.SHELF;
			case 2 -> mark == Mark.FLOOR ? Mark.SHELF : Mark.FLOOR;
			default -> mark == Mark.DRY ? Mark.SPRING : Mark.DRY;
		};
	}

	/** The bell, then the change. The spring tide has two bells. */
	void ring(Mark next) {
		pending = next;
		bellLeft = BELL_TICKS;
		Vec3 at = boss().position().add(0, 4, 0);
		Sfx.play(level, at, SoundEvents.BELL_BLOCK, 3f, 0.7f);
		if (next == Mark.SPRING) {
			Tasks.later(12, () -> Sfx.play(level, at, SoundEvents.BELL_BLOCK, 3f, 0.55f));
		}
		String said = next.top(harbour) > top ? "&9The tide is coming in." : "&9The tide is going out.";
		for (ServerPlayer player : present()) {
			Txt.actionBar(player, next == Mark.SPRING ? "&9&lSpring tide. Climb." : said);
		}
	}

	private void change() {
		mark = pending;
		goal = mark.top(harbour);
		pace = mark == Mark.SPRING ? SPRING_LAYER_TICKS : LAYER_TICKS;
		stepWait = 1;
		hold = HOLD_TICKS[mark.ordinal()];
		if (goal > top) {
			release("&9The line goes slack as the water comes in.");
			if (walkers.stream().filter(Mob::isAlive).count() < WALKER_CAP - 1) {
				castNext(walkersMove);
			}
		}
	}

	/** Whether the boss stands in water, which is what takes nine tenths off a hit. */
	boolean inWater() {
		return level.getFluidState(BlockPos.containing(boss().position())).is(FluidTags.WATER);
	}

	@Override
	protected void struck(Strike strike) {
		if (isBody(strike.victim()) && inWater()) {
			strike.multiply(IN_WATER);
		}
	}

	// The boss follows the water.

	boolean moored() {
		return moored;
	}

	/** The terrace the boss is fought on now. */
	String terrace() {
		return TERRACES[Math.min(phase(), TERRACES.length) - 1];
	}

	/**
	 * A player uses the bollard at {@code clicked}. It counts when it is on the terrace the boss is on and the boss is near
	 * enough. Enough bollards for the crowd hold it where it is until the tide next comes in.
	 */
	boolean moor(ServerPlayer player, BlockPos clicked) {
		int index = -1;
		for (int i = 0; i < bollards.size(); i++) {
			if (bollards.get(i).pos().equals(clicked)) {
				index = i;
			}
		}
		if (index < 0 || !present().contains(player)) {
			return false;
		}
		Arenas.Bollard bollard = bollards.get(index);
		if (!bollard.terrace().equals(terrace())) {
			Txt.actionBar(player, "&7Highwater is not on this terrace.");
			return true;
		}
		if (moored) {
			Txt.actionBar(player, "&7Highwater is already fast.");
			return true;
		}
		if (boss().position().distanceTo(Vec3.atCenterOf(clicked)) > MOOR_REACH) {
			Txt.actionBar(player, "&7The line will not reach.");
			return true;
		}
		tie(index);
		return true;
	}

	/** One more bollard has a line on the boss. With enough of them for the crowd it is fast. */
	void tie(int index) {
		lines.add(index);
		int needed = bollardsNeeded(counted());
		Sfx.play(level, Vec3.atCenterOf(bollards.get(index).pos()), SoundEvents.ANVIL_USE, 0.8f, 1.6f);
		if (lines.size() < needed) {
			for (ServerPlayer each : present()) {
				Txt.actionBar(each, "&9A line is out. " + lines.size() + " of " + needed + " bollards.");
			}
			return;
		}
		moored = true;
		mooredFor = 0;
		held = boss().position();
		Sfx.play(level, boss().position(), SoundEvents.ANVIL_LAND, 1.5f, 0.7f);
		for (ServerPlayer each : present()) {
			Txt.actionBar(each, "&9&lHighwater is fast.");
		}
	}

	private void release(String message) {
		lines.clear();
		if (moored) {
			moored = false;
			for (ServerPlayer player : present()) {
				Txt.actionBar(player, message);
			}
		}
	}

	/** The column of the basin that {@code x}, {@code z} is over: its standing height, or -1 when it is not in the basin. */
	private int standAt(double x, double z) {
		int i = (int) Math.floor(x) - basin.minX();
		int j = (int) Math.floor(z) - basin.minZ();
		return i < 0 || j < 0 || i >= stand.length || j >= stand[i].length ? -1 : stand[i][j];
	}

	/** Where the boss may go: inside the zone of this phase, and on water when there is any, else on the floor. */
	private boolean allowed(double x, double z) {
		int s = standAt(x, z);
		Arenas.Box zone = arena().zone(terrace());
		if (s < 0 || zone != null && !zone.contains(x, z)) {
			return false;
		}
		return s <= Math.max(top - harbour.floorY(), 1);
	}

	private void drift() {
		Mob boss = boss();
		if (moored) {
			boss.setPos(held.x, held.y, held.z);
			boss.setDeltaMovement(Vec3.ZERO);
			return;
		}
		Vec3 now = boss.position();
		ServerPlayer watched = Kit.nearest(present(), now);
		double x = now.x;
		double z = now.z;
		if (!allowed(x, z)) {
			Vec3 refuge = refuge(now);
			x = refuge.x;
			z = refuge.z;
		} else if (watched != null) {
			double dx = watched.getX() - x;
			double dz = watched.getZ() - z;
			double length = Math.hypot(dx, dz);
			if (length > 2.5) {
				double step = Math.min(SWIM_SPEED, length - 2.5);
				double nx = x + dx / length * step;
				double nz = z + dz / length * step;
				if (allowed(nx, nz)) {
					x = nx;
					z = nz;
				} else if (allowed(nx, z)) {
					x = nx;
				} else if (allowed(x, nz)) {
					z = nz;
				}
			}
		}
		double want = (arena().ground() + harbour.floorY()) + wantHeight(x, z);
		double y = Math.abs(want - now.y) < 0.05 ? want : now.y + (want - now.y) * 0.25;
		boss.setPos(x, y, z);
		boss.setDeltaMovement(Vec3.ZERO);
		if (watched != null) {
			float yaw = (float) Math.toDegrees(Math.atan2(-(watched.getX() - x), watched.getZ() - z));
			boss.setYRot(yaw);
			boss.setYHeadRot(yaw);
			boss.setYBodyRot(yaw);
		}
	}

	/** Blocks above the harbour floor course: the water's surface where there is water, else the ground. */
	private double wantHeight(double x, double z) {
		int s = standAt(x, z);
		int depth = top - harbour.floorY();
		return depth > 0 && s >= 0 && s <= depth ? depth + SURFACE : Math.max(s, 1);
	}

	/** The nearest place the boss may be, for when the water leaves the one it is in. */
	private Vec3 refuge(Vec3 from) {
		Vec3 best = from;
		double nearest = Double.MAX_VALUE;
		for (int i = 0; i < stand.length; i++) {
			for (int j = 0; j < stand[i].length; j++) {
				double x = basin.minX() + i + 0.5;
				double z = basin.minZ() + j + 0.5;
				double distance = (x - from.x) * (x - from.x) + (z - from.z) * (z - from.z);
				if (distance < nearest && allowed(x, z)) {
					nearest = distance;
					best = new Vec3(x, from.y, z);
				}
			}
		}
		double length = Math.hypot(best.x - from.x, best.z - from.z);
		return length <= SWIM_SPEED ? best : from.add((best.x - from.x) / length * SWIM_SPEED, 0, (best.z - from.z) / length * SWIM_SPEED);
	}

	private void rope() {
		for (int index : lines) {
			Vec3 from = Vec3.atCenterOf(bollards.get(index).pos());
			Sfx.line(level, from, boss().position().add(0, 1.2, 0), ParticleTypes.CRIT, 0.8);
		}
	}

	@Override
	protected void tickBody() {
		clock++;
		if (harbour == null) {
			return;
		}
		tide();
		drift();
		if (moored) {
			if (++mooredFor >= MOOR_TICKS) {
				release("&9The line parts.");
			} else if (clock % 10 == 0) {
				rope();
			}
		} else if (clock % 200 == 0 && !lines.isEmpty()) {
			lines.clear();
		}
	}

	// Moves.

	private boolean sees(Vec3 from, ServerPlayer player) {
		ClipContext clip = new ClipContext(from, player.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty());
		return level.clip(clip).getType() == HitResult.Type.MISS;
	}

	/** A wave runs along the terrace the target stands on, end to end. Anyone it reaches in the open is thrown into the basin. */
	private void breaker(BossFight fight, LivingEntity target, int windup) {
		fight.face(target.position());
		fight.cue(SoundEvents.BELL_BLOCK, 0.6f);
		Vec3 spot = target.position();
		double halfX = (basin.maxX() + 1 - basin.minX()) / 2.0;
		double halfZ = (basin.maxZ() + 1 - basin.minZ()) / 2.0;
		boolean alongX = Math.abs(spot.z - basin.centreZ()) / halfZ >= Math.abs(spot.x - basin.centreX()) / halfX;
		double y = spot.y + 0.1;
		Vec3 from = alongX ? new Vec3(basin.minX(), y, spot.z) : new Vec3(spot.x, y, basin.minZ());
		Vec3 to = alongX ? new Vec3(basin.maxX() + 1, y, spot.z) : new Vec3(spot.x, y, basin.maxZ() + 1);
		double raw = raw(RAW_PER_PERCENT, BREAKER.percent());
		fight.mark(Telegraph.line(level, from, to, BREAKER_WIDTH, windup, Moves.RED), () -> {
			Sfx.line(level, from.add(0, 0.8, 0), to.add(0, 0.8, 0), ParticleTypes.SPLASH, 0.5);
			Sfx.play(level, boss().position(), SoundEvents.GENERIC_SPLASH, 2f, 0.5f);
			Vec3 eye = boss().position().add(0, 1.0, 0);
			Vec3 middle = new Vec3(basin.centreX(), y, basin.centreZ());
			for (ServerPlayer player : present()) {
				double across = alongX ? player.getZ() - from.z : player.getX() - from.x;
				if (Math.abs(across) <= BREAKER_WIDTH / 2 && Math.abs(player.getY() - y) < 3 && sees(eye, player)
					&& Damage.deal(player, boss(), Hit.mob(damage(raw)).knockback(0))) {
					Vec3 out = player.position().subtract(middle).multiply(1, 0, 1);
					Damage.knockback(player, player.position().add(out), BREAKER_KNOCKBACK);
				}
			}
		});
	}

	/** The water takes hold of one fighter and drags them to the boss. */
	private void undertow(BossFight fight, LivingEntity target, int windup) {
		fight.face(target.position());
		fight.cue(SoundEvents.GENERIC_SPLASH, 0.5f);
		Vec3 spot = target.position();
		double raw = raw(RAW_PER_PERCENT, UNDERTOW.percent());
		fight.mark(Telegraph.circle(level, spot, 2.5, windup, Moves.ORANGE), () -> {
			if (!(target instanceof ServerPlayer player) || !player.isAlive() || player.position().distanceTo(spot) > 3.5) {
				return;
			}
			Damage.deal(player, boss(), Hit.mob(damage(raw)).knockback(0));
			Vec3 toward = boss().position().subtract(player.position()).multiply(1, 0, 1).normalize();
			player.setDeltaMovement(toward.x * UNDERTOW_PULL, UNDERTOW_LIFT, toward.z * UNDERTOW_PULL);
			player.connection.send(new ClientboundSetEntityMotionPacket(player));
			Sfx.burst(level, player.position().add(0, 0.5, 0), ParticleTypes.BUBBLE, 24, 0.2);
		});
	}

	/** Tidewalkers climb out of the harbour floor at each rise, two a phase and one more. */
	private void raiseWalkers(BossFight fight, LivingEntity target, int windup) {
		fight.face(target.position());
		fight.cue(SoundEvents.BELL_BLOCK, 0.9f);
		Arenas.Box zone = arena().zone("floor");
		if (zone == null) {
			return;
		}
		walkers.removeIf(mob -> !mob.isAlive());
		int count = Math.min(phase() + 1, WALKER_CAP - walkers.size());
		for (int i = 0; i < count; i++) {
			double x = zone.minX() + 1 + level.getRandom().nextInt(Math.max(1, zone.maxX() - zone.minX() - 1)) + 0.5;
			double z = zone.minZ() + 1 + level.getRandom().nextInt(Math.max(1, zone.maxZ() - zone.minZ() - 1)) + 0.5;
			Vec3 at = new Vec3(x, arena().ground() + harbour.floorY() + 1, z);
			fight.mark(Telegraph.circle(level, at, 1.6, windup, Moves.ORANGE), () -> {
				Mob walker = Miscopies.guard(Miscopies.TIDEWALKER, level, at);
				if (walker != null) {
					walkers.add(walker);
				}
			});
		}
	}

	// The end.

	/** The water drains to the sump from the edges in and is gone, and the title says SLACK WATER. */
	@Override
	protected void onDefeat() {
		won = true;
		for (ServerPlayer player : present()) {
			Txt.title(player, "&9&lSLACK WATER", "", 5, 50, 20);
		}
		BlockPos sump = arena().sump();
		Vec3 drain = Vec3.atCenterOf(sump);
		Sfx.play(level, drain.add(0, 4, 0), SoundEvents.BELL_BLOCK, 3f, 0.5f);
		for (int step = 1; step <= DRAIN_STEPS; step++) {
			int stage = step;
			Tasks.later(step * DRAIN_STEP_TICKS, () -> {
				double reach = 32.0 * (DRAIN_STEPS - stage) / DRAIN_STEPS;
				drainBeyond(drain, reach);
				Sfx.burst(level, drain.add(0, 0.5, 0), ParticleTypes.BUBBLE_POP, 20, 0.3);
			});
		}
		Tasks.later((DRAIN_STEPS + 2) * DRAIN_STEP_TICKS, this::empty);
	}

	/** Takes out every cell of water further than {@code reach} blocks from the sump. */
	private void drainBeyond(Vec3 drain, double reach) {
		for (int layer = 0; layer < cells.size(); layer++) {
			List<BlockPos> at = cells.get(layer);
			List<BlockState> was = saved.get(layer);
			for (int i = 0; i < at.size(); i++) {
				BlockPos pos = at.get(i);
				if (Math.hypot(pos.getX() + 0.5 - drain.x, pos.getZ() + 0.5 - drain.z) > reach && level.getBlockState(pos) != was.get(i)) {
					level.setBlock(pos, was.get(i), Block.UPDATE_CLIENTS);
				}
			}
		}
	}
}
