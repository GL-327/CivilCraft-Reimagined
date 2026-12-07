package com.civilcraft.fishing;

import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A hooked creature that has a signature move: the boss framework runs its wind-ups and telegraphs, leashed to the bobber,
 * with no arena raised. Loot and XP go to the angler when it dies (see {@link Angler}), not through the fight.
 */
final class CreatureFight extends BossFight {
	static final int LEASH = 24;
	static final int LIFETIME_TICKS = 3 * 60 * 20;
	private static final int FOLLOW_TICKS = 12;

	private final Creature creature;
	private final long bornAt;

	CreatureFight(Creature creature, ServerLevel level, Vec3 centre) {
		super(creature.type(), level, centre, LEASH);
		this.creature = creature;
		this.bornAt = level.getGameTime();
		withoutArena();
		basicAttack(creature.type().profile().damage(), 1.6);
		move(signature(creature));
	}

	@Override
	protected void onTick() {
		if (level.getGameTime() - bornAt >= LIFETIME_TICKS) {
			stop("&7" + creature.type().name() + " slipped back under.");
		}
	}

	static Move signature(Creature creature) {
		MoveSpec spec = creature.signature();
		double raw = spec.raw(creature.matched());
		return switch (creature.id()) {
			case "tidal_wraith" -> spec.tune(Moves.tether(spec.name(), 22, raw, 5));
			case "drowned_leviathan" -> spec.tune(Moves.volley(spec.name(), 1, 3, 18, raw));
			case "deepmaw" -> spec.move((fight, target, windup) -> lunge(fight, target, windup, raw)).range(0, 24);
			case "hullbreaker" -> spec.tune(Moves.leap(spec.name(), 6, raw));
			case "cinderback" -> spec.move((fight, target, windup) -> geysers(fight, target, windup, raw)).range(0, 24);
			case "pyre_serpent" -> spec.tune(Moves.nova(spec.name(), 2, 6, raw));
			case "slag_titan" -> spec.tune(Moves.barrage(spec.name(), 6, 3, raw));
			default -> throw new IllegalArgumentException("No signature move for " + creature.id());
		};
	}

	/** A circle under the target that follows them, then locks in place for the last stretch of the wind-up. */
	private static void lunge(BossFight fight, LivingEntity target, int windup, double raw) {
		ServerLevel level = fight.level();
		fight.cue(SoundEvents.ELDER_GUARDIAN_CURSE, 0.8f);
		for (int i = 0; i < FOLLOW_TICKS; i += 4) {
			fight.after(i, () -> fight.mark(Telegraph.circle(level, target.position(), 4, 6, Moves.ORANGE), () -> {
			}));
		}
		fight.after(FOLLOW_TICKS, () -> {
			Vec3 spot = target.position();
			Telegraph lock = Telegraph.circle(level, spot, 4, windup - FOLLOW_TICKS, Moves.RED);
			fight.mark(lock, () -> {
				fight.boss().teleportTo(spot.x, spot.y, spot.z);
				fight.hit(lock, raw, 0.8, spot);
				Shockwave.ring(level, spot, 4, Shockwave.Options.DEFAULT);
			});
		});
	}

	/** Three eruption circles on the angler's party, each venting ash and sparks when it fires. */
	private static void geysers(BossFight fight, LivingEntity target, int windup, double raw) {
		ServerLevel level = fight.level();
		fight.cue(SoundEvents.LAVA_POP, 0.5f);
		List<ServerPlayer> present = fight.present();
		for (int i = 0; i < 3; i++) {
			Vec3 base = i == 0 || present.isEmpty() ? target.position() : present.get(i % present.size()).position();
			Vec3 spot = i == 0 ? base : base.add(level.getRandom().nextDouble() * 4 - 2, 0, level.getRandom().nextDouble() * 4 - 2);
			Telegraph marker = Telegraph.circle(level, spot, 3, windup, Moves.ORANGE);
			fight.mark(marker, () -> {
				fight.hit(marker, raw, 0.9, spot);
				level.sendParticles(ParticleTypes.LAVA, spot.x, spot.y + 0.5, spot.z, 24, 1.2, 1.5, 1.2, 0.2);
				level.sendParticles(ParticleTypes.LARGE_SMOKE, spot.x, spot.y + 1, spot.z, 16, 1, 2, 1, 0.05);
				Sfx.play(level, spot, SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 1.4f);
			});
		}
	}
}
