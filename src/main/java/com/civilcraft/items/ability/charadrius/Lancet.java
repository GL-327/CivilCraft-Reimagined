package com.civilcraft.items.ability.charadrius;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * Bedside Lancet: it takes a sickness off whoever near you carries the most of one, you, or a friend, and gives all of it to the
 * enemy you are looking at, for twice as long.
 */
public final class Lancet {
	public static final String DAGGER = "bedside_lancet";

	static final double REACH = 24;
	static final double DONOR_RANGE = 16;
	static final int MAX_TICKS = 600;
	private static final int WIND = 12;
	private static final int FLIGHT = 8;
	private static final double RELIEF = 0.06;

	private Lancet() {
	}

	/** Weapon hits dealt to the enemy for each sickness given: 2 and three quarters of a hit more for each, never over 6. */
	public static double multiplier(int sicknesses) {
		return Math.min(6, 2 + 0.75 * sicknesses);
	}

	/** How long a sickness lasts on the enemy: twice as long as it had left, never over 30 seconds. */
	public static int carried(int ticksLeft) {
		return Math.min(MAX_TICKS, ticksLeft * 2);
	}

	/** The harmful effects with time left on them. */
	static List<MobEffectInstance> sicknesses(LivingEntity entity) {
		List<MobEffectInstance> found = new ArrayList<>();
		for (MobEffectInstance effect : entity.getActiveEffects()) {
			if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL && effect.getDuration() > 0) {
				found.add(new MobEffectInstance(effect));
			}
		}
		return found;
	}

	private static int weight(LivingEntity entity) {
		int total = 0;
		for (MobEffectInstance effect : sicknesses(entity)) {
			total += effect.getDuration();
		}
		return total;
	}

	/** The player within reach, the caster included, who carries the most sickness. */
	private static @Nullable ServerPlayer donor(ServerPlayer caster) {
		ServerPlayer best = null;
		int most = 0;
		for (ServerPlayer other : caster.level().players()) {
			if (other.isAlive() && Gear.friendly(caster, other) && other.distanceTo(caster) <= DONOR_RANGE && weight(other) > most) {
				best = other;
				most = weight(other);
			}
		}
		return best;
	}

	public static boolean take(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		LivingEntity enemy = Gear.aimedEnemy(player, REACH);
		if (enemy == null) {
			Rite.tell(player, "&cNothing in sight to give it to");
			return false;
		}
		ServerPlayer donor = donor(player);
		if (donor == null) {
			Rite.tell(player, "&cNobody near you is sick");
			return false;
		}
		List<MobEffectInstance> taken = sicknesses(donor);
		double base = Damage.meleeBase(player) * multiplier(taken.size());

		// Wind-up: a ring opens round the sick one and the sickness gathers.
		Fx.ring(level, donor.position(), 1.8, Rite.SICK, 14, "ring_dotted");
		Fx.orb(level, Rite.chest(donor), 0.5, Rite.SICK, WIND);
		Sfx.play(level, donor.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0f, 0.6f);
		Tasks.later(WIND, () -> {
			if (donor.isRemoved() || !enemy.isAlive()) {
				return;
			}
			for (MobEffectInstance effect : taken) {
				donor.removeEffect(effect.getEffect());
			}
			Fx.beam(level, Rite.chest(donor), Rite.chest(player), Rite.SICK, FLIGHT);
			Fx.burst(level, Rite.chest(donor), 1.4, Rite.WHITE, 8, 14, "fleck");
			if (donor != player) {
				Damage.heal(donor, Vitals.maxHp(donor) * RELIEF);
			}
		});

		// Strike: it leaves the lancet in one bolt and lands as everything it took.
		Tasks.later(WIND + FLIGHT, () -> {
			if (!enemy.isAlive() || player.isRemoved()) {
				return;
			}
			Fx.bolt(level, Rite.chest(player), Rite.chest(enemy), Rite.SICK, 8);
			Fx.impact(level, enemy.position(), 1.2, Rite.SICK);
			Fx.burst(level, Rite.chest(enemy), 1.2, Rite.SOOT, 10, 16, "fleck");
			Sfx.play(level, enemy.position(), SoundEvents.SCULK_CATALYST_BLOOM, 1.0f, 1.3f);
			for (MobEffectInstance effect : taken) {
				enemy.addEffect(new MobEffectInstance(effect.getEffect(), carried(effect.getDuration()), effect.getAmplifier(), effect.isAmbient(), true));
			}
			Damage.deal(enemy, player, Hit.melee(base).knockback(0.3));
		});

		// Aftermath: the enemy wears it, and a cracked ring on the ground marks where it was given.
		Tasks.later(WIND + FLIGHT + 4, () -> {
			if (enemy.isAlive()) {
				Fx.aura(enemy, Rite.SICK, Math.min(160, MAX_TICKS), "wisp");
				Fx.ring(level, enemy.position(), 3, Rite.SICK, 18, "ring_cracked");
			}
		});
		return true;
	}
}
