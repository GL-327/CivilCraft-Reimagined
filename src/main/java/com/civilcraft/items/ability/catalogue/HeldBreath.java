package com.civilcraft.items.ability.catalogue;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** N-26-JB "Jar of Held Breath" (relic): the breath in the jar lets go when you are close to falling. */
public final class HeldBreath {
	public static final String ID = "n_26_jb";

	static final double BELOW = 0.3;
	static final double HEAL = 0.35;
	static final int COOLDOWN = 1800;
	private static final int PALE = 0xCFEFFF;
	private static final PlayerState<long[]> READY = PlayerState.of(() -> new long[1]);
	private static boolean ready;

	private HeldBreath() {
	}

	/** Whether a hit that leaves {@code health} of {@code max} should open the jar. */
	public static boolean opens(double health, double max) {
		return max > 0 && health > 0 && health / max < BELOW;
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (!(victim instanceof ServerPlayer player) || !player.isAlive() || !Relics.has(player, ID) || !opens(player.getHealth(), player.getMaxHealth())) {
				return;
			}
			long[] until = READY.get(player);
			if (Tasks.tick() < until[0]) {
				return;
			}
			until[0] = Tasks.tick() + COOLDOWN;
			open(player);
		});
	}

	private static void open(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 at = player.position();
		Fx.circle(level, at, 2.6, PALE, 14);
		Fx.aura(player, PALE, 24, "wisp");
		Sfx.play(level, at, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0f, 0.5f);
		Cat.later(player, 6, () -> {
			Fx.pillar(level, player.position(), 3.5, 0.9, PALE, 14);
			Fx.burst(level, player.position().add(0, 1, 0), 1.8, PALE, 14, 12, "feather");
			Sfx.play(level, player.position(), SoundEvents.PLAYER_BREATH, 1.4f, 0.8f);
		});
		Cat.later(player, 12, () -> {
			Damage.heal(player, HEAL * Vitals.maxHp(player));
			Fx.ring(level, player.position(), 3.5, PALE, 12, "ring_double");
		});
	}
}
