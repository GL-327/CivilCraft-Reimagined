package com.civilcraft.items.ability.deepcopy;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Gapped Cleaver: a strip of the world ahead of you drops out. Whatever stood on it is gathered to its middle and held until the strip is put back. */
public final class GappedCleaver {
	public static final String AXE = "gapped_cleaver";

	static final double START = 1.5;
	static final double LENGTH = 13;
	static final double HALF_WIDTH = 2;
	static final double DROP = 2;
	static final double RESTORE = 4;
	static final int WINDUP = 16;
	static final int HELD = 36;
	private static final int ROOT = 90;

	private GappedCleaver() {
	}

	/** Whether {@code across} blocks from the middle line is still inside the strip. */
	public static boolean onStrip(double along, double across) {
		return along >= START && along <= START + LENGTH && Math.abs(across) <= HALF_WIDTH;
	}

	public static boolean drop(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 origin = player.position();
		float yaw = player.getYRot();
		Vec3 dir = Vec3.directionFromRotation(0, yaw);
		Vec3 side = new Vec3(-dir.z, 0, dir.x);
		double end = START + LENGTH;
		Vec3 middle = Glitch.at(origin, dir, START + LENGTH / 2, 0);
		Set<UUID> held = new HashSet<>();

		// Wind-up: the strip is drawn out in scan lines and its edges flicker before it goes.
		Glitch.scan(level, middle, yaw, LENGTH, HALF_WIDTH * 2, Glitch.CYAN, WINDUP + HELD);
		Fx.ring(level, Glitch.at(origin, dir, START, 0), 2.2, Glitch.CYAN, WINDUP, "ring_double");
		Sfx.play(level, origin, SoundEvents.BEACON_POWER_SELECT, 1.0f, 0.6f);
		Tasks.later(WINDUP - 5, () -> {
			Glitch.blocks(level, Glitch.at(origin, dir, START + 1, 0), 1.6, Glitch.MAGENTA, 6);
			Glitch.blocks(level, Glitch.at(origin, dir, end - 1, 0), 1.6, Glitch.MAGENTA, 6);
		});

		// Strike: the strip drops. Everything on it is cut, then drawn to the centre line and held there.
		Tasks.later(WINDUP, () -> {
			if (!DoubledEdge.alive(player)) {
				return;
			}
			double base = Damage.meleeBase(player);
			List<LivingEntity> caught = Glitch.strip(level, origin, dir, START, end, HALF_WIDTH, Gear.enemies(player));
			for (LivingEntity enemy : caught) {
				Damage.deal(enemy, player, Hit.melee(base * DROP).knockback(0));
				held.add(enemy.getUUID());
				if (!Gear.resistsControl(enemy)) {
					Vec3 rel = enemy.position().subtract(origin);
					double across = rel.x * side.x + rel.z * side.z;
					enemy.setDeltaMovement(-side.x * across * 0.4, -0.5, -side.z * across * 0.4);
					enemy.needsSync = true;
					Gear.slow(enemy, 90, ROOT);
				}
			}
			for (int i = 0; i < 3; i++) {
				Vec3 spot = Glitch.at(origin, dir, START + LENGTH * (i + 0.5) / 3, 0);
				Glitch.blocks(level, spot, 2.0, Glitch.CYAN, HELD);
				Fx.crack(level, spot, 3.2, Glitch.MAGENTA, HELD);
			}
			Fx.beam(level, Glitch.at(origin, dir, START, 0.2), Glitch.at(origin, dir, end, 0.2), Glitch.MAGENTA, HELD);
			Sfx.play(level, middle, SoundEvents.ANVIL_LAND, 1.2f, 0.5f);
		});

		// Aftermath: the strip is put back where it was, with whatever it was holding still in it.
		Tasks.later(WINDUP + HELD, () -> {
			if (!DoubledEdge.alive(player)) {
				return;
			}
			double base = Damage.meleeBase(player);
			for (LivingEntity enemy : Glitch.strip(level, origin, dir, START - 1, end + 1, HALF_WIDTH + 1, Gear.enemies(player))) {
				if (held.contains(enemy.getUUID())) {
					Damage.deal(enemy, player, Hit.melee(base * RESTORE).ignoringIFrames().knockback(0));
					if (!Gear.resistsControl(enemy)) {
						enemy.push(0, 0.8, 0);
						enemy.needsSync = true;
					}
				}
			}
			for (int i = 0; i < 4; i++) {
				Vec3 spot = Glitch.at(origin, dir, START + LENGTH * (i + 0.5) / 4, 0);
				Fx.pillar(level, spot, 4.5, 0.7, Glitch.CYAN, 10);
				Fx.impact(level, spot, 0.6, Glitch.MAGENTA);
			}
			Fx.shards(level, middle, 3.5, Glitch.CYAN, 14, 18);
			Sfx.play(level, middle, SoundEvents.GENERIC_EXPLODE.value(), 1.0f, 1.4f);
		});
		return true;
	}
}
