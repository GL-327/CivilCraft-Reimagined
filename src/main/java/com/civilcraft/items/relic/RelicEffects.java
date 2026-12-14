package com.civilcraft.items.relic;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.enchant.Targets;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.CombatMath;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Burst;
import com.civilcraft.vfx.DamageNumbers;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Sfx;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The relics whose effect is more than a stat: damage changes, reactions to being hurt, coins and beams. */
final class RelicEffects {
	private static final long PEBBLE_COOLDOWN = 30 * 20;
	private static final long BELL_COOLDOWN = 20 * 20;
	private static final long HEART_COOLDOWN = 60 * 20;
	private static final int HEART_BUBBLE_TICKS = 40;
	private static final int BOSS_CRIT_PERIOD = 20;
	private static final int RING_PIPS = 10;

	/** Cooldown-ready ticks: {pebble, bell, heart}. */
	private static final PlayerState<long[]> READY = PlayerState.of(() -> new long[3]);
	/** Boss crits landed with the Sovereign Seal. */
	private static final PlayerState<int[]> BOSS_CRITS = PlayerState.of(() -> new int[1]);
	/** Ticks the player has been sneaking, for the Rift Lodestar. */
	private static final PlayerState<int[]> SNEAKING = PlayerState.of(() -> new int[1]);
	/** Until which tick the Abyssal Heart's bubble makes a player immune. */
	private static final Map<UUID, Long> BUBBLE = new HashMap<>();

	private RelicEffects() {
	}

	static void init() {
		DamageEvents.BEFORE_HIT.register(RelicEffects::strike);
		DamageEvents.AFTER_HIT.register(RelicEffects::hit);
		DamageEvents.MOB_KILLED.register(RelicEffects::killed);
		ServerLivingEntityEvents.ALLOW_DEATH.register(RelicEffects::heart);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Tasks.every(20, RelicEffects::beams);
			Tasks.every(5, RelicEffects::sneakWatch);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> BUBBLE.clear());
	}

	private static void strike(Strike strike) {
		ServerPlayer player = strike.player();
		LivingEntity victim = strike.victim();
		if (player != null) {
			attack(strike, player, victim);
		}
		if (victim instanceof ServerPlayer wearer) {
			defend(strike, wearer);
		}
	}

	private static void attack(Strike strike, ServerPlayer player, LivingEntity victim) {
		if (strike.kind() == Hit.Kind.MELEE || strike.kind() == Hit.Kind.RANGED) {
			if (Mobs.isTyped(victim) && Mobs.profile(victim).tier() > 0 && Relics.has(player, "feral_tooth")) {
				strike.addPercent(5);
			}
			if (Relics.has(player, "grudge_fang") && Relics.isNemesis(victim)) {
				strike.addPercent(15);
			}
		}
		if (strike.kind() == Hit.Kind.RANGED && Relics.has(player, "marrow_flute")) {
			strike.addPercent(8);
		}
		if (strike.crit() && Targets.boss(victim) && Relics.has(player, "sovereign_seal")) {
			int[] crits = BOSS_CRITS.get(player);
			crits[0]++;
			boolean big = crits[0] >= BOSS_CRIT_PERIOD;
			if (big) {
				crits[0] = 0;
				strike.multiply(2);
			}
			int filled = crits[0] * RING_PIPS / BOSS_CRIT_PERIOD;
			ActionBar.flash(player, Txt.of("&6" + "●".repeat(filled) + "&8" + "●".repeat(RING_PIPS - filled)), 40);
		}
	}

	private static void defend(Strike strike, ServerPlayer wearer) {
		DamageSource source = strike.source();
		if (BUBBLE.getOrDefault(wearer.getUUID(), 0L) > Tasks.tick()) {
			strike.multiply(0);
			return;
		}
		if (strike.attacker() != null && strike.attacker().is(EntityTypeTags.UNDEAD) && Relics.has(wearer, "gravewax_seal")) {
			strike.multiply(0.92);
		}
		if (source != null && Relics.has(wearer, "ember_locket")) {
			if (source.is(DamageTypes.ON_FIRE)) {
				strike.multiply(0);
			} else if (source.is(DamageTypeTags.IS_FIRE)) {
				strike.multiply(0.7);
			}
		}
	}

	private static void hit(LivingEntity victim, Entity attacker, double amount, boolean crit, Hit.Kind kind) {
		if (attacker instanceof ServerPlayer player && kind == Hit.Kind.MELEE && !(victim instanceof ServerPlayer) && Relics.has(player, "wyrmscale_amulet")
			&& player.getRandom().nextDouble() < 0.05) {
			burn(player, victim, amount * 0.05);
		}
		if (victim instanceof ServerPlayer wearer && wearer.level() instanceof ServerLevel level) {
			pebble(wearer, level, amount);
			bell(wearer, level);
		}
	}

	/** Six half-second ticks of 5% of the hit, with flames. */
	private static void burn(ServerPlayer owner, LivingEntity victim, double perTick) {
		for (int i = 1; i <= 6; i++) {
			Tasks.later(i * 10, () -> {
				if (victim.isAlive() && victim.level() instanceof ServerLevel level) {
					level.sendParticles(ParticleTypes.FLAME, victim.getX(), victim.getY() + victim.getBbHeight() / 2, victim.getZ(), 6, 0.25, 0.3, 0.25, 0.01);
					Damage.deal(victim, owner, Hit.trueDamage(perTick).ignoringIFrames().style(DamageNumbers.Style.FIRE));
				}
			});
		}
	}

	/** A big hit is softened after it lands by giving back a tenth of it. */
	private static void pebble(ServerPlayer wearer, ServerLevel level, double amount) {
		long[] ready = READY.get(wearer);
		if (!Relics.has(wearer, "colossus_pebble") || ready[0] > Tasks.tick() || amount <= 0.3 * Vitals.maxHp(wearer)) {
			return;
		}
		ready[0] = Tasks.tick() + PEBBLE_COOLDOWN;
		Damage.heal(wearer, amount * 0.1);
		Burst.sphere(level, wearer.position().add(0, 1, 0), 1.0, Blocks.COBBLESTONE.defaultBlockState(), Burst.Options.DEFAULT);
		Sfx.play(level, wearer.position(), SoundEvents.STONE.breakSound().orElseThrow().value(), 0.8f, 0.7f);
	}

	private static void bell(ServerPlayer wearer, ServerLevel level) {
		long[] ready = READY.get(wearer);
		if (!Relics.has(wearer, "echoing_bell") || ready[1] > Tasks.tick()) {
			return;
		}
		ready[1] = Tasks.tick() + BELL_COOLDOWN;
		Sfx.play(level, wearer.position(), SoundEvents.WARDEN_SONIC_BOOM, 0.5f, 1.6f);
		Shockwave.ring(level, wearer.position(), 8, Shockwave.Options.DEFAULT);
		for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, wearer.getBoundingBox().inflate(16), e -> e.isInvisible() && e != wearer)) {
			mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
		}
	}

	/** A lethal hit becomes a 2 second bubble and a quarter of the bar back; returns whether the death goes ahead. */
	private static boolean heart(LivingEntity entity, DamageSource source, float amount) {
		if (!(entity instanceof ServerPlayer player) || !Relics.has(player, "abyssal_heart") || !(player.level() instanceof ServerLevel level)) {
			return true;
		}
		long[] ready = READY.get(player);
		if (ready[2] > Tasks.tick()) {
			return true;
		}
		ready[2] = Tasks.tick() + HEART_COOLDOWN;
		BUBBLE.put(player.getUUID(), Tasks.tick() + HEART_BUBBLE_TICKS);
		player.setHealth((float) CombatMath.toVanilla(Vitals.maxHp(player) * 0.25, Vitals.maxHp(player), player.getMaxHealth()));
		Burst.sphere(level, player.position().add(0, 1, 0), 1.4, Blocks.STAINED_GLASS.black().defaultBlockState(), Burst.Options.DEFAULT);
		Sfx.play(level, player.position(), SoundEvents.ELDER_GUARDIAN_CURSE, 0.5f, 1.4f);
		return false;
	}

	private static void killed(ServerPlayer killer, LivingEntity mob, MobProfile profile, Map<UUID, Double> shares) {
		if (killer != null && profile.tier() > 0 && Relics.has(killer, "coin_clip")) {
			long bonus = Math.round(MobTiers.coins(profile.level(), profile.tier()) * 0.05);
			if (bonus > 0) {
				Coins.give(killer.getUUID(), bonus, Reason.MOB_KILL, "Coin Clip");
			}
		}
	}

	/** Every second: a red sky beam over each Nemesis within 48 blocks of a Grudge Fang carrier. */
	private static void beams() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (Relics.has(player, "grudge_fang") && player.level() instanceof ServerLevel level) {
				for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(48), e -> Relics.isNemesis(e) && e.distanceTo(player) <= 48)) {
					Beam.sky(level, mob.position(), 24, 0xAA0000);
				}
			}
		}
	}

	/** After a second of sneaking, a faint beam from the player toward the nearest incursion. */
	private static void sneakWatch() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (!Relics.has(player, "rift_lodestar")) {
				continue;
			}
			int[] sneaking = SNEAKING.get(player);
			sneaking[0] = player.isShiftKeyDown() ? sneaking[0] + 5 : 0;
			if (sneaking[0] != 20 || !(player.level() instanceof ServerLevel level)) {
				continue;
			}
			Vec3 target = Relics.incursion(player);
			if (target != null && target.distanceTo(player.position()) <= 500) {
				Vec3 toward = target.subtract(player.position()).normalize().scale(24);
				Vec3 from = player.position().add(0, 1.2, 0);
				Beam.fire(level, from, from.add(toward), new Beam.Options(0x9E6BFF, 0.08f, 40, false));
			}
		}
	}
}
