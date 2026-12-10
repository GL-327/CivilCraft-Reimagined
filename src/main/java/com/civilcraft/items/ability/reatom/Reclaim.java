package com.civilcraft.items.ability.reatom;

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
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Reclaim Axe: what it kills turns to ash on the ground and the ash gets up again. The remnant fights for you for eight seconds,
 * hits what is near it and never touches you or your friends. Two stand at a time.
 */
public final class Reclaim {
	public static final String AXE = "reclaim_axe";

	static final int TICKS = 160;
	static final int MOST = 2;
	static final double HITS = 0.9;
	static final double SEEK = 14;
	static final double REACH = 2.2;
	private static final int THINK = 4;
	private static final int SWING_EVERY = 8;
	private static final int RISE = 10;

	private static final PlayerState<List<Scene>> STANDING = PlayerState.of(ArrayList::new, scenes -> scenes.forEach(Scene::stop));

	private Reclaim() {
	}

	/** How far a remnant moves in one step toward what it is chasing, keeping {@code gap} blocks short of it. */
	public static double stride(double distance, double gap) {
		return Math.clamp(distance - gap, 0, 2.4);
	}

	public static boolean rise(AbilityUse use) {
		LivingEntity fallen = use.context().target();
		ServerPlayer player = use.player();
		if (fallen == null) {
			return false;
		}
		ServerLevel level = use.level();
		Vec3 start = fallen.position();
		List<Scene> standing = STANDING.get(player);
		standing.removeIf(Scene::isEnded);
		while (standing.size() >= MOST) {
			standing.removeFirst().stop();
		}

		// Wind-up: what fell goes to ash and the ash is drawn in to one spot.
		Fx.burst(level, Smoke.chest(fallen), 1.4, Smoke.ASH, 14, 14, "smoke_puff");
		Fx.circle(level, start, 1.4, Smoke.EMBER, RISE + 8);
		Sfx.play(level, start, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0f, 0.6f);

		Scene scene = Scene.at(level, start).budget(SceneVfx.Kind.COSMETIC, 3);
		ItemDisplayElement body = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("figure", Smoke.ASH), Xf.at(0, 0.1, 0).scale(0.2f))),
			Display.BillboardConstraints.CENTER));
		ItemDisplayElement glow = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("figure", Smoke.EMBER), Xf.at(0, 0.1, 0).scale(0.2f))),
			Display.BillboardConstraints.CENTER));
		ItemDisplayElement feet = scene.add(Displays.fullBright(Displays.item(Fx.stack("smoke_puff", Smoke.SMOKE), Xf.at(0, 0.1, 0).rotX(90).scale(1.2f))));
		Vec3[] at = {start};
		int[] swings = {0};

		// Strike: it stands up out of the ash.
		scene.at(RISE, () -> {
			scene.tween(body, Xf.at(0, 1.0, 0).scale(1.9f), 4);
			scene.tween(glow, Xf.at(0, 1.0, 0).scale(2.1f), 4);
			Smoke.rebuilt(level, start);
		});

		// Aftermath: it goes after the nearest enemy and hits it until the eight seconds run out.
		scene.every(THINK, () -> {
			if (scene.age() < RISE + 4) {
				return;
			}
			if (player.isRemoved() || !player.isAlive()) {
				scene.stop();
				return;
			}
			LivingEntity foe = Gear.nearestEnemy(player, at[0], SEEK);
			Vec3 goal = foe != null ? foe.position() : player.position();
			Vec3 gap = goal.subtract(at[0]);
			double wanted = foe != null ? 1.3 : 3.0;
			if (gap.length() > wanted) {
				Vec3 flat = new Vec3(gap.x, 0, gap.z);
				at[0] = at[0].add(flat.lengthSqr() < 1e-4 ? Vec3.ZERO : flat.normalize().scale(stride(gap.length(), wanted)));
				at[0] = new Vec3(at[0].x, goal.y, at[0].z);
			}
			Vec3 local = at[0].subtract(start);
			float bob = (float) (0.06 * Math.sin(scene.age() / 2.0));
			scene.tween(body, Xf.at(local.x, local.y + 1.0 + bob, local.z).scale(1.9f), THINK);
			scene.tween(glow, Xf.at(local.x, local.y + 1.0 + bob, local.z).scale(2.1f), THINK);
			scene.tween(feet, Xf.at(local.x, local.y + 0.1, local.z).rotY(scene.age() * 11f).rotX(90).scale(1.2f), THINK);
			if (foe != null && foe.position().distanceTo(at[0]) <= REACH && ++swings[0] % (SWING_EVERY / THINK) == 0) {
				Damage.deal(foe, player, Hit.melee(Damage.meleeBase(player) * HITS).ignoringIFrames().knockback(0.2));
				Fx.slash(level, Smoke.chest(foe), (float) Math.toDegrees(Math.atan2(-gap.x, gap.z)), 15, 2.2, Smoke.GLOW, 7, "slash_jagged");
				Fx.burst(level, Smoke.chest(foe), 0.6, Smoke.EMBER, 4, 10, "ember");
			}
		});
		scene.onEnd(() -> Smoke.puff(level, at[0].add(0, 1, 0), 1.0, 10));
		scene.lifetime(TICKS).start();
		standing.add(scene);
		return true;
	}
}
