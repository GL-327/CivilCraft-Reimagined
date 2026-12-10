package com.civilcraft.items.ability.catalogue;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Stopped Clock: it remembers four seconds of where you have been, and winds you back along them. */
public final class StoppedClock {
	public static final String ID = "n_19_ck";

	static final int SAMPLE_EVERY = 5;
	static final int KEPT = 16;
	static final int MIN_KEPT = 5;
	static final int WINDUP = 10;
	static final double PATH_HITS = 4;
	static final int PATH_HOLD = 30;
	static final double MAX_RESTORE = 0.35;
	private static final int AMBER = 0xFFC24A;
	private static final int WHITE = 0xFFF3CF;

	private record Mark(Vec3 pos, float health) {
	}

	private static final class Trace {
		final List<Mark> marks = new ArrayList<>();
		boolean busy;
	}

	private static final PlayerState<Trace> TRACES = PlayerState.of(Trace::new);
	private static boolean ready;

	private StoppedClock() {
	}

	/** The share of max health a rewind gives back for health lost since the mark, never more than 35%. */
	public static double restore(double lostFraction) {
		return Math.min(MAX_RESTORE, Math.max(0, lostFraction));
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		Tasks.every(SAMPLE_EVERY, () -> {
			for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
				if (Gear.weaponForm(player, ID) == 0) {
					Trace old = TRACES.peek(player.getUUID());
					if (old != null && !old.marks.isEmpty() && !old.busy) {
						old.marks.clear();
					}
					continue;
				}
				Trace trace = TRACES.get(player);
				if (trace.busy) {
					continue;
				}
				trace.marks.add(new Mark(player.position(), player.getHealth()));
				if (trace.marks.size() > KEPT) {
					trace.marks.remove(0);
				}
			}
		});
	}

	public static boolean rewind(AbilityUse use) {
		ServerPlayer player = use.player();
		Trace trace = TRACES.get(player);
		if (trace.busy || trace.marks.size() < MIN_KEPT) {
			return false;
		}
		ServerLevel level = use.level();
		trace.busy = true;
		List<Mark> path = new ArrayList<>(trace.marks);
		Fx.circle(level, player.position(), 3.4, AMBER, WINDUP + 6);
		Fx.dome(level, player.position(), 2.2, AMBER, WINDUP + 4);
		Fx.orb(level, player.getEyePosition().add(player.getLookAngle().scale(1.3)), 0.5, WHITE, WINDUP);
		Sfx.risingChime(level, player.position(), 5, 2, 1.8f);
		Tasks.later(WINDUP, () -> {
			trace.busy = false;
			if (Cat.on(player) && player.level() == level) {
				wind(player, level, path, trace);
			}
		});
		return true;
	}

	private static void wind(ServerPlayer player, ServerLevel level, List<Mark> path, Trace trace) {
		Vec3 here = player.position();
		Vec3 dest = path.get(0).pos();
		if (!level.noCollision(player.getBoundingBox().move(dest.subtract(here)))) {
			dest = here;
		}
		double base = Damage.meleeBase(player);
		Set<UUID> caught = new HashSet<>();
		Vec3 lift = new Vec3(0, 0.6, 0);
		Vec3 prev = here;
		for (int i = path.size() - 1; i >= 0; i--) {
			Vec3 next = path.get(i).pos();
			Fx.burst(level, next.add(0, 1, 0), 0.9, i % 2 == 0 ? AMBER : WHITE, 3, 8, "spark");
			if (i % 3 == 0) {
				Fx.ring(level, next, 1.4, AMBER, 8, "ring_dotted");
			}
			for (LivingEntity enemy : Gear.along(player, prev.add(lift), next.add(lift), 1.5)) {
				if (caught.add(enemy.getUUID())) {
					Damage.deal(enemy, player, Hit.melee(base * PATH_HITS).knockback(0));
					Cat.hold(enemy, PATH_HOLD);
					Fx.burst(level, enemy.position().add(0, 1, 0), 1.0, WHITE, 5, 8, "star4");
				}
			}
			prev = next;
		}
		Fx.beam(level, here.add(0, 1, 0), dest.add(0, 1, 0), AMBER, 8);
		float then = path.get(0).health();
		double lost = (then - player.getHealth()) / player.getMaxHealth();
		Fx.afterimage(player, AMBER, 12);
		player.teleportTo(dest.x, dest.y, dest.z);
		player.resetFallDistance();
		Sfx.play(level, dest, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 0.6f);
		Sfx.play(level, dest, SoundEvents.BELL_BLOCK, 1.2f, 0.6f);
		Damage.heal(player, restore(lost) * Vitals.maxHp(player));
		trace.marks.clear();
		Vec3 landed = dest;
		Cat.later(player, 3, () -> {
			Fx.dome(level, landed, 3.5, AMBER, 20);
			Fx.impact(level, landed, 1.4, AMBER);
			Fx.circle(level, landed, 3.0, WHITE, 16);
		});
	}
}
