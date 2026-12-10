package com.civilcraft.items.ability.thirteen;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Shieldwall Axe: a dome that soaks most of what hits the players inside it and throws all of it back when it falls. */
public final class HoldTheLine {
	public static final String AXE = "shieldwall_axe";

	static final double RADIUS = 4.5;
	static final double REACH = 3;
	static final double LET_THROUGH = 0.2;
	static final double LEAST = 1;
	static final double MOST = 15;
	static final int LIFE = 100;
	private static final int BLUE = 0x4FC3FF;

	private static final class Dome {
		final ServerPlayer owner;
		final ServerLevel level;
		final Vec3 centre;
		final double base;
		double absorbed;
		int flashes;

		Dome(ServerPlayer owner, Vec3 centre, double base) {
			this.owner = owner;
			this.level = owner.level();
			this.centre = centre;
			this.base = base;
		}
	}

	private record Soaked(Dome dome, long tick) {
	}

	private static final List<Dome> ACTIVE = new ArrayList<>();
	private static final Map<UUID, Soaked> SOAKED = new HashMap<>();
	private static boolean ready;

	private HoldTheLine() {
	}

	/** Damage thrown back when the dome falls: what it absorbed, at least 1 and at most 15 weapon hits. */
	public static double returned(double absorbed, double base) {
		return Math.clamp(absorbed, base * LEAST, base * MOST);
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (ACTIVE.isEmpty() || !(strike.victim() instanceof ServerPlayer victim)) {
				return;
			}
			for (Dome dome : ACTIVE) {
				if (dome.level == victim.level() && dome.centre.distanceToSqr(victim.position()) <= RADIUS * RADIUS) {
					strike.multiply(LET_THROUGH);
					SOAKED.put(victim.getUUID(), new Soaked(dome, Tasks.tick()));
					return;
				}
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			Soaked soaked = SOAKED.remove(victim.getUUID());
			if (soaked == null || soaked.tick() != Tasks.tick() || !ACTIVE.contains(soaked.dome())) {
				return;
			}
			Dome dome = soaked.dome();
			dome.absorbed += amount * (1 - LET_THROUGH) / LET_THROUGH;
			if (dome.flashes++ % 3 == 0) {
				Fx.burst(dome.level, victim.position().add(0, 1, 0), 1.0, BLUE, 5, 8, "hex_cell");
				Sfx.play(dome.level, victim.position(), SoundEvents.ANVIL_LAND, 0.4f, 1.6f);
			}
		});
	}

	public static boolean raise(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 centre = player.position();
		Dome dome = new Dome(player, centre, Damage.meleeBase(player));
		ACTIVE.add(dome);

		// Wind-up: marks on the ground and a ring, then the cells close over you.
		Fx.circle(level, centre, RADIUS, BLUE, LIFE);
		Fx.ring(level, centre, RADIUS, BLUE, 10, "ring_double");
		Sfx.play(level, centre, SoundEvents.BEACON_ACTIVATE, 0.9f, 0.7f);
		// Strike: the dome holds and shivers when something hits it.
		Tasks.later(4, () -> Fx.dome(level, centre, RADIUS, BLUE, LIFE - 4));
		Tasks.later(LIFE, () -> fall(dome));
		return true;
	}

	/** Aftermath: the dome breaks and gives back everything it took. */
	private static void fall(Dome dome) {
		ACTIVE.remove(dome);
		ServerLevel level = dome.level;
		double amount = returned(dome.absorbed, dome.base);
		Fx.ring(level, dome.centre, RADIUS + 3, BLUE, 14, "ring_cracked");
		Fx.impact(level, dome.centre, 1.8, BLUE);
		Fx.shards(level, dome.centre, RADIUS, 0xE8FAFF, 14, 16);
		Sfx.play(level, dome.centre, SoundEvents.GENERIC_EXPLODE.value(), 1.0f, 1.3f);
		if (!dome.owner.isAlive()) {
			return;
		}
		int bolts = 0;
		for (LivingEntity enemy : Damage.area(level, dome.centre, RADIUS + REACH, dome.owner, Hit.trueDamage(amount).knockback(1.0), Gear.enemies(dome.owner))) {
			if (bolts++ < 4) {
				Fx.bolt(level, dome.centre.add(0, 1.2, 0), enemy.position().add(0, enemy.getBbHeight() * 0.5, 0), BLUE, 6);
			}
		}
	}
}
