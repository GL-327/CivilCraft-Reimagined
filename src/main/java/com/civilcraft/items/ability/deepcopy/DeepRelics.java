package com.civilcraft.items.ability.deepcopy;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayDeque;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The two relics of the deep copies. They have no click: the bag counts their stats and these listeners do the rest. */
public final class DeepRelics {
	public static final String SPARE_FRAME = "spare_frame";
	public static final String HELD_POSITION = "held_position";

	static final double REPEAT_RANGE = 6;
	static final double BIG_HIT = 0.3;
	static final int HISTORY = 4;
	static final int RESET = 1800;
	private static final int REPEAT_DELAY = 6;
	private static final int MAX_CHAIN = 2;

	private record Spot(Vec3 pos, ResourceKey<Level> level) {
	}

	private static final PlayerState<ArrayDeque<Spot>> TRAIL = PlayerState.of(ArrayDeque::new);
	private static final PlayerState<PlayerState.Cooldown> WALKED = PlayerState.of(PlayerState.Cooldown::new);
	private static int chain;
	private static boolean ready;

	private DeepRelics() {
	}

	/** Whether a hit of {@code amount} is large enough, against {@code maxHealth}, to set the carrier back. */
	public static boolean isBig(double amount, double maxHealth) {
		return amount >= maxHealth * BIG_HIT;
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (killer != null && chain < MAX_CHAIN && Relics.has(killer, SPARE_FRAME)) {
				repeat(killer, mob, chain + 1);
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (victim instanceof ServerPlayer player && attacker != null && player.isAlive() && isBig(amount, Vitals.maxHp(player))
				&& Relics.has(player, HELD_POSITION) && WALKED.get(player).ready()) {
				walkBack(player);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(20, () -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (Relics.has(player, HELD_POSITION) && player.onGround() && !player.isInWater() && !player.isInLava()) {
					ArrayDeque<Spot> trail = TRAIL.get(player);
					trail.addLast(new Spot(player.position(), player.level().dimension()));
					while (trail.size() > HISTORY) {
						trail.removeFirst();
					}
				}
			}
		}));
	}

	/** The killing blow lands again on the nearest enemy a moment later, from the spot where the first one fell. */
	private static void repeat(ServerPlayer killer, LivingEntity dead, int depth) {
		ServerLevel level = killer.level();
		Vec3 where = dead.position();
		LivingEntity next = Gear.nearestEnemy(killer, where, REPEAT_RANGE);
		if (next == null) {
			return;
		}
		Fx.afterimage(dead, Glitch.MAGENTA, REPEAT_DELAY + 4);
		Fx.bolt(level, where.add(0, 0.8, 0), next.position().add(0, next.getBbHeight() * 0.6, 0), Glitch.CYAN, REPEAT_DELAY);
		Tasks.later(REPEAT_DELAY, () -> {
			if (!killer.isAlive() || !next.isAlive()) {
				return;
			}
			// A kill made by this blow starts from here, so the chain knows how long it already is.
			chain = depth;
			try {
				Damage.deal(next, killer, Hit.melee(Damage.meleeBase(killer)).ignoringIFrames().knockback(0.2));
			} finally {
				chain = 0;
			}
			Glitch.blocks(level, next.position(), 1.0, Glitch.MAGENTA, 8);
			Fx.slash(level, next.position().add(0, 0.8, 0), killer.getYRot(), 0, 2.8, Glitch.CYAN, 8, "slash_thin");
			Sfx.play(level, next.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 1.3f);
		});
	}

	/** Sets the carrier back to where they stood three seconds ago, if that place is still clear, and leaves a copy of them behind. */
	private static void walkBack(ServerPlayer player) {
		ArrayDeque<Spot> trail = TRAIL.get(player);
		Spot back = trail.peekFirst();
		ServerLevel level = player.level();
		if (back == null || trail.size() < HISTORY || !back.level().equals(level.dimension())
			|| !level.noCollision(player, player.getBoundingBox().move(back.pos().subtract(player.position())))) {
			return;
		}
		WALKED.get(player).start(RESET);
		Vec3 from = player.position();
		Fx.afterimage(player, Glitch.CYAN, 30);
		Glitch.echo(level, from, player.getYRot(), player.getBbHeight(), Glitch.MAGENTA, 24);
		Fx.bolt(level, from.add(0, 1, 0), back.pos().add(0, 1, 0), Glitch.PALE, 8);
		player.teleportTo(back.pos().x, back.pos().y, back.pos().z);
		player.resetFallDistance();
		Glitch.blocks(level, back.pos(), 1.4, Glitch.CYAN, 10);
		Fx.shards(level, back.pos(), 1.6, Glitch.MAGENTA, 8, 14);
		Sfx.play(level, back.pos(), SoundEvents.ENDERMAN_TELEPORT, 1.0f, 0.8f);
		ActionBar.flash(player, Txt.of("&bHeld Position"), 40);
		trail.clear();
	}
}
