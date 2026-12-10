package com.civilcraft.items.ability.care;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Lullaby Box: the tune walks enemies out of the fight. For a few seconds everything that can hear it turns and strolls away
 * from you and forgets what it was angry about. Bosses do not move for it. The last note lands on all of them.
 */
public final class Lullaby {
	public static final String BOX = "lullaby_box";

	static final double RADIUS = 9;
	static final int WALK_TICKS = 80;
	static final double STEP = 0.17;
	static final double LAST_NOTE = 0.9;
	private static final int WIND = 14;

	private Lullaby() {
	}

	public static boolean play(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 origin = player.position();
		List<LivingEntity> hearers = Gear.nearby(level, origin, RADIUS, Gear.enemies(player));
		if (hearers.isEmpty()) {
			Care.tell(player, "Nobody here to sing to");
			return false;
		}
		double base = Damage.meleeBase(player) * LAST_NOTE;

		// Wind-up: the lid opens, a lace circle spreads and the first notes climb.
		Fx.circle(level, origin, 4.5, Care.PINK, WIND + 20);
		Fx.ring(level, origin, RADIUS, Care.CREAM, WIND + 10, "care_lace");
		Fx.burst(level, origin.add(0, 1.6, 0), 1.2, Care.PINK, 8, 20, "care_note");
		Sfx.risingChime(level, origin, 5, 3, 0.7f);

		// Strike: the tune starts. Each listener is turned away and walks.
		Tasks.later(WIND, () -> {
			Fx.pillar(level, origin, 5, 0.8, Care.GOLD, 20);
			Sfx.play(level, origin, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.4f, 1.2f);
			Tasks.Handle walk = Tasks.every(2, () -> {
				if (player.isRemoved()) {
					return;
				}
				for (LivingEntity enemy : hearers) {
					if (!enemy.isAlive() || Gear.resistsControl(enemy)) {
						continue;
					}
					if (enemy instanceof Mob mob) {
						mob.setTarget(null);
						mob.getNavigation().stop();
					}
					Vec3 away = enemy.position().subtract(origin).multiply(1, 0, 1);
					if (away.lengthSqr() < 1.0e-4) {
						away = player.getLookAngle().multiply(-1, 0, -1);
					}
					Vec3 push = away.normalize().scale(STEP);
					enemy.setDeltaMovement(push.x, enemy.getDeltaMovement().y, push.z);
				}
			});
			Tasks.Handle notes = Tasks.every(8, () -> {
				for (LivingEntity enemy : hearers) {
					if (enemy.isAlive()) {
						Fx.burst(level, Care.chest(enemy).add(0, 0.6, 0), 0.5, Care.PINK, 2, 16, "care_note");
					}
				}
			});
			// Follow-through: the tune slows and the listeners stop where they are.
			Tasks.later(WALK_TICKS, () -> {
				walk.cancel();
				notes.cancel();
				for (LivingEntity enemy : hearers) {
					if (enemy.isAlive()) {
						Gear.slow(enemy, 40, 50);
					}
				}
				Sfx.play(level, origin, SoundEvents.NOTE_BLOCK_BELL.value(), 1.2f, 0.8f);
			});
			// Aftermath: the last note, then hearts where the music stopped.
			Tasks.later(WALK_TICKS + 10, () -> {
				for (LivingEntity enemy : hearers) {
					if (!enemy.isAlive() || player.isRemoved()) {
						continue;
					}
					Damage.deal(enemy, player, Hit.ability(base, 0).ignoringIFrames());
					Fx.burst(level, Care.chest(enemy), 0.9, Care.ROSE, 4, 18, "care_heart");
					Fx.ring(level, enemy.position(), 1.4, Care.GOLD, 14, "ring_double");
				}
				Fx.ring(level, origin, 5, Care.PINK, 20, "ring_dotted");
			});
		});
		return true;
	}
}
