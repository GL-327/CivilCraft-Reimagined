package com.civilcraft.items.ability.reatom;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Return Coil: it winds up and waits for thirty seconds. A hit that would kill you in that time does not. You come apart and are
 * rebuilt at 40% health with the enemies near you thrown back. It can only do it once for each winding, and the rebuild is
 * unfinished: your mana is gone and you are slow and weak for ten seconds.
 */
public final class Rebuild {
	public static final String COIL = "return_coil";

	static final int WAIT = 600;
	static final double HEALTH = 0.4;
	static final double RADIUS = 6;
	static final double PUSH = 3.0;
	static final int UNFINISHED = 200;
	private static final int WIND = 12;

	private static final class Wound {
		long until;
		Scene aura;
	}

	private static final PlayerState<Wound> WOUND = PlayerState.of(Wound::new, wound -> {
		if (wound.aura != null) {
			wound.aura.stop();
		}
	});
	private static boolean ready;

	private Rebuild() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !(entity instanceof ServerPlayer player) || !rebuilt(player));
	}

	/** Health the coil leaves you with, for a given maximum. */
	public static float leftWith(float maxHealth) {
		return Math.max(1, maxHealth * (float) HEALTH);
	}

	public static boolean armed(ServerPlayer player) {
		Wound wound = WOUND.peek(player.getUUID());
		return wound != null && wound.until > Tasks.tick();
	}

	public static boolean wind(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		if (armed(player)) {
			Smoke.tell(player, "&cThe coil is already wound");
			return false;
		}
		Wound wound = WOUND.get(player);
		Vec3 here = player.position();

		// Wind-up: the coil starts to hum and a ring of marks turns open on the ground.
		Fx.circle(level, here, 2.4, Smoke.EMBER, WIND + 12);
		Sfx.play(level, here, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 0.5f);
		for (int tick : new int[] {0, 4, 8}) {
			Tasks.later(Math.max(1, tick), () -> Fx.afterimage(player, Smoke.EMBER, 14));
		}

		// Strike: it locks. The wait is only a few seconds of light round you and nothing more.
		Tasks.later(WIND, () -> {
			if (player.isRemoved() || !player.isAlive()) {
				return;
			}
			wound.until = Tasks.tick() + WAIT;
			Fx.pillar(level, player.position(), 4, 0.6, Smoke.GLOW, 16);
			Fx.ring(level, player.position(), 2.6, Smoke.CLEAN, 14, "ring_double");
			Sfx.play(level, player.position(), SoundEvents.BEACON_ACTIVATE, 0.9f, 0.7f);
			// Aftermath: embers turn about you for as long as it is wound.
			if (wound.aura != null) {
				wound.aura.stop();
			}
			wound.aura = Fx.aura(player, Smoke.EMBER, WAIT, "ember");
			Smoke.tell(player, "&7The coil is wound");
		});
		return true;
	}

	/** True when the death was stopped. */
	private static boolean rebuilt(ServerPlayer player) {
		if (!armed(player)) {
			return false;
		}
		Wound wound = WOUND.get(player);
		wound.until = 0;
		if (wound.aura != null) {
			wound.aura.stop();
			wound.aura = null;
		}
		player.setHealth(leftWith(player.getMaxHealth()));
		player.clearFire();
		ServerLevel level = player.level();
		Vec3 here = player.position();

		// Wind-up: it happens at once, so the smoke goes first.
		Smoke.puff(level, here.add(0, 1, 0), 2.0, 22);
		Fx.impact(level, here, 2.0, Smoke.EMBER);
		Sfx.play(level, here, SoundEvents.TOTEM_USE, 1.0f, 0.6f);
		for (LivingEntity enemy : Gear.nearby(level, here, RADIUS, Gear.enemies(player))) {
			if (enemy instanceof Mob) {
				Damage.knockback(enemy, here, PUSH);
			}
		}

		// Strike: the body is put back together from the outside in.
		Tasks.later(6, () -> {
			Fx.dome(level, here, 3.0, Smoke.SMOKE, 18);
			Fx.shards(level, here, 1.2, Smoke.CLEAN, 12, 20);
			Smoke.rebuilt(level, here);
		});

		// Aftermath: it was not finished. The mana is gone and you are slow for a while.
		Mana.spend(player, Mana.current(player));
		player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, UNFINISHED, 1, false, true));
		player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, UNFINISHED, 0, false, true));
		Fx.aura(player, Smoke.ASH, UNFINISHED, "smoke_puff");
		Smoke.tell(player, "&7Rebuilt. Not finished");
		return true;
	}
}
