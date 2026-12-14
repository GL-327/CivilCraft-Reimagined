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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Rejection Stamp: the enemy it stamps has its next attack voided. The attack does nothing and half of it goes back to the one who
 * made it. Anything that shrugs off control only has the attack cut down.
 */
public final class Stamp {
	public static final String DAGGER = "rejection_stamp";

	static final double REACH = 20;
	static final int VOID_TICKS = 160;
	static final double RETURN = 0.5;
	static final double BOSS_LEFT = 0.4;
	static final double MOST_RETURN = 8;
	private static final int WIND = 8;

	private record Mark(UUID owner, long until, List<Scene> scenes) {
	}

	private static final Map<UUID, Mark> MARKS = new HashMap<>();
	private static boolean ready;

	private Stamp() {
	}

	/** How much of a voided attack gets through: none, or a share of it when the attacker shrugs off control. */
	public static double left(boolean resists) {
		return resists ? BOSS_LEFT : 0;
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (!(strike.attacker() instanceof LivingEntity attacker) || strike.kind() != Hit.Kind.MOB) {
				return;
			}
			Mark mark = MARKS.get(attacker.getUUID());
			if (mark == null || mark.until() <= Tasks.tick()) {
				return;
			}
			double returned = strike.base() * RETURN;
			strike.absorb(left(Gear.resistsControl(attacker)), () -> {
				MARKS.remove(attacker.getUUID());
				Tasks.later(1, () -> spend(mark, attacker, returned));
			});
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> MARKS.clear());
	}

	public static boolean isStamped(LivingEntity entity) {
		Mark mark = MARKS.get(entity.getUUID());
		return mark != null && mark.until() > Tasks.tick();
	}

	/** The seal breaks: the attack is spent, the mark goes and some of the blow goes back. */
	private static void spend(Mark mark, LivingEntity attacker, double returned) {
		mark.scenes().forEach(Scene::stop);
		if (!(attacker.level() instanceof ServerLevel level)) {
			return;
		}
		Vec3 at = Dais.chest(attacker);
		Fx.burst(level, at, 1.4, Dais.RED, 12, 18, "shard");
		Fx.ring(level, attacker.position(), 2.6, Dais.RED, 14, "ring_cracked");
		Fx.slash(level, at, attacker.getYRot(), 0, 2.4, Dais.PAPER, 8, "slash_cross");
		Sfx.play(level, at, SoundEvents.ANVIL.placeSound().orElseThrow().value(), 0.8f, 1.9f);
		ServerPlayer owner = Tasks.server().getPlayerList().getPlayer(mark.owner());
		if (owner != null && attacker.isAlive()) {
			double cap = MOST_RETURN * Damage.meleeBase(owner);
			Damage.deal(attacker, owner, Hit.trueDamage(Math.min(cap, returned)).ignoringIFrames());
		}
	}

	public static boolean reject(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		LivingEntity enemy = Gear.aimedEnemy(player, REACH);
		if (enemy == null) {
			Dais.tell(player, "&cNothing in sight to stamp");
			return false;
		}
		if (isStamped(enemy)) {
			Dais.tell(player, "&cIt already has one");
			return false;
		}

		// Wind-up: a red circle opens under it and the stamp comes down.
		Fx.circle(level, enemy.position(), 2.2, Dais.RED, 20);
		Fx.orb(level, enemy.position().add(0, enemy.getBbHeight() + 1.2, 0), 0.5, Dais.RED, WIND);
		Sfx.play(level, enemy.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0f, 0.5f);

		// Strike: the seal is set into the ground at its feet and orbits it.
		Tasks.later(WIND, () -> {
			if (!enemy.isAlive() || player.isRemoved()) {
				return;
			}
			Vec3 pos = enemy.position();
			List<Scene> scenes = List.of(
				Dais.flatOn(enemy, "slash_cross", Dais.RED, 4.0f, 2.2f, 3, VOID_TICKS, 0),
				Dais.flatOn(enemy, "ring_double", Dais.GOLD, 0.5f, 2.6f, 6, VOID_TICKS, 4),
				Fx.aura(enemy, Dais.RED, VOID_TICKS, "slash_cross"));
			Mark mark = new Mark(player.getUUID(), Tasks.tick() + VOID_TICKS, scenes);
			MARKS.put(enemy.getUUID(), mark);
			Fx.pillar(level, pos, 5, 0.5, Dais.RED, 10);
			Fx.impact(level, pos, 0.9, Dais.RED);
			Sfx.play(level, pos, SoundEvents.ANVIL_LAND, 1.1f, 0.7f);
			Gear.slow(enemy, 45, 30);
			// Aftermath: a stamp nobody tests runs out.
			Tasks.later(VOID_TICKS + 1, () -> {
				if (MARKS.remove(enemy.getUUID(), mark)) {
					scenes.forEach(Scene::stop);
					Fx.burst(level, Dais.chest(enemy), 1.0, Dais.PAPER, 6, 14, "ember");
				}
			});
		});
		return true;
	}
}
