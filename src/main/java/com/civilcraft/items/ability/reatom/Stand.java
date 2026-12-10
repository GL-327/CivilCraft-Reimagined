package com.civilcraft.items.ability.reatom;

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
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Stand-In Sabre: you step back and leave a double made of smoke where you were. Enemies go for it. The next hit that would land
 * on you lands on the double instead, and it comes apart in a blast. It lasts eight seconds.
 */
public final class Stand {
	public static final String SABRE = "standin_sabre";

	static final int TICKS = 160;
	static final double BACK = 4;
	static final double BLAST = 4.5;
	static final double HITS = 2.4;
	static final int SLOW = 50;
	private static final double LURE = 14;
	private static final double TOUCH = 1.8;

	private static final class Shape {
		final Vec3 pos;
		final Scene scene;
		boolean spent;

		Shape(Vec3 pos, Scene scene) {
			this.pos = pos;
			this.scene = scene;
		}
	}

	private static final PlayerState<Shape[]> SHAPES = PlayerState.of(() -> new Shape[1], shapes -> {
		if (shapes[0] != null) {
			shapes[0].scene.stop();
		}
	});
	private static boolean ready;

	private Stand() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (!(entity instanceof ServerPlayer player) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
				return true;
			}
			Shape shape = SHAPES.peek(player.getUUID()) == null ? null : SHAPES.get(player)[0];
			if (shape == null || shape.spent) {
				return true;
			}
			burst(player, shape);
			return false;
		});
	}

	/** Damage the double's blast deals to each enemy, as a share of one weapon hit. */
	public static double blast() {
		return HITS;
	}

	public static boolean leave(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		Shape old = SHAPES.get(player)[0];
		if (old != null && !old.spent) {
			Smoke.tell(player, "&cYour double is still standing");
			return false;
		}
		Vec3 look = player.getLookAngle();
		Vec3 back = new Vec3(-look.x, 0, -look.z);
		back = back.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : back.normalize();
		Vec3 from = player.position();
		Vec3 to = Smoke.slide(level, player, back, BACK);

		// Wind-up: your outline comes loose and stays where you are.
		Fx.circle(level, from, 1.5, Smoke.ASH, 16);
		Fx.afterimage(player, Smoke.SMOKE, 30);
		Sfx.play(level, from, SoundEvents.PHANTOM_FLAP, 1.0f, 0.5f);
		Scene scene = figure(level, from);
		Shape shape = new Shape(from, scene);
		SHAPES.get(player)[0] = shape;

		// Strike: you step out of it and it holds your shape.
		player.teleportTo(to.x, to.y, to.z);
		player.resetFallDistance();
		Smoke.puff(level, from.add(0, 1, 0), 1.0, 10);
		Smoke.puff(level, to.add(0, 1, 0), 0.7, 6);

		// Aftermath: it draws enemies while it lasts and fades if nobody takes the bait.
		scene.every(5, () -> {
			for (LivingEntity enemy : Gear.nearby(level, from, LURE, Gear.enemies(player))) {
				if (enemy instanceof Mob mob) {
					if (mob.getTarget() == player) {
						mob.setTarget(null);
					}
					mob.getNavigation().moveTo(from.x, from.y, from.z, 1.2);
				}
				if (!shape.spent && enemy.position().distanceTo(from) <= TOUCH) {
					burst(player, shape);
					return;
				}
			}
		});
		Tasks.later(TICKS, () -> {
			if (!shape.spent) {
				shape.spent = true;
				scene.stop();
				Smoke.puff(level, from.add(0, 1, 0), 0.9, 8);
			}
		});
		return true;
	}

	/** A figure of grey smoke that breathes in place. It always faces the viewer. */
	private static Scene figure(ServerLevel level, Vec3 at) {
		Scene scene = Scene.at(level, at).budget(SceneVfx.Kind.COSMETIC, 3);
		ItemDisplayElement body = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("figure", Smoke.SMOKE), Xf.at(0, 1.0, 0).scale(1.9f))),
			Display.BillboardConstraints.CENTER));
		ItemDisplayElement edge = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("figure", Smoke.EMBER), Xf.at(0, 1.0, 0).scale(2.1f))),
			Display.BillboardConstraints.CENTER));
		ItemDisplayElement feet = scene.add(Displays.fullBright(Displays.item(Fx.stack("smoke_puff", Smoke.ASH), Xf.at(0, 0.1, 0).rotX(90).scale(1.6f))));
		scene.every(4, () -> {
			double breath = Math.sin(scene.age() / 5.0);
			scene.tween(body, Xf.at(0, 1.0 + 0.05 * breath, 0).scale((float) (1.9 + 0.08 * breath)), 4);
			scene.tween(edge, Xf.at(0, 1.0 + 0.05 * breath, 0).scale((float) (2.1 + 0.12 * breath)), 4);
			scene.tween(feet, Xf.at(0, 0.1, 0).rotY(scene.age() * 9f).rotX(90).scale(1.6f), 4);
		});
		return scene.lifetime(TICKS + 2).start();
	}

	/** The double takes the hit and comes apart. */
	private static void burst(ServerPlayer player, Shape shape) {
		shape.spent = true;
		ServerLevel level = player.level();
		shape.scene.stop();
		double each = Damage.meleeBase(player) * HITS;
		Vec3 at = shape.pos;
		Sfx.play(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7f, 1.7f);
		Fx.impact(level, at, 1.4, Smoke.EMBER);
		Fx.dome(level, at.add(0, 0.1, 0), BLAST, Smoke.SMOKE, 16);
		Smoke.puff(level, at.add(0, 1, 0), 2.2, 18);
		Fx.beam(level, at.add(0, 1, 0), player.position().add(0, 1, 0), Smoke.GLOW, 8);
		for (LivingEntity enemy : Damage.area(level, at, BLAST, player, Hit.melee(each).ignoringIFrames().knockback(1.2), Gear.enemies(player))) {
			Gear.slow(enemy, SLOW, 60);
			Fx.afterimage(enemy, Smoke.ASH, 14);
		}
		Tasks.later(8, () -> Fx.ring(level, at, BLAST, Smoke.CLEAN, 16, "ring_double"));
	}
}
