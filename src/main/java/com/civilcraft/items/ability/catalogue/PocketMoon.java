package com.civilcraft.items.ability.catalogue;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** N-31-MN "Pocket Moon": a small copy of the moon that can be thrown, left to pull at things, and called home. */
public final class PocketMoon {
	public static final String ID = "n_31_mn";

	static final double THROW_RANGE = 16;
	static final double OUT_STEP = 4;
	static final double BACK_STEP = 5;
	static final int HOVER_TICKS = 70;
	static final double WELL = 6;
	static final double OUT_HITS = 2.5;
	static final double WELL_HITS = 0.6;
	static final double BACK_HITS = 3;
	private static final int PALE = 0xCFE0FF;
	private static final int WHITE = 0xF6F8FF;

	private enum Phase { OUT, HOVER, BACK }

	private static final class Moon {
		boolean out;
		Phase phase = Phase.OUT;
		Vec3 pos = Vec3.ZERO;
		Vec3 goal = Vec3.ZERO;
		int age;
		int hovered;
		Scene scene;
		Vec3 origin = Vec3.ZERO;
		ItemDisplayElement core;
		ItemDisplayElement glow;
		ItemDisplayElement orbit;
		Tasks.Handle loop;
		final Set<UUID> struck = new HashSet<>();

		void drop() {
			out = false;
			if (loop != null) {
				loop.cancel();
			}
			if (scene != null) {
				scene.stop();
			}
		}
	}

	private static final PlayerState<Moon> MOONS = PlayerState.of(Moon::new, Moon::drop);

	private PocketMoon() {
	}

	public static boolean toss(AbilityUse use) {
		ServerPlayer player = use.player();
		Moon moon = MOONS.get(player);
		if (moon.out) {
			return false;
		}
		ServerLevel level = use.level();
		Vec3 look = player.getLookAngle();
		moon.out = true;
		moon.phase = Phase.OUT;
		moon.age = 0;
		moon.hovered = 0;
		moon.struck.clear();
		moon.pos = player.getEyePosition().add(look.scale(1.2));
		Vec3 end = moon.pos.add(look.scale(THROW_RANGE));
		BlockHitResult hit = level.clip(new ClipContext(moon.pos, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		moon.goal = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation().subtract(look.scale(1.0));
		moon.origin = moon.pos;
		Scene scene = Scene.at(level, moon.origin).budget(SceneVfx.Kind.COSMETIC, 3);
		moon.core = bill(scene, "orb_core", WHITE, 1.3f);
		moon.glow = bill(scene, "orb_soft", PALE, 3.4f);
		moon.orbit = bill(scene, "ring_double", PALE, 2.4f);
		moon.scene = scene.lifetime(HOVER_TICKS + 200).start();
		Fx.orb(level, moon.pos, 1.0, PALE, 8);
		Fx.circle(level, player.position(), 2.0, PALE, 12);
		Sfx.play(level, player.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 0.6f);
		moon.loop = Tasks.every(2, () -> step(player, moon, level));
		return true;
	}

	/** Calls the moon home from wherever it is. */
	public static boolean recall(AbilityUse use) {
		Moon moon = MOONS.peek(use.player().getUUID());
		if (moon == null || !moon.out || moon.phase == Phase.BACK) {
			return false;
		}
		turnBack(moon, use.level());
		return true;
	}

	private static ItemDisplayElement bill(Scene scene, String sprite, int rgb, float size) {
		ItemDisplayElement element = scene.add(Displays.fullBright(Displays.item(Fx.stack(sprite, rgb), Xf.at(0, 0, 0).scale(size))));
		Displays.billboard(element, Display.BillboardConstraints.CENTER);
		return element;
	}

	private static void turnBack(Moon moon, ServerLevel level) {
		moon.phase = Phase.BACK;
		moon.struck.clear();
		Fx.ring(level, moon.pos, WELL, PALE, 10, "ring_clean");
		Sfx.play(level, moon.pos, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.5f);
	}

	private static void step(ServerPlayer player, Moon moon, ServerLevel level) {
		if (!Cat.on(player) || player.level() != level) {
			moon.drop();
			return;
		}
		moon.age += 2;
		double base = Damage.meleeBase(player);
		switch (moon.phase) {
			case OUT -> {
				Vec3 gap = moon.goal.subtract(moon.pos);
				boolean arrived = gap.length() <= OUT_STEP;
				moon.pos = arrived ? moon.goal : moon.pos.add(gap.normalize().scale(OUT_STEP));
				sweep(player, moon, level, base * OUT_HITS, 2.2, 0.5);
				if (arrived) {
					moon.phase = Phase.HOVER;
					Fx.impact(level, moon.pos, 0.8, PALE);
					Fx.ring(level, moon.pos, WELL, PALE, 14, "ring_dotted");
				}
			}
			case HOVER -> {
				moon.hovered += 2;
				if (moon.hovered % 10 == 0) {
					for (LivingEntity enemy : Cat.foes(player, moon.pos, WELL)) {
						Vec3 pull = moon.pos.subtract(enemy.position().add(0, enemy.getBbHeight() / 2, 0));
						if (!Gear.resistsControl(enemy) && pull.lengthSqr() > 1) {
							enemy.setDeltaMovement(enemy.getDeltaMovement().scale(0.4).add(pull.normalize().scale(0.45)));
							enemy.needsSync = true;
						}
						Damage.deal(enemy, player, Hit.melee(base * WELL_HITS).knockback(0).crits(false).ignoringIFrames());
					}
				}
				if (moon.hovered % 20 == 0) {
					Fx.ring(level, moon.pos, WELL, PALE, 12, "ring_dotted");
				}
				if (moon.hovered >= HOVER_TICKS) {
					turnBack(moon, level);
				}
			}
			case BACK -> {
				Vec3 home = player.getEyePosition().add(0, -0.4, 0);
				Vec3 gap = home.subtract(moon.pos);
				boolean arrived = gap.length() <= BACK_STEP;
				moon.pos = arrived ? home : moon.pos.add(gap.normalize().scale(BACK_STEP));
				sweep(player, moon, level, base * BACK_HITS, 2.6, 0.7);
				if (arrived) {
					Fx.burst(level, home, 1.4, WHITE, 10, 10, "star4");
					Fx.aura(player, PALE, 30, "spark");
					Sfx.play(level, home, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.6f);
					moon.drop();
					return;
				}
			}
		}
		glide(moon);
	}

	private static void sweep(ServerPlayer player, Moon moon, ServerLevel level, double damage, double reach, double knock) {
		for (LivingEntity enemy : Cat.foes(player, moon.pos, reach)) {
			if (moon.struck.add(enemy.getUUID())) {
				Damage.deal(enemy, player, Hit.melee(damage).knockback(knock));
				Fx.burst(level, enemy.position().add(0, 1, 0), 1.0, WHITE, 5, 7, "spark");
			}
		}
		Fx.burst(level, moon.pos, 0.7, PALE, 2, 6, "orb_soft");
	}

	private static void glide(Moon moon) {
		Vec3 rel = moon.pos.subtract(moon.origin);
		moon.scene.tween(moon.core, Xf.at(rel).scale(1.3f), 2);
		moon.scene.tween(moon.glow, Xf.at(rel).scale(3.2f + (moon.age % 8 == 0 ? 0.6f : 0f)), 2);
		moon.scene.tween(moon.orbit, Xf.at(rel).rotZ(moon.age * 9f).scale(2.4f), 2);
	}
}
