package com.civilcraft.items.ability.tide;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.Abilities;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.boss.Calls;
import com.civilcraft.world.miscopy.Miscopies;
import com.civilcraft.world.protect.Protection;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The tide kit: things that rise and fall. The Slackwater set, the Boat Hook, Bollard Maul, Lead Line, Breaker Cutlass,
 * Bilge Pump, Tide Table and the Tide Bell. The listeners are set up once in {@link #init}.
 */
public final class Tide {
	public static final String SET = "slackwater";
	public static final String HOOK = "boat_hook";
	public static final String MAUL = "bollard_maul";
	public static final String LEAD = "lead_line";
	public static final String CUTLASS = "breaker_cutlass";
	public static final String PUMP = "bilge_pump";
	public static final String TABLE = "tide_table";
	public static final String BELL_CALL = "highwater";

	/** Seconds between the slack spells and how long one lasts. */
	private static final int SLACK_EVERY = 20;
	private static final int SLACK_TICKS = 80;
	/** One full swing of the Tide Table, in ticks: 6s up and 6s down. */
	private static final int SWING_TICKS = 240;
	static final double TABLE_SWING = 20;
	private static final double HOOK_RANGE = 10;
	private static final double MAUL_RADIUS = 4;
	private static final double LEAD_RANGE = 18;
	private static final double WAVE_RANGE = 6;
	private static final int PUMP_RADIUS = 5;
	private static final int PUMP_TICKS = 200;
	private static final int ROOT_TICKS = 40;

	private static final class Slack {
		int seconds;
		long until;
	}

	/** A water block the pump took out, and the state to put back. */
	private record Cleared(ServerLevel level, BlockPos pos, BlockState state) {
	}

	private static final PlayerState<Slack> SLACK = PlayerState.of(Slack::new);
	private static final PlayerState<Gear.Streak> STREAK = PlayerState.of(Gear.Streak::new);
	private static final Set<List<Cleared>> PENDING = Collections.newSetFromMap(new IdentityHashMap<>());
	private static boolean ready;
	/** True while the wave's own blows are landing, so they do not count as hits that send another. */
	private static boolean breaking;

	private Tide() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(Tide::modify);
		Abilities.onCast(Tide::slackCast);
		// A pump cast must not leave a hole in the sea if the server stops before the water comes back.
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			for (List<Cleared> cleared : new ArrayList<>(PENDING)) {
				restore(cleared);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> PENDING.clear());
	}

	/** The Tide Table swing: -1 at the bottom of the ebb and 1 at the top of the flood, a straight line between. */
	static double swing() {
		long t = Tasks.tick() % SWING_TICKS;
		return t < SWING_TICKS / 2 ? -1 + t / 60.0 : 1 - (t - SWING_TICKS / 2) / 60.0;
	}

	private static void modify(Strike strike) {
		if (strike.victim() instanceof ServerPlayer wearer && Relics.has(wearer, TABLE)) {
			strike.multiply(1 - TABLE_SWING / 100 * swing());
		}
		ServerPlayer player = strike.player();
		if (player != null && Relics.has(player, TABLE)) {
			strike.addPercent(TABLE_SWING * swing());
		}
	}

	/** Once a second while the whole Slackwater set is worn. */
	public static void ebbAndFlow(ServerPlayer player) {
		if (player.isInWater()) {
			player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 40, 0, false, false));
		}
		Slack slack = SLACK.get(player);
		if (++slack.seconds >= SLACK_EVERY) {
			slack.seconds = 0;
			slack.until = Tasks.tick() + SLACK_TICKS;
			Sfx.play(player.level(), player.position(), SoundEvents.BELL_RESONATE, 0.4f, 1.5f);
			Sfx.burst(player.level(), player.position().add(0, 1, 0), ParticleTypes.BUBBLE_POP, 14, 0.1);
		}
	}

	/** Whether the wearer is in slack water right now. */
	public static boolean isSlack(ServerPlayer player) {
		Slack slack = SLACK.peek(player.getUUID());
		return slack != null && slack.until > Tasks.tick();
	}

	/** In slack water an ability costs no mana: the cost is paid and handed straight back. */
	private static void slackCast(AbilityUse use) {
		ServerPlayer player = use.player();
		double cost = use.ability().mana();
		if (cost > 0 && Gear.setForm(player, SET) > 0 && isSlack(player)) {
			Tasks.later(1, () -> Mana.restore(player, cost));
		}
	}

	/** Boat Hook: a hook thrown at what you look at that hauls it in. Anything with a profile of its own is only tugged. */
	public static boolean makeFast(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity target = Gear.aimedEnemy(player, HOOK_RANGE);
		if (target == null) {
			return false;
		}
		ServerLevel level = player.level();
		Vec3 to = player.position().subtract(target.position());
		double pull = Math.min(2.2, to.length() * 0.35) * (Gear.resistsControl(target) ? 0.3 : 1);
		Vec3 push = to.normalize().scale(pull);
		target.setDeltaMovement(push.x, 0.3, push.z);
		Sfx.line(level, player.getEyePosition().add(0, -0.4, 0), target.position().add(0, target.getBbHeight() / 2, 0), ParticleTypes.FISHING, 0.5);
		Sfx.play(level, player.position(), SoundEvents.FISHING_BOBBER_RETRIEVE, 0.9f, 0.8f);
		return true;
	}

	/** Bollard Maul: a slam that roots everything near. Anything with a profile of its own is only slowed. */
	public static boolean moor(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 at = player.position();
		List<LivingEntity> held = Gear.nearby(level, at, MAUL_RADIUS, Gear.enemies(player));
		if (held.isEmpty()) {
			return false;
		}
		for (LivingEntity enemy : held) {
			boolean heavy = Mobs.isTyped(enemy) && !Miscopies.is(enemy);
			enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ROOT_TICKS, heavy ? 1 : 9, false, false));
			Sfx.burst(level, enemy.position().add(0, 0.1, 0), ParticleTypes.SPLASH, 12, 0.1);
		}
		Sfx.circle(level, at.add(0, 0.2, 0), MAUL_RADIUS, ParticleTypes.SPLASH, 36);
		Sfx.play(level, at, SoundEvents.ANVIL_LAND, 0.8f, 0.7f);
		return true;
	}

	/** Lead Line: a weight goes out along your aim and hits what it passes, then comes back and hits again. */
	public static boolean sounding(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 end = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(LEAD_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		Vec3 from = eye.add(0, -0.4, 0);
		double base = Damage.meleeBase(player);
		Beam.fire(level, from, end, new Beam.Options(0x3E7C8C, 0.08f, 8, false));
		Sfx.play(level, player.position(), SoundEvents.FISHING_BOBBER_THROW, 0.9f, 0.9f);
		weigh(player, from, end, base);
		Tasks.later(8, () -> {
			if (player.isAlive()) {
				Vec3 back = player.getEyePosition().add(0, -0.4, 0);
				Beam.fire(level, end, back, new Beam.Options(0x3E7C8C, 0.08f, 6, false));
				weigh(player, end, back, base);
			}
		});
		return true;
	}

	private static void weigh(ServerPlayer player, Vec3 from, Vec3 to, double base) {
		for (LivingEntity hit : Gear.along(player, from, to, 0.7)) {
			Damage.deal(hit, player, Hit.ranged(base * 0.9).ignoringIFrames().knockback(0));
			Sfx.burst(player.level(), hit.position().add(0, hit.getBbHeight() / 2, 0), ParticleTypes.SPLASH, 8, 0.1);
		}
	}

	/** Breaker Cutlass: every fourth hit sends a wave along the ground that pushes back what it meets. */
	public static boolean breaker(AbilityUse use) {
		ServerPlayer player = use.player();
		if (breaking || use.context().target() == null || !STREAK.get(player).advance(null, 4)) {
			return false;
		}
		ServerLevel level = player.level();
		Vec3 look = player.getLookAngle();
		Vec3 dir = new Vec3(look.x, 0, look.z).normalize();
		Vec3 from = player.position().add(0, 0.9, 0);
		Vec3 end = from.add(dir.scale(WAVE_RANGE));
		Sfx.line(level, from, end, ParticleTypes.SPLASH, 0.4);
		Sfx.line(level, from.add(0, 0.5, 0), end.add(0, 0.5, 0), ParticleTypes.CLOUD, 0.8);
		Sfx.play(level, player.position(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.9f, 0.8f);
		double base = Damage.meleeBase(player);
		breaking = true;
		try {
			for (LivingEntity hit : Gear.along(player, from, end, 1.2)) {
				Damage.deal(hit, player, Hit.ability(base * 0.5, 0).ignoringIFrames().knockback(0));
				double push = Gear.resistsControl(hit) ? 0.3 : 1.2;
				hit.setDeltaMovement(dir.x * push, 0.25, dir.z * push);
			}
		} finally {
			breaking = false;
		}
		return true;
	}

	/** Bilge Pump: the water round you is gone for a while and the fire on you goes out. */
	public static boolean pumpOut(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		boolean burning = player.isOnFire();
		List<Cleared> cleared = new ArrayList<>();
		BlockPos centre = player.blockPosition().above();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int dx = -PUMP_RADIUS; dx <= PUMP_RADIUS; dx++) {
			for (int dy = -PUMP_RADIUS; dy <= PUMP_RADIUS; dy++) {
				for (int dz = -PUMP_RADIUS; dz <= PUMP_RADIUS; dz++) {
					if (dx * dx + dy * dy + dz * dz > PUMP_RADIUS * PUMP_RADIUS) {
						continue;
					}
					pos.set(centre.getX() + dx, centre.getY() + dy, centre.getZ() + dz);
					BlockState state = level.getBlockState(pos);
					if (state.is(Blocks.WATER) && !Protection.evaluate(Protection.Query.block(Protection.Action.BREAK, player, pos.immutable())).denied()) {
						cleared.add(new Cleared(level, pos.immutable(), state));
					}
				}
			}
		}
		if (cleared.isEmpty() && !burning) {
			return false;
		}
		for (Cleared water : cleared) {
			level.setBlock(water.pos(), Blocks.AIR.defaultBlockState(), 2);
		}
		if (burning) {
			player.clearFire();
		}
		if (!cleared.isEmpty()) {
			PENDING.add(cleared);
			Tasks.later(PUMP_TICKS, () -> restore(cleared));
		}
		Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.BUBBLE_POP, 20, 0.2);
		Sfx.play(level, player.position(), SoundEvents.BUCKET_FILL, 0.9f, 0.7f);
		return true;
	}

	/** Puts the water back where nothing else has taken the place. */
	private static void restore(List<Cleared> cleared) {
		if (!PENDING.remove(cleared)) {
			return;
		}
		for (Cleared water : cleared) {
			BlockState now = water.level().getBlockState(water.pos());
			if (now.isAir() || now.is(Blocks.WATER)) {
				water.level().setBlock(water.pos(), water.state(), 3);
			}
		}
	}

	/** Tide Bell: asks for Highwater and is used up only if something answered. */
	public static boolean ring(AbilityUse use) {
		if (!Calls.call(use.player(), BELL_CALL)) {
			return false;
		}
		if (!use.player().isCreative()) {
			use.stack().shrink(1);
		}
		return true;
	}
}
