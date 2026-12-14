package com.civilcraft.items.ability.charadrius;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.Comparator;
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
 * Examination Lamp: it looks one way. What it looks at is marked, takes more from you and is carried up if it dies. What is
 * behind you, where it looks away, is spared: it forgets you for a few seconds.
 */
public final class Gaze {
	public static final String LAMP = "examination_lamp";

	static final double REACH = 24;
	static final double BEHIND = 12;
	static final double HALF_ANGLE = 35;
	static final double TURNED_ANGLE = 100;
	static final int MOST_MARKED = 8;
	static final int MARK_TICKS = 160;
	static final int SPARE_TICKS = 80;
	static final double MARK_PERCENT = 30;
	static final double CARRIED_UP = 0.06;
	private static final int WIND = 14;

	private record Mark(UUID owner, long until) {
	}

	private static final Map<UUID, Mark> MARKS = new HashMap<>();
	private static boolean ready;

	private Gaze() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer attacker = strike.player();
			Mark mark = MARKS.get(strike.victim().getUUID());
			if (attacker != null && mark != null && mark.owner().equals(attacker.getUUID()) && mark.until() > Tasks.tick()) {
				strike.addPercent(MARK_PERCENT);
			}
		});
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			Mark mark = MARKS.remove(mob.getUUID());
			if (mark == null || mark.until() <= Tasks.tick() || !(mob.level() instanceof ServerLevel level)) {
				return;
			}
			ServerPlayer owner = Tasks.server().getPlayerList().getPlayer(mark.owner());
			if (owner != null && owner.isAlive()) {
				Damage.heal(owner, Vitals.maxHp(owner) * CARRIED_UP);
			}
			Fx.pillar(level, mob.position(), 6, 0.6, Rite.PALE, 24);
			Fx.burst(level, Rite.chest(mob), 1.0, Rite.WHITE, 10, 24, "fleck");
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> MARKS.clear());
	}

	public static boolean isMarkedBy(LivingEntity entity, ServerPlayer player) {
		Mark mark = MARKS.get(entity.getUUID());
		return mark != null && mark.owner().equals(player.getUUID()) && mark.until() > Tasks.tick();
	}

	public static boolean look(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 look = player.getLookAngle();
		Vec3 origin = player.position();
		List<LivingEntity> seen = new ArrayList<>();
		List<LivingEntity> turned = new ArrayList<>();
		for (LivingEntity entity : Gear.nearby(level, origin, REACH, Gear.enemies(player))) {
			double dx = entity.getX() - origin.x;
			double dz = entity.getZ() - origin.z;
			if (Gear.inCone(dx, dz, look.x, look.z, HALF_ANGLE)) {
				seen.add(entity);
			} else if (!Gear.inCone(dx, dz, look.x, look.z, TURNED_ANGLE) && entity.distanceTo(player) <= BEHIND) {
				turned.add(entity);
			}
		}
		if (seen.isEmpty() && turned.isEmpty()) {
			Rite.tell(player, "&cNothing here for it to look at");
			return false;
		}
		seen.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(player)));
		List<LivingEntity> marked = seen.subList(0, Math.min(MOST_MARKED, seen.size()));
		Vec3 eyePos = player.getEyePosition().add(look.scale(2.2));

		// Wind-up: a ring on the ground and a sigil that opens in front of you.
		Fx.circle(level, origin, 3.0, Rite.GOLD, WIND + 10);
		Rite.sigil(level, eyePos, Rite.GOLD, WIND + 18);
		Sfx.play(level, origin, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.5f);

		// Strike: the eye settles on what is ahead and turns from what is behind.
		Tasks.later(WIND, () -> {
			long until = Tasks.tick() + MARK_TICKS;
			Sfx.play(level, origin, SoundEvents.BEACON_ACTIVATE, 1.0f, 1.6f);
			for (LivingEntity entity : marked) {
				if (!entity.isAlive()) {
					continue;
				}
				MARKS.put(entity.getUUID(), new Mark(player.getUUID(), until));
				entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, MARK_TICKS, 0, false, false));
				Fx.beam(level, eyePos, Rite.chest(entity), Rite.GOLD, 10);
				Fx.ring(level, entity.position(), 1.6, Rite.GOLD, 18, "ring_double");
				Fx.aura(entity, Rite.PALE, MARK_TICKS, "sigil");
				Tasks.later(MARK_TICKS + 1, () -> MARKS.remove(entity.getUUID(), new Mark(player.getUUID(), until)));
			}
			for (LivingEntity entity : turned) {
				Fx.burst(level, Rite.chest(entity), 0.8, Rite.SOOT, 6, 14, "wisp");
			}
			Tasks.Handle forget = Tasks.every(5, () -> {
				for (LivingEntity entity : turned) {
					if (entity instanceof Mob mob && mob.isAlive() && mob.getTarget() == player) {
						mob.setTarget(null);
					}
				}
			});
			Tasks.later(SPARE_TICKS, forget::cancel);
		});

		// Aftermath: the lamp closes and feathers come down round you.
		Tasks.later(WIND + 24, () -> {
			Fx.burst(level, player.position().add(0, 1.2, 0), 3, Rite.WHITE, 14, 24, "fleck");
			Fx.ring(level, player.position(), 4, Rite.PALE, 16, "ring_dotted");
		});
		return true;
	}
}
