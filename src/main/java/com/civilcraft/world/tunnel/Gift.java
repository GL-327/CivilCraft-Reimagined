package com.civilcraft.world.tunnel;

import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Something copy 101 lets fall to a person standing in it: a flower or a piece of ore that drifts down out of the lilac sky,
 * swaying as it comes, and lands at their feet. Only they can pick it up. Nothing exists in the world until it lands, so a
 * gift that is stopped on the way leaves nothing behind.
 */
final class Gift {
	static final int FALL_TICKS = 220;
	static final double HEIGHT = 24;
	private static final int STEP = 10;

	private final ServerLevel level;
	private final UUID player;
	private final Vec3 ground;
	private final ItemStack stack;
	private Scene scene;
	private ItemDisplayElement shown;
	private boolean landed;

	Gift(ServerLevel level, ServerPlayer player, Vec3 ground, ItemStack stack) {
		this.level = level;
		this.player = player.getUUID();
		this.ground = ground;
		this.stack = stack;
	}

	void start() {
		scene = Scene.at(level, ground).budget(SceneVfx.Kind.ESSENTIAL, 1);
		shown = scene.add(Displays.glow(Displays.fullBright(Displays.item(stack.copy(), pose(0))), 0xFFD6F0));
		scene.every(STEP, () -> {
			int age = scene.age();
			if (age >= FALL_TICKS) {
				land();
				return;
			}
			scene.tween(shown, pose(Math.min(FALL_TICKS, age + STEP)), STEP);
			Vec3 at = ground.add(sway(age), height(age), sway(age + 40));
			level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0.15, 0.15, 0.15, 0.005);
			level.sendParticles(ParticleTypes.GLOW, at.x, at.y, at.z, 1, 0.2, 0.2, 0.2, 0.01);
		});
		scene.start();
		Sfx.play(level, ground.add(0, 6, 0), SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.6f);
	}

	boolean done() {
		return landed || scene == null || scene.isEnded();
	}

	/** Stops it on the way down. Nothing is dropped. */
	void stop() {
		landed = true;
		if (scene != null) {
			scene.stop();
		}
	}

	private void land() {
		if (landed) {
			return;
		}
		landed = true;
		scene.stop();
		ServerPlayer owner = level.getServer().getPlayerList().getPlayer(player);
		if (owner == null || owner.level() != level || Tunnel.copyNumber(level) != Depth.HEAVEN) {
			return;
		}
		ItemEntity item = new ItemEntity(level, ground.x, ground.y + 0.2, ground.z, stack.copy(), 0, 0.05, 0);
		item.setTarget(player);
		item.setPickUpDelay(10);
		level.addFreshEntity(item);
		level.sendParticles(ParticleTypes.END_ROD, ground.x, ground.y + 0.3, ground.z, 18, 0.4, 0.2, 0.4, 0.04);
		Sfx.play(level, ground, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.9f, 1.5f);
		Sfx.play(level, ground, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 1.8f);
	}

	private Xf pose(int age) {
		return Xf.at(sway(age), height(age), sway(age + 40)).rotY(age * 4f).scale(0.8f);
	}

	/** Slows near the ground, as a petal does. */
	static double height(int age) {
		double t = Math.clamp(age / (double) FALL_TICKS, 0, 1);
		return HEIGHT * (1 - t) * (1 - t * 0.35) + 0.4;
	}

	private static double sway(int age) {
		return Math.sin(age * 0.06) * 0.9 * Math.clamp(1 - age / (double) FALL_TICKS, 0, 1);
	}
}
