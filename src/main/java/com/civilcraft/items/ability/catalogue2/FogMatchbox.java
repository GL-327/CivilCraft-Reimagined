package com.civilcraft.items.ability.catalogue2;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.catalogue.Cat;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** N-45-FM "Fog in a Matchbox" (relic): a fog bank in a box that will not shut. Hurt, you slide the drawer and it all comes out. */
public final class FogMatchbox {
	public static final String ID = "n_45_fm";

	static final double RADIUS = 6;
	static final int COOLDOWN = 400;
	static final int BLIND = 60;
	static final int HASTE = 80;
	private static final int FOG = 0xDDE6EA;
	private static final PlayerState<long[]> READY = PlayerState.of(() -> new long[1]);
	private static boolean ready;

	private FogMatchbox() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (!(victim instanceof ServerPlayer player) || !player.isAlive() || amount <= 0 || !Relics.has(player, ID)) {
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
		Fx.circle(level, at, RADIUS, FOG, 20);
		Fx.burst(level, at.add(0, 1, 0), RADIUS * 0.7, FOG, 16, 24, "smoke_puff");
		Fx.aura(player, FOG, HASTE, "smoke_puff");
		Sfx.play(level, at, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.0f, 0.6f);
		player.addEffect(new MobEffectInstance(MobEffects.SPEED, HASTE, 1, false, false));
		Cat.later(player, 4, () -> {
			for (LivingEntity enemy : Cat.foes(player, at, RADIUS)) {
				Cat.blind(enemy, BLIND);
				if (enemy instanceof Mob mob && mob.getTarget() == player) {
					mob.setTarget(null);
				}
			}
			Fx.ring(level, at, RADIUS + 1, FOG, 14, "ring_double");
		});
	}
}
