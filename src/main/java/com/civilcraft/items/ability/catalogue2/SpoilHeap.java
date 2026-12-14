package com.civilcraft.items.ability.catalogue2;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.catalogue.Cat;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Spoil Heap: what one hole came to when the copy kept all of it. Raised round you it is a wall that sends everything back out. */
public final class SpoilHeap {
	public static final String ID = "n_52_sh";

	static final double RADIUS = 5.5;
	static final int WINDUP = 6;
	static final int LASTS = 140;
	static final int BEAT = 4;
	static final int TOUCH_GAP = 10;
	static final double THROW_HITS = 2;
	static final double TOUCH_HITS = 0.6;
	static final double SLUMP_HITS = 1.5;
	private static final int EARTH = 0x8A6038;
	private static final int DUST = 0xC8A878;
	private static final int PER_RING = 12;

	private SpoilHeap() {
	}

	/** Weapon hits the wall deals over its whole life to something that keeps walking into it. */
	public static double touchHits() {
		return TOUCH_HITS * (LASTS / (double) TOUCH_GAP);
	}

	public static boolean raise(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		Vec3 centre = player.position();
		// Wind-up: the ground heaves in a ring and the heap starts to climb out of it.
		Telegraph.ring(level, centre, RADIUS - 1.0, RADIUS + 1.0, WINDUP, EARTH);
		Fx.crack(level, centre, RADIUS + 1.5, EARTH, WINDUP + 14);
		Sfx.play(level, centre, SoundEvents.GRAVEL.breakSound().orElseThrow().value(), 1.5f, 0.5f);
		Cat.later(player, WINDUP, () -> stand(player, level, centre));
		return true;
	}

	private static void stand(ServerPlayer player, ServerLevel level, Vec3 centre) {
		// Strike: the wall comes up and throws out everything that was inside it.
		Scene wall = Scene.at(level, centre).budget(SceneVfx.Kind.COSMETIC, PER_RING * 2);
		BlockDisplayElement[] lower = new BlockDisplayElement[PER_RING];
		BlockDisplayElement[] upper = new BlockDisplayElement[PER_RING];
		for (int i = 0; i < PER_RING; i++) {
			double a = i * Math.PI * 2 / PER_RING;
			double b = (i + 0.5) * Math.PI * 2 / PER_RING;
			lower[i] = wall.add(Displays.block(i % 2 == 0 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.PACKED_MUD.defaultBlockState(),
				Xf.at(Math.cos(a) * RADIUS - 0.9, -1.8, Math.sin(a) * RADIUS - 0.9).scale(1.8f).rotY(i * 31f)));
			upper[i] = wall.add(Displays.block(i % 2 == 0 ? Blocks.PACKED_MUD.defaultBlockState() : Blocks.GRAVEL.defaultBlockState(),
				Xf.at(Math.cos(b) * RADIUS - 0.7, -1.8, Math.sin(b) * RADIUS - 0.7).scale(1.4f).rotY(i * 47f)));
		}
		wall.at(1, () -> {
			for (int i = 0; i < PER_RING; i++) {
				double a = i * Math.PI * 2 / PER_RING;
				double b = (i + 0.5) * Math.PI * 2 / PER_RING;
				wall.tween(lower[i], Xf.at(Math.cos(a) * RADIUS - 0.9, -0.2, Math.sin(a) * RADIUS - 0.9).scale(1.8f).rotY(i * 31f), 6);
				wall.tween(upper[i], Xf.at(Math.cos(b) * RADIUS - 0.7, 1.2, Math.sin(b) * RADIUS - 0.7).scale(1.4f).rotY(i * 47f), 8);
			}
		});
		wall.at(LASTS - 8, () -> {
			for (int i = 0; i < PER_RING; i++) {
				double a = i * Math.PI * 2 / PER_RING;
				double b = (i + 0.5) * Math.PI * 2 / PER_RING;
				wall.tween(lower[i], Xf.at(Math.cos(a) * RADIUS - 0.9, -1.9, Math.sin(a) * RADIUS - 0.9).scale(1.8f).rotY(i * 31f + 40), 8);
				wall.tween(upper[i], Xf.at(Math.cos(b) * RADIUS - 0.7, -1.9, Math.sin(b) * RADIUS - 0.7).scale(1.4f).rotY(i * 47f + 40), 8);
			}
		});
		wall.lifetime(LASTS).start();
		Fx.impact(level, centre, 1.6, EARTH);
		Fx.ring(level, centre, RADIUS + 1.5, DUST, 14, "ring_cracked");
		Sfx.play(level, centre, SoundEvents.GRAVEL.breakSound().orElseThrow().value(), 1.6f, 0.4f);
		for (LivingEntity enemy : Cat.foes(player, centre, RADIUS - 0.4)) {
			Damage.deal(enemy, player, Shelf.hit(player, THROW_HITS).knockback(0));
			Shelf.shove(enemy, outward(enemy, centre, 1.2, 0.35));
		}

		// Follow-through: the wall holds. Anything that reaches it is sent back and cut by the stones in it.
		Map<UUID, Long> touched = new HashMap<>();
		Tasks.Handle[] watch = new Tasks.Handle[1];
		long until = Tasks.tick() + LASTS;
		watch[0] = Tasks.every(BEAT, () -> {
			if (!Cat.on(player) || Tasks.tick() >= until) {
				watch[0].cancel();
				return;
			}
			for (LivingEntity enemy : Cat.foes(player, centre, RADIUS + 1.6)) {
				double d = enemy.position().subtract(centre).horizontalDistance();
				if (d < RADIUS - 1.0 || d > RADIUS + 1.4) {
					continue;
				}
				Shelf.shove(enemy, outward(enemy, centre, 0.75, 0.15));
				Gear.slow(enemy, 40, 20);
				if (Tasks.tick() - touched.getOrDefault(enemy.getUUID(), -99L) >= TOUCH_GAP) {
					touched.put(enemy.getUUID(), Tasks.tick());
					Damage.deal(enemy, player, Shelf.hit(player, TOUCH_HITS).knockback(0).ignoringIFrames());
					Fx.burst(level, Shelf.chest(enemy), 1.0, DUST, 5, 10, "shard");
				}
			}
		});

		// Aftermath: the heap slumps outward and what stands next to it takes the weight.
		Cat.later(player, LASTS, () -> {
			Fx.burst(level, centre.add(0, 0.8, 0), RADIUS + 1, DUST, 16, 18, "smoke_puff");
			Fx.ring(level, centre, RADIUS + 2.5, EARTH, 16, "ring_double");
			Sfx.play(level, centre, SoundEvents.GRAVEL.fallSound().orElseThrow().value(), 1.5f, 0.5f);
			for (LivingEntity enemy : Cat.foes(player, centre, RADIUS + 2.0)) {
				Damage.deal(enemy, player, Shelf.hit(player, SLUMP_HITS).knockback(0.3));
			}
		});
	}

	private static Vec3 outward(LivingEntity enemy, Vec3 centre, double speed, double lift) {
		Vec3 away = enemy.position().subtract(centre);
		Vec3 flat = new Vec3(away.x, 0, away.z);
		flat = flat.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : flat.normalize();
		return flat.scale(speed).add(0, lift, 0);
	}
}
