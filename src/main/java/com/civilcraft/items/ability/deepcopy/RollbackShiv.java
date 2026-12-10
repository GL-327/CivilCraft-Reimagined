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
import net.minecraft.world.phys.Vec3;

/** Rollback Shiv: the aimed enemy is saved as it stands. Three seconds on, it is set back to that spot and that health, and the cut lands as it arrives. */
public final class RollbackShiv {
	public static final String SHIV = "rollback_shiv";

	static final double RANGE = 16;
	static final double HITS = 4;
	static final int DELAY = 60;
	private static final int SLOW = 60;
	private static final int SLOW_TICKS = 40;

	private RollbackShiv() {
	}

	/** The health an enemy has after being set back: never more than it had when it was saved, so anything it healed is undone. */
	public static float rewound(float saved, float now) {
		return Math.min(saved, now);
	}

	public static boolean stamp(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		LivingEntity target = Gear.aimedEnemy(player, RANGE);
		if (target == null) {
			return false;
		}
		Vec3 spot = target.position();
		float saved = target.getHealth();
		float yaw = target.getYRot();
		double height = target.getBbHeight();
		double radius = Math.max(1.2, target.getBbWidth() * 1.4);

		// Wind-up: a line is drawn to the enemy and a copy of it is left where it stands.
		Fx.bolt(level, player.getEyePosition().add(0, -0.3, 0), target.position().add(0, height * 0.6, 0), Glitch.CYAN, 6);
		Glitch.echo(level, spot, yaw, height, Glitch.CYAN, DELAY + 4);
		Fx.circle(level, spot, radius + 0.6, Glitch.CYAN, DELAY);
		Sfx.play(level, spot, SoundEvents.BEACON_ACTIVATE, 1.0f, 2.0f);
		Tasks.later(DELAY - 10, () -> {
			Glitch.scan(level, spot, 0, radius * 2.4, radius * 2.4, Glitch.MAGENTA, 12);
			if (target.isAlive()) {
				Glitch.blocks(level, target.position(), radius, Glitch.MAGENTA, 10);
			}
		});

		// Strike: the enemy is pulled back to the saved spot and cut as it lands.
		Tasks.later(DELAY, () -> {
			if (!target.isAlive() || !DoubledEdge.alive(player)) {
				return;
			}
			Vec3 from = target.position();
			Fx.bolt(level, from.add(0, height * 0.6, 0), spot.add(0, height * 0.6, 0), Glitch.MAGENTA, 8);
			boolean typed = Gear.resistsControl(target);
			if (!typed) {
				target.teleportTo(spot.x, spot.y, spot.z);
				target.setHealth(rewound(saved, target.getHealth()));
				Gear.slow(target, SLOW, SLOW_TICKS);
			}
			Damage.deal(target, player, Hit.melee(Damage.meleeBase(player) * HITS).ignoringIFrames().knockback(0));
			Glitch.blocks(level, from, radius, Glitch.CYAN, 8);
			Glitch.blocks(level, spot, radius + 0.4, Glitch.MAGENTA, 10);
			Fx.slash(level, spot.add(0, height * 0.5, 0), yaw, 20, 3.4, Glitch.PALE, 8, "slash_cross");
			Sfx.play(level, spot, SoundEvents.ENDERMAN_TELEPORT, 1.2f, 0.7f);
		});

		// Aftermath: the copy is let go in pieces.
		Tasks.later(DELAY + 4, () -> {
			Fx.shards(level, spot, radius + 0.6, Glitch.CYAN, 10, 16);
			Fx.impact(level, spot, 0.6, Glitch.MAGENTA);
		});
		return true;
	}
}
