package com.civilcraft.core.combat;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Whether a player is in a fight. A player is in combat for {@link #TICKS} after they hurt, or are hurt by, another player or a
 * hostile creature, and every new hit starts the time again. Fall, fire, drowning and the like do not count. Death ends it at
 * once, and creative and spectator players are never tagged. Travel commands ask {@link #refuse}.
 */
public final class CombatTag {
	public static final int SECONDS = 15;
	public static final int TICKS = SECONDS * 20;
	private static final int SWEEP_TICKS = 20;

	/** When each tagged player's time runs out, in server ticks. */
	private static final Map<UUID, Long> UNTIL = new HashMap<>();

	private CombatTag() {
	}

	public static void init() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> hit(entity, source));
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				UNTIL.remove(player.getUUID());
			}
			hit(entity, source);
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(SWEEP_TICKS, CombatTag::sweep));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> UNTIL.clear());
	}

	public static boolean inCombat(ServerPlayer player) {
		return left(UNTIL, player.getUUID(), Tasks.tick()) > 0;
	}

	/** Whole seconds of combat left, rounded up, 0 when the player is not in combat. */
	public static int secondsLeft(ServerPlayer player) {
		return seconds(left(UNTIL, player.getUUID(), Tasks.tick()));
	}

	/** Says so on the action bar and returns true when the player is in combat and so may not travel. */
	public static boolean refuse(ServerPlayer player) {
		int seconds = secondsLeft(player);
		if (seconds <= 0) {
			return false;
		}
		Txt.actionBar(player, "&cIn combat: no travel for " + seconds + "s");
		return true;
	}

	/** Ends the fight without a word, for a player who has left the server. Returns whether one was under way. */
	public static boolean clear(ServerPlayer player) {
		Long until = UNTIL.remove(player.getUUID());
		return until != null && until > Tasks.tick();
	}

	private static void hit(LivingEntity victim, DamageSource source) {
		Entity attacker = source.getEntity();
		if (!(attacker instanceof LivingEntity hitter) || hitter == victim) {
			return;
		}
		// Whatever strikes a player is a fight: a creature that attacks has made itself hostile.
		if (victim instanceof ServerPlayer hurt) {
			tag(hurt);
		}
		if (hitter instanceof ServerPlayer striker && opponent(victim)) {
			tag(striker);
		}
	}

	/** Someone a fight can be had with: another player or a hostile creature. */
	private static boolean opponent(LivingEntity entity) {
		return entity instanceof ServerPlayer || entity instanceof Enemy
			|| entity instanceof Mob mob && (mob.isAggressive() || mob.getTarget() instanceof ServerPlayer);
	}

	private static void tag(ServerPlayer player) {
		if (player.isCreative() || player.isSpectator() || !player.isAlive()) {
			return;
		}
		if (start(UNTIL, player.getUUID(), Tasks.tick())) {
			Txt.actionBar(player, "&cIn combat: no travel for " + SECONDS + "s");
		}
	}

	private static void sweep() {
		long now = Tasks.tick();
		for (UUID id : expire(UNTIL, now)) {
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
			if (player != null) {
				Txt.actionBar(player, "&7Out of combat. Travel is open again.");
			}
		}
	}

	/** Starts or restarts the time for a player. True when they were not in combat before. */
	static boolean start(Map<UUID, Long> until, UUID player, long now) {
		boolean fresh = left(until, player, now) <= 0;
		until.put(player, now + TICKS);
		return fresh;
	}

	/** Ticks left for a player, 0 when they are not in combat. */
	static long left(Map<UUID, Long> until, UUID player, long now) {
		Long end = until.get(player);
		return end == null ? 0 : Math.max(0, end - now);
	}

	/** Whole seconds for a count of ticks, rounded up. */
	static int seconds(long ticks) {
		return (int) ((Math.max(0, ticks) + 19) / 20);
	}

	/** Takes out everyone whose time is up and returns them. */
	static List<UUID> expire(Map<UUID, Long> until, long now) {
		List<UUID> done = new ArrayList<>();
		for (Iterator<Map.Entry<UUID, Long>> it = until.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<UUID, Long> entry = it.next();
			if (entry.getValue() <= now) {
				done.add(entry.getKey());
				it.remove();
			}
		}
		return done;
	}
}
