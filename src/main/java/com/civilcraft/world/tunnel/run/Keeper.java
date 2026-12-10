package com.civilcraft.world.tunnel.run;

import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.slayer.Gear;
import com.civilcraft.slayer.Kit;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.world.tunnel.CopyDrops;
import com.civilcraft.world.tunnel.Depth;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;

/**
 * The thing that stands at the tunnel: a copy of the team member with the best gear. It fights with moves from the slayer
 * kits, tuned to the gear a team at this depth should have, and gets tougher with every extra contractor.
 */
final class Keeper extends BossFight {
	private static final Gear[] GEAR = {Gear.G1_PLUS, Gear.G2, Gear.G2_PLUS, Gear.G3};
	private static final double[] HP = {10_000, 32_000, 50_000, 90_000};
	private static final double[] DEFENSE = {10, 20, 30, 40};
	private static final MobType[] TYPES = new MobType[Depth.runStops()];

	private static final MoveSpec SLAM = new MoveSpec("Echo Slam", 24, 40, 10);
	private static final MoveSpec CHARGE = new MoveSpec("Echo Charge", 20, 30, 14);
	private static final MoveSpec RIPPLE = new MoveSpec("Ripple", 24, 25, 16);
	private static final MoveSpec LINES = new MoveSpec("Split Lines", 24, 12, 14);
	private static final MoveSpec RING = new MoveSpec("Hollow Ring", 30, 45, 18);
	private static final double ARENA_RADIUS = 14;
	private static final double RIPPLE_RADIUS = 10;

	static {
		for (int depth = 1; depth <= Depth.runStops(); depth++) {
			TYPES[depth - 1] = MobType.define("tunnel_keeper_" + depth, EntityTypes.ZOMBIE)
				.name("Keeper").family(Family.ZOMBIE).level(Depths.mobLevel(depth) + 10)
				.hp(HP[depth - 1]).damage(GEAR[depth - 1].raw(8)).defense(DEFENSE[depth - 1]).scale(1.3);
		}
	}

	private final Doubles.Look look;
	private final String shownName;

	Keeper(ServerLevel level, Vec3 centre, int depth, Doubles.Look look, String shownName) {
		super(TYPES[depth - 1], level, centre, ARENA_RADIUS);
		this.look = look;
		this.shownName = shownName;
		Gear gear = GEAR[depth - 1];
		basicAttack(gear.raw(8), 1.6);
		enrageAfter(240);
		move(SLAM.tune(Moves.slam(SLAM.name(), 4.5, SLAM.raw(gear))).range(0, 7));
		move(CHARGE.tune(Moves.charge(CHARGE.name(), 12, 2, CHARGE.raw(gear), Kit.blocks(5), 1.5)));
		if (depth >= 2) {
			move(ripple(RIPPLE.raw(gear)));
		}
		if (depth >= 3) {
			move(RING.tune(Moves.nova(RING.name(), 3, 9, RING.raw(gear))).range(0, 10).fromPhase(2));
		}
		if (depth >= 4) {
			move(LINES.move((fight, target, windup) -> Kit.fan(fight, fight.boss().position(), target.position(), 5, 80, 16, 1.4,
				windup, Kit.PURPLE, LINES.raw(gear), 1.2)).range(0, 20).fromPhase(2));
		}
		phase(0.5, () -> boss().addEffect(new MobEffectInstance(MobEffects.SPEED, MobEffectInstance.INFINITE_DURATION, 0)));
		// The last keeper stands where the copy barely holds. It is the only thing there that drops an Echo Lattice.
		double lattice = CopyDrops.chance(CopyDrops.ECHO_LATTICE, Depth.runStop(depth), EnumSet.of(CopyDrops.Need.RUN_BOSS));
		if (lattice > 0) {
			loot(Loot.of(Loot.rare(CopyDrops.ECHO_LATTICE.item(), lattice)), 0.1);
		}
	}

	/** A ring of force rolls out from the keeper; a jump clears it. */
	private static Move ripple(double raw) {
		return RIPPLE.move((fight, target, windup) -> {
			Vec3 at = fight.boss().position();
			Telegraph marker = Telegraph.circle(fight.level(), at, RIPPLE_RADIUS, windup, Kit.ORANGE);
			fight.mark(marker, () -> Kit.wave(fight, at, 0.5, 20, raw, ParticleTypes.CLOUD, player -> {
			}));
		}).range(0, 12);
	}

	@Override
	protected void onStart() {
		Doubles.dress(boss(), look);
		rename(shownName);
	}

	@Override
	protected double healthScale(int participants) {
		return 1 + 0.6 * (participants - 1);
	}

	@Override
	protected double cadenceScale(int participants) {
		return Math.max(0.7, 1 - 0.1 * (participants - 1));
	}
}
