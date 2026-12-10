package com.civilcraft.items.ability.strange;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Blockjaw Maul: a jaw that kept the block it had for a head. Every hit comes back three more times, each one smaller than the
 * last. If the enemy is gone by then the hit comes back on the nearest one beside it.
 */
public final class Blockjaw {
	public static final String MAUL = "blockjaw_maul";

	static final double[] AGAIN = {0.6, 0.35, 0.2};
	private static final int[] LATE = {10, 22, 36};
	private static final float[] SIZE = {2.4f, 1.7f, 1.1f};
	private static final double HAND_ON = 6;

	private Blockjaw() {
	}

	/** Weapon hits the three echoes add up to. */
	public static double echoes() {
		double sum = 0;
		for (double part : AGAIN) {
			sum += part;
		}
		return sum;
	}

	public static boolean echo(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity victim = use.context().target();
		if (victim == null) {
			return false;
		}
		ServerLevel level = player.level();
		double base = Damage.meleeBase(player);
		LivingEntity[] mark = {victim};
		Vec3[] last = {victim.position()};

		// Wind-up: the blow rings once and a ring of the same blow forms round the enemy.
		Fx.ring(level, victim.position(), 1.8, Strange.BONE, 14, "echo_ring");
		Fx.burst(level, Strange.chest(victim), 0.8, Strange.BONE, 4, 12, "shard");
		Sfx.play(level, victim.position(), SoundEvents.ANVIL_LAND, 0.8f, 1.3f);

		for (int i = 0; i < AGAIN.length; i++) {
			int n = i;
			Tasks.later(LATE[i], () -> {
				if (!Strange.live(player)) {
					return;
				}
				LivingEntity target = mark[0];
				if (!target.isAlive()) {
					// It comes back once smaller: the echo goes to the nearest enemy beside where the first one fell.
					target = Gear.nearestEnemy(player, last[0], HAND_ON);
					if (target == null) {
						return;
					}
					mark[0] = target;
					Fx.burst(level, Strange.chest(target), 0.9, Strange.AMBER, 3, 14, "bite_arc");
				}
				last[0] = target.position();
				swing(level, target.position(), n);
				Damage.deal(target, player, Hit.melee(base * AGAIN[n]).knockback(0).ignoringIFrames());
				Fx.impact(level, target.position(), 0.55 - 0.15 * n, Strange.BONE);
				Fx.ring(level, target.position(), 1.5 - 0.3 * n, Strange.BONE, 10, "echo_ring");
				Sfx.play(level, target.position(), SoundEvents.ANVIL_LAND, 0.7f - 0.15f * n, 1.5f + 0.3f * n);
			});
		}
		// Aftermath: what is left of the sound drifts off the spot as small bone chips.
		Tasks.later(LATE[LATE.length - 1] + 4, () -> Fx.burst(level, last[0].add(0, 0.8, 0), 1.4, Strange.BONE, 8, 18, "shard"));
		return true;
	}

	/** A copy of the maul drops on the spot, smaller each time. */
	private static void swing(ServerLevel level, Vec3 at, int n) {
		Scene scene = Scene.at(level, at).budget(SceneVfx.Kind.COSMETIC, 1);
		float size = SIZE[n];
		var maul = scene.add(Displays.fullBright(Displays.item(CustomItems.stack(MAUL, 1), Xf.at(0, 2.6, -0.8).rotX(-120).scale(size))));
		scene.at(1, () -> scene.tween(maul, Xf.at(0, size * 0.3, 0.1).rotX(-35).scale(size), 4));
		scene.at(7, () -> scene.tween(maul, Xf.at(0, size * 0.3 + 0.3, 0.1).rotX(-35).scale(0.1f), 5));
		scene.lifetime(13).start();
	}
}
