package com.civilcraft.items.ability.wreckage;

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
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Twin Aperture: opens two mouths of an iris, one where you look and one just in front of you. Whatever enters one leaves the
 * other. Your arrows are carried across and enemies are thrown out the far side, cut by the edge as they go.
 */
public final class Iris {
	public static final String STAFF = "twin_aperture";

	static final double REACH = 28;
	static final double NEAREST = 5;
	static final double MOUTH = 1.5;
	static final int LIFE = 200;
	static final int WIND = 10;
	static final double CUT = 0.9;
	private static final int POLL = 2;
	private static final int RESPITE = 30;

	/** One open pair. It stops itself, and is stopped for good if its owner leaves or a new pair is opened. */
	private static final class Pair {
		Vec3 far;
		Vec3 near;
		Scene farMouth;
		Scene nearMouth;
		Tasks.Handle poll;
		final Map<UUID, Long> crossed = new HashMap<>();

		void stop() {
			if (poll != null) {
				poll.cancel();
			}
			if (farMouth != null) {
				farMouth.stop();
			}
			if (nearMouth != null) {
				nearMouth.stop();
			}
		}
	}

	private static final PlayerState<Pair[]> OPEN = PlayerState.of(() -> new Pair[1], held -> {
		if (held[0] != null) {
			held[0].stop();
		}
	});

	private Iris() {
	}

	/** Weapon hits dealt to an enemy that is thrown out of a mouth. */
	public static double cut() {
		return CUT;
	}

	public static boolean open(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 target = Hue.aim(player, REACH);
		if (target.distanceTo(player.position()) < NEAREST) {
			Hue.tell(player, "&cToo close to open a second mouth");
			return false;
		}
		Vec3 look = player.getLookAngle();
		Vec3 flat = new Vec3(look.x, 0, look.z);
		flat = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
		Vec3 far = Hue.ground(player, target.add(0, 0.6, 0), 8);
		Vec3 near = Hue.ground(player, player.position().add(flat.scale(2.2)).add(0, 1.2, 0), 4);
		Pair[] held = OPEN.get(player);
		if (held[0] != null) {
			held[0].stop();
		}
		Pair pair = new Pair();
		pair.far = far;
		pair.near = near;
		held[0] = pair;
		double base = Damage.meleeBase(player) * CUT;

		// Wind-up: a ring on the caster and a point of light where each mouth will be.
		Fx.ring(level, player.position(), 2.4, Hue.VIOLET, 14, "ring_double");
		Fx.orb(level, far.add(0, 1.1, 0), 0.4, Hue.VIOLET, WIND);
		Fx.orb(level, near.add(0, 1.1, 0), 0.4, Hue.RIM, WIND);
		Sfx.play(level, player.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 0.6f);

		// Strike: both mouths snap open at once and a beam shows they are one.
		Tasks.later(WIND, () -> {
			if (held[0] != pair || player.isRemoved()) {
				return;
			}
			pair.farMouth = mouth(level, far, Hue.VIOLET, LIFE);
			pair.nearMouth = mouth(level, near, Hue.RIM, LIFE);
			Fx.beam(level, near.add(0, 1.1, 0), far.add(0, 1.1, 0), Hue.VIOLET, 6);
			Fx.impact(level, far, 0.8, Hue.VIOLET);
			Fx.impact(level, near, 0.8, Hue.RIM);
			Sfx.play(level, far, SoundEvents.END_PORTAL_SPAWN, 0.9f, 1.6f);
			Sfx.play(level, near, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 0.7f);
		});

		// Follow-through: for as long as they stay open, they carry whatever crosses.
		Tasks.later(WIND, () -> {
			if (held[0] != pair) {
				return;
			}
			int[] age = {0};
			pair.poll = Tasks.every(POLL, () -> {
				age[0] += POLL;
				if (player.isRemoved() || !player.isAlive() || age[0] >= LIFE) {
					close(held, pair, level);
					return;
				}
				cross(player, level, pair, pair.near, pair.far, base);
				cross(player, level, pair, pair.far, pair.near, base);
			});
		});
		return true;
	}

	private static void cross(ServerPlayer player, ServerLevel level, Pair pair, Vec3 from, Vec3 to, double base) {
		long now = Tasks.tick();
		Vec3 mouth = from.add(0, 1.1, 0);
		Vec3 exit = to.add(0, 1.1, 0);
		for (LivingEntity enemy : Gear.nearby(level, mouth, MOUTH, Gear.enemies(player))) {
			Long until = pair.crossed.get(enemy.getUUID());
			if (until != null && until > now) {
				continue;
			}
			pair.crossed.put(enemy.getUUID(), now + RESPITE);
			if (!Gear.resistsControl(enemy)) {
				enemy.teleportTo(to.x, to.y, to.z);
				Gear.slow(enemy, 30, 30);
			}
			Fx.burst(level, exit, 1.4, Hue.VIOLET, 10, 14, "shard");
			Fx.impact(level, to.add(0, 0.2, 0), 0.5, Hue.RIM);
			Sfx.play(level, to, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.5f);
			Damage.deal(enemy, player, Hit.melee(base).ignoringIFrames());
		}
		AABB box = AABB.ofSize(mouth, MOUTH * 2, MOUTH * 2, MOUTH * 2);
		for (AbstractArrow arrow : level.getEntitiesOfClass(AbstractArrow.class, box, a -> a.getOwner() == player && !a.isRemoved())) {
			Long until = pair.crossed.get(arrow.getUUID());
			if (until != null && until > now) {
				continue;
			}
			pair.crossed.put(arrow.getUUID(), now + RESPITE);
			Vec3 velocity = arrow.getDeltaMovement();
			Vec3 heading = velocity.lengthSqr() < 1e-6 ? player.getLookAngle() : velocity.normalize();
			Vec3 out = exit.add(heading.scale(MOUTH + 0.5));
			arrow.setPos(out.x, out.y, out.z);
			arrow.setDeltaMovement(velocity);
			Fx.beam(level, mouth, exit, Hue.WHITE, 3);
			Fx.burst(level, out, 0.8, Hue.RIM, 6, 10, "spark");
			Sfx.play(level, exit, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.8f);
		}
	}

	/** Aftermath: both mouths shut, each leaving a cracked ring on the ground. */
	private static void close(Pair[] held, Pair pair, ServerLevel level) {
		pair.stop();
		if (held[0] == pair) {
			held[0] = null;
		}
		for (Vec3 at : new Vec3[] {pair.far, pair.near}) {
			Fx.ring(level, at, 2.2, Hue.VIOLET, 16, "ring_cracked");
			Fx.burst(level, at.add(0, 1.1, 0), 1.6, Hue.STEEL, 8, 16, "shard");
			Fx.crack(level, at, 1.4, Hue.VIOLET, 30);
			Sfx.play(level, at, SoundEvents.BEACON_DEACTIVATE, 0.9f, 1.4f);
		}
	}

	/** One standing mouth: an iris that turns, a pale halo and a hazard ring, all facing whoever looks. */
	private static Scene mouth(ServerLevel level, Vec3 foot, int tint, int life) {
		Scene scene = Scene.at(level, foot.add(0, 1.15, 0)).budget(SceneVfx.Kind.COSMETIC, 3);
		ItemDisplayElement iris = scene.add(vertical(Fx.stack("iris_aperture", tint), 0.1f));
		ItemDisplayElement halo = scene.add(vertical(Fx.stack("orb_soft", Hue.dim(tint, 0.7)), 0.1f));
		ItemDisplayElement rim = scene.add(vertical(Fx.stack("ring_double", Hue.HAZARD), 0.1f));
		scene.at(1, () -> {
			scene.tween(iris, Xf.identity().scale(2.7f), 6);
			scene.tween(halo, Xf.identity().scale(4.2f), 6);
			scene.tween(rim, Xf.identity().scale(3.2f), 6);
		});
		scene.every(4, () -> {
			float k = (float) (1 + 0.05 * Math.sin(scene.age() / 3.0));
			scene.tween(iris, Xf.identity().scale(2.7f * k), 4);
			scene.tween(halo, Xf.identity().scale(4.2f * (2 - k)), 4);
		});
		scene.at(life - 8, () -> {
			scene.tween(iris, Xf.identity().scale(0.2f), 8);
			scene.tween(halo, Xf.identity().scale(0.3f), 8);
			scene.tween(rim, Xf.identity().scale(0.2f), 8);
		});
		return scene.lifetime(life).start();
	}

	private static ItemDisplayElement vertical(net.minecraft.world.item.ItemStack stack, float scale) {
		return Displays.billboard(Displays.fullBright(Displays.item(stack, Xf.identity().scale(scale))), Display.BillboardConstraints.VERTICAL);
	}
}
