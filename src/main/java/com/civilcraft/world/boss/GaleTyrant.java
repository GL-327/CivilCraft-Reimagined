package com.civilcraft.world.boss;

import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.mobs.boss.Prop;
import com.civilcraft.slayer.Body;
import com.civilcraft.slayer.Kit;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Tether;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * The Gale Tyrant: a storm eagle that never touches the ground except to dive. At 66 and 33% HP it climbs into a
 * vortex and five storm totems rise at the rim; the fighters have to ground every one of them to bring it down.
 */
final class GaleTyrant extends WorldBossFight {
	static final double RAW_PER_PERCENT = 40;
	/** 30 ticks of the shadow following a player, then 16 locked: the move's wind-up is the two together. */
	static final int DIVE_FOLLOW_TICKS = 30;
	static final int DIVE_LOCK_TICKS = 16;
	static final MoveSpec DIVE = new MoveSpec("Talon Dive", DIVE_FOLLOW_TICKS + DIVE_LOCK_TICKS, 50, 14);
	static final MoveSpec WALL = new MoveSpec("Gale Wall", 30, 20, 18);
	static final MoveSpec FIELD = new MoveSpec("Lightning Field", 24, 40, 12);
	static final MoveSpec UPDRAFT = new MoveSpec("Updraft", 24, 0, 16);
	static final double BASIC_PERCENT = 12;
	static final double CYCLONE_PERCENT = 40;
	static final double[] STORM_PHASES = {0.66, 0.33};

	static final MobType TYPE = MobType.define("gale_tyrant", EntityTypes.PHANTOM)
		.name("The Gale Tyrant").family(Family.of(EntityTypes.PHANTOM)).level(38).hp(150_000)
		.damage(RAW_PER_PERCENT * BASIC_PERCENT).defense(20).scale(6);
	static final MobType TOTEM = MobType.define("storm_totem", EntityTypes.ZOMBIE).name("Storm Totem").level(38).hp(1_000).scale(1.4);

	static final Rewards.Table TABLE = new Rewards.Table("gale_eye", new int[] {3, 2, 1}, new double[] {1, 1, 1},
		new long[] {40_000, 25_000, 10_000}, List.of(
			new Rewards.Rare("enchant_book:thunderclap:3", 0.10, 0), new Rewards.Rare("enchant_book:thunderclap:4", 0.03, 0),
			new Rewards.Rare("enchant_book:second_wind:3", 0.08, 0)));

	private static final double ORBIT_RADIUS = 10;
	private static final double HOVER = 3.5;
	private static final double ORBIT_SPEED = 0.03;
	private static final double DIVE_RADIUS = 4;
	private static final int LAND_TICKS = 80;
	private static final double WALL_HALF_WIDTH = 24;
	private static final double WALL_SPEED = 0.9;
	private static final int WALL_TICKS = 53;
	private static final double WALL_PUSH_BLOCKS = 10;
	private static final int FIELD_CIRCLES = 8;
	private static final double FIELD_RADIUS = 3;
	private static final int UPDRAFT_COLUMNS = 4;
	private static final double UPDRAFT_RADIUS = 2;
	/** Upward speed that carries a player about eight blocks. */
	private static final double UPDRAFT_LIFT = 1.15;
	private static final int TOTEMS = 5;
	private static final double RIM = 26;
	private static final int STORM_TICKS = 600;
	private static final double RISE = 25;
	private static final double GROUND_REACH = 2.5;
	private static final int GROUND_TICKS_ALONE = 80;
	private static final int GROUND_TICKS_PAIR = 40;
	private static final int CRASH_STUN_TICKS = 160;
	private static final double CRASH_BONUS = 1.5;
	private static final int CYCLONE_WARNING_TICKS = 40;
	private static final double CYCLONE_RADIUS = 40;
	private static final double CYCLONE_HEAL = 0.05;
	private static final int TOTEM_COLOUR = 0x9FE8FF;

	private static final class Totem {
		final Prop prop;
		final Body body;
		int progress;
		boolean grounded;
		Tether tether;

		Totem(Prop prop, Body body) {
			this.prop = prop;
			this.body = body;
		}
	}

	private final List<Totem> totems = new ArrayList<>();
	private Flight flight;
	private Body shell;
	private boolean storm;
	private int stormEnds;
	private int crashUntil;
	private int clock;

	GaleTyrant(ServerLevel level, Vec3 centre, int participants) {
		super(TYPE, TABLE, 0xCFF3FF, level, centre, participants);
		selfMoving();
		basicAttack(raw(RAW_PER_PERCENT, BASIC_PERCENT), 1.8);
		move(DIVE.tune(talonDive(raw(RAW_PER_PERCENT, DIVE.percent()))).recovery(4).when(fight -> !storm));
		move(WALL.tune(galeWall(raw(RAW_PER_PERCENT, WALL.percent()))).range(0, 60).when(fight -> !storm));
		move(FIELD.tune(lightningField(raw(RAW_PER_PERCENT, FIELD.percent()))).range(0, 60).when(fight -> !storm));
		move(UPDRAFT.tune(updraft()).range(0, 60).when(fight -> !storm));
		for (double below : STORM_PHASES) {
			phase(below, this::eyeOfTheStorm);
		}
	}

	@Override
	protected void dress() {
		hideBody(boss());
		boss().setPos(centre.x, centre.y + 30, centre.z);
		flight = new Flight(boss(), level, centre, ORBIT_RADIUS, HOVER);
		var wool = Blocks.WOOL.pick(DyeColor.WHITE).defaultBlockState();
		var glass = Displays.glass(0xBFE6FF);
		Body body = Body.on(boss())
			.block(wool, 0, 1.4, 0, 2.2f, 1.8f, 4.0f)
			.block(wool, 0, 2.3, 2.6, 1.4f, 1.4f, 1.6f)
			.block(Blocks.CONCRETE.pick(DyeColor.YELLOW).defaultBlockState(), 0, 2.1, 3.7, 0.5f, 0.5f, 1.0f)
			.block(wool, 2.7, 1.7, 0, 3.2f, 0.4f, 2.8f)
			.block(glass, 5.4, 1.5, -0.4, 2.6f, 0.3f, 2.2f)
			.block(wool, 7.0, 1.3, -0.8, 1.0f, 0.2f, 1.4f)
			.block(wool, -2.7, 1.7, 0, 3.2f, 0.4f, 2.8f)
			.block(glass, -5.4, 1.5, -0.4, 2.6f, 0.3f, 2.2f)
			.block(wool, -7.0, 1.3, -0.8, 1.0f, 0.2f, 1.4f)
			.block(wool, 0, 1.4, -3.0, 1.6f, 0.3f, 2.6f)
			.block(glass, 0, 1.4, -4.8, 1.0f, 0.2f, 1.6f);
		body.start();
		onCleanup(body::stop);
		onCleanup(this::dropTotems);
	}

	@Override
	protected double damageTakenScale() {
		if (storm) {
			return 0;
		}
		return clock < crashUntil ? CRASH_BONUS : 1;
	}

	@Override
	protected void tickBody() {
		clock++;
		ServerPlayer watched = Kit.nearest(present(), boss().position());
		if (casting() != null && !flight.down()) {
			flight.speed(0);
		} else {
			flight.speed(ORBIT_SPEED);
		}
		flight.tick(watched == null ? null : watched.position());
		if (storm) {
			tickStorm();
		}
	}

	private boolean sees(Vec3 from, ServerPlayer player) {
		ClipContext clip = new ClipContext(from, player.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty());
		return level.clip(clip).getType() == HitResult.Type.MISS;
	}

	// Moves.

	/** A shadow follows the target for 30 ticks, locks for 16, and the eagle drops on it and stays down for four seconds. */
	private Move talonDive(double raw) {
		return Move.of(DIVE.name(), (fight, target, windup) -> {
			fight.cue(SoundEvents.PHANTOM_SWOOP, 0.6f);
			for (int i = 0; i < DIVE_FOLLOW_TICKS; i += 4) {
				fight.after(i, () -> fight.mark(Telegraph.circle(level, target.position(), DIVE_RADIUS, 6, Moves.ORANGE), () -> {
				}));
			}
			fight.after(DIVE_FOLLOW_TICKS, () -> {
				Vec3 spot = target.position();
				Telegraph lock = Telegraph.circle(level, spot, DIVE_RADIUS, DIVE_LOCK_TICKS, Moves.RED);
				Sfx.play(level, spot, SoundEvents.PHANTOM_BITE, 2f, 0.6f);
				fight.after(DIVE_LOCK_TICKS - 8, () -> flight.dive(spot, LAND_TICKS));
				fight.mark(lock, () -> {
					fight.hit(lock, raw, 0.9, spot);
					Shockwave.ring(level, spot, DIVE_RADIUS + 1, Shockwave.Options.DEFAULT);
					Sfx.play(level, spot, SoundEvents.GENERIC_EXPLODE.value(), 1.5f, 1.3f);
				});
			});
		}).range(0, 60);
	}

	/** A wall of wind sweeps across the arena from the eagle; anyone with cover between them and it is spared. */
	private Move galeWall(double raw) {
		return Move.of(WALL.name(), (fight, target, windup) -> {
			Vec3 origin = boss().position();
			Vec3 along = Kit.flat(target.position().subtract(origin));
			Vec3 across = new Vec3(-along.z, 0, along.x);
			fight.face(origin.add(along));
			fight.cue(SoundEvents.PHANTOM_AMBIENT, 0.5f);
			Vec3 left = origin.add(across.scale(-WALL_HALF_WIDTH)), right = origin.add(across.scale(WALL_HALF_WIDTH));
			Telegraph marker = Telegraph.line(level, left, right, 2, windup, 0xFFFFFF);
			Set<UUID> struck = new HashSet<>();
			fight.mark(marker, () -> {
				for (int t = 1; t <= WALL_TICKS; t++) {
					double travelled = WALL_SPEED * t;
					fight.after(t, () -> {
						Vec3 centreOfWall = origin.add(along.scale(travelled));
						if (travelled % 2 < WALL_SPEED) {
							Sfx.line(level, centreOfWall.add(across.scale(-WALL_HALF_WIDTH)).add(0, 1, 0),
								centreOfWall.add(across.scale(WALL_HALF_WIDTH)).add(0, 1, 0), ParticleTypes.CLOUD, 2.5);
						}
						for (ServerPlayer player : fight.present()) {
							Vec3 offset = player.position().subtract(origin);
							double ahead = offset.x * along.x + offset.z * along.z;
							double side = offset.x * across.x + offset.z * across.z;
							if (Math.abs(ahead - travelled) <= 1.6 && Math.abs(side) <= WALL_HALF_WIDTH && !struck.contains(player.getUUID())
								&& sees(origin.add(0, 1.5, 0), player)) {
								struck.add(player.getUUID());
								if (Damage.deal(player, boss(), Hit.mob(fight.damage(raw)).knockback(0))) {
									Damage.knockback(player, centreOfWall.subtract(along.scale(2)), Kit.blocks(WALL_PUSH_BLOCKS));
								}
							}
						}
					});
				}
			});
		}).recovery(2);
	}

	/** Eight circles: one under each fighter first, the rest scattered around them. */
	private Move lightningField(double raw) {
		return Move.of(FIELD.name(), (fight, target, windup) -> {
			fight.cue(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5f);
			List<ServerPlayer> players = fight.present();
			for (int i = 0; i < FIELD_CIRCLES; i++) {
				Vec3 spot;
				if (i < players.size()) {
					spot = players.get(i).position();
				} else {
					double angle = level.getRandom().nextDouble() * Math.PI * 2;
					Vec3 around = players.isEmpty() ? centre : players.get(i % players.size()).position();
					double reach = 3 + level.getRandom().nextDouble() * 7;
					spot = Kit.ground(level, around.x + Math.cos(angle) * reach, around.z + Math.sin(angle) * reach, around.y);
				}
				Vec3 where = spot;
				Telegraph marker = Telegraph.circle(level, where, FIELD_RADIUS, windup, Moves.PURPLE);
				fight.mark(marker, () -> {
					fight.hit(marker, raw, 0.5, where);
					Beam.fire(level, where.add(0, 40, 0), where, Beam.Options.DEFAULT.withColour(TOTEM_COLOUR));
					Sfx.play(level, where, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.5f, 1.2f);
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK, where.x, where.y + 0.5, where.z, 24, 1.2, 0.6, 1.2, 0.3);
				});
			}
		}).recovery(1);
	}

	/** Four wind columns throw whoever stands in them eight blocks up; the fall is the damage. */
	private Move updraft() {
		return Move.of(UPDRAFT.name(), (fight, target, windup) -> {
			fight.cue(SoundEvents.PHANTOM_FLAP, 0.5f);
			List<ServerPlayer> players = fight.present();
			for (int i = 0; i < UPDRAFT_COLUMNS; i++) {
				Vec3 spot;
				if (i < players.size()) {
					spot = players.get(i).position();
				} else {
					double angle = level.getRandom().nextDouble() * Math.PI * 2;
					Vec3 around = players.isEmpty() ? centre : players.get(i % players.size()).position();
					spot = Kit.ground(level, around.x + Math.cos(angle) * 5, around.z + Math.sin(angle) * 5, around.y);
				}
				Vec3 where = spot;
				Telegraph marker = Telegraph.circle(level, where, UPDRAFT_RADIUS, windup, Moves.ORANGE);
				fight.mark(marker, () -> {
					for (ServerPlayer player : fight.present()) {
						if (marker.contains(player.position())) {
							player.setDeltaMovement(player.getDeltaMovement().x, UPDRAFT_LIFT, player.getDeltaMovement().z);
							player.needsSync = true;
						}
					}
					Sfx.helix(level, where, UPDRAFT_RADIUS * 0.8, 9, 3, ParticleTypes.CLOUD, 48);
					Sfx.play(level, where, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 2f, 0.8f);
				});
			}
		}).recovery(1);
	}

	// Eye of the Storm.

	private void eyeOfTheStorm() {
		storm = true;
		stormEnds = clock + STORM_TICKS;
		flight.rise(RISE);
		Sfx.play(level, centre, SoundEvents.LIGHTNING_BOLT_THUNDER, 3f, 0.5f);
		shell = Body.on(boss()).block(Displays.glass(0xCFF3FF), 0, 1.5, 0, 9f, 7f, 9f);
		shell.start();
		for (int i = 0; i < TOTEMS; i++) {
			double angle = Math.PI * 2 * (i + 0.3) / TOTEMS;
			Vec3 spot = Kit.ground(level, centre.x + Math.cos(angle) * RIM, centre.z + Math.sin(angle) * RIM, centre.y);
			Prop prop = Prop.plant(this, TOTEM, spot);
			prop.mob().setPermanentlyInvulnerable(true);
			Body rod = Body.on(prop.mob())
				.block(Blocks.COPPER_BLOCK.weathering().unaffected().defaultBlockState(), 0, 0.5, 0, 1.2f, 1.0f, 1.2f)
				.block(Blocks.LIGHTNING_ROD.weathering().unaffected().defaultBlockState(), 0, 3.2, 0, 1.6f, 5.4f, 1.6f)
				.block(Blocks.CUT_COPPER.weathering().oxidized().defaultBlockState(), 0, 6.0, 0, 0.8f, 0.8f, 0.8f);
			rod.start();
			totems.add(new Totem(prop, rod));
		}
		for (ServerPlayer player : present()) {
			Txt.title(player, "&b&lEYE OF THE STORM", "&7Ground all five totems: stand on them, together is faster", 5, 40, 10);
		}
	}

	private void tickStorm() {
		if (clock % 4 == 0) {
			Sfx.helix(level, boss().position().add(0, -2, 0), 4.5, 7, 2, ParticleTypes.CLOUD, 28);
		}
		if (clock % 5 == 0) {
			for (Totem totem : totems) {
				if (!totem.grounded) {
					groundStep(totem);
				}
			}
		}
		if (totems.stream().allMatch(totem -> totem.grounded)) {
			crash();
		} else if (clock >= stormEnds) {
			cyclone();
		}
	}

	private void groundStep(Totem totem) {
		Vec3 at = totem.prop.position();
		List<ServerPlayer> near = new ArrayList<>();
		for (ServerPlayer player : present()) {
			if (Math.hypot(player.getX() - at.x, player.getZ() - at.z) <= GROUND_REACH) {
				near.add(player);
			}
		}
		int needed = near.size() >= 2 ? GROUND_TICKS_PAIR : GROUND_TICKS_ALONE;
		totem.progress = near.isEmpty() ? Math.max(0, totem.progress - 3) : totem.progress + 5;
		if (totem.progress > 0) {
			Sfx.circle(level, at.add(0, 0.3, 0), 1.6, ParticleTypes.ELECTRIC_SPARK, Math.max(2, 16 * Math.min(totem.progress, needed) / needed));
		}
		for (ServerPlayer player : near) {
			Txt.actionBar(player, "&bGrounding " + Math.min(100, 100 * totem.progress / needed) + "%");
		}
		if (totem.progress >= needed) {
			totem.grounded = true;
			totem.tether = Tether.link(totem.prop.mob(), boss(), Tether.Options.cord(TOTEM_COLOUR));
			Tether tether = totem.tether;
			onCleanup(tether::stop);
			credit(near);
			Sfx.play(level, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 2f, 1.4f);
			Beam.sky(level, at, 20, TOTEM_COLOUR);
		}
	}

	/** All five grounded: the eagle falls out of the vortex onto the middle of the arena, dazed and taking half as much again. */
	private void crash() {
		endStorm();
		crashUntil = clock + CRASH_STUN_TICKS;
		Vec3 spot = Kit.ground(level, centre.x, centre.z, centre.y);
		flight.dive(spot, CRASH_STUN_TICKS);
		stun(CRASH_STUN_TICKS);
		Shockwave.ring(level, spot, 10, Shockwave.Options.DEFAULT);
		Sfx.play(level, spot, SoundEvents.GENERIC_EXPLODE.value(), 3f, 0.5f);
		for (ServerPlayer player : present()) {
			Txt.actionBar(player, "&aThe Tyrant crashes down");
		}
	}

	/** The totems held too long: forty ticks of warning, then a cyclone for everyone, and the eagle heals. */
	private void cyclone() {
		endStorm();
		flight.orbit();
		Sfx.play(level, centre, SoundEvents.WARDEN_ROAR, 2f, 0.7f);
		double raw = raw(RAW_PER_PERCENT, CYCLONE_PERCENT);
		Telegraph warning = Telegraph.circle(level, centre, CYCLONE_RADIUS, CYCLONE_WARNING_TICKS, Moves.PURPLE);
		mark(warning, () -> {
			hitEveryone(CYCLONE_RADIUS, raw, 1.2, boss().position());
			Damage.heal(boss(), Vitals.maxHp(boss()) * CYCLONE_HEAL);
			Sfx.play(level, centre, SoundEvents.LIGHTNING_BOLT_THUNDER, 3f, 0.6f);
			Shockwave.ring(level, centre, 18, Shockwave.Options.DEFAULT);
		});
	}

	private void endStorm() {
		storm = false;
		if (shell != null) {
			shell.stop();
			shell = null;
		}
		dropTotems();
	}

	private void dropTotems() {
		for (Totem totem : totems) {
			totem.body.stop();
			if (totem.tether != null) {
				totem.tether.stop();
			}
			if (totem.prop.standing()) {
				totem.prop.remove();
			}
		}
		totems.clear();
	}
}
