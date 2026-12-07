package com.civilcraft.items.ability.slayer;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Bogmantle armor and the Mire Scepter. */
public final class SlimeGear {
	public static final String SET = "bogmantle";

	private static final int GREEN = 0x55CC44;
	private static final int SPLIT_COOLDOWN = 60;
	private static final int BOUNCE_COOLDOWN = 200;
	private static final int BOUNCE_WINDOW = 60;
	private static final double SPLIT_CHANCE = 0.2;
	private static final double GLOB_RANGE = 18;
	private static final int FLIGHT_TICKS = 14;

	private static final PlayerState<PlayerState.Cooldown> SPLIT_READY = PlayerState.of(PlayerState.Cooldown::new);
	private static final PlayerState<PlayerState.Cooldown> BOUNCE_READY = PlayerState.of(PlayerState.Cooldown::new);

	private static final class Jump {
		long castAt = -BOUNCE_WINDOW;
		boolean airborne;
	}

	private static final PlayerState<Jump> JUMPS = PlayerState.of(Jump::new);
	/** What the Gelatinous roll decided for the hit being resolved, so the split shows only once the hit landed. */
	private static final PlayerState<boolean[]> SPLIT_SHOWN = PlayerState.of(() -> new boolean[1]);

	private SlimeGear() {
	}

	public static void init() {
		Casts.init();
		Casts.onCast(SlimeGear::cast);
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (strike.victim() instanceof ServerPlayer player && Gear.setForm(player, SET) > 0) {
				PlayerState.Cooldown ready = SPLIT_READY.get(player);
				if (ready.ready() && player.getRandom().nextDouble() < SPLIT_CHANCE) {
					strike.multiply(0.5);
					SPLIT_SHOWN.get(player)[0] = true;
				}
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (victim instanceof ServerPlayer player) {
				boolean[] shown = SPLIT_SHOWN.peek(player.getUUID());
				if (shown != null && shown[0]) {
					shown[0] = false;
					splitOff(player);
				}
			}
		});
	}

	/** The wearer's passive, run every second: keeps the cast watch going. */
	public static void passive(ServerPlayer player) {
		Casts.watch(player);
	}

	private static void splitOff(ServerPlayer player) {
		SPLIT_READY.get(player).start(SPLIT_COOLDOWN);
		ServerLevel level = player.level();
		Scene scene = Scene.at(level, player.position());
		var slime = scene.add(Displays.block(Blocks.SLIME_BLOCK.defaultBlockState(), Xf.at(-0.4, 0.4, -0.4).scale(0.8f)));
		double angle = player.getRandom().nextDouble() * Math.PI * 2;
		scene.at(1, () -> scene.tween(slime, Xf.at(Math.cos(angle) * 1.6 - 0.2, 0.2, Math.sin(angle) * 1.6 - 0.2).scale(0.4f), 12));
		scene.lifetime(16).start();
		Sfx.play(level, player.position(), SoundEvents.SLIME_SQUISH, 1f, 1.2f);
		Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.ITEM_SLIME, 12, 0.15);
	}

	private static void cast(ServerPlayer player) {
		int form = Gear.setForm(player, SET);
		if (form == 0) {
			return;
		}
		Gear.slowZone(player, player.position(), 3, 80, 30, GREEN);
		if (form == 2) {
			Jump jump = JUMPS.get(player);
			jump.castAt = Tasks.tick();
			jump.airborne = false;
			Tasks.later(2, () -> land(player, jump, 0));
		}
	}

	/** Watches for the first landing within 3 s of a cast; stops by itself. */

	private static void land(ServerPlayer player, Jump jump, int checks) {
		if (!player.isAlive() || player.hasDisconnected() || Tasks.tick() - jump.castAt >= BOUNCE_WINDOW || checks > BOUNCE_WINDOW / 2) {
			return;
		}
		if (!player.onGround()) {
			jump.airborne = true;
		} else if (jump.airborne) {
			jump.airborne = false;
			if (BOUNCE_READY.get(player).ready() && Gear.setForm(player, SET) == 2) {
				BOUNCE_READY.get(player).start(BOUNCE_COOLDOWN);
				bounce(player);
			}
			return;
		}
		Tasks.later(2, () -> land(player, jump, checks + 1));
	}

	private static void bounce(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 centre = player.position();
		Shockwave.ring(level, centre, 4, Shockwave.Options.DEFAULT);
		Scene scene = Scene.at(level, centre);
		for (int i = 0; i < 6; i++) {
			double angle = Math.PI * 2 * i / 6;
			var block = scene.add(Displays.block(Blocks.SLIME_BLOCK.defaultBlockState(), Xf.at(-0.25, 0, -0.25).scale(0.5f)));
			scene.at(1, () -> scene.tween(block, Xf.at(Math.cos(angle) * 3.5 - 0.25, 0.3, Math.sin(angle) * 3.5 - 0.25).scale(0.5f), 6));
		}
		scene.lifetime(14).start();
		Damage.area(level, centre, 4, player, Hit.ability(600, 1.0).knockback(1.2), Gear.enemies(player));
		Sfx.play(level, centre, SoundEvents.SLIME_JUMP, 1f, 0.7f);
	}

	public static boolean mireGlob(AbilityUse use) {
		ServerPlayer player = use.player();
		boolean up = Gear.upgraded(use);
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 far = eye.add(player.getLookAngle().scale(GLOB_RANGE));
		var pick = level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 landing = pick.getType() == HitResult.Type.MISS ? far : pick.getLocation();
		double base = up ? 1_400 : 1_000;
		lob(level, eye.subtract(0, 0.3, 0), landing, 0.9f);
		Telegraph.circle(level, landing, 3, FLIGHT_TICKS, GREEN).onFire(() -> {
			if (!player.isAlive()) {
				return;
			}
			Damage.area(level, landing, 3, player, Hit.ability(base, 1.0), Gear.enemies(player));
			Gear.slowZone(player, landing, 3, 60, 30, GREEN);
			Sfx.play(level, landing, SoundEvents.SLIME_SQUISH, 1.2f, 0.8f);
			Sfx.burst(level, landing.add(0, 0.5, 0), ParticleTypes.ITEM_SLIME, 24, 0.25);
			if (up) {
				split(player, landing, base * 0.4);
			}
		});
		return true;
	}

	/** Three small globs bounce 3 blocks outward from the burst. */
	private static void split(ServerPlayer player, Vec3 centre, double base) {
		ServerLevel level = player.level();
		for (int i = 0; i < 3; i++) {
			double angle = player.getYRot() * Math.PI / 180 + Math.PI * 2 * i / 3;
			Vec3 end = centre.add(Math.cos(angle) * 3, 0, Math.sin(angle) * 3);
			lob(level, centre.add(0, 0.5, 0), end, 0.5f);
			Tasks.later(8, () -> {
				if (player.isAlive()) {
					Damage.area(level, end, 1.5, player, Hit.ability(base, 1.0), Gear.enemies(player));
					Sfx.burst(level, end.add(0, 0.3, 0), ParticleTypes.ITEM_SLIME, 8, 0.15);
				}
			});
		}
	}

	/** A slime ball item display that rises to a mid point and drops onto {@code to}. */
	private static void lob(ServerLevel level, Vec3 from, Vec3 to, float size) {
		Scene scene = Scene.at(level, from);
		var ball = scene.add(Displays.item(new ItemStack(Items.SLIME_BALL), Xf.identity().scale(size)));
		Vec3 rel = to.subtract(from);
		double peak = Math.max(1.5, rel.horizontalDistance() * 0.35);
		scene.at(1, () -> scene.tween(ball, Xf.at(rel.x / 2, rel.y / 2 + peak, rel.z / 2).scale(size), 6));
		scene.at(7, () -> scene.tween(ball, Xf.at(rel).scale(size), 6));
		scene.lifetime(15).start();
	}
}
