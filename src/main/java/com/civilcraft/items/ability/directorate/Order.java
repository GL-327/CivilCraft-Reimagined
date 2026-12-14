package com.civilcraft.items.ability.directorate;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Standing Order: everything in front of you stops where it is. It cannot move, it cannot take a target and it takes more from you
 * while it waits. Anything that will not obey takes a heavier hit instead.
 */
public final class Order {
	public static final String STAFF = "standing_order";

	static final double RANGE = 12;
	static final double HALF_ANGLE = 50;
	static final int HOLD = 80;
	static final double MORE = 25;
	static final double REFUSED = 1.5;
	private static final int WIND = 12;
	private static final int MOST_SHOWN = 8;

	private record Held(UUID owner, long until) {
	}

	private static final Map<UUID, Held> HELD = new HashMap<>();
	private static boolean ready;

	private Order() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			Held held = HELD.get(strike.victim().getUUID());
			if (player != null && held != null && held.owner().equals(player.getUUID()) && held.until() > Tasks.tick()) {
				strike.addPercent(MORE);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> HELD.clear());
	}

	public static boolean isHeld(LivingEntity entity) {
		Held held = HELD.get(entity.getUUID());
		return held != null && held.until() > Tasks.tick();
	}

	public static boolean command(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 look = player.getLookAngle();
		Vec3 origin = player.position();
		List<LivingEntity> ahead = new ArrayList<>();
		for (LivingEntity entity : Gear.nearby(level, origin, RANGE, Gear.enemies(player))) {
			if (Gear.inCone(entity.getX() - origin.x, entity.getZ() - origin.z, look.x, look.z, HALF_ANGLE) && !Pen.isSigned(entity)) {
				ahead.add(entity);
			}
		}
		if (ahead.isEmpty()) {
			Dais.tell(player, "&cNothing in front of you to order");
			return false;
		}
		Vec3 flat = new Vec3(look.x, 0, look.z).normalize();

		// Wind-up: rings of command march out ahead of you, one after another, and a green circle seals the ground.
		Fx.circle(level, origin, 2.4, Dais.GREEN, WIND + 16);
		Sfx.play(level, origin, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 0.4f);
		for (int i = 1; i <= 6; i++) {
			int k = i;
			Tasks.later(i * 2, () -> Fx.ring(level, origin.add(flat.scale(k * 2.0)), 0.8 + 0.28 * k, Dais.GOLD, 12, "ring_double"));
		}

		// Strike: they stop. What will not stop is struck for it.
		Tasks.later(WIND, () -> {
			long until = Tasks.tick() + HOLD;
			double base = Damage.meleeBase(player);
			List<LivingEntity> stilled = new ArrayList<>();
			int shown = 0;
			for (LivingEntity entity : ahead) {
				if (!entity.isAlive()) {
					continue;
				}
				if (Gear.resistsControl(entity)) {
					Damage.deal(entity, player, Hit.melee(base * REFUSED).ignoringIFrames());
					Fx.burst(level, Dais.chest(entity), 1.2, Dais.RED, 8, 14, "slash_cross");
					continue;
				}
				stilled.add(entity);
				HELD.put(entity.getUUID(), new Held(player.getUUID(), until));
				entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, HOLD, 9, false, false));
				if (shown++ < MOST_SHOWN) {
					Fx.aura(entity, Dais.GOLD, HOLD, "chain_link");
					Fx.ring(level, entity.position(), 1.6, Dais.GOLD, 16, "ring_cracked");
					Dais.flatOn(entity, "circle_ticks", Dais.GREEN, 0.5f, 2.0f, 6, HOLD, 0);
				}
			}
			Sfx.play(level, origin, SoundEvents.ANVIL.placeSound().orElseThrow().value(), 1.0f, 0.5f);
			Fx.impact(level, origin.add(flat.scale(2.5)), 0.7, Dais.GOLD);
			Tasks.Handle[] pin = new Tasks.Handle[1];
			pin[0] = Tasks.every(2, () -> {
				if (Tasks.tick() >= until) {
					pin[0].cancel();
					return;
				}
				for (LivingEntity entity : stilled) {
					if (entity.isAlive() && entity instanceof Mob mob) {
						mob.getNavigation().stop();
						mob.setTarget(null);
						mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
					}
				}
			});

			// Aftermath: released, they stagger.
			Tasks.later(HOLD, () -> {
				for (LivingEntity entity : stilled) {
					HELD.remove(entity.getUUID());
					if (entity.isAlive()) {
						Gear.slow(entity, 30, 60);
						Fx.burst(level, Dais.chest(entity), 1.0, Dais.PAPER, 6, 14, "shard");
					}
				}
			});
		});
		return true;
	}
}
