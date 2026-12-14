package com.civilcraft.items.ability.wreckage;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Coolant Bow: a fully drawn arrow that hits lays a line of coolant from you to the target and a little way past it. Everything
 * in the lane is frozen nearly solid. Two seconds later the lane shatters and whatever is still in it is cut by the ice.
 */
public final class Coolant {
	public static final String BOW = "coolant_bow";

	static final double WIDTH = 1.4;
	static final double PAST = 5;
	static final double LONGEST = 40;
	static final int FREEZE = 40;
	static final int SOLID_PERCENT = 90;
	static final double SHATTER = 1.6;
	static final int AFTERCHILL = 60;
	static final int AFTERCHILL_PERCENT = 35;
	private static final int WIND = 4;

	private Coolant() {
	}

	/** Weapon hits dealt to each enemy still in the lane when it shatters. */
	public static double shatter() {
		return SHATTER;
	}

	public static boolean line(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity target = use.context().target();
		if (target == null || !BowShots.lastShotWasFull(player)) {
			return false;
		}
		ServerLevel level = player.level();
		Vec3 from = new Vec3(player.getX(), target.getY(), player.getZ());
		Vec3 toward = new Vec3(target.getX() - player.getX(), 0, target.getZ() - player.getZ());
		double reach = toward.length();
		if (reach < 1.5 || reach > LONGEST) {
			return false;
		}
		Vec3 dir = toward.normalize();
		Vec3 to = from.add(dir.scale(reach + PAST));
		double base = Damage.meleeBase(player) * SHATTER;

		// Wind-up: cold breath at the arrow's landing and a hiss along the line.
		Fx.burst(level, Hue.chest(target), 1.2, Hue.FROST, 8, 12, "snowflake");
		Fx.ring(level, target.position(), 1.8, Hue.FROST, 10, "ring_dotted");
		Sfx.play(level, target.position(), SoundEvents.AMETHYST_CLUSTER.breakSound().orElseThrow().value(), 1.0f, 1.8f);

		// Strike: the lane freezes. A sheet of rime grows along it and everything in it locks.
		Tasks.later(WIND, () -> {
			Fx.beam(level, from.add(dir.scale(1.5)).add(0, 0.5, 0), to.add(0, 0.5, 0), Hue.FROST, 10);
			Scene lane = lane(level, from.add(dir.scale(1.5)), to, dir);
			for (LivingEntity enemy : Gear.along(player, from, to, WIDTH)) {
				Gear.slow(enemy, SOLID_PERCENT, FREEZE + 10);
				Fx.burst(level, Hue.chest(enemy), 0.9, Hue.FROST, 6, 20, "snowflake");
			}
			Sfx.play(level, to, SoundEvents.GLASS.breakSound().orElseThrow().value(), 0.6f, 1.9f);

			// Follow-through: the ice thickens and creaks while it holds.
			Tasks.Handle creak = Tasks.every(8, () -> {
				for (LivingEntity enemy : Gear.along(player, from, to, WIDTH)) {
					Fx.burst(level, Hue.chest(enemy), 0.7, Hue.WHITE, 3, 10, "snowflake");
				}
				Sfx.play(level, to, SoundEvents.AMETHYST_BLOCK_CHIME, 0.5f, 0.6f);
			});

			// Aftermath: it shatters, cuts what is left in it and leaves a cold patch behind.
			Tasks.later(FREEZE, () -> {
				creak.cancel();
				lane.stop();
				shatter(player, level, from, to, dir, base);
			});
		});
		return true;
	}

	private static void shatter(ServerPlayer player, ServerLevel level, Vec3 from, Vec3 to, Vec3 dir, double base) {
		double length = from.distanceTo(to);
		for (double d = 1; d < length; d += 2.5) {
			Vec3 at = from.add(dir.scale(d));
			Fx.burst(level, at.add(0, 0.8, 0), 1.2, Hue.FROST, 8, 16, "shard");
			Fx.shards(level, at, 0.8, Hue.WHITE, 5, 14);
		}
		Fx.impact(level, to, 0.9, Hue.FROST);
		Sfx.play(level, to, SoundEvents.GLASS.breakSound().orElseThrow().value(), 1.4f, 0.6f);
		Sfx.play(level, from.add(dir.scale(length * 0.5)), SoundEvents.AMETHYST_CLUSTER.breakSound().orElseThrow().value(), 1.4f, 0.7f);
		for (LivingEntity enemy : Gear.along(player, from, to, WIDTH)) {
			Damage.deal(enemy, player, Hit.melee(base).ignoringIFrames().knockback(0.2));
			Fx.impact(level, enemy.position(), 0.5, Hue.FROST);
			Gear.slow(enemy, AFTERCHILL_PERCENT, AFTERCHILL);
		}
	}

	/** A strip of rime laid flat along the lane, thickening as it freezes and going dark just before it shatters. */
	private static Scene lane(ServerLevel level, Vec3 from, Vec3 to, Vec3 dir) {
		double length = from.distanceTo(to);
		Vec3 mid = from.add(to).scale(0.5);
		float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
		Scene scene = Scene.at(level, mid.add(0, 0.08, 0)).budget(SceneVfx.Kind.COSMETIC, 2).lifetime(FREEZE);
		Xf rest = Xf.identity().rotY(-yaw).rotX(90).scale((float) (WIDTH * 2.4), (float) length, 1f);
		ItemDisplayElement rime = scene.add(Displays.fullBright(Displays.item(Fx.stack("rime_lattice", Hue.FROST), Xf.identity().rotY(-yaw).rotX(90).scale(0.1f, (float) length, 1f))));
		ItemDisplayElement sheet = scene.add(Displays.fullBright(Displays.item(Fx.stack("ring_clean", Hue.WHITE), Xf.identity().rotY(-yaw).rotX(90).scale(0.1f, (float) length, 1f))));
		scene.at(1, () -> {
			scene.tween(rime, rest, 6);
			scene.tween(sheet, Xf.identity().move(0, 0.02, 0).rotY(-yaw).rotX(90).scale((float) (WIDTH * 1.2), (float) (length * 0.9), 1f), 6);
		});
		scene.at(FREEZE - 6, () -> rime.setItem(Fx.stack("rime_lattice", Hue.dim(Hue.FROST, 0.45))));
		return scene.start();
	}
}
