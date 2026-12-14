package com.civilcraft.world.boss;

import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.mobs.boss.Prop;
import com.civilcraft.slayer.Body;
import com.civilcraft.slayer.Kit;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Meteor;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Ashen Wyrm, the overworld's dragon fight. It is not a real Ender Dragon: that entity's AI belongs to the End
 * fight manager, it tears blocks out of the terrain, and its damage arrives through separate part entities that the
 * damage pipeline does not understand. Instead the head is a big invisible hitbox mob moved by script, four of the
 * eight body segments carry hitboxes that pass every blow on to the head's health, and everything you see is displays
 * following a trail the head lays down, so it can burrow through terrain without touching a block.
 *
 * <p>At 70, 40 and 15% HP it coils around the arena with its heart sealed; three ash vents have to be closed by
 * standing on them, taking fire, or the whole arena burns.
 */
final class AshenWyrm extends WorldBossFight {
	static final double RAW_PER_PERCENT = 100;
	static final int CRACK_FOLLOW_TICKS = 40;
	static final int ERUPT_WARNING_TICKS = 24;
	static final MoveSpec BREATH = new MoveSpec("Cinder Breath", 30, 15, 14);
	static final MoveSpec BURROW = new MoveSpec("Burrow and Erupt", CRACK_FOLLOW_TICKS + ERUPT_WARNING_TICKS, 55, 18);
	static final MoveSpec TAIL = new MoveSpec("Tail Sweep", 20, 40, 9);
	static final MoveSpec METEORS = new MoveSpec("Meteor Shower", 20, 35, 22);
	static final double BASIC_PERCENT = 12;
	static final double VENT_PERCENT_PER_SECOND = 5;
	static final double NOVA_PERCENT = 60;
	static final double[] HEART_PHASES = {0.70, 0.40, 0.15};

	static final MobType TYPE = MobType.define("ashen_wyrm", EntityTypes.GHAST)
		.name("The Ashen Wyrm").family(Family.of(EntityTypes.GHAST)).level(52).hp(150_000)
		.damage(RAW_PER_PERCENT * BASIC_PERCENT).defense(200).scale(1.3);
	static final MobType SEGMENT = MobType.define("wyrm_segment", EntityTypes.MAGMA_CUBE)
		.name("The Ashen Wyrm").level(52).hp(50_000_000).defense(200).scale(5);

	static final Rewards.Table TABLE = new Rewards.Table("wyrm_cinder_heart", new int[] {2, 1, 1}, new double[] {1, 1, 0.4},
		new long[] {120_000, 70_000, 30_000}, List.of(
			new Rewards.Rare("pet_cinder_drakeling", 0.015, 0),
			new Rewards.Rare("enchant_book:ember_edge:4", 0.08, 0), new Rewards.Rare("enchant_book:ember_edge:5", 0.02, 0)));

	private static final int SEGMENTS = 8;
	private static final int[] HITBOX_SEGMENTS = {2, 4, 6, 8};
	private static final double SPACING = 4.0;
	private static final double CIRCLE_RADIUS = 15;
	private static final double COIL_RADIUS = 11;
	private static final double CIRCLE_SPEED = 0.034;
	private static final double COIL_SPEED = 0.02;
	private static final double HEAD_SPEED_LIMIT = 1.0;
	private static final double BURROW_SPEED = 1.1;
	private static final double BURROWED = -7;
	private static final double BURROW_DEPTH_LIMIT = -3;
	private static final int TRAIL = 512;
	private static final double TRAIL_STEP = 0.5;
	private static final double BREATH_RANGE = 14;
	private static final int BREATH_PULSES = 6;
	private static final int BREATH_GAP_TICKS = 5;
	private static final double ERUPT_RADIUS = 5;
	private static final double TAIL_RADIUS = 6;
	private static final double TAIL_REACH = 9;
	private static final int METEOR_CIRCLES = 10;
	private static final int METEOR_GAP_TICKS = 8;
	private static final double METEOR_RADIUS = 3;
	private static final int VENTS = 3;
	private static final double VENT_RING = 19;
	private static final double VENT_RADIUS = 2.2;
	private static final int HEART_WINDOW_TICKS = 500;
	private static final int HEART_OPEN_TICKS = 200;
	private static final double HEART_BONUS = 2;
	private static final int NOVA_WARNING_TICKS = 40;
	private static final double NOVA_RADIUS = 40;
	private static final int VENT_COLOUR = 0xFF6A1A;
	private static final int CLOSED_COLOUR = 0x66CCFF;

	private enum Mode {
		CIRCLE, BURROW, COIL, CENTRE
	}

	private static final class Vent {
		final Vec3 at;
		double progress;
		boolean closed;
		Telegraph ring;

		Vent(Vec3 at) {
			this.at = at;
		}
	}

	private final double[] trailX = new double[TRAIL];
	private final double[] trailZ = new double[TRAIL];
	private final double[] trailD = new double[TRAIL];
	private final double[] sample = new double[4];
	private final List<Prop> hitboxes = new ArrayList<>();
	private final List<Vent> vents = new ArrayList<>();
	private final BlockDisplayElement[] plates = new BlockDisplayElement[SEGMENTS * 2];
	private Scene bodyScene;
	private Mode mode = Mode.CIRCLE;
	private int trailHead;
	private int trailCount;
	private double hx;
	private double hz;
	private double hd;
	private double angle;
	private Vec3 burrowTarget = Vec3.ZERO;
	private boolean scripted;
	private boolean sealed;
	private int heartEnds;
	private int openUntil;
	private int clock;

	AshenWyrm(ServerLevel level, Vec3 centre, int participants) {
		super(TYPE, TABLE, 0xFF5A1F, level, centre, participants);
		emerge(ARRIVAL_TICKS);
		selfMoving();
		basicAttack(raw(RAW_PER_PERCENT, BASIC_PERCENT), 1.8);
		move(BREATH.tune(cinderBreath(raw(RAW_PER_PERCENT, BREATH.percent()))).range(0, 60).when(fight -> !sealed));
		move(BURROW.tune(burrowAndErupt(raw(RAW_PER_PERCENT, BURROW.percent()))).range(0, 60).when(fight -> !sealed));
		move(TAIL.tune(tailSweep(raw(RAW_PER_PERCENT, TAIL.percent()))).range(0, 80).when(fight -> !sealed && tailTarget() != null));
		move(METEORS.tune(meteorShower(raw(RAW_PER_PERCENT, METEORS.percent()))).range(0, 60).when(fight -> !sealed));
		for (double below : HEART_PHASES) {
			phase(below, this::moltenHeart);
		}
	}

	@Override
	protected void dress() {
		hideBody(boss());
		BlockState black = Blocks.BLACKSTONE.defaultBlockState();
		BlockState basalt = Blocks.BASALT.defaultBlockState();
		BlockState magma = Blocks.MAGMA_BLOCK.defaultBlockState();
		Body head = Body.on(boss())
			.block(black, 0, 2.0, 0.2, 3.4f, 2.8f, 3.8f)
			.block(basalt, 0, 0.7, 0.8, 2.8f, 0.8f, 3.2f)
			.block(basalt, 1.3, 3.8, -0.6, 0.6f, 1.8f, 0.6f)
			.block(basalt, -1.3, 3.8, -0.6, 0.6f, 1.8f, 0.6f)
			.block(magma, 0.9, 2.5, 2.0, 0.6f, 0.5f, 0.3f)
			.block(magma, -0.9, 2.5, 2.0, 0.6f, 0.5f, 0.3f);
		head.start();
		onCleanup(head::stop);
		bodyScene = Scene.at(level, centre).budget(SceneVfx.Kind.ESSENTIAL, SEGMENTS * 2 + 4);
		for (int i = 0; i < SEGMENTS; i++) {
			BlockState shell = i % 2 == 0 ? black : basalt;
			plates[i * 2] = bodyScene.add(Displays.block(shell, Xf.identity().scale(0.01f)));
			plates[i * 2 + 1] = bodyScene.add(Displays.fullBright(Displays.block(magma, Xf.identity().scale(0.01f))));
		}
		bodyScene.start();
		onCleanup(bodyScene::stop);
		onCleanup(this::dropVents);
		for (int index : HITBOX_SEGMENTS) {
			Prop prop = Prop.plant(this, SEGMENT, centre.add(0, -SEGMENTS * 2, 0));
			prop.mob().setNoGravity(true);
			prop.mob().noPhysics = true;
			hitboxes.add(prop);
		}
	}

	// Damage: segments pass blows to the head.

	@Override
	protected double damageTakenScale() {
		if (sealed || hd < BURROW_DEPTH_LIMIT) {
			return 0;
		}
		return clock < openUntil ? HEART_BONUS : 1;
	}

	@Override
	protected void landed(LivingEntity victim, @Nullable Entity attacker, double amount) {
		for (Prop prop : hitboxes) {
			if (prop.mob() == victim) {
				victim.setHealth(victim.getMaxHealth());
				if (attacker instanceof ServerPlayer player && amount > 0 && boss().isAlive()) {
					// Both bodies have 200 defense, so what the segment lost is exactly what the head should lose.
					Damage.deal(boss(), player, Hit.trueDamage(amount).ignoringIFrames().knockback(0));
				}
				return;
			}
		}
	}

	// Movement.

	@Override
	protected void tickBody() {
		clock++;
		if (clock <= ARRIVAL_TICKS + 2) {
			return;
		}
		if (!scripted) {
			startScript();
		}
		// The base releases gravity and AI when the head has risen; the script owns the body from then on.
		boss().setNoGravity(true);
		boss().noPhysics = true;
		boss().setNoAi(true);
		moveHead();
		if (clock % 2 == 0) {
			placeBody();
		}
		if (sealed) {
			tickVents();
		} else if (mode == Mode.CENTRE && clock >= openUntil) {
			mode = Mode.CIRCLE;
		}
	}

	private void startScript() {
		scripted = true;
		hx = boss().getX();
		hz = boss().getZ();
		hd = 0;
		angle = Math.atan2(hz - centre.z, hx - centre.x);
		for (int i = 0; i < TRAIL; i++) {
			trailX[i] = hx;
			trailZ[i] = hz;
			trailD[i] = BURROWED;
		}
		trailCount = 1;
	}

	private void moveHead() {
		double wantX, wantZ, wantD;
		double limit = HEAD_SPEED_LIMIT;
		boolean casting = casting() != null;
		switch (mode) {
			case BURROW -> {
				wantX = burrowTarget.x;
				wantZ = burrowTarget.z;
				wantD = BURROWED;
				limit = BURROW_SPEED;
			}
			case CENTRE -> {
				wantX = centre.x;
				wantZ = centre.z;
				wantD = 0;
			}
			default -> {
				double radius = mode == Mode.COIL ? COIL_RADIUS : CIRCLE_RADIUS;
				if (!casting) {
					angle += mode == Mode.COIL ? COIL_SPEED : CIRCLE_SPEED;
				}
				wantX = centre.x + Math.cos(angle) * radius;
				wantZ = centre.z + Math.sin(angle) * radius;
				wantD = 0;
			}
		}
		double dx = wantX - hx, dz = wantZ - hz;
		double distance = Math.hypot(dx, dz);
		double step = mode == Mode.BURROW ? Math.min(distance, limit) : Math.min(distance * 0.1, limit);
		if (casting && mode != Mode.BURROW) {
			step = 0;
		}
		double oldX = hx, oldZ = hz;
		if (distance > 1e-6) {
			hx += dx / distance * step;
			hz += dz / distance * step;
		}
		hd += (wantD - hd) * 0.12;
		double y = Flight.ground(level, hx, hz, centre.y) + hd;
		boss().setPos(hx, y, hz);
		boss().setDeltaMovement(Vec3.ZERO);
		if (!casting && step > 0.05) {
			float yaw = (float) Math.toDegrees(Math.atan2(-(hx - oldX), hz - oldZ));
			boss().setYRot(yaw);
			boss().setYHeadRot(yaw);
			boss().setYBodyRot(yaw);
		}
		pushTrail();
		if (mode == Mode.BURROW && clock % 3 == 0 && hd < BURROW_DEPTH_LIMIT + 2) {
			level.sendParticles(ParticleTypes.POOF, hx, y - hd, hz, 6, 1.2, 0.2, 1.2, 0.02);
			level.sendParticles(ParticleTypes.LAVA, hx, y - hd + 0.4, hz, 2, 1.0, 0.1, 1.0, 0);
		}
	}

	private void pushTrail() {
		double dx = hx - trailX[trailHead], dz = hz - trailZ[trailHead];
		if (dx * dx + dz * dz < TRAIL_STEP * TRAIL_STEP && trailCount > 1) {
			trailD[trailHead] = hd;
			return;
		}
		trailHead = (trailHead + 1) % TRAIL;
		trailX[trailHead] = hx;
		trailZ[trailHead] = hz;
		trailD[trailHead] = hd;
		trailCount = Math.min(TRAIL, trailCount + 1);
	}

	/** The spot {@code behind} blocks back along the trail: x, z, height above the ground, and the heading in degrees. */
	private void sampleTrail(double behind) {
		double remaining = behind;
		int i = trailHead;
		for (int steps = 0; steps < trailCount - 1; steps++) {
			int j = (i - 1 + TRAIL) % TRAIL;
			double dx = trailX[i] - trailX[j], dz = trailZ[i] - trailZ[j];
			double length = Math.hypot(dx, dz);
			if (length >= remaining && length > 1e-9) {
				double f = remaining / length;
				sample[0] = trailX[i] - dx * f;
				sample[1] = trailZ[i] - dz * f;
				sample[2] = trailD[i] + (trailD[j] - trailD[i]) * f;
				sample[3] = Math.toDegrees(Math.atan2(-dx, dz));
				return;
			}
			remaining -= length;
			i = j;
		}
		sample[0] = trailX[i];
		sample[1] = trailZ[i];
		sample[2] = trailD[i];
		sample[3] = boss().getYRot();
	}

	/** Lays each segment, and the hitbox of four of them, along the trail on the ground at that point. */
	private void placeBody() {
		int hitbox = 0;
		for (int k = 1; k <= SEGMENTS; k++) {
			sampleTrail(SPACING * k);
			double width = 3.8 - 0.28 * k;
			double height = width * 0.85;
			double ground = Flight.ground(level, sample[0], sample[1], centre.y);
			double y = ground + Math.min(sample[2], 0) + height / 2;
			float yaw = (float) sample[3];
			Xf shell = Xf.at(sample[0] - centre.x, y - centre.y, sample[1] - centre.z).rotY(-yaw).scale((float) width, (float) height, (float) (width * 1.5)).centered();
			Xf stripe = Xf.at(sample[0] - centre.x, y - centre.y + height * 0.35, sample[1] - centre.z).rotY(-yaw)
				.scale((float) (width * 0.5), (float) (height * 0.6), (float) (width * 1.1)).centered();
			bodyScene.tween(plates[(k - 1) * 2], shell, 2);
			bodyScene.tween(plates[(k - 1) * 2 + 1], stripe, 2);
			if (hitbox < HITBOX_SEGMENTS.length && HITBOX_SEGMENTS[hitbox] == k) {
				Prop prop = hitboxes.get(hitbox++);
				if (prop.standing()) {
					prop.mob().setPos(sample[0], ground + Math.min(sample[2], 0) - 1.3, sample[1]);
				}
			}
		}
	}

	/** Where the tail ends, at ground level, and which way it points away from the body. */
	private Vec3 tailTip() {
		sampleTrail(SPACING * SEGMENTS);
		return new Vec3(sample[0], Flight.ground(level, sample[0], sample[1], centre.y), sample[1]);
	}

	private Vec3 tailDirection() {
		sampleTrail(SPACING * SEGMENTS);
		double x = sample[0], z = sample[1];
		sampleTrail(SPACING * (SEGMENTS - 1));
		return Kit.flat(new Vec3(x - sample[0], 0, z - sample[1]));
	}

	private @Nullable ServerPlayer tailTarget() {
		if (!scripted) {
			return null;
		}
		Vec3 tip = tailTip();
		ServerPlayer near = Kit.nearest(present(), tip);
		return near != null && Math.hypot(near.getX() - tip.x, near.getZ() - tip.z) <= TAIL_REACH ? near : null;
	}

	private Vec3 groundOf(Vec3 point) {
		return new Vec3(point.x, Flight.ground(level, point.x, point.z, point.y), point.z);
	}

	// Moves.

	/** A cone from the rearing head; standing in it for the full second and a half is more than a life. */
	private Move cinderBreath(double raw) {
		double pulse = raw;
		return Move.of(BREATH.name(), (fight, target, windup) -> {
			Vec3 from = groundOf(boss().position());
			Vec3 direction = Kit.flat(target.position().subtract(from));
			fight.face(from.add(direction));
			fight.cue(SoundEvents.ENDER_DRAGON_GROWL, 0.8f);
			Telegraph marker = Telegraph.cone(level, from, direction, 70, BREATH_RANGE, windup, Moves.ORANGE);
			fight.mark(marker, () -> {
				for (int i = 0; i < BREATH_PULSES; i++) {
					fight.after(i * BREATH_GAP_TICKS, () -> {
						fight.hit(marker, pulse, 0, from, true);
						Vec3 mouth = from.add(0, 2.2, 0);
						for (int ray = -2; ray <= 2; ray++) {
							Vec3 end = from.add(Kit.rotate(direction, Math.toRadians(ray * 14)).scale(BREATH_RANGE)).add(0, 0.5, 0);
							Sfx.line(level, mouth, end, ParticleTypes.FLAME, 1.0);
						}
						Sfx.play(level, from, SoundEvents.BLAZE_SHOOT.value(), 2f, 0.6f);
					});
				}
			});
		}).recovery(1.6);
	}

	/**
	 * The head dives under the ground. A crack runs to the chosen fighter and keeps following them for forty ticks, then
	 * stops; twenty-four ticks later the ground erupts there.
	 */
	private Move burrowAndErupt(double raw) {
		return Move.of(BURROW.name(), (fight, target, windup) -> {
			mode = Mode.BURROW;
			burrowTarget = target.position();
			fight.cue(SoundEvents.WARDEN_DIG, 1.0f);
			Sfx.play(level, boss().position(), SoundEvents.GENERIC_EXPLODE.value(), 1.5f, 0.5f);
			for (int t = 0; t < CRACK_FOLLOW_TICKS; t += 4) {
				fight.after(t, () -> {
					burrowTarget = target.position();
					Vec3 from = groundOf(boss().position()), to = groundOf(target.position());
					fight.mark(Telegraph.line(level, from, to, 1.4, 8, Moves.ORANGE), () -> {
					});
					Sfx.line(level, from.add(0, 0.2, 0), to.add(0, 0.2, 0), ParticleTypes.LAVA, 3);
				});
			}
			fight.after(CRACK_FOLLOW_TICKS, () -> {
				Vec3 spot = groundOf(target.position());
				burrowTarget = spot;
				Telegraph marker = Telegraph.circle(level, spot, ERUPT_RADIUS, ERUPT_WARNING_TICKS, Moves.RED);
				Sfx.play(level, spot, SoundEvents.WARDEN_TENDRIL_CLICKS, 2f, 0.6f);
				fight.mark(marker, () -> erupt(fight, marker, spot, raw));
			});
		}).recovery(1.5);
	}

	private void erupt(BossFight fight, Telegraph marker, Vec3 spot, double raw) {
		hx = spot.x;
		hz = spot.z;
		angle = Math.atan2(hz - centre.z, hx - centre.x);
		mode = Mode.CIRCLE;
		hd = BURROWED;
		fight.hit(marker, raw, 1.2, spot);
		BlockState ground = level.getBlockState(BlockPos.containing(spot).below());
		Erupt.spikes(level, spot, ERUPT_RADIUS, 14, ground.isAir() ? Blocks.BASALT.defaultBlockState() : ground, Erupt.Options.DEFAULT);
		Shockwave.ring(level, spot, ERUPT_RADIUS + 1, Shockwave.Options.DEFAULT);
		Sfx.play(level, spot, SoundEvents.WARDEN_EMERGE, 2f, 0.8f);
	}

	/** A half-circle around the tail tip, on the side away from the body. */
	private Move tailSweep(double raw) {
		return Move.of(TAIL.name(), (fight, target, windup) -> {
			Vec3 tip = tailTip();
			Vec3 away = tailDirection();
			fight.cue(SoundEvents.RAVAGER_ATTACK, 0.6f);
			Telegraph marker = Telegraph.cone(level, tip, away, 180, TAIL_RADIUS, windup, Moves.RED);
			fight.mark(marker, () -> {
				fight.hit(marker, raw, 1.4, tip);
				Sfx.circle(level, tip.add(0, 0.5, 0), TAIL_RADIUS * 0.8, ParticleTypes.CLOUD, 30);
				Sfx.play(level, tip, SoundEvents.PLAYER_ATTACK_SWEEP, 2f, 0.5f);
			});
		}).recovery(0.8);
	}

	/** Ten circles, one every eight ticks over four seconds, each on a fighter as it is laid. */
	private Move meteorShower(double raw) {
		return Move.of(METEORS.name(), (fight, target, windup) -> {
			fight.cue(SoundEvents.EVOKER_PREPARE_SUMMON, 0.6f);
			for (int i = 0; i < METEOR_CIRCLES; i++) {
				int index = i;
				fight.after(i * METEOR_GAP_TICKS, () -> {
					List<ServerPlayer> players = fight.present();
					if (players.isEmpty()) {
						return;
					}
					Vec3 spot = players.get(index % players.size()).position();
					Telegraph marker = Telegraph.circle(level, spot, METEOR_RADIUS, windup, Moves.RED);
					int fall = windup - 2;
					Meteor.Options options = new Meteor.Options(fall, 30, 8, 2.0f, Meteor.Options.DEFAULT.block(), Meteor.Options.DEFAULT.colour());
					Meteor.fall(level, spot, options, () -> {
					});
					fight.mark(marker, () -> fight.hit(marker, raw, 0.6, spot));
				});
			}
		}).recovery(METEOR_CIRCLES * METEOR_GAP_TICKS / 20.0);
	}

	// Molten Heart.

	private void moltenHeart() {
		sealed = true;
		heartEnds = clock + HEART_WINDOW_TICKS;
		mode = Mode.COIL;
		vents.clear();
		double offset = level.getRandom().nextDouble() * Math.PI * 2;
		for (int i = 0; i < VENTS; i++) {
			double a = offset + Math.PI * 2 * i / VENTS;
			Vent vent = new Vent(Kit.ground(level, centre.x + Math.cos(a) * VENT_RING, centre.z + Math.sin(a) * VENT_RING, centre.y));
			vent.ring = mark(Telegraph.circle(level, vent.at, VENT_RADIUS, HEART_WINDOW_TICKS, Moves.ORANGE), () -> {
			});
			vents.add(vent);
		}
		Sfx.play(level, centre, SoundEvents.ENDER_DRAGON_GROWL, 3f, 0.5f);
		for (ServerPlayer player : present()) {
			Txt.title(player, "&6&lMOLTEN HEART", "&7Stand on a vent to close it. Together is faster", 5, 40, 10);
		}
	}

	private void tickVents() {
		if (clock % 5 == 0) {
			stepVents();
		}
		if (vents.stream().allMatch(vent -> vent.closed)) {
			openHeart();
		} else if (clock >= heartEnds) {
			ashNova();
		}
	}

	private void stepVents() {
		for (Vent vent : vents) {
			if (vent.closed) {
				level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, vent.at.x, vent.at.y + 0.3, vent.at.z, 3, 0.6, 0.2, 0.6, 0.01);
				continue;
			}
			List<ServerPlayer> standing = new ArrayList<>();
			for (ServerPlayer player : present()) {
				if (Math.hypot(player.getX() - vent.at.x, player.getZ() - vent.at.z) <= VENT_RADIUS) {
					standing.add(player);
				}
			}
			level.sendParticles(ParticleTypes.FLAME, vent.at.x, vent.at.y + 0.4, vent.at.z, 8, 0.7, 1.4, 0.7, 0.03);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, vent.at.x, vent.at.y + 1, vent.at.z, 3, 0.5, 1.8, 0.5, 0.02);
			if (standing.isEmpty()) {
				vent.progress = Math.max(0, vent.progress - 0.03);
				continue;
			}
			// Five seconds alone, 2.5 with two, 1.7 with three: progress per five ticks is the head count over twenty.
			vent.progress += Math.min(standing.size(), 3) * 0.05;
			for (ServerPlayer player : standing) {
				Txt.actionBar(player, "&6Closing the vent " + Math.min(100, (int) (vent.progress * 100)) + "%");
				if (clock % 10 == 0) {
					Damage.deal(player, boss(), Hit.mob(damage(raw(RAW_PER_PERCENT, VENT_PERCENT_PER_SECOND) / 2)).knockback(0));
				}
			}
			if (vent.progress >= 1) {
				vent.closed = true;
				vent.ring.cancel();
				vent.ring = mark(Telegraph.circle(level, vent.at, VENT_RADIUS, HEART_WINDOW_TICKS, CLOSED_COLOUR), () -> {
				});
				credit(standing);
				Sfx.play(level, vent.at, SoundEvents.FIRE_EXTINGUISH, 2f, 0.8f);
			}
		}
	}

	/** All three closed: the wyrm drops its head to the middle of the arena and the heart is exposed for ten seconds. */
	private void openHeart() {
		sealed = false;
		openUntil = clock + HEART_OPEN_TICKS;
		mode = Mode.CENTRE;
		Shockwave.ring(level, centre, 8, Shockwave.Options.DEFAULT);
		Sfx.play(level, centre, SoundEvents.WARDEN_EMERGE, 3f, 0.6f);
		for (ServerPlayer player : present()) {
			Txt.actionBar(player, "&aThe heart is open: double damage");
		}
		dropVents();
	}

	/** Out of time: a warning, then the whole arena burns except where a closed vent shelters the fighter. */
	private void ashNova() {
		sealed = false;
		mode = Mode.CIRCLE;
		List<Vec3> shelters = vents.stream().filter(vent -> vent.closed).map(vent -> vent.at).toList();
		double raw = raw(RAW_PER_PERCENT, NOVA_PERCENT);
		Sfx.play(level, centre, SoundEvents.WARDEN_ROAR, 2f, 0.6f);
		Telegraph warning = Telegraph.circle(level, centre, NOVA_RADIUS, NOVA_WARNING_TICKS, Moves.PURPLE);
		mark(warning, () -> {
			for (ServerPlayer player : present()) {
				boolean safe = shelters.stream().anyMatch(at -> Math.hypot(player.getX() - at.x, player.getZ() - at.z) <= VENT_RADIUS + 0.5);
				if (!safe && Math.hypot(player.getX() - centre.x, player.getZ() - centre.z) <= NOVA_RADIUS) {
					Damage.deal(player, boss(), Hit.mob(damage(raw)).knockback(0));
				}
			}
			Shockwave.ring(level, centre, 20, Shockwave.Options.DEFAULT);
			Sfx.play(level, centre, SoundEvents.GENERIC_EXPLODE.value(), 3f, 0.4f);
			level.sendParticles(ParticleTypes.FLAME, centre.x, centre.y + 1, centre.z, 200, 14, 2, 14, 0.2);
		});
		after(NOVA_WARNING_TICKS + 2, this::dropVents);
	}

	private void dropVents() {
		for (Vent vent : vents) {
			if (vent.ring != null) {
				vent.ring.cancel();
			}
		}
		vents.clear();
	}
}
