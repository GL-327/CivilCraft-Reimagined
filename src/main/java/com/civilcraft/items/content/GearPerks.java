package com.civilcraft.items.content;

import com.civilcraft.items.Ability;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Sfx;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Distinct passives for vanilla and pattern gear: conditional or always-on stat pairs, subtle utility auras
 * (Haste, Brace, Fire Ward, Water Grace, Mana Flow, etc.) and varied on-hit combat effects so early and
 * mid-tier armor, weapons and tools each feel genuinely useful and unique.
 */
public final class GearPerks {
	/** When a worn or held perk is on. */
	public enum When {
		ALWAYS("", player -> true),
		HURT("while under half health", player -> player.getHealth() < player.getMaxHealth() / 2),
		HEALTHY("at full health", player -> player.getHealth() >= player.getMaxHealth()),
		ABOVE_HALF("above half health", player -> player.getHealth() >= player.getMaxHealth() * 0.5f),
		WET("in water or rain", Entity::isInWaterOrRain),
		NETHER("in the Nether", player -> player.level().dimension() == Level.NETHER),
		END("in the End", player -> player.level().dimension() == Level.END),
		DARK("in the dark", player -> player.level().getMaxLocalRawBrightness(player.blockPosition()) < 8),
		BRIGHT("in bright light", player -> player.level().getMaxLocalRawBrightness(player.blockPosition()) >= 12),
		DEEP("below y 40", player -> player.getY() < 40),
		BELOW_SIXTY("below y 64", player -> player.getY() < 64),
		HIGH("above y 100", player -> player.getY() > 100),
		OUTDOORS("under open sky", player -> player.level().canSeeSky(player.blockPosition().above())),
		SNEAKING("while sneaking", Entity::isShiftKeyDown),
		SPRINTING("while sprinting", Entity::isSprinting),
		BURNING("while on fire", Entity::isOnFire);

		private final String label;
		private final Predicate<ServerPlayer> test;

		When(String label, Predicate<ServerPlayer> test) {
			this.label = label;
			this.test = test;
		}
	}

	/** Subtle utility effect applied alongside a worn or held stat perk when active. */
	public enum Aura {
		NONE("", player -> {
		}),
		HASTE("Grants Haste I", player -> pulse(player, MobEffects.HASTE, 50, 0)),
		SWIFTNESS("Grants Speed I", player -> pulse(player, MobEffects.SPEED, 50, 0)),
		JUMP("Grants Jump Boost I", player -> pulse(player, MobEffects.JUMP_BOOST, 50, 0)),
		BRACE("Grants Resistance I", player -> pulse(player, MobEffects.RESISTANCE, 50, 0)),
		IRON_WILL("Grants Absorption I & Resistance I under half HP", player -> {
			if (player.getHealth() < player.getMaxHealth() * 0.5f) {
				pulse(player, MobEffects.RESISTANCE, 60, 0);
				if (!player.hasEffect(MobEffects.ABSORPTION)) {
					player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 0, true, false, false));
				}
			}
		}),
		WATER_GRACE("Grants Dolphin's Grace & Water Breathing in water", player -> {
			if (player.isInWater()) {
				pulse(player, MobEffects.DOLPHINS_GRACE, 60, 0);
				pulse(player, MobEffects.WATER_BREATHING, 80, 0);
			}
		}),
		FIRE_WARD("Grants Fire Resistance", player -> pulse(player, MobEffects.FIRE_RESISTANCE, 80, 0)),
		NIGHT_EYES("Grants Night Vision", player -> pulse(player, MobEffects.NIGHT_VISION, 260, 0)),
		SLOW_FALL("Cushions falls with Slow Falling", player -> {
			if (!player.onGround() && player.getDeltaMovement().y < -0.35) {
				pulse(player, MobEffects.SLOW_FALLING, 40, 0);
			}
		}),
		MANA_FLOW("Restores +4 Mana/s", player -> Mana.restore(player, 4)),
		REGEN("Grants brief Regeneration", player -> pulse(player, MobEffects.REGENERATION, 50, 0));

		private final String label;
		private final Consumer<ServerPlayer> apply;

		Aura(String label, Consumer<ServerPlayer> apply) {
			this.label = label;
			this.apply = apply;
		}

		private static void pulse(ServerPlayer player, Holder<MobEffect> effect, int ticks, int amp) {
			MobEffectInstance existing = player.getEffect(effect);
			if (existing == null || existing.getDuration() < ticks / 2) {
				player.addEffect(new MobEffectInstance(effect, ticks, amp, true, false, false));
			}
		}
	}

	/** What a weapon hit does to its target (and often to the wielder). */
	public enum Strike {
		BURN("Ignites target for 4s and sears burning foes for bonus damage.", 0.5, (target, player) -> {
			boolean already = target.isOnFire();
			target.igniteForSeconds(4);
			if (already) {
				Damage.deal(player, target, Hit.ability(14, 0.15));
			}
		}),
		SLOW("Staggers target with Slowness II for 2.5s and brief Weakness.", 0.5, (target, player) -> {
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1));
			target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0));
		}),
		WEAKEN("Weakens target for 4s and grants you +8 Strength for 3s.", 0.5, (target, player) -> {
			target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
			Buffs.give(player, "strike_weaken", StatMap.of(Stat.STRENGTH, 8), 60);
		}),
		POISON("Inflicts Poison II for 3s on hit.", 0.5, (target, player) ->
			target.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 1))),
		WITHER("Inflicts Wither II for 3s on hit.", 0.5, (target, player) ->
			target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1))),
		GLOW("Marks target with Glowing (10s) and grants you +8 Speed & +5% Crit Chance for 3s.", 0.5, (target, player) -> {
			target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
			Buffs.give(player, "strike_glow", StatMap.of(Stat.SPEED, 8, Stat.CRIT_CHANCE, 5), 60);
		}),
		LIFT("Lifts target off the ground for 1s and restores +12 Mana.", 1.5, (target, player) -> {
			target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 0));
			Mana.restore(player, 12);
		}),
		BLIND("Blinds target for 2.5s and grants you +12% Crit Damage for 3s.", 0.5, (target, player) -> {
			target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
			Buffs.give(player, "strike_blind", StatMap.of(Stat.CRIT_DAMAGE, 12), 60);
		}),
		FREEZE("Chills target hard (Slowness II) and shatters already-chilled foes for bonus damage.", 0.8, (target, player) -> {
			boolean chilled = target.getTicksFrozen() > 60;
			target.setTicksFrozen(Math.max(target.getTicksFrozen(), 340));
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1));
			if (chilled) {
				Damage.deal(player, target, Hit.ability(16, 0.2));
			}
		}),
		DRAIN("Heals you for 4% max HP and restores +8 Mana on hit.", 1.5, (target, player) -> {
			Damage.heal(player, Vitals.maxHp(player) * 0.04);
			Mana.restore(player, 8);
		}),
		SHOVE("Knocks target back hard and braces you for +12 Defense for 2.5s.", 1.0, (target, player) -> {
			Damage.knockback(target, player.position(), 1.15);
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 0));
			Buffs.give(player, "strike_shove", StatMap.of(Stat.DEFENSE, 12), 50);
		}),
		SPLINTER("Drives splinters for bonus chip damage, knockback and +6 Speed for 2.5s.", 1.0, (target, player) -> {
			Damage.knockback(target, player.position(), 0.7);
			Damage.deal(player, target, Hit.ability(10, 0.1));
			Buffs.give(player, "strike_splinter", StatMap.of(Stat.SPEED, 6), 50);
		}),
		STAGGER("Cracks enemy guard (Slowness II + Weakness) and grants you +10 Defense for 2.5s.", 1.0, (target, player) -> {
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1));
			target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
			Buffs.give(player, "strike_stagger", StatMap.of(Stat.DEFENSE, 10), 50);
		}),
		SPARK("Arcs a 16-damage spark to a nearby foe (stronger in rain) and grants +8 Speed.", 2.0, (target, player) -> {
			double dmg = player.isInWaterOrRain() ? 26 : 16;
			for (LivingEntity near : player.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(4.0),
				e -> e instanceof Enemy && e.isAlive() && e != target)) {
				Damage.deal(player, near, Hit.ability(dmg, 0.2));
				Sfx.burst(player.level(), near.getEyePosition(), ParticleTypes.ELECTRIC_SPARK, 6, 0.2);
				break;
			}
			Sfx.play(player.level(), target.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.5f, 1.8f);
			Buffs.give(player, "strike_spark", StatMap.of(Stat.SPEED, 8), 50);
		}),
		GILDED("Weakens target, restores +12 Mana and grants +6 Magic Find for 4s.", 1.5, (target, player) -> {
			target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
			Mana.restore(player, 12);
			Buffs.give(player, "strike_gilded", StatMap.of(Stat.MAGIC_FIND, 6), 80);
		}),
		IRON_CLEAVE("Staggers target and rallies you for +10 Strength & +8 Defense for 3s.", 1.0, (target, player) -> {
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0));
			target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 0));
			Buffs.give(player, "strike_iron", StatMap.of(Stat.STRENGTH, 10, Stat.DEFENSE, 8), 60);
		}),
		CRYSTAL_REND("Marks target with Glowing and grants you +12% Crit Damage & +6 Ferocity for 3s.", 1.0, (target, player) -> {
			target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
			Buffs.give(player, "strike_crystal", StatMap.of(Stat.CRIT_DAMAGE, 12, Stat.FEROCITY, 6), 60);
		}),
		HELLFIRE("Ignites target for 5s, grants +14 Strength for 3s and sears burning targets.", 1.0, (target, player) -> {
			boolean already = target.isOnFire();
			target.igniteForSeconds(5);
			Buffs.give(player, "strike_hellfire", StatMap.of(Stat.STRENGTH, 14), 60);
			if (already) {
				Damage.deal(player, target, Hit.ability(22, 0.25));
			}
		});

		private final String text;
		private final double cooldown;
		private final BiConsumer<LivingEntity, ServerPlayer> effect;

		Strike(String text, double cooldown, BiConsumer<LivingEntity, ServerPlayer> effect) {
			this.text = text;
			this.cooldown = cooldown;
			this.effect = effect;
		}
	}

	private GearPerks() {
	}

	/** {@code +amount stat} while the item is worn or held and the condition holds. Each item keeps its own bonus, so a full set stacks. */
	public static Ability worn(String name, String itemId, When when, Stat stat, int amount) {
		return worn(name, itemId, when, stat, amount, null, 0, Aura.NONE);
	}

	/** Dual-stat plus optional subtle utility aura while worn or held under {@code when}. */
	public static Ability worn(String name, String itemId, When when, Stat stat1, int amount1,
			@Nullable Stat stat2, int amount2, Aura aura) {
		StringBuilder sb = new StringBuilder();
		sb.append("+").append(amount1).append(" ").append(stat1.displayName());
		if (stat2 != null && amount2 != 0) {
			sb.append(" & +").append(amount2).append(" ").append(stat2.displayName());
		}
		if (!when.label.isEmpty()) {
			sb.append(" ").append(when.label);
		}
		sb.append(".");
		if (aura != null && aura != Aura.NONE && !aura.label.isEmpty()) {
			sb.append(" ").append(aura.label).append(".");
		}
		String key = "perk_" + itemId;
		StatMap bonus = stat2 != null && amount2 != 0
			? StatMap.of(stat1, amount1, stat2, amount2)
			: StatMap.of(stat1, amount1);
		return Ability.of(name, Trigger.PASSIVE, sb.toString(), use -> {
			if (!when.test.test(use.player())) {
				return false;
			}
			Buffs.give(use.player(), key, bonus, 30);
			if (aura != null && aura != Aura.NONE) {
				aura.apply.accept(use.player());
			}
			return true;
		});
	}

	public static Ability strike(String name, Strike strike) {
		Ability ability = Ability.of(name, Trigger.ON_HIT, strike.text, use -> {
			LivingEntity target = use.context().target();
			if (target == null || !target.isAlive()) {
				return false;
			}
			strike.effect.accept(target, use.player());
			return true;
		});
		return strike.cooldown > 0 ? ability.cooldown(strike.cooldown) : ability;
	}
}
