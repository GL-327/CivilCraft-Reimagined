package com.civilcraft.items.ability.catalogue2;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** N-53-LW "Lump of Weight" (relic): one kilogram on any other scale. Whatever hits you feels the rest of it. */
public final class LumpOfWeight {
	public static final String ID = "n_53_lw";

	static final int COOLDOWN = 120;
	static final int SLOW_PERCENT = 60;
	static final int SLOW_TICKS = 60;
	private static final int DARK = 0x9A6CF0;
	private static final PlayerState<long[]> READY = PlayerState.of(() -> new long[1]);
	private static boolean ready;

	private LumpOfWeight() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (!(victim instanceof ServerPlayer player) || !player.isAlive() || !(attacker instanceof Mob enemy) || !enemy.isAlive() || !Relics.has(player, ID)) {
				return;
			}
			if (!Gear.enemies(player).test(enemy)) {
				return;
			}
			long[] until = READY.get(player);
			if (Tasks.tick() < until[0]) {
				return;
			}
			until[0] = Tasks.tick() + COOLDOWN;
			press(player, enemy);
		});
	}

	private static void press(ServerPlayer player, LivingEntity enemy) {
		Gear.slow(enemy, SLOW_PERCENT, SLOW_TICKS);
		Shelf.shove(enemy, new Vec3(0, -1.2, 0));
		Fx.impact(player.level(), enemy.position(), 0.8, DARK);
		Fx.ring(player.level(), enemy.position(), 2.6, DARK, 14, "ring_cracked");
		Fx.crack(player.level(), enemy.position(), 2.2, DARK, 40);
		Sfx.play(player.level(), enemy.position(), SoundEvents.ANVIL_LAND, 0.9f, 0.5f);
	}
}
