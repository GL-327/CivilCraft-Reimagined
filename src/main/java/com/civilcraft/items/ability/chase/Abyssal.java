package com.civilcraft.items.ability.chase;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Tether;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The Abyssal Longbow: arrows that drag a black-water tether and open whirlpools, and a leviathan that bites from below. */
public final class Abyssal {
	public static final String BOW = "abyssal_longbow";

	private static final int TETHER_TICKS = 60;
	private static final int WHIRLPOOL_TICKS = 60;
	private static final double WHIRLPOOL_RADIUS = 3;
	private static final double WHIRLPOOL_SHARE = 0.5;
	private static final int PULSE = 10;
	private static final double JAW_RANGE = 40;
	private static final double JAW_RADIUS = 4;
	private static final double JAW_HITS = 8;
	private static final int JAW_WINDUP = 20;
	private static final int PIECES = 10;

	private static boolean dealing;

	private Abyssal() {
	}

	public static void init() {
		BowShots.FULL_DRAW.register((shooter, arrow) -> {
			if (Gear.weaponForm(shooter, BOW) > 0) {
				tether(shooter, arrow);
			}
		});
		DamageEvents.AFTER_HIT.register((victim, attacker, amount, crit, kind) -> {
			if (!dealing && kind == Hit.Kind.RANGED && attacker instanceof ServerPlayer player && victim != player
				&& Gear.weaponForm(player, BOW) > 0 && BowShots.lastShotWasFull(player)) {
				whirlpool(player, victim.position());
			}
		});
	}

	/** A cord of black water between the bow hand and the arrow for as long as it flies. */
	private static void tether(ServerPlayer shooter, AbstractArrow arrow) {
		Tether cord = Tether.link(shooter, arrow, Tether.Options.cord(0x0B1620));
		int[] age = {0};
		Tasks.Handle[] watch = new Tasks.Handle[1];
		watch[0] = Tasks.every(2, () -> {
			age[0] += 2;
			if (arrow.isRemoved() || age[0] >= TETHER_TICKS || arrow.getDeltaMovement().lengthSqr() < 0.05) {
				cord.stop();
				watch[0].cancel();
			}
		});
	}

	/** A three second spiral of water and prismarine that pulls small enemies in and gnaws at everything inside. */
	private static void whirlpool(ServerPlayer player, Vec3 centre) {
		ServerLevel level = player.level();
		double damage = Damage.meleeBase(player) * WHIRLPOOL_SHARE;
		Telegraph.circle(level, centre, WHIRLPOOL_RADIUS, WHIRLPOOL_TICKS, 0x1B6B8F);
		Scene scene = Scene.at(level, centre).budget(SceneVfx.Kind.COSMETIC, PIECES);
		BlockDisplayElement[] bits = new BlockDisplayElement[PIECES];
		for (int i = 0; i < PIECES; i++) {
			BlockState state = i % 2 == 0 ? Blocks.WATER.defaultBlockState() : Blocks.DARK_PRISMARINE.defaultBlockState();
			bits[i] = scene.add(Displays.fullBright(Displays.block(state, bit(i, 0))));
		}
		scene.every(2, () -> {
			int frame = scene.age();
			for (int i = 0; i < PIECES; i++) {
				scene.tween(bits[i], bit(i, frame), 2);
			}
		});
		scene.every(PULSE, () -> {
			if (!player.isAlive()) {
				return;
			}
			dealing = true;
			try {
				for (LivingEntity enemy : Gear.nearby(level, centre, WHIRLPOOL_RADIUS, Gear.enemies(player))) {
					if (!Gear.resistsControl(enemy)) {
						Vec3 pull = centre.subtract(enemy.position());
						enemy.setDeltaMovement(pull.x * 0.2, enemy.getDeltaMovement().y, pull.z * 0.2);
						enemy.syncVelocity = true;
					}
					Damage.deal(enemy, player, Hit.ranged(damage).crits(false).ignoringIFrames().knockback(0));
				}
			} finally {
				dealing = false;
			}
			Sfx.burst(level, centre.add(0, 0.3, 0), ParticleTypes.BUBBLE_POP, 8, 0.2);
		});
		scene.lifetime(WHIRLPOOL_TICKS).start();
		Sfx.play(level, centre, SoundEvents.GENERIC_SPLASH, 1.2f, 0.6f);
	}

	private static Xf bit(int i, int frame) {
		double height = 0.1 + 0.3 * (i / 2);
		double radius = 0.5 + (i / 2) * 0.55;
		double angle = Math.toRadians(frame * 22 + i * 63);
		return Xf.at(Math.cos(angle) * radius, height, Math.sin(angle) * radius).rotY((float) -Math.toDegrees(angle)).scale(0.45f, 0.25f, 0.45f).centered();
	}

	/** Leviathan's Rise: after a warning under the aimed enemy, a jaw of dark prismarine and sea lanterns comes up and shuts. */
	public static boolean rise(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity target = Gear.aimedEnemy(player, JAW_RANGE);
		if (target == null) {
			return false;
		}
		ServerLevel level = player.level();
		Vec3 spot = target.position();
		Vec3 toward = player.position().subtract(spot);
		float yaw = (float) Math.toDegrees(Math.atan2(toward.x, toward.z));
		double hit = Damage.meleeBase(player) * JAW_HITS;
		Telegraph.circle(level, spot, JAW_RADIUS, JAW_WINDUP, 0x1B6B8F).onFire(() -> snap(player, spot, yaw, hit));
		return true;
	}

	private static void snap(ServerPlayer player, Vec3 spot, float yaw, double hit) {
		ServerLevel level = player.level();
		Scene scene = Scene.at(level, spot).budget(SceneVfx.Kind.COSMETIC, 16);
		List<BlockDisplayElement> upper = new ArrayList<>();
		List<BlockDisplayElement> lower = new ArrayList<>();
		jaw(scene, upper, yaw, 70, true);
		jaw(scene, lower, yaw, 25, false);
		scene.at(1, () -> {
			retract(scene, upper, yaw, 0, true, 4);
			retract(scene, lower, yaw, 0, false, 4);
		});
		scene.at(6, () -> {
			Sfx.impactStack(level, spot, 1.8f);
			Sfx.play(level, spot, SoundEvents.GUARDIAN_ATTACK, 1.4f, 0.5f);
			Shockwave.ring(level, spot, JAW_RADIUS, Shockwave.Options.DEFAULT);
			if (player.isAlive()) {
				dealing = true;
				try {
					Damage.area(level, spot, JAW_RADIUS, player, Hit.ranged(hit).ignoringIFrames().knockback(0.6), Gear.enemies(player));
				} finally {
					dealing = false;
				}
			}
		});
		scene.at(30, () -> {
			retract(scene, upper, yaw, 60, true, 12);
			retract(scene, lower, yaw, 40, false, 12);
		});
		scene.lifetime(44).start();
	}

	private static final int TEETH = 5;

	/** Adds the jaw bone and its teeth, hinged at the back, opened to {@code open} degrees. */
	private static void jaw(Scene scene, List<BlockDisplayElement> out, float yaw, double open, boolean upper) {
		out.add(scene.add(Displays.fullBright(Displays.block(Blocks.DARK_PRISMARINE.defaultBlockState(), jawPose(yaw, open, upper, -1)))));
		for (int i = 0; i < TEETH; i++) {
			out.add(scene.add(Displays.fullBright(Displays.block(Blocks.SEA_LANTERN.defaultBlockState(), jawPose(yaw, open, upper, i)))));
		}
	}

	private static void retract(Scene scene, List<BlockDisplayElement> pieces, float yaw, double open, boolean upper, int ticks) {
		for (int i = 0; i < pieces.size(); i++) {
			scene.tween(pieces.get(i), jawPose(yaw, open, upper, i - 1), ticks);
		}
	}

	/**
	 * A jaw box 6 blocks long (tooth -1) or one of its teeth, opened {@code open} degrees about a hinge at the back and
	 * pointing along {@code yaw}. The upper jaw tilts up, the lower one down; closed they meet around the target.
	 */
	private static Xf jawPose(float yaw, double open, boolean upper, int tooth) {
		Quaternionf turn = new Quaternionf().rotateY((float) Math.toRadians(yaw));
		Vector3f hinge = new Vector3f(0, upper ? 1.0f : 0.1f, -3f);
		turn.transform(hinge);
		Quaternionf jaw = new Quaternionf(turn).rotateX((float) Math.toRadians(upper ? -open : open));
		if (tooth < 0) {
			return Xf.at(hinge.x, hinge.y, hinge.z).rotate(jaw).scale(2.2f, 0.5f, 6f).pivot(0.5f, 0.5f, 0);
		}
		Vector3f local = new Vector3f(tooth % 2 == 0 ? -0.8f : 0.8f, upper ? -0.5f : 0.5f, 0.8f + tooth * 1.1f);
		jaw.transform(local);
		return Xf.at(hinge.x + local.x, hinge.y + local.y, hinge.z + local.z).rotate(jaw).scale(0.3f, 0.5f, 0.3f).centered();
	}
}
