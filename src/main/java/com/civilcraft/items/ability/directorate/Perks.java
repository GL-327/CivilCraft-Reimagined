package com.civilcraft.items.ability.directorate;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/** The two relics. Both work from the relic bag. */
public final class Perks {
	public static final String TAPE = "red_tape_spool";
	public static final String RING = "notary_ring";

	static final int TAPE_SLOW = 30;
	static final int TAPE_TICKS = 60;
	static final int EVERY = 8;
	static final double NOTARISED = 80;
	private static final int TAPE_QUIET = 20;

	private static final Map<UUID, Integer> COUNT = new HashMap<>();
	private static final Set<UUID> NOTARISING = new HashSet<>();
	private static final Map<UUID, Long> TAPED = new HashMap<>();
	private static boolean ready;

	private Perks() {
	}

	/** Whether the nth hit of a run is the one the ring notarises. */
	public static boolean notarised(int hits) {
		return hits > 0 && hits % EVERY == 0;
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			if (player != null && NOTARISING.contains(player.getUUID()) && strike.kind() != Hit.Kind.TRUE && Relics.has(player, RING)) {
				strike.addPercent(NOTARISED);
				LivingEntity victim = strike.victim();
				strike.onLand(() -> {
					NOTARISING.remove(player.getUUID());
					Tasks.later(1, () -> stamped(victim));
				});
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (amount <= 0) {
				return;
			}
			if (attacker instanceof ServerPlayer player && !(victim instanceof Player) && kind != Hit.Kind.TRUE && Relics.has(player, RING)) {
				int count = COUNT.merge(player.getUUID(), 1, Integer::sum);
				if (notarised(count)) {
					NOTARISING.add(player.getUUID());
					COUNT.put(player.getUUID(), 0);
				}
			}
			if (victim instanceof ServerPlayer player && attacker instanceof Mob mob && Relics.has(player, TAPE)) {
				tangle(player, mob);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			COUNT.clear();
			NOTARISING.clear();
			TAPED.clear();
		});
	}

	private static void stamped(LivingEntity victim) {
		if (victim.isRemoved() || !(victim.level() instanceof ServerLevel level)) {
			return;
		}
		Fx.impact(level, victim.position(), 0.6, Dais.RED);
		Fx.ring(level, victim.position(), 2.0, Dais.GOLD, 12, "ring_double");
		Sfx.play(level, victim.position(), SoundEvents.ANVIL.placeSound().orElseThrow().value(), 0.7f, 1.7f);
	}

	/** Red Tape: whatever hits you is wound in tape and slowed. */
	private static void tangle(ServerPlayer player, Mob mob) {
		if (Tasks.tick() - TAPED.getOrDefault(mob.getUUID(), -1000L) < TAPE_QUIET) {
			return;
		}
		TAPED.values().removeIf(at -> Tasks.tick() - at >= TAPE_QUIET);
		TAPED.put(mob.getUUID(), Tasks.tick());
		Gear.slow(mob, TAPE_SLOW, TAPE_TICKS);
		if (mob.level() instanceof ServerLevel level && !Gear.resistsControl(mob)) {
			Fx.burst(level, Dais.chest(mob), 0.9, Dais.RED, 5, 14, "chain_link");
		}
	}
}
