package com.civilcraft.items.ability.deepcopy;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Wrongtone Blade: you and the aimed enemy trade places. For a few seconds everything near it takes it for you. */
public final class Wrongtone {
	public static final String BLADE = "wrongtone_blade";

	static final double RANGE = 14;
	static final double HITS = 3;
	static final double LURE_RADIUS = 12;
	static final int WINDUP = 8;
	static final int LURE_TICKS = 80;
	private static final int PERIOD = 10;

	private Wrongtone() {
	}

	public static boolean trade(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		LivingEntity target = Gear.aimedEnemy(player, RANGE);
		if (target == null || Gear.resistsControl(target)) {
			return false;
		}
		Vec3 mine = player.position();
		Vec3 theirs = target.position();
		boolean fits = level.noCollision(target, target.getBoundingBox().move(mine.subtract(theirs)))
			&& level.noCollision(player, player.getBoundingBox().move(theirs.subtract(mine)));
		if (!fits) {
			return false;
		}
		float yaw = player.getYRot();
		double height = target.getBbHeight();

		// Wind-up: both spots are marked in the other's colour and a bolt joins them.
		Fx.circle(level, mine, 1.6, Glitch.MAGENTA, WINDUP + 4);
		Fx.circle(level, theirs, 1.6 + target.getBbWidth(), Glitch.CYAN, WINDUP + 4);
		Fx.bolt(level, mine.add(0, 1, 0), theirs.add(0, height * 0.6, 0), Glitch.LIME, WINDUP);
		Sfx.play(level, mine, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 1.2f);

		// Strike: the swap. Each leaves a copy of itself where it stood, wearing the other's colour.
		Tasks.later(WINDUP, () -> {
			if (!DoubledEdge.alive(player) || !target.isAlive()) {
				return;
			}
			Glitch.echo(level, mine, yaw, player.getBbHeight(), Glitch.MAGENTA, 24);
			Glitch.echo(level, theirs, target.getYRot(), height, Glitch.CYAN, 24);
			target.teleportTo(mine.x, mine.y, mine.z);
			player.teleportTo(theirs.x, theirs.y, theirs.z);
			player.resetFallDistance();
			Damage.deal(target, player, Hit.melee(Damage.meleeBase(player) * HITS).knockback(0.2));
			Glitch.blocks(level, mine, 1.6, Glitch.CYAN, 10);
			Glitch.blocks(level, theirs, 1.6, Glitch.MAGENTA, 10);
			Fx.slash(level, mine.add(0, 0.9, 0), yaw, 0, 3.6, Glitch.LIME, 8, "slash_jagged");
			Sfx.play(level, theirs, SoundEvents.ENDERMAN_TELEPORT, 1.2f, 0.6f);
		});

		// Aftermath: nearby enemies keep seeing the traded enemy as the one to hit, until the copy wears off.
		Tasks.later(WINDUP + 2, () -> {
			Tasks.Handle[] lure = new Tasks.Handle[1];
			int[] left = {LURE_TICKS};
			lure[0] = Tasks.every(PERIOD, () -> {
				left[0] -= PERIOD;
				if (left[0] <= 0 || !target.isAlive()) {
					lure[0].cancel();
					Fx.shards(level, target.position(), 1.6, Glitch.LIME, 8, 14);
					return;
				}
				for (LivingEntity near : Gear.nearby(level, target.position(), LURE_RADIUS, Gear.enemies(player))) {
					if (near != target && near instanceof Mob mob && !Gear.resistsControl(mob)) {
						mob.setTarget(target);
					}
				}
				Fx.orb(level, target.position().add(0, height + 0.8, 0), 0.5, Glitch.LIME, PERIOD);
			});
		});
		return true;
	}
}
