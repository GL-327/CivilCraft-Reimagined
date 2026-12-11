package com.civilcraft.items.content;

import com.civilcraft.items.Ability;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.damage.Damage;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** Small passives shared by plain gear: a stat while worn or held under a condition, or an effect on every hit. */
public final class GearPerks {
	/** When a worn or held perk is on. */
	public enum When {
		ALWAYS("", player -> true),
		HURT("while under half health", player -> player.getHealth() < player.getMaxHealth() / 2),
		HEALTHY("at full health", player -> player.getHealth() >= player.getMaxHealth()),
		WET("in water or rain", Entity::isInWaterOrRain),
		NETHER("in the Nether", player -> player.level().dimension() == Level.NETHER),
		END("in the End", player -> player.level().dimension() == Level.END),
		DARK("in the dark", player -> player.level().getMaxLocalRawBrightness(player.blockPosition()) < 8),
		BRIGHT("in bright light", player -> player.level().getMaxLocalRawBrightness(player.blockPosition()) >= 12),
		DEEP("below y 40", player -> player.getY() < 40),
		HIGH("above y 100", player -> player.getY() > 100),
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

	/** What a hit does to its target. */
	public enum Strike {
		BURN("Hits set the target on fire for 3 seconds.", (target, player) -> target.igniteForSeconds(3)),
		SLOW("Hits slow the target for 2 seconds.", effect(MobEffects.SLOWNESS, 40, 1)),
		WEAKEN("Hits weaken the target for 3 seconds.", effect(MobEffects.WEAKNESS, 60, 0)),
		POISON("Hits poison the target for 3 seconds.", effect(MobEffects.POISON, 60, 0)),
		WITHER("Hits wither the target for 3 seconds.", effect(MobEffects.WITHER, 60, 0)),
		GLOW("Hits make the target glow for 10 seconds.", effect(MobEffects.GLOWING, 200, 0)),
		LIFT("Hits lift the target off the ground for a second.", effect(MobEffects.LEVITATION, 20, 0)),
		BLIND("Hits blind the target for 2 seconds.", effect(MobEffects.BLINDNESS, 40, 0)),
		FREEZE("Hits chill the target to the bone.", (target, player) -> target.setTicksFrozen(Math.max(target.getTicksFrozen(), 300))),
		DRAIN("Hits heal you for 2% of your max health.", (target, player) -> Damage.heal(player, player.getMaxHealth() * 0.02)),
		SHOVE("Hits knock the target back hard.", (target, player) -> Damage.knockback(target, player.position(), 1.0));

		private final String text;
		private final BiConsumer<LivingEntity, ServerPlayer> effect;

		Strike(String text, BiConsumer<LivingEntity, ServerPlayer> effect) {
			this.text = text;
			this.effect = effect;
		}

		private static BiConsumer<LivingEntity, ServerPlayer> effect(Holder<MobEffect> effect, int ticks, int amplifier) {
			return (target, player) -> target.addEffect(new MobEffectInstance(effect, ticks, amplifier));
		}
	}

	private GearPerks() {
	}

	/** {@code +amount stat} while the item is worn or held and the condition holds. Each item keeps its own bonus, so a full set stacks. */
	public static Ability worn(String name, String itemId, When when, Stat stat, int amount) {
		String text = "+" + amount + " " + stat.displayName() + (when.label.isEmpty() ? "." : " " + when.label + ".");
		String key = "perk_" + itemId;
		return Ability.of(name, Trigger.PASSIVE, text, use -> {
			if (!when.test.test(use.player())) {
				return false;
			}
			Buffs.give(use.player(), key, StatMap.of(stat, amount), 30);
			return true;
		});
	}

	public static Ability strike(String name, Strike strike) {
		return Ability.of(name, Trigger.ON_HIT, strike.text, use -> {
			LivingEntity target = use.context().target();
			if (target == null || !target.isAlive()) {
				return false;
			}
			strike.effect.accept(target, use.player());
			return true;
		});
	}
}
