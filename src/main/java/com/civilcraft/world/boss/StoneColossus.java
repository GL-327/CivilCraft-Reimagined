package com.civilcraft.world.boss;

import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.mobs.boss.Prop;
import com.civilcraft.slayer.Body;
import com.civilcraft.slayer.Kit;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Meteor;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Stone Colossus: a twelve-block giant of terrain stone. It stamps, hurls boulders, raises thralls, and at 75, 50
 * and 25% HP hardens into stone: four weak points on its limbs must be broken in twenty seconds, split between the
 * fighters, or the mountain comes down on everyone.
 */
final class StoneColossus extends WorldBossFight {
	static final double RAW_PER_PERCENT = 40;
	static final MoveSpec HAMMERFALL = new MoveSpec("Hammerfall", 30, 50, 12);
	static final MoveSpec BOULDER = new MoveSpec("Boulder Toss", 30, 40, 10);
	static final MoveSpec TREMOR = new MoveSpec("Tremor Cross", 24, 35, 15);
	static final MoveSpec PEBBLES = new MoveSpec("Pebble Swarm", 30, 0, 25);
	static final double BASIC_PERCENT = 12;
	static final double THRALL_PERCENT = 8;
	static final double AVALANCHE_PERCENT = 45;
	static final double[] SKIN_PHASES = {0.75, 0.5, 0.25};

	static final MobType TYPE = MobType.define("stone_colossus", EntityTypes.IRON_GOLEM)
		.name("The Stone Colossus").family(Family.of(EntityTypes.IRON_GOLEM)).level(30).hp(150_000)
		.damage(RAW_PER_PERCENT * BASIC_PERCENT).defense(40).scale(4);
	static final MobType THRALL = MobType.define("stone_thrall", EntityTypes.ENDERMITE)
		.name("Stone Thrall").level(30).hp(1_500).damage(RAW_PER_PERCENT * THRALL_PERCENT).scale(2);
	static final MobType WEAK_POINT = MobType.define("colossus_weak_point", EntityTypes.ZOMBIE)
		.name("Weak Point").level(30).hp(3_000).scale(1.6);

	static final Rewards.Table TABLE = new Rewards.Table("colossus_heartrock", new int[] {3, 2, 1}, new double[] {1, 1, 1},
		new long[] {40_000, 25_000, 10_000},
		List.of(new Rewards.Rare("pet_pebble_golem", 0.03, 0.01), new Rewards.Rare("enchant_book:giants_bane:5", 0.05, 0)));

	private static final double HAMMER_RADIUS = 6;
	private static final double BOULDER_RADIUS = 4;
	private static final double BOULDER_SIZE = 2.6;
	private static final int BOULDER_LIFE_TICKS = 400;
	private static final double CROSS_LENGTH = 20;
	private static final double CROSS_WIDTH = 2;
	private static final int THRALLS = 6;
	private static final int THRALL_CAP = 12;
	private static final double RIM = 27;
	private static final int SKIN_TICKS = 400;
	private static final int AVALANCHE_WARNING_TICKS = 40;
	private static final double AVALANCHE_RADIUS = 40;
	private static final double BOULDER_SHELTER = 2;
	private static final double WEAK_POINT_REACH = 6;
	private static final double WEAK_POINT_HP_SHARE = 0.02;
	/** Where the four weak points sit on the body: right, up and forward of its feet, legs low and arms high. */
	private static final double[][] WEAK_SPOTS = {{1.6, 2.0, 0.5}, {-1.6, 3.6, 0.5}, {-4.2, 6.0, 0.4}, {4.2, 9.0, 0.4}};

	private record Boulder(Vec3 at, int until) {
	}

	private final List<Boulder> boulders = new ArrayList<>();
	private final List<Prop> weakPoints = new ArrayList<>();
	private final List<Body> bodies = new ArrayList<>();
	private final boolean[] credited = new boolean[WEAK_SPOTS.length];
	private boolean encased;
	private int skinEnds;
	private int clock;
	private int crossStep;
	private Body skin;

	StoneColossus(ServerLevel level, Vec3 centre, int participants) {
		super(TYPE, TABLE, 0x8C8478, level, centre, participants);
		emerge(ARRIVAL_TICKS);
		basicAttack(raw(RAW_PER_PERCENT, BASIC_PERCENT), 1.8);
		move(HAMMERFALL.tune(hammerfall(raw(RAW_PER_PERCENT, HAMMERFALL.percent()))));
		move(BOULDER.tune(boulderToss(raw(RAW_PER_PERCENT, BOULDER.percent()))));
		move(TREMOR.tune(tremorCross(raw(RAW_PER_PERCENT, TREMOR.percent()))));
		move(PEBBLES.tune(pebbleSwarm()).when(fight -> thralls() < THRALL_CAP - THRALLS));
		for (double below : SKIN_PHASES) {
			phase(below, this::encase);
		}
	}

	@Override
	protected void dress() {
		hideBody(boss());
		BlockPos floor = BlockPos.containing(centre).below();
		BlockState ground = level.getBlockState(floor);
		BlockState rock = ground.isCollisionShapeFullBlock(level, floor) && !ground.is(Blocks.GRASS_BLOCK) ? ground : Blocks.STONE.defaultBlockState();
		BlockState dark = Blocks.DEEPSLATE.defaultBlockState();
		BlockState moss = Blocks.MOSS_BLOCK.defaultBlockState();
		Body body = Body.on(boss())
			.block(rock, 0, 6.8, 0, 5.2f, 5.0f, 3.0f)
			.block(dark, 0, 7.8, 0.8, 4.0f, 2.6f, 1.6f)
			.block(rock, 0, 10.6, 0.2, 2.6f, 2.4f, 2.6f)
			.block(Blocks.GLOWSTONE.defaultBlockState(), 0.6, 10.8, 1.5, 0.5f, 0.3f, 0.2f)
			.block(Blocks.GLOWSTONE.defaultBlockState(), -0.6, 10.8, 1.5, 0.5f, 0.3f, 0.2f)
			.block(moss, 3.3, 9.2, 0, 2.2f, 1.6f, 2.2f)
			.block(moss, -3.3, 9.2, 0, 2.2f, 1.6f, 2.2f)
			.block(dark, 3.6, 5.8, 0, 1.8f, 6.0f, 1.8f)
			.block(dark, -3.6, 5.8, 0, 1.8f, 6.0f, 1.8f)
			.block(rock, 1.4, 2.2, 0, 2.0f, 4.4f, 2.2f)
			.block(rock, -1.4, 2.2, 0, 2.0f, 4.4f, 2.2f);
		body.start();
		onCleanup(body::stop);
		onCleanup(this::dropBodies);
	}

	@Override
	protected double damageTakenScale() {
		return encased ? 0 : 1;
	}

	@Override
	protected boolean isBody(LivingEntity victim) {
		return victim == boss() || weakPoints.stream().anyMatch(prop -> prop.mob() == victim);
	}

	/** A weak point only takes hits from fighters standing within six blocks of it, so the crowd has to split up. */
	@Override
	protected void struck(Strike strike) {
		for (Prop prop : weakPoints) {
			if (prop.mob() == strike.victim()) {
				ServerPlayer attacker = strike.player();
				if (attacker == null || Math.hypot(attacker.getX() - prop.position().x, attacker.getZ() - prop.position().z) > WEAK_POINT_REACH) {
					strike.multiply(0);
				}
			}
		}
	}

	@Override
	protected void tickBody() {
		clock++;
		boulders.removeIf(boulder -> boulder.until() <= clock);
		if (!encased) {
			return;
		}
		countBreaks();
		if (clock % 10 == 0) {
			for (Prop prop : weakPoints) {
				if (prop.standing()) {
					Vec3 at = prop.position().add(0, 1.2, 0);
					level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 4, 0.5, 0.5, 0.5, 0.02);
				}
			}
		}
		if (broken() == WEAK_SPOTS.length) {
			shatter(true);
		} else if (clock >= skinEnds) {
			shatter(false);
		}
	}

	private int thralls() {
		int count = 0;
		for (Mob mob : Mobs.ownedBy(owner())) {
			if (THRALL.id().equals(Mobs.profile(mob).typeId())) {
				count++;
			}
		}
		return count;
	}

	// Moves.

	/** The player with the most others within the circle's radius; the nearest to the boss on a tie. */
	private ServerPlayer densest() {
		ServerPlayer best = null;
		int bestCount = -1;
		for (ServerPlayer player : present()) {
			int count = 0;
			for (ServerPlayer other : present()) {
				if (other.position().distanceToSqr(player.position()) <= HAMMER_RADIUS * HAMMER_RADIUS) {
					count++;
				}
			}
			if (count > bestCount || count == bestCount && player.distanceTo(boss()) < best.distanceTo(boss())) {
				best = player;
				bestCount = count;
			}
		}
		return best;
	}

	private Move hammerfall(double raw) {
		return Move.of(HAMMERFALL.name(), (fight, target, windup) -> {
			ServerPlayer group = densest();
			Vec3 spot = (group != null ? group : target).position();
			fight.face(spot);
			fight.cue(SoundEvents.IRON_GOLEM_ATTACK, 0.5f);
			Telegraph marker = Telegraph.circle(level, spot, HAMMER_RADIUS, windup, Moves.RED);
			fight.mark(marker, () -> {
				fight.hit(marker, raw, 1.0, spot);
				Shockwave.ring(level, spot, HAMMER_RADIUS + 2, Shockwave.Options.DEFAULT);
				Sfx.play(level, spot, SoundEvents.GENERIC_EXPLODE.value(), 2f, 0.6f);
			});
		}).range(0, 40).recovery(1);
	}

	/** Rips a boulder out of the ground under the farthest fighter's feet area and hurls it; it stays where it lands. */
	private Move boulderToss(double raw) {
		return Move.of(BOULDER.name(), (fight, target, windup) -> {
			ServerPlayer far = null;
			for (ServerPlayer player : present()) {
				if (far == null || player.distanceTo(boss()) > far.distanceTo(boss())) {
					far = player;
				}
			}
			Vec3 spot = (far != null ? far : target).position();
			fight.face(spot);
			fight.cue(SoundEvents.IRON_GOLEM_ATTACK, 0.7f);
			BlockState rock = level.getBlockState(BlockPos.containing(boss().position()).below());
			BlockState block = rock.isCollisionShapeFullBlock(level, BlockPos.containing(boss().position()).below()) ? rock : Blocks.STONE.defaultBlockState();
			Shockwave.ring(level, boss().position(), 3, Shockwave.Options.DEFAULT);
			Telegraph marker = Telegraph.circle(level, spot, BOULDER_RADIUS, windup, Moves.RED);
			int fall = windup - 2;
			Meteor.Options flight = new Meteor.Options(fall, 18, 10, (float) BOULDER_SIZE, block, 0xB8B8B8);
			fight.after(1, () -> Meteor.fall(level, spot, flight, () -> {
			}));
			fight.mark(marker, () -> {
				fight.hit(marker, raw, 1.0, spot);
				leaveBoulder(spot, block);
			});
		}).range(0, 40);
	}

	private void leaveBoulder(Vec3 at, BlockState block) {
		boulders.add(new Boulder(at, clock + BOULDER_LIFE_TICKS));
		Scene scene = Scene.at(level, at).budget(SceneVfx.Kind.COSMETIC, 1);
		scene.add(Displays.block(block, Xf.at(0, 0, 0).scale((float) BOULDER_SIZE).centered().move(0, BOULDER_SIZE / 2 - 0.2, 0)));
		scene.lifetime(BOULDER_LIFE_TICKS).start();
		Shockwave.ring(level, at, BOULDER_RADIUS, Shockwave.Options.DEFAULT);
	}

	/** Four lines out of the boss; each stamp turns the cross a further 45 degrees. */
	private Move tremorCross(double raw) {
		return Move.of(TREMOR.name(), (fight, target, windup) -> {
			Vec3 from = boss().position();
			double turn = Math.toRadians(45 * (crossStep++ % 8));
			fight.cue(SoundEvents.IRON_GOLEM_HURT, 0.5f);
			for (int i = 0; i < 4; i++) {
				Vec3 to = from.add(Kit.rotate(new Vec3(CROSS_LENGTH, 0, 0), turn + Math.PI / 2 * i));
				Telegraph marker = Telegraph.line(level, from, to, CROSS_WIDTH, windup, Moves.RED);
				fight.mark(marker, () -> {
					fight.hit(marker, raw, 0.8, from);
					Sfx.line(level, from.add(0, 0.3, 0), to.add(0, 0.3, 0), ParticleTypes.CLOUD, 1.5);
				});
			}
		}).range(0, 40).recovery(1);
	}

	/** Six thralls crawl out of the arena rim. */
	private Move pebbleSwarm() {
		return Move.of(PEBBLES.name(), (fight, target, windup) -> {
			fight.cue(SoundEvents.STONE.breakSound().orElseThrow().value(), 0.6f);
			for (int i = 0; i < THRALLS; i++) {
				double angle = Math.PI * 2 * (i + level.getRandom().nextDouble() * 0.6) / THRALLS;
				Vec3 spot = Kit.ground(level, centre.x + Math.cos(angle) * RIM, centre.z + Math.sin(angle) * RIM, centre.y);
				Telegraph marker = Telegraph.circle(level, spot, 1.5, windup, Moves.PURPLE);
				fight.mark(marker, () -> {
					Mob thrall = Mobs.spawn(THRALL, level, spot, fight.owner());
					if (!fight.present().isEmpty()) {
						thrall.setTarget(fight.present().get(level.getRandom().nextInt(fight.present().size())));
					}
					level.sendParticles(ParticleTypes.POOF, spot.x, spot.y + 0.3, spot.z, 14, 0.4, 0.3, 0.4, 0.02);
				});
			}
		}).recovery(1);
	}

	// Stone Skin.

	private void encase() {
		encased = true;
		skinEnds = clock + SKIN_TICKS;
		Arrays.fill(credited, false);
		weakPoints.clear();
		stun(SKIN_TICKS + AVALANCHE_WARNING_TICKS + 20);
		Sfx.play(level, boss().position(), SoundEvents.STONE.breakSound().orElseThrow().value(), 2f, 0.4f);
		Sfx.play(level, boss().position(), SoundEvents.ANVIL.placeSound().orElseThrow().value(), 2f, 0.5f);
		skin = Body.on(boss())
			.block(Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 0, 7.4, 0, 5.8f, 6.4f, 3.8f)
			.block(Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 0, 10.6, 0.2, 3.2f, 3.0f, 3.2f);
		skin.start();
		double yaw = Math.toRadians(boss().yBodyRot);
		double maxHp = Vitals.maxHp(boss());
		for (double[] spot : WEAK_SPOTS) {
			double x = spot[0] * -Math.cos(yaw) + spot[2] * -Math.sin(yaw);
			double z = spot[0] * -Math.sin(yaw) + spot[2] * Math.cos(yaw);
			Prop prop = Prop.plant(this, WEAK_POINT, boss().position().add(x, spot[1] - 1.5, z));
			prop.mob().setNoGravity(true);
			Mobs.setMaxHp(prop.mob(), maxHp * WEAK_POINT_HP_SHARE);
			Body glow = Body.on(prop.mob())
				.block(Blocks.DIAMOND_ORE.defaultBlockState(), 0, 1.4, 0, 1.5f, 1.5f, 1.5f)
				.block(Blocks.GLOWSTONE.defaultBlockState(), 0, 1.4, 0.4, 0.8f, 0.8f, 0.8f);
			glow.start();
			bodies.add(glow);
			weakPoints.add(prop);
		}
		for (ServerPlayer player : present()) {
			Txt.actionBar(player, "&6Stone Skin! &7Break the four glowing weak points, split up");
		}
	}

	private int broken() {
		int count = 0;
		for (Prop prop : weakPoints) {
			if (!prop.standing()) {
				count++;
			}
		}
		return count;
	}

	/** The fighter who did most to a weak point that just fell is credited for it. */
	private void countBreaks() {
		for (int i = 0; i < weakPoints.size(); i++) {
			Prop prop = weakPoints.get(i);
			if (prop.standing() || credited[i]) {
				continue;
			}
			credited[i] = true;
			UUID top = null;
			double most = 0;
			for (Map.Entry<UUID, Double> entry : Damage.shares(prop.mob()).entrySet()) {
				if (entry.getValue() > most) {
					top = entry.getKey();
					most = entry.getValue();
				}
			}
			ServerPlayer player = top == null ? null : level.getServer().getPlayerList().getPlayer(top);
			if (player != null) {
				credit(List.of(player));
			}
			Vec3 at = prop.position().add(0, 1.2, 0);
			level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, 0.3, 0.3, 0.3, 0);
			Sfx.play(level, at, SoundEvents.AMETHYST_BLOCK.breakSound().orElseThrow().value(), 2f, 0.6f);
		}
	}

	private void shatter(boolean success) {
		encased = false;
		if (skin != null) {
			skin.stop();
			skin = null;
		}
		dropBodies();
		for (Prop prop : weakPoints) {
			if (prop.standing()) {
				prop.remove();
			}
		}
		weakPoints.clear();
		Sfx.play(level, boss().position(), SoundEvents.GENERIC_EXPLODE.value(), 2f, 0.5f);
		Shockwave.ring(level, boss().position(), 8, Shockwave.Options.DEFAULT);
		if (success) {
			for (ServerPlayer player : present()) {
				Txt.actionBar(player, "&aThe skin shatters");
			}
		} else {
			avalanche();
		}
	}

	private void dropBodies() {
		bodies.forEach(Body::stop);
		bodies.clear();
	}

	/** Forty ticks of rumbling, then the mountain falls on everyone within forty blocks, less beside a boulder. */
	private void avalanche() {
		for (ServerPlayer player : present()) {
			Txt.title(player, "&c&lAVALANCHE", "&7Shelter beside a boulder", 5, 30, 10);
		}
		Sfx.play(level, centre, SoundEvents.WARDEN_ROAR, 2f, 0.5f);
		double raw = raw(RAW_PER_PERCENT, AVALANCHE_PERCENT);
		Telegraph warning = Telegraph.circle(level, centre, AVALANCHE_RADIUS, AVALANCHE_WARNING_TICKS, Moves.ORANGE);
		mark(warning, () -> {
			for (ServerPlayer player : present()) {
				if (Math.hypot(player.getX() - centre.x, player.getZ() - centre.z) <= AVALANCHE_RADIUS) {
					double scale = sheltered(player) ? 0.5 : 1;
					Damage.deal(player, boss(), Hit.mob(damage(raw * scale)).knockback(0));
				}
			}
			Shockwave.ring(level, centre, 20, Shockwave.Options.DEFAULT);
			Sfx.play(level, centre, SoundEvents.GENERIC_EXPLODE.value(), 3f, 0.4f);
			Beam.sky(level, boss().position(), 10, 0x8C8478);
		});
	}

	private boolean sheltered(ServerPlayer player) {
		for (Boulder boulder : boulders) {
			if (Math.hypot(player.getX() - boulder.at().x, player.getZ() - boulder.at().z) <= BOULDER_SHELTER + BOULDER_SIZE / 2) {
				return true;
			}
		}
		return false;
	}
}
