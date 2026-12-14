package com.civilcraft.items.ability.survey;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.boss.Calls;
import com.civilcraft.world.miscopy.Miscopies;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/**
 * The survey kit: a level and a line. The Chainman set and the Sighting Rod, Gunter's Chain, Plumb Bob, Ranging Pole, Peg
 * Mallet and Theodolite all read the same few listeners, set up once in {@link #init}.
 */
public final class Survey {
	public static final String SET = "chainman";
	public static final String ROD = "sighting_rod";
	public static final String CHAIN = "gunters_chain";
	public static final String BOB = "plumb_bob";
	public static final String POLE = "ranging_pole";
	public static final String MALLET = "peg_mallet";
	public static final String THEODOLITE = "theodolite";
	public static final String BENCH_STONE_CALL = "benchmark";

	static final double STILL_SHIELD = 0.8;
	static final double STILL_SWING = 1.35;
	static final double MARK_BONUS = 30;
	static final double LEVEL_BONUS = 20;
	private static final int STILL_SECONDS = 2;
	private static final int ARMED_TICKS = 100;
	private static final int LINE_TICKS = 120;
	private static final int MARK_TICKS = 120;
	private static final double LINE_RANGE = 28;
	private static final double WHIP_RANGE = 8;
	private static final double DROP_RANGE = 14;
	private static final int PIN_TICKS = 40;

	private static final class Stance {
		Vec3 last;
		int still;
		boolean up;
		long armedUntil;
	}

	private record Mark(UUID owner, long until) {
	}

	private static final PlayerState<Stance> STANCE = PlayerState.of(Stance::new);
	private static final PlayerState<Gear.Streak> STREAK = PlayerState.of(Gear.Streak::new);
	private static final Map<UUID, Mark> MARKS = new HashMap<>();
	private static boolean ready;
	/** True while the chain's own blows are landing, so they do not count as hits that whip again. */
	private static boolean whipping;

	private Survey() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(Survey::modify);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(1200, () -> MARKS.values().removeIf(mark -> mark.until() < Tasks.tick())));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> MARKS.clear());
	}

	private static void modify(Strike strike) {
		LivingEntity victim = strike.victim();
		if (victim instanceof ServerPlayer wearer) {
			Stance stance = STANCE.peek(wearer.getUUID());
			if (stance != null && stance.up && Gear.setForm(wearer, SET) > 0) {
				strike.multiply(STILL_SHIELD);
			}
		}
		ServerPlayer player = strike.player();
		if (player == null) {
			return;
		}
		Stance stance = STANCE.peek(player.getUUID());
		if (stance != null && stance.armedUntil > Tasks.tick() && Gear.setForm(player, SET) > 0) {
			strike.multiply(STILL_SWING);
			strike.onLand(() -> stance.armedUntil = 0);
		}
		Mark mark = MARKS.get(victim.getUUID());
		if (mark != null && mark.until() > Tasks.tick() && mark.owner().equals(player.getUUID())) {
			strike.addPercent(MARK_BONUS);
		}
		if (strike.kind() == Hit.Kind.MELEE && !strike.crit() && victim.getHealth() >= victim.getMaxHealth() - 0.01 && Gear.weaponForm(player, POLE) > 0) {
			strike.multiply(1 + PlayerStats.of(player).get(Stat.CRIT_DAMAGE) / 100);
		}
		if (Math.abs(victim.getY() - player.getY()) <= 1 && Relics.has(player, THEODOLITE)) {
			strike.addPercent(LEVEL_BONUS);
		}
	}

	/** Once a second while the whole Chainman set is worn. */
	public static void onTheLevel(ServerPlayer player) {
		Stance stance = STANCE.get(player);
		Vec3 at = player.position();
		boolean moved = stance.last == null || at.distanceToSqr(stance.last) > 0.04;
		stance.last = at;
		if (moved) {
			if (stance.up) {
				stance.up = false;
				stance.armedUntil = Tasks.tick() + ARMED_TICKS;
			}
			stance.still = 0;
		} else if (!stance.up && ++stance.still >= STILL_SECONDS) {
			stance.up = true;
			Sfx.play(player.level(), at, SoundEvents.AMETHYST_BLOCK_CHIME, 0.5f, 1.7f);
			Sfx.burst(player.level(), at.add(0, 0.1, 0), ParticleTypes.END_ROD, 6, 0.02);
		}
	}

	/** Whether the wearer is set up right now. */
	public static boolean isSetUp(ServerPlayer player) {
		Stance stance = STANCE.peek(player.getUUID());
		return stance != null && stance.up;
	}

	/** Sighting Rod: a line for 6s that slows and marks whatever crosses it. */
	public static boolean sightLine(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 end = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(LINE_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		Vec3 from = eye.add(0, -0.3, 0);
		Beam.fire(level, from, end, new Beam.Options(0xE8861C, 0.1f, LINE_TICKS, false));
		Sfx.play(level, player.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 0.9f, 1.3f);
		Tasks.Handle pulse = Tasks.every(5, () -> {
			if (!player.isAlive()) {
				return;
			}
			for (LivingEntity hit : Gear.along(player, from, end, 0.6)) {
				slow(hit, 30, 30);
				MARKS.put(hit.getUUID(), new Mark(player.getUUID(), Tasks.tick() + MARK_TICKS));
				Sfx.burst(level, hit.position().add(0, hit.getBbHeight() + 0.3, 0), ParticleTypes.END_ROD, 2, 0.01);
			}
		});
		Tasks.later(LINE_TICKS, pulse::cancel);
		return true;
	}

	/** Gunter's Chain: every third hit whips the chain out along the aim. */
	public static boolean fullChain(AbilityUse use) {
		ServerPlayer player = use.player();
		if (whipping || use.context().target() == null || !STREAK.get(player).advance(null, 3)) {
			return false;
		}
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 end = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(WHIP_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		Beam.fire(level, eye.add(0, -0.4, 0), end, new Beam.Options(0xC89A3C, 0.15f, 6, true));
		Sfx.play(level, player.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.9f, 0.8f);
		whipping = true;
		try {
			for (LivingEntity hit : Gear.along(player, eye, end, 0.9)) {
				Damage.deal(hit, player, Hit.melee(Damage.meleeBase(player)).ignoringIFrames().knockback(0.3));
			}
		} finally {
			whipping = false;
		}
		return true;
	}

	/** Plumb Bob: a weight from above. The higher you stand over the target, the harder it lands. */
	public static boolean deadDrop(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity target = Gear.aimedEnemy(player, DROP_RANGE);
		if (target == null) {
			return false;
		}
		ServerLevel level = player.level();
		double factor = 1 + Math.min(2, Math.max(0, player.getY() - target.getY()) * 0.2);
		Vec3 top = target.position().add(0, 9, 0);
		Sfx.line(level, top, target.position().add(0, target.getBbHeight(), 0), ParticleTypes.CRIT, 0.5);
		Tasks.later(6, () -> {
			if (!target.isAlive()) {
				return;
			}
			Damage.deal(target, player, Hit.melee(Damage.meleeBase(player) * factor).ignoringIFrames().knockback(0));
			Sfx.burst(level, target.position().add(0, 0.2, 0), ParticleTypes.CRIT, 12, 0.2);
			Sfx.play(level, target.position(), SoundEvents.ANVIL_LAND, 0.6f, 1.6f);
		});
		return true;
	}

	/** Peg Mallet: the target is held where it stands. Anything with a profile of its own is only slowed. */
	public static boolean stake(AbilityUse use) {
		LivingEntity target = use.context().target();
		if (target == null) {
			return false;
		}
		boolean boss = Mobs.isTyped(target) && !Miscopies.is(target);
		target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, PIN_TICKS, boss ? 1 : 9, false, false));
		Sfx.burst(use.level(), target.position().add(0, 0.1, 0), ParticleTypes.CRIT, 10, 0.15);
		Sfx.play(use.level(), target.position(), SoundEvents.ANVIL_LAND, 0.5f, 1.8f);
		return true;
	}

	/** Bench Stone: asks for the Benchmark and is used up only if something answered. */
	public static boolean setDown(AbilityUse use) {
		if (!Calls.call(use.player(), BENCH_STONE_CALL)) {
			return false;
		}
		if (!use.player().isCreative()) {
			use.stack().shrink(1);
		}
		return true;
	}

	/** Slowness that also works on our own small miscopies, which {@link Gear#slow} leaves alone. */
	private static void slow(LivingEntity entity, int percent, int ticks) {
		if (Miscopies.is(entity)) {
			entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, Gear.slowAmplifier(percent), false, false));
		} else {
			Gear.slow(entity, percent, ticks);
		}
	}
}
