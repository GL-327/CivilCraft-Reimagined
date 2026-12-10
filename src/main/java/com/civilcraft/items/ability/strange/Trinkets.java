package com.civilcraft.items.ability.strange;

import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.StatMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;

/** The two relics. Both work from the relic bag and are checked once a second. */
public final class Trinkets {
	public static final String TOGGLE = "bone_toggle";
	public static final String LURE = "scrimshaw_lure";

	static final double WATCHED_RANGE = 8;
	static final double WATCHED_DEFENSE = 45;
	static final double LURE_RANGE = 14;
	static final int LURE_MOST = 4;
	static final double LURE_STRENGTH = 20;
	static final double LURE_CRIT = 10;
	static final double WRONG = 0.15;
	private static boolean ready;

	private Trinkets() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, Trinkets::check));
	}

	/** Whether a size is far enough from 1 to count as wrong. */
	public static boolean wrongSize(double scale) {
		return Math.abs(scale - 1) > WRONG;
	}

	private static void check() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!player.isAlive() || player.isSpectator()) {
				continue;
			}
			boolean toggle = Relics.has(player, TOGGLE);
			boolean lure = Relics.has(player, LURE);
			if (!toggle && !lure) {
				continue;
			}
			int wrong = 0;
			boolean watched = false;
			double range = Math.max(WATCHED_RANGE, LURE_RANGE);
			for (LivingEntity near : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range), e -> e.isAlive() && e instanceof Mob)) {
				Mob mob = (Mob) near;
				if (!(mob instanceof Enemy) && mob.getTarget() != player) {
					continue;
				}
				if (mob.getTarget() == player && mob.distanceToSqr(player) <= WATCHED_RANGE * WATCHED_RANGE) {
					watched = true;
				}
				if (wrongSize(mob.getAttributeValue(Attributes.SCALE)) && mob.distanceToSqr(player) <= LURE_RANGE * LURE_RANGE) {
					wrong++;
				}
			}
			if (toggle && watched) {
				Buffs.give(player, TOGGLE, StatMap.of(DEFENSE, WATCHED_DEFENSE), 30);
			}
			if (lure && wrong > 0) {
				int n = Math.min(LURE_MOST, wrong);
				Buffs.give(player, LURE, StatMap.of(STRENGTH, LURE_STRENGTH * n, CRIT_DAMAGE, LURE_CRIT * n), 30);
			}
		}
	}
}
