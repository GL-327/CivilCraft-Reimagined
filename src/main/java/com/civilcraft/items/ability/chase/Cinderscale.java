package com.civilcraft.items.ability.chase;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.hud.ActionBar;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ability.gather.Worn;
import com.civilcraft.items.ability.signature.Ring;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.items.enchant.Targets;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Cinderscale Dragon armor: melee hits stoke the furnace, and at full heat a dragon head on the shoulder breathes fire. */
public final class Cinderscale {
	public static final String SET = "cinderscale";

	private static final int MAX_HEAT = 20;
	private static final double RANGE = 8;
	private static final double HALF_ANGLE = 30;
	private static final int PULSES = 12;
	private static final int PULSE_GAP = 3;
	private static final double PULSE_SHARE = 0.5;
	private static final double SPIKE_SHARE = 1.0;
	private static final int GUARD_TICKS = 80;
	private static final int ORANGE = 0xFF5A1F;
	private static final int STEP = 2;

	private static final PlayerState<int[]> HEAT = PlayerState.of(() -> new int[1]);
	private static final PlayerState<long[]> GUARD = PlayerState.of(() -> new long[1]);
	private static final Ring EMBERS = new Ring(player -> Gear.setForm(player, SET) > 0, MAX_HEAT, new ItemStack(Items.MAGMA_BLOCK), 0.9, 0.08, 0.22f, 0);
	private static final Worn WINGS = new Worn(player -> Gear.setForm(player, SET) == 2);

	private Cinderscale() {
	}

	/** The damage of one breath pulse and the whole breath, in weapon hits. */
	public static double breathHits() {
		return PULSES * PULSE_SHARE;
	}

	public static void init() {
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (attacker instanceof ServerPlayer player && victim != player && kind == Hit.Kind.MELEE && Gear.setForm(player, SET) > 0) {
				int[] heat = HEAT.get(player);
				if (heat[0] < MAX_HEAT) {
					heat[0]++;
					EMBERS.show(player, heat[0]);
					if (heat[0] == MAX_HEAT) {
						ActionBar.flash(player, Txt.of("&6&lFurnace lit &7- sneak and use to breathe"), 40);
					}
				}
			}
		});
		DamageEvents.BEFORE_HIT.register(strike -> {
			if (strike.victim() instanceof ServerPlayer defender) {
				long[] guard = GUARD.peek(defender.getUUID());
				if (guard != null && guard[0] > Tasks.tick()) {
					strike.multiply(0.85);
				}
			}
			ServerPlayer player = strike.player();
			if (player != null && Gear.setForm(player, SET) == 2 && Targets.boss(strike.victim())) {
				strike.addPercent(10);
			}
		});
		Identifier early = Ids.of("dragons_furnace");
		UseItemCallback.EVENT.addPhaseOrdering(early, Event.DEFAULT_PHASE);
		UseItemCallback.EVENT.register(early, (player, level, hand) -> {
			if (player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND && sp.isShiftKeyDown() && Gear.setForm(sp, SET) > 0 && breathe(sp)) {
				return InteractionResult.SUCCESS_SERVER;
			}
			return InteractionResult.PASS;
		});
	}

	/** Once a second while the set is worn: keeps the ember ring and the wings up. */
	public static void passive(ServerPlayer player) {
		EMBERS.show(player, HEAT.get(player)[0]);
		WINGS.show(player, Gear.setForm(player, SET) == 2, Cinderscale::wings);
	}

	private static boolean breathe(ServerPlayer player) {
		int[] heat = HEAT.get(player);
		if (heat[0] < MAX_HEAT) {
			return false;
		}
		heat[0] = 0;
		EMBERS.show(player, 0);
		boolean awakened = Gear.setForm(player, SET) == 2;
		double hit = Damage.meleeBase(player) * PULSE_SHARE;
		ServerLevel level = player.level();
		Scene head = head(player);
		Sfx.play(level, player.position(), SoundEvents.ENDER_DRAGON_GROWL, 1.2f, 1.2f);
		for (int i = 0; i < PULSES; i++) {
			Tasks.later(8 + i * PULSE_GAP, () -> pulse(player, hit));
		}
		int end = 8 + PULSES * PULSE_GAP;
		Tasks.later(end, () -> {
			head.stop();
			if (awakened && player.isAlive()) {
				GUARD.get(player)[0] = Tasks.tick() + GUARD_TICKS;
				spikes(player);
			}
		});
		return true;
	}

	private static void pulse(ServerPlayer player, double hit) {
		if (!player.isAlive()) {
			return;
		}
		ServerLevel level = player.level();
		Vec3 origin = player.position();
		Vec3 eye = player.getEyePosition().add(0, -0.2, 0);
		Vec3 look = player.getLookAngle();
		Hit damage = Hit.melee(hit).crits(false).ignoringIFrames().knockback(0.15);
		Damage.area(level, origin, RANGE, player, damage, enemy -> Gear.enemies(player).test(enemy)
			&& Gear.inCone(enemy.getX() - origin.x, enemy.getZ() - origin.z, look.x, look.z, HALF_ANGLE));
		for (double d = 1; d <= RANGE; d += 1.5) {
			double spread = d * Math.tan(Math.toRadians(HALF_ANGLE)) * 0.6;
			Vec3 at = eye.add(look.scale(d)).add(randomSpread(level, spread));
			Sfx.burst(level, at, ParticleTypes.FLAME, 5, 0.05 + d * 0.01);
			Sfx.burst(level, at, ParticleTypes.SMOKE, 1, 0.02);
		}
		Sfx.play(level, origin, SoundEvents.BLAZE_SHOOT, 0.7f, 0.5f);
	}

	private static Vec3 randomSpread(ServerLevel level, double spread) {
		return new Vec3((level.getRandom().nextDouble() - 0.5) * spread, (level.getRandom().nextDouble() - 0.5) * spread, (level.getRandom().nextDouble() - 0.5) * spread);
	}

	/** Awakened: the breath leaves magma spikes where it ended. */
	private static void spikes(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 look = player.getLookAngle();
		Vec3 spot = player.position().add(look.x * 5, 0, look.z * 5);
		Erupt.spikes(level, spot, 3.5, 12, Blocks.MAGMA_BLOCK.defaultBlockState(), Erupt.Options.DEFAULT);
		Damage.area(level, spot, 4, player, Hit.melee(Damage.meleeBase(player) * SPIKE_SHARE).crits(false).knockback(0.3), Gear.enemies(player));
	}

	/** A cuboid dragon skull on the shoulder, turned the way the wearer looks. */
	private static Scene head(ServerPlayer player) {
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, 4);
		BlockDisplayElement skull = scene.add(Displays.fullBright(Displays.block(Blocks.RED_NETHER_BRICKS.defaultBlockState(), pose(player, 0, 0, 0.3, 0.35, 0.6))));
		BlockDisplayElement jaw = scene.add(Displays.fullBright(Displays.block(Blocks.MAGMA_BLOCK.defaultBlockState(), pose(player, 0, -0.18, 0.25, 0.15, 0.5))));
		BlockDisplayElement hornLeft = scene.add(Displays.block(Blocks.OBSIDIAN.defaultBlockState(), pose(player, -0.12, 0.2, 0.0, 0.09, 0.4)));
		BlockDisplayElement hornRight = scene.add(Displays.block(Blocks.OBSIDIAN.defaultBlockState(), pose(player, 0.12, 0.2, 0.0, 0.09, 0.4)));
		scene.every(STEP, () -> {
			scene.tween(skull, pose(player, 0, 0, 0.3, 0.35, 0.6), STEP);
			scene.tween(jaw, pose(player, 0, -0.18, 0.25, 0.15, 0.5), STEP);
			scene.tween(hornLeft, pose(player, -0.12, 0.2, 0.0, 0.09, 0.4), STEP);
			scene.tween(hornRight, pose(player, 0.12, 0.2, 0.0, 0.09, 0.4), STEP);
		});
		return scene.start();
	}

	/** A box {@code length} long pointing where the player looks, hinged at the right shoulder. */
	private static Xf pose(ServerPlayer player, double right, double up, double forward, double width, double length) {
		double yaw = Math.toRadians(player.getYRot());
		Vec3 look = player.getLookAngle();
		double across = 0.6 + right;
		Vec3 base = new Vec3(-Math.cos(yaw) * across - Math.sin(yaw) * forward, 1.75 + up, -Math.sin(yaw) * across + Math.cos(yaw) * forward);
		return Xf.at(base).aim(look.x, look.y, look.z).scale((float) width, (float) width, (float) length).pivot(0.5f, 0.5f, 0);
	}

	/** Awakened: blackstone and magma wings that follow the wearer's turns. */
	private static Scene wings(ServerPlayer player) {
		Scene scene = Scene.on(player).budget(SceneVfx.Kind.COSMETIC, 6);
		BlockDisplayElement[] panels = new BlockDisplayElement[6];
		for (int i = 0; i < panels.length; i++) {
			panels[i] = scene.add(Displays.block(i % 3 == 1 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState(), wing(player, i)));
		}
		scene.every(STEP, () -> {
			for (int i = 0; i < panels.length; i++) {
				scene.tween(panels[i], wing(player, i), STEP);
			}
		});
		return scene.start();
	}

	private static Xf wing(ServerPlayer player, int i) {
		float side = i < 3 ? 1 : -1;
		int segment = i % 3;
		double yaw = Math.toRadians(player.getYRot());
		double right = side * (0.25 + segment * 0.5);
		double back = 0.3 + segment * 0.1;
		Vec3 offset = new Vec3(-Math.cos(yaw) * right + Math.sin(yaw) * back, 1.7 - segment * 0.25, -Math.sin(yaw) * right - Math.cos(yaw) * back);
		float length = 0.9f - segment * 0.15f;
		return Xf.at(offset).rotY(-player.getYRot()).rotZ(side * (-25 - segment * 15)).scale(0.5f, 0.06f, length).centered();
	}
}
