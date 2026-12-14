package com.civilcraft.items.ability.sun;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.boss.Calls;
import com.civilcraft.world.boss.WorldEvents;
import com.civilcraft.world.structure.PlacedSite;
import com.civilcraft.world.structure.Sites;
import com.civilcraft.world.structure.Structures;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The sun kit: light and shadow. The Gnomon set, the Burning Glass, The Style, Hour Hand, Sunset Bow, Sun Compass, Kept
 * Shadow and the Noon Glass. The listeners are set up once in {@link #init}.
 */
public final class Sun {
	public static final String SET = "gnomon";
	public static final String GLASS = "burning_glass";
	public static final String STYLE = "style_dagger";
	public static final String HOUR = "hour_hand";
	public static final String BOW = "sunset_bow";
	public static final String COMPASS = "sun_compass";
	public static final String CHARM = "second_shadow_charm";
	public static final String NOON_GLASS_CALL = "second_sun";

	private static final int SHADOW_SECONDS = 10;
	private static final double SHADOW_SHARE = 0.4;
	private static final int SHADOW_MEMORY = 400;
	private static final int CHARM_COOLDOWN = 1200;
	private static final double FOCUS_RANGE = 20;
	private static final int FOCUS_TICKS = 60;
	private static final int FOCUS_PERIOD = 5;
	private static final int FOCUS_STEPS = 8;
	private static final double SWEEP_RADIUS = 5;
	private static final int SWEEP_TARGETS = 12;
	private static final int TRAIL_TICKS = 60;
	private static final int TRAIL_PERIOD = 10;
	private static final int ARROW_LIFE = 40;
	private static final String[] POINTS = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};

	private static final class Shadow {
		int seconds;
		@Nullable UUID victim;
		double base;
		long at;
	}

	private static final class Focus {
		@Nullable UUID target;
		int steps;
	}

	private static final PlayerState<Shadow> SHADOW = PlayerState.of(Shadow::new);
	private static final PlayerState<long[]> KEPT = PlayerState.of(() -> new long[1]);
	private static final PlayerState<Focus> FOCUS = PlayerState.of(Focus::new);
	private static boolean ready;
	/** True while the shadow's own blow is landing, so it is not kept as the hit to repeat. */
	private static boolean echoing;

	private Sun() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(Sun::modify);
		BowShots.FULL_DRAW.register(Sun::lastLight);
	}

	private static void modify(Strike strike) {
		LivingEntity victim = strike.victim();
		if (victim instanceof ServerPlayer wearer && Relics.has(wearer, CHARM)) {
			long[] until = KEPT.get(wearer);
			if (until[0] <= Tasks.tick()) {
				strike.absorb(0, () -> {
					until[0] = Tasks.tick() + CHARM_COOLDOWN;
					Sfx.burst(wearer.level(), wearer.position().add(0, 0.1, 0), ParticleTypes.SMOKE, 16, 0.05);
					Sfx.play(wearer.level(), wearer.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6f, 0.6f);
				});
			}
		}
		ServerPlayer player = strike.player();
		if (player == null || strike.kind() != Hit.Kind.MELEE) {
			return;
		}
		if (!echoing && Gear.setForm(player, SET) > 0) {
			Shadow shadow = SHADOW.get(player);
			shadow.victim = victim.getUUID();
			shadow.base = strike.base();
			shadow.at = Tasks.tick();
		}
		if (!strike.crit() && Gear.weaponForm(player, STYLE) > 0 && isBehind(victim, player)) {
			strike.multiply(1 + PlayerStats.of(player).get(Stat.CRIT_DAMAGE) / 100);
			strike.onLand(() -> victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20, 0, false, false)));
		}
	}

	/** Whether {@code attacker} is in the half of the circle {@code victim} has its back to. */
	private static boolean isBehind(LivingEntity victim, LivingEntity attacker) {
		Vec3 face = victim.getLookAngle();
		double dx = attacker.getX() - victim.getX();
		double dz = attacker.getZ() - victim.getZ();
		double length = Math.hypot(dx, dz);
		double facing = Math.hypot(face.x, face.z);
		return length > 0.01 && facing > 0.01 && (face.x * dx + face.z * dz) / (length * facing) < -0.2;
	}

	/** Once a second while the whole Gnomon set is worn: every 10s the shadow repeats the last melee hit. */
	public static void longShadow(ServerPlayer player) {
		Shadow shadow = SHADOW.get(player);
		shadow.seconds = Math.min(SHADOW_SECONDS, shadow.seconds + 1);
		if (shadow.seconds < SHADOW_SECONDS || shadow.victim == null || Tasks.tick() - shadow.at > SHADOW_MEMORY) {
			return;
		}
		ServerLevel level = player.level();
		LivingEntity victim = level.getEntity(shadow.victim) instanceof LivingEntity living && living.isAlive() ? living : null;
		shadow.victim = null;
		shadow.seconds = 0;
		if (victim == null || victim.distanceToSqr(player) > 18 * 18) {
			return;
		}
		Sfx.line(level, player.position().add(0, 0.1, 0), victim.position().add(0, victim.getBbHeight() / 2, 0), ParticleTypes.SMOKE, 0.6);
		echoing = true;
		try {
			Damage.deal(victim, player, Hit.melee(shadow.base * SHADOW_SHARE).ignoringIFrames().knockback(0));
		} finally {
			echoing = false;
		}
		Sfx.play(level, victim.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.5f, 0.6f);
	}

	/** Burning Glass: a beam held for 3s on whatever you look at. Each pulse on the same target hits harder than the last. */
	public static boolean focus(AbilityUse use) {
		ServerPlayer player = use.player();
		if (Gear.aimedEnemy(player, FOCUS_RANGE) == null) {
			return false;
		}
		ServerLevel level = player.level();
		double base = Damage.meleeBase(player);
		Focus state = FOCUS.get(player);
		state.target = null;
		state.steps = 0;
		Tasks.Handle pulse = Tasks.every(FOCUS_PERIOD, () -> {
			LivingEntity target = player.isAlive() ? Gear.aimedEnemy(player, FOCUS_RANGE) : null;
			if (target == null) {
				state.target = null;
				state.steps = 0;
				return;
			}
			if (target.getUUID().equals(state.target)) {
				state.steps = Math.min(FOCUS_STEPS, state.steps + 1);
			} else {
				state.target = target.getUUID();
				state.steps = 0;
			}
			Vec3 mid = target.position().add(0, target.getBbHeight() / 2, 0);
			Beam.fire(level, player.getEyePosition().add(0, -0.3, 0), mid, new Beam.Options(0xFFD24A, 0.07f + 0.01f * state.steps, FOCUS_PERIOD + 1, false));
			Damage.deal(target, player, Hit.ability(base * 0.25 * (1 + 0.25 * state.steps), 0).ignoringIFrames().knockback(0));
			if (state.steps >= FOCUS_STEPS / 2) {
				target.setRemainingFireTicks(40);
			}
		});
		Sfx.play(level, player.position(), SoundEvents.BEACON_ACTIVATE, 0.7f, 1.8f);
		Tasks.later(FOCUS_TICKS, pulse::cancel);
		return true;
	}

	/** Hour Hand: a ring of light that hits each enemy near you in turn, clockwise from where you face. */
	public static boolean sweep(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 at = player.position();
		float facing = player.getYRot();
		List<LivingEntity> near = new ArrayList<>(Gear.nearby(level, at, SWEEP_RADIUS, Gear.enemies(player)));
		if (near.isEmpty()) {
			return false;
		}
		near.sort(Comparator.comparingDouble(enemy -> clockwise(at, enemy, facing)));
		double base = Damage.meleeBase(player);
		Sfx.circle(level, at.add(0, 0.2, 0), SWEEP_RADIUS, ParticleTypes.END_ROD, 40);
		Sfx.play(level, at, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 0.7f);
		for (int i = 0; i < near.size() && i < SWEEP_TARGETS; i++) {
			LivingEntity enemy = near.get(i);
			Tasks.later(1 + i * 2, () -> {
				if (enemy.isAlive() && player.isAlive()) {
					Damage.deal(enemy, player, Hit.melee(base).ignoringIFrames().knockback(0.2));
					Sfx.line(level, at.add(0, 1, 0), enemy.position().add(0, enemy.getBbHeight() / 2, 0), ParticleTypes.END_ROD, 0.7);
				}
			});
		}
		return true;
	}

	/** Degrees clockwise (seen from above) from the way the player faces to the direction of {@code enemy}. */
	private static double clockwise(Vec3 from, LivingEntity enemy, float facing) {
		double yaw = Math.toDegrees(Math.atan2(-(enemy.getX() - from.x), enemy.getZ() - from.z));
		return ((yaw - facing) % 360 + 360) % 360;
	}

	/** Sunset Bow: a fully drawn arrow leaves a line of light that stays for 3s and burns what stands in it. */
	private static void lastLight(ServerPlayer shooter, AbstractArrow arrow) {
		if (Gear.weaponForm(shooter, BOW) == 0) {
			return;
		}
		ServerLevel level = shooter.level();
		double base = Damage.meleeBase(shooter);
		List<Vec3> trail = new ArrayList<>();
		trail.add(arrow.position());
		Tasks.Handle[] flight = new Tasks.Handle[1];
		flight[0] = Tasks.every(1, () -> {
			boolean landed = !arrow.isAlive() || arrow.tickCount > ARROW_LIFE || arrow.getDeltaMovement().lengthSqr() < 0.01;
			Vec3 here = arrow.isAlive() ? arrow.position() : trail.getLast();
			if (here.distanceToSqr(trail.getLast()) > 0.25) {
				trail.add(here);
			}
			if (landed) {
				flight[0].cancel();
				burn(shooter, level, trail, base);
			}
		});
	}

	private static void burn(ServerPlayer shooter, ServerLevel level, List<Vec3> trail, double base) {
		if (trail.size() < 2) {
			return;
		}
		Tasks.Handle[] pulse = new Tasks.Handle[1];
		long end = Tasks.tick() + TRAIL_TICKS;
		pulse[0] = Tasks.every(TRAIL_PERIOD, () -> {
			if (Tasks.tick() > end || !shooter.isAlive()) {
				pulse[0].cancel();
				return;
			}
			for (int i = 1; i < trail.size(); i++) {
				Sfx.line(level, trail.get(i - 1), trail.get(i), ParticleTypes.END_ROD, 1.2);
				for (LivingEntity enemy : Gear.along(shooter, trail.get(i - 1), trail.get(i), 0.6)) {
					Damage.deal(enemy, shooter, Hit.ability(base * 0.35, 0).ignoringIFrames().knockback(0));
					enemy.setRemainingFireTicks(40);
				}
			}
		});
	}

	/** Sun Compass: names the nearest site or live world boss in this world and how far it is. */
	public static boolean bearing(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		String key = level.dimension().identifier().toString();
		String name = null;
		double bestX = 0;
		double bestZ = 0;
		double best = Double.MAX_VALUE;
		for (PlacedSite site : Structures.sites()) {
			double d = Math.hypot(site.centreX() - player.getX(), site.centreZ() - player.getZ());
			if (site.dimension.equals(key) && d < best) {
				best = d;
				name = Sites.name(site.spec);
				bestX = site.centreX();
				bestZ = site.centreZ();
			}
		}
		WorldEvents.Active boss = WorldEvents.currentActive();
		if (boss != null && level.dimension() == Level.OVERWORLD) {
			double d = Math.hypot(boss.x - player.getX(), boss.z - player.getZ());
			if (d < best) {
				best = d;
				name = prettify(boss.boss);
				bestX = boss.x;
				bestZ = boss.z;
			}
		}
		if (name == null) {
			Txt.actionBar(player, "&7The needle finds nothing here.");
			return false;
		}
		int point = (int) Math.round(Math.toDegrees(Math.atan2(bestX - player.getX(), -(bestZ - player.getZ())) + 2 * Math.PI) / 45) % 8;
		Txt.actionBar(player, "&6Bearing &f" + name + "&7, " + POINTS[point] + ", " + Math.round(best) + " blocks");
		Sfx.playTo(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f, 1.4f);
		return true;
	}

	private static String prettify(String id) {
		StringBuilder out = new StringBuilder();
		for (String word : id.split("_")) {
			if (!word.isEmpty()) {
				out.append(out.isEmpty() ? "" : " ").append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
			}
		}
		return out.toString();
	}

	/** Noon Glass: asks for the Second Sun and is used up only if something answered. */
	public static boolean holdUp(AbilityUse use) {
		if (!Calls.call(use.player(), NOON_GLASS_CALL)) {
			return false;
		}
		if (!use.player().isCreative()) {
			use.stack().shrink(1);
		}
		return true;
	}
}
